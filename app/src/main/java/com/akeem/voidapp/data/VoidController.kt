package com.akeem.voidapp.data

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

enum class VoidTab {
    Home,
    History,
}

enum class BannerKind {
    Info,
    Success,
    Error,
}

data class BannerMessage(
    val kind: BannerKind,
    val title: String,
    val subtitle: String? = null,
)

data class VoidUiState(
    val selectedTab: VoidTab = VoidTab.Home,
    val phase: DownloadPhase = DownloadPhase.Idle,
    val progress: Float? = null,
    val hint: String = "Copy a video URL, then tap once.",
    val banner: BannerMessage? = null,
    val history: List<DownloadHistoryItem> = emptyList(),
    val isHighSpeedEnabled: Boolean = false,
    val isRewardSheetVisible: Boolean = false,
)

class VoidController(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val clipboardReader = ClipboardReader(appContext)
    private val urlValidator = UrlValidator()
    private val historyStore = HistoryStore(appContext)
    private val downloadService = VideoDownloadService(appContext)

    private val mutableUiState = MutableStateFlow(VoidUiState(history = historyStore.load()))
    val uiState: StateFlow<VoidUiState> = mutableUiState

    init {
        checkClipboardOnLaunch()
    }

    fun setTab(tab: VoidTab) {
        mutableUiState.update { it.copy(selectedTab = tab) }
    }

    fun showRewardSheet() {
        mutableUiState.update { it.copy(isRewardSheetVisible = true, banner = null) }
    }

    fun hideRewardSheet() {
        mutableUiState.update { it.copy(isRewardSheetVisible = false) }
    }

    fun grantHighSpeedDownload() {
        mutableUiState.update {
            it.copy(
                isHighSpeedEnabled = true,
                hint = "High-speed mode is ready for your next download.",
                banner = BannerMessage(BannerKind.Success, "High-speed mode ready"),
                isRewardSheetVisible = false,
            )
        }
    }

    fun showRewardFailure(message: String) {
        mutableUiState.update {
            it.copy(
                banner = BannerMessage(BannerKind.Error, message),
                isRewardSheetVisible = true,
            )
        }
    }

    fun startDownload() {
        val current = mutableUiState.value
        if (current.phase == DownloadPhase.ValidatingClipboard ||
            current.phase == DownloadPhase.Resolving ||
            current.phase == DownloadPhase.Downloading ||
            current.phase == DownloadPhase.SavingToGallery
        ) return

        scope.launch {
            try {
                mutableUiState.update {
                    it.copy(phase = DownloadPhase.ValidatingClipboard, progress = null, banner = null)
                }

                val sourceUrl = urlValidator.normalizedUrl(clipboardReader.currentString())
                val highSpeed = mutableUiState.value.isHighSpeedEnabled

                mutableUiState.update {
                    it.copy(
                        isHighSpeedEnabled = false,
                        phase = DownloadPhase.Resolving,
                        hint = "${if (highSpeed) "High-speed downloading" else "Downloading"} from ${sourceUrl.host ?: "copied link"}",
                    )
                }

                // TODO(Android backend): Send highSpeed to the backend when Void supports a real priority queue.
                val result = downloadService.download(sourceUrl) { progress ->
                    mutableUiState.update {
                        it.copy(
                            phase = progress.phase,
                            progress = progress.progress,
                            banner = if (progress.phase == DownloadPhase.Downloading) {
                                BannerMessage(BannerKind.Info, progress.message ?: "Downloading video...")
                            } else {
                                it.banner
                            },
                        )
                    }
                }

                val record = DownloadHistoryItem(
                    sourceUrl = result.sourceUrl,
                    title = result.metadata.title,
                    filename = result.metadata.filename,
                    sourceDomain = result.metadata.sourceDomain,
                    galleryUri = result.galleryUri,
                    localFilePath = result.localFilePath,
                )
                val updatedHistory = historyStore.add(record)

                mutableUiState.update {
                    it.copy(
                        phase = DownloadPhase.Completed,
                        progress = null,
                        banner = BannerMessage(BannerKind.Success, "Saved to Gallery"),
                        history = updatedHistory,
                    )
                }
            } catch (error: Throwable) {
                val message = error.message?.takeIf { it.isNotBlank() } ?: "Download failed. Please try again."
                mutableUiState.update {
                    it.copy(
                        phase = DownloadPhase.Failed,
                        progress = null,
                        banner = BannerMessage(BannerKind.Error, message, "Copy another supported link or try again."),
                    )
                }
            }
        }
    }

    fun deleteHistoryItem(item: DownloadHistoryItem) {
        scope.launch {
            withContext(Dispatchers.IO) {
                runCatching { appContext.contentResolver.delete(Uri.parse(item.galleryUri), null, null) }
                runCatching { File(item.localFilePath).delete() }
            }
            val updated = historyStore.delete(item.id)
            mutableUiState.update { it.copy(history = updated) }
        }
    }

    fun playVideo(context: Context, item: DownloadHistoryItem) {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(Uri.parse(item.galleryUri), "video/mp4")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startExternalActivity(context, intent, "No video player found.")
    }

    fun shareVideo(context: Context, item: DownloadHistoryItem) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "video/mp4"
            putExtra(Intent.EXTRA_STREAM, Uri.parse(item.galleryUri))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startExternalActivity(context, Intent.createChooser(intent, "Share video"), "No share target found.")
    }

    fun dismissBanner() {
        mutableUiState.update { it.copy(banner = null) }
    }

    fun clear() {
        scope.cancel()
    }

    private fun checkClipboardOnLaunch() {
        val hint = runCatching {
            urlValidator.normalizedUrl(clipboardReader.currentString())
            "URL detected from clipboard. Tap the button to download."
        }.getOrDefault("Copy a video URL, then tap once.")
        mutableUiState.update { it.copy(hint = hint) }
    }

    private fun startExternalActivity(context: Context, intent: Intent, fallbackMessage: String) {
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            mutableUiState.update {
                it.copy(banner = BannerMessage(BannerKind.Error, fallbackMessage))
            }
        }
    }
}

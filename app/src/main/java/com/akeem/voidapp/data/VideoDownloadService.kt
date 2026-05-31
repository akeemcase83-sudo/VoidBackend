package com.akeem.voidapp.data

import android.content.Context
import com.akeem.voidapp.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.util.Locale

class VideoDownloadService(
    private val context: Context,
    private val gallerySaver: GallerySaver = GallerySaver(context),
    private val baseUrl: String = BuildConfig.VOID_BACKEND_BASE_URL.trimEnd('/'),
) {
    suspend fun download(
        sourceUrl: URI,
        onProgress: (DownloadProgress) -> Unit,
    ): DownloadResult {
        try {
            onProgress(DownloadProgress(DownloadPhase.Resolving, message = "Preparing video..."))
            val job = createJob(sourceUrl)

            var metadata = DownloadMetadata(
                title = job.title ?: "Downloaded video",
                filename = "${job.jobId}.mp4",
                sourceDomain = job.sourceDomain ?: sourceUrl.host.orEmpty(),
            )

            collectProgressEvents(job.jobId) { event ->
                when (event) {
                    is ProgressEvent.Extracting -> onProgress(
                        DownloadProgress(DownloadPhase.Resolving, message = "Preparing video...")
                    )
                    is ProgressEvent.Downloading -> onProgress(
                        DownloadProgress(
                            phase = DownloadPhase.Downloading,
                            progress = event.progress.coerceIn(0f, 1f),
                            message = "Downloading video...",
                        )
                    )
                    is ProgressEvent.PostProcessing -> onProgress(
                        DownloadProgress(DownloadPhase.Downloading, progress = 0.98f, message = "Finishing video...")
                    )
                    is ProgressEvent.Completed -> {
                        metadata = event.metadata
                        onProgress(DownloadProgress(DownloadPhase.SavingToGallery, message = "Saving to Gallery..."))
                    }
                    is ProgressEvent.Failed -> throw IllegalStateException(event.message)
                }
            }

            val localFile = fetchCompletedFile(job.jobId, metadata.filename)
            val galleryUri = gallerySaver.saveVideo(localFile, metadata.filename)

            return DownloadResult(
                sourceUrl = sourceUrl.toString(),
                localFilePath = localFile.absolutePath,
                galleryUri = galleryUri.toString(),
                metadata = metadata,
            )
        } catch (error: Throwable) {
            throw error.asUserFacingDownloadError()
        }
    }

    private suspend fun createJob(sourceUrl: URI): DownloadJob = withContext(Dispatchers.IO) {
        val connection = openConnection("$baseUrl/v1/downloads").apply {
            requestMethod = "POST"
            setRequestProperty("Content-Type", "application/json")
            doOutput = true
        }

        val body = JSONObject().put("source_url", sourceUrl.toString()).toString()
        connection.outputStream.use { output ->
            output.write(body.toByteArray(Charsets.UTF_8))
        }

        val response = connection.readSuccessfulBody()
        val json = JSONObject(response)
        DownloadJob(
            jobId = json.getString("job_id"),
            title = json.optString("title").takeIf { it.isNotBlank() },
            sourceDomain = json.optString("source_domain").takeIf { it.isNotBlank() },
        )
    }

    private suspend fun collectProgressEvents(
        jobId: String,
        onEvent: (ProgressEvent) -> Unit,
    ) = withContext(Dispatchers.IO) {
        val connection = openConnection("$baseUrl/v1/downloads/$jobId/events").apply {
            requestMethod = "GET"
            setRequestProperty("Accept", "text/event-stream")
        }

        if (connection.responseCode !in 200..299) {
            throw IllegalStateException(connection.readErrorBody())
        }

        connection.inputStream.bufferedReader().use { reader ->
            while (true) {
                val line = reader.readLine() ?: break
                if (!line.startsWith("data: ")) continue
                val event = parseProgressEvent(line.removePrefix("data: ").trim())
                onEvent(event)
                if (event is ProgressEvent.Completed) return@withContext
                if (event is ProgressEvent.Failed) throw IllegalStateException(event.message)
            }
        }
    }

    private suspend fun fetchCompletedFile(jobId: String, suggestedFilename: String): File =
        withContext(Dispatchers.IO) {
            val connection = openConnection("$baseUrl/v1/downloads/$jobId/file").apply {
                requestMethod = "GET"
            }

            if (connection.responseCode !in 200..299) {
                throw IllegalStateException(connection.readErrorBody())
            }

            val directory = File(context.cacheDir, "void-downloads").apply { mkdirs() }
            val destination = File(directory, suggestedFilename.sanitizedFilename("Void.mp4"))
            connection.inputStream.use { input ->
                destination.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            destination
        }

    private fun parseProgressEvent(payload: String): ProgressEvent {
        val json = JSONObject(payload)
        return when (val type = json.getString("type").lowercase(Locale.US)) {
            "extracting" -> ProgressEvent.Extracting
            "downloading" -> ProgressEvent.Downloading(json.optDouble("progress", 0.0).toFloat())
            "postprocessing" -> ProgressEvent.PostProcessing
            "completed" -> ProgressEvent.Completed(
                DownloadMetadata(
                    title = json.optString("title").ifBlank { "Downloaded video" },
                    filename = json.optString("filename").ifBlank { "Void.mp4" },
                    sourceDomain = json.optString("source_domain").ifBlank { "Unknown" },
                )
            )
            "failed" -> ProgressEvent.Failed(json.optString("message").ifBlank { "Download failed. Please try again." })
            else -> ProgressEvent.Failed("The download service sent an unsupported event: $type.")
        }
    }

    private fun openConnection(url: String): HttpURLConnection =
        (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 120_000
        }

    private fun HttpURLConnection.readSuccessfulBody(): String {
        if (responseCode !in 200..299) throw IllegalStateException(readErrorBody())
        return inputStream.bufferedReader().use { it.readText() }
    }

    private fun HttpURLConnection.readErrorBody(): String {
        val stream = errorStream ?: runCatching { inputStream }.getOrNull()
        val raw = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
        return runCatching { JSONObject(raw).optString("detail") }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
            ?: raw.ifBlank { "Download failed. Please try again." }
    }

    private fun Throwable.asUserFacingDownloadError(): Throwable {
        val networkError = generateSequence(this) { it.cause }.firstOrNull { it is IOException }
            ?: return this
        val message = if (isLocalOnlyBackend()) {
            "Server is only reachable on local Wi-Fi. Use a public HTTPS Void backend for cellular or other networks."
        } else {
            "Could not connect to Void's download server. Check your connection and try again."
        }
        return IllegalStateException(message, networkError)
    }

    private fun isLocalOnlyBackend(): Boolean {
        val host = runCatching { URI(baseUrl).host?.lowercase(Locale.US) }.getOrNull() ?: return false
        val secondOctet = host.substringAfter("172.", missingDelimiterValue = "")
            .substringBefore(".")
            .toIntOrNull()

        return host == "localhost" ||
            host == "127.0.0.1" ||
            host == "10.0.2.2" ||
            host.startsWith("10.") ||
            host.startsWith("192.168.") ||
            host.endsWith(".local") ||
            secondOctet in 16..31
    }

    private sealed interface ProgressEvent {
        data object Extracting : ProgressEvent
        data class Downloading(val progress: Float) : ProgressEvent
        data object PostProcessing : ProgressEvent
        data class Completed(val metadata: DownloadMetadata) : ProgressEvent
        data class Failed(val message: String) : ProgressEvent
    }
}

package com.akeem.voidapp.data

import java.util.UUID

enum class DownloadPhase {
    Idle,
    ValidatingClipboard,
    Resolving,
    Downloading,
    SavingToGallery,
    Completed,
    Failed,
}

data class DownloadMetadata(
    val title: String,
    val filename: String,
    val sourceDomain: String,
)

data class DownloadJob(
    val jobId: String,
    val title: String?,
    val sourceDomain: String?,
)

data class DownloadProgress(
    val phase: DownloadPhase,
    val progress: Float? = null,
    val message: String? = null,
)

data class DownloadResult(
    val sourceUrl: String,
    val localFilePath: String,
    val galleryUri: String,
    val metadata: DownloadMetadata,
)

data class DownloadHistoryItem(
    val id: String = UUID.randomUUID().toString(),
    val sourceUrl: String,
    val title: String,
    val filename: String,
    val sourceDomain: String,
    val galleryUri: String,
    val localFilePath: String,
    val downloadedAtMillis: Long = System.currentTimeMillis(),
)

fun String.sanitizedFilename(defaultName: String): String {
    val cleaned = replace(Regex("""[/\\?%*|"<>:]"""), "-").trim()
    return cleaned.ifBlank { defaultName }
}

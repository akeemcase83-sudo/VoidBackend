package com.akeem.voidapp.data

import java.net.URI
import java.net.URISyntaxException
import java.util.Locale

class UrlValidator(
    private val supportedDomains: Set<String> = defaultSupportedDomains,
) {
    fun normalizedUrl(rawValue: String?): URI {
        val trimmed = rawValue?.trim().orEmpty()
        if (trimmed.isEmpty()) throw ValidationError.Empty

        val uri = try {
            URI(trimmed)
        } catch (_: URISyntaxException) {
            throw ValidationError.Invalid
        }

        val scheme = uri.scheme?.lowercase(Locale.US)
        if (scheme != "http" && scheme != "https") throw ValidationError.UnsupportedScheme

        val host = uri.host?.lowercase(Locale.US)?.removePrefix("www.")
            ?: throw ValidationError.MissingHost

        val isSupported = supportedDomains.any { domain ->
            host == domain || host.endsWith(".$domain")
        }
        if (!isSupported) throw ValidationError.UnsupportedDomain

        return uri
    }

    sealed class ValidationError(message: String) : Exception(message) {
        data object Empty : ValidationError("No valid video link found. Copy a video URL first.")
        data object Invalid : ValidationError("No valid video link found. Copy a video URL first.")
        data object UnsupportedScheme : ValidationError("No valid video link found. Copy a video URL first.")
        data object MissingHost : ValidationError("No valid video link found. Copy a video URL first.")
        data object UnsupportedDomain : ValidationError("This video site is not supported yet.")
    }

    companion object {
        val defaultSupportedDomains = setOf(
            "youtube.com",
            "youtu.be",
            "tiktok.com",
            "instagram.com",
            "x.com",
            "twitter.com",
            "vimeo.com",
            "facebook.com",
            "fb.watch",
            "reddit.com",
            "twitch.tv",
            "dailymotion.com",
            "streamable.com",
            "loom.com",
            "dropbox.com",
            "drive.google.com",
            "snapchat.com",
            "pinterest.com",
        )
    }
}

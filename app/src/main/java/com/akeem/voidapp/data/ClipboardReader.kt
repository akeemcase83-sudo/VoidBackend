package com.akeem.voidapp.data

import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context

class ClipboardReader(context: Context) {
    private val appContext = context.applicationContext
    private val clipboard = context.getSystemService(ClipboardManager::class.java)

    fun currentString(): String? {
        val clip = clipboard.primaryClip ?: return null
        val description = clipboard.primaryClipDescription
        val hasText = description?.hasMimeType(ClipDescription.MIMETYPE_TEXT_PLAIN) == true ||
            description?.hasMimeType(ClipDescription.MIMETYPE_TEXT_URILIST) == true ||
            description?.hasMimeType(ClipDescription.MIMETYPE_TEXT_HTML) == true
        if (!hasText || clip.itemCount == 0) return null
        return clip.getItemAt(0).coerceToText(appContext)?.toString()
    }
}

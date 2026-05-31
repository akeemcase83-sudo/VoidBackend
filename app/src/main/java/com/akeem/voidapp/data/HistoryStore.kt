package com.akeem.voidapp.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class HistoryStore(context: Context) {
    private val preferences = context.getSharedPreferences("void_history", Context.MODE_PRIVATE)

    fun load(): List<DownloadHistoryItem> {
        val raw = preferences.getString(KEY_ITEMS, "[]").orEmpty()
        val array = runCatching { JSONArray(raw) }.getOrDefault(JSONArray())
        return buildList {
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                add(
                    DownloadHistoryItem(
                        id = item.optString("id"),
                        sourceUrl = item.optString("sourceUrl"),
                        title = item.optString("title"),
                        filename = item.optString("filename"),
                        sourceDomain = item.optString("sourceDomain"),
                        galleryUri = item.optString("galleryUri"),
                        localFilePath = item.optString("localFilePath"),
                        downloadedAtMillis = item.optLong("downloadedAtMillis"),
                    )
                )
            }
        }
    }

    fun add(item: DownloadHistoryItem): List<DownloadHistoryItem> {
        val updated = listOf(item) + load()
        save(updated)
        return updated
    }

    fun delete(id: String): List<DownloadHistoryItem> {
        val updated = load().filterNot { it.id == id }
        save(updated)
        return updated
    }

    private fun save(items: List<DownloadHistoryItem>) {
        val array = JSONArray()
        items.forEach { item ->
            array.put(
                JSONObject()
                    .put("id", item.id)
                    .put("sourceUrl", item.sourceUrl)
                    .put("title", item.title)
                    .put("filename", item.filename)
                    .put("sourceDomain", item.sourceDomain)
                    .put("galleryUri", item.galleryUri)
                    .put("localFilePath", item.localFilePath)
                    .put("downloadedAtMillis", item.downloadedAtMillis)
            )
        }
        preferences.edit().putString(KEY_ITEMS, array.toString()).apply()
    }

    private companion object {
        const val KEY_ITEMS = "items"
    }
}

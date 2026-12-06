package com.iadigital.studio

import android.content.Context
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject

/**
 * Persists the current editing session locally. Media itself is never copied;
 * only URI references and display metadata are stored.
 */
internal object MediaSessionStore {
    private const val PREFS = "ia_digital_studio_session"
    private const val KEY_ASSETS = "media_assets"

    fun save(context: Context, assets: List<MediaAsset>) {
        val array = JSONArray()
        assets.forEach { asset ->
            array.put(JSONObject().apply {
                put("uri", asset.uri.toString())
                put("name", asset.name)
                put("mime", asset.mimeType ?: JSONObject.NULL)
            })
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ASSETS, array.toString())
            .apply()
    }

    fun restore(context: Context): List<MediaAsset> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_ASSETS, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.getJSONObject(index)
                    val uri = Uri.parse(item.getString("uri"))
                    val mime = item.optString("mime").takeUnless { it.isBlank() || it == "null" }
                    val readable = runCatching {
                        context.contentResolver.openFileDescriptor(uri, "r")?.use { true } ?: false
                    }.getOrDefault(false)
                    if (readable) {
                        add(MediaAsset(uri, item.optString("name", "Media"), mime))
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun retainReadPermission(context: Context, uri: Uri) {
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
    }
}

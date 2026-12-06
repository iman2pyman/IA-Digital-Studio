package com.iadigital.studio

import android.content.Context
import android.net.Uri
import org.json.JSONObject

/** Stores a video's selected trim range as normalized fractions of its duration. */
internal data class VideoEditProject(
    val startFraction: Float = 0f,
    val endFraction: Float = 1f,
    val includeAudio: Boolean = true
) {
    fun sanitized(): VideoEditProject {
        fun finiteOr(value: Float, fallback: Float): Float =
            if (value.isFinite()) value else fallback

        val safeStart = finiteOr(startFraction, 0f).coerceIn(0f, 0.999f)
        val requestedEnd = finiteOr(endFraction, 1f)
        val safeEnd = requestedEnd.coerceIn(safeStart + 0.001f, 1f)
        return VideoEditProject(safeStart, safeEnd, includeAudio)
    }
}

internal object VideoEditProjectStore {
    private const val PREFS = "ia_digital_studio_video_projects"
    private const val KEY_PREFIX = "video:"

    fun load(context: Context, source: Uri): VideoEditProject {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_PREFIX + source.toString(), null) ?: return VideoEditProject()
        return runCatching {
            val json = JSONObject(raw)
            VideoEditProject(
                startFraction = json.optDouble("start", 0.0).toFloat(),
                endFraction = json.optDouble("end", 1.0).toFloat(),
                includeAudio = json.optBoolean("includeAudio", true)
            ).sanitized()
        }.getOrDefault(VideoEditProject())
    }

    fun remove(context: Context, source: Uri) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_PREFIX + source.toString())
            .apply()
    }

    fun save(context: Context, source: Uri, project: VideoEditProject) {
        val safe = project.sanitized()
        val json = JSONObject().apply {
            put("start", safe.startFraction)
            put("end", safe.endFraction)
            put("includeAudio", safe.includeAudio)
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PREFIX + source.toString(), json.toString())
            .apply()
    }
}

package com.iadigital.studio

import android.content.Context
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject

/**
 * Local, non-destructive timeline project model.
 * Clip order and trim ranges are persisted independently of source media.
 */
internal data class VideoTimelineClip(
    val id: String,
    val uri: Uri,
    val sourceName: String,
    val startFraction: Float = 0f,
    val endFraction: Float = 1f,
    val muted: Boolean = false
) {
    init {
        require(id.isNotBlank())
        require(sourceName.isNotBlank())
        require(startFraction in 0f..1f)
        require(endFraction in 0f..1f)
        require(endFraction > startFraction)
    }
}

internal data class VideoTimelineProject(
    val clips: List<VideoTimelineClip>,
    val framesPerSecond: Int = 30,
    val canvasWidth: Int = 1920,
    val canvasHeight: Int = 1080
) {
    init {
        require(framesPerSecond in 1..120)
        require(canvasWidth in 16..7680 && canvasHeight in 16..7680)
        require(clips.map { it.id }.distinct().size == clips.size)
    }
}

internal object VideoTimelineProjectStore {
    private const val PREFS = "ia_video_timeline_projects"
    private const val VERSION = 1

    fun load(context: Context, projectId: String): VideoTimelineProject? {
        if (projectId.isBlank()) return null
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(projectId, null) ?: return null
        return runCatching {
            val root = JSONObject(raw)
            require(root.getInt("version") == VERSION)
            val array = root.getJSONArray("clips")
            val clips = buildList {
                for (index in 0 until array.length()) {
                    val item = array.getJSONObject(index)
                    add(
                        VideoTimelineClip(
                            id = item.getString("id"),
                            uri = Uri.parse(item.getString("uri")),
                            sourceName = item.getString("name"),
                            startFraction = item.getDouble("start").toFloat(),
                            endFraction = item.getDouble("end").toFloat(),
                            muted = item.optBoolean("muted", false)
                        )
                    )
                }
            }
            VideoTimelineProject(
                clips = clips,
                framesPerSecond = root.optInt("fps", 30),
                canvasWidth = root.optInt("width", 1920),
                canvasHeight = root.optInt("height", 1080)
            )
        }.getOrNull()
    }

    fun save(context: Context, projectId: String, project: VideoTimelineProject) {
        if (projectId.isBlank()) return
        val clips = JSONArray()
        project.clips.forEach { clip ->
            clips.put(
                JSONObject()
                    .put("id", clip.id)
                    .put("uri", clip.uri.toString())
                    .put("name", clip.sourceName)
                    .put("start", clip.startFraction.toDouble())
                    .put("end", clip.endFraction.toDouble())
                    .put("muted", clip.muted)
            )
        }
        val payload = JSONObject()
            .put("version", VERSION)
            .put("fps", project.framesPerSecond)
            .put("width", project.canvasWidth)
            .put("height", project.canvasHeight)
            .put("clips", clips)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(projectId, payload.toString()).apply()
    }

    fun delete(context: Context, projectId: String) {
        if (projectId.isBlank()) return
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().remove(projectId).apply()
    }
}

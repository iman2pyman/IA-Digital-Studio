package com.iadigital.studio

import android.content.Context
import android.net.Uri
import org.json.JSONObject

/**
 * Stores non-destructive photo edit parameters locally, keyed by source URI.
 * The original media is never modified.
 */
internal data class PhotoEditProject(
    val brightness: Float = 0f,
    val contrast: Float = 1f,
    val saturation: Float = 1f,
    val temperature: Float = 0f,
    val tint: Float = 0f,
    val hue: Float = 0f,
    val vignette: Float = 0f,
    val shadows: Float = 0f,
    val highlights: Float = 0f,
    val vibrance: Float = 0f,
    val exposure: Float = 0f,
    val rotation: Float = 0f,
    val cropRatio: Float = 0f,
    val cropOffsetX: Float = 0f,
    val cropOffsetY: Float = 0f,
    val filterPreset: String = "Original",
    val flipHorizontal: Boolean = false,
    val flipVertical: Boolean = false,
    val exportFormat: String = "JPEG",
    val jpegQuality: Float = 95f
)

internal object PhotoEditProjectStore {
    private const val PREFS = "ia_digital_studio_photo_projects"
    private const val KEY_PREFIX = "photo:"

    fun load(context: Context, source: Uri): PhotoEditProject {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_PREFIX + source.toString(), null) ?: return PhotoEditProject()
        return runCatching {
            val json = JSONObject(raw)
            PhotoEditProject(
                brightness = json.optDouble("brightness", 0.0).toFloat(),
                contrast = json.optDouble("contrast", 1.0).toFloat(),
                saturation = json.optDouble("saturation", 1.0).toFloat(),
                temperature = json.optDouble("temperature", 0.0).toFloat(),
                tint = json.optDouble("tint", 0.0).toFloat(),
                hue = json.optDouble("hue", 0.0).toFloat(),
                vignette = json.optDouble("vignette", 0.0).toFloat(),
                shadows = json.optDouble("shadows", 0.0).toFloat(),
                highlights = json.optDouble("highlights", 0.0).toFloat(),
                vibrance = json.optDouble("vibrance", 0.0).toFloat(),
                exposure = json.optDouble("exposure", 0.0).toFloat(),
                rotation = json.optDouble("rotation", 0.0).toFloat(),
                cropRatio = json.optDouble("cropRatio", 0.0).toFloat(),
                cropOffsetX = json.optDouble("cropOffsetX", 0.0).toFloat(),
                cropOffsetY = json.optDouble("cropOffsetY", 0.0).toFloat(),
                filterPreset = json.optString("filterPreset", "Original"),
                flipHorizontal = json.optBoolean("flipHorizontal", false),
                flipVertical = json.optBoolean("flipVertical", false),
                exportFormat = json.optString("exportFormat", "JPEG"),
                jpegQuality = json.optDouble("jpegQuality", 95.0).toFloat()
            ).sanitized()
        }.getOrDefault(PhotoEditProject())
    }

    fun remove(context: Context, source: Uri) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_PREFIX + source.toString())
            .apply()
    }

    fun save(context: Context, source: Uri, project: PhotoEditProject) {
        val safe = project.sanitized()
        val json = JSONObject().apply {
            put("brightness", safe.brightness)
            put("contrast", safe.contrast)
            put("saturation", safe.saturation)
            put("temperature", safe.temperature)
            put("tint", safe.tint)
            put("hue", safe.hue)
            put("vignette", safe.vignette)
            put("shadows", safe.shadows)
            put("highlights", safe.highlights)
            put("vibrance", safe.vibrance)
            put("exposure", safe.exposure)
            put("rotation", safe.rotation)
            put("cropRatio", safe.cropRatio)
            put("cropOffsetX", safe.cropOffsetX)
            put("cropOffsetY", safe.cropOffsetY)
            put("filterPreset", safe.filterPreset)
            put("flipHorizontal", safe.flipHorizontal)
            put("flipVertical", safe.flipVertical)
            put("exportFormat", safe.exportFormat)
            put("jpegQuality", safe.jpegQuality)
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PREFIX + source.toString(), json.toString())
            .apply()
    }

    private fun PhotoEditProject.sanitized() = copy(
        brightness = brightness.coerceIn(-100f, 100f),
        contrast = contrast.coerceIn(0.5f, 2f),
        saturation = saturation.coerceIn(0f, 2f),
        temperature = temperature.coerceIn(-100f, 100f),
        tint = tint.coerceIn(-100f, 100f),
        hue = hue.coerceIn(-180f, 180f),
        vignette = vignette.coerceIn(0f, 1f),
        shadows = shadows.coerceIn(-100f, 100f),
        highlights = highlights.coerceIn(-100f, 100f),
        vibrance = vibrance.coerceIn(-100f, 100f),
        exposure = exposure.coerceIn(-3f, 3f),
        rotation = rotation.coerceIn(-360f, 360f),
        cropRatio = cropRatio.coerceIn(0f, 4f),
        cropOffsetX = cropOffsetX.coerceIn(-1f, 1f),
        cropOffsetY = cropOffsetY.coerceIn(-1f, 1f),
        filterPreset = filterPreset.takeIf {
            it in setOf("Original", "Mono", "Warm", "Cool", "Vintage", "Fade", "Vivid")
        } ?: "Original",
        exportFormat = if (exportFormat == "PNG") "PNG" else "JPEG",
        jpegQuality = jpegQuality.coerceIn(60f, 100f)
    )
}

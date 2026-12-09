package com.iadigital.studio

import android.content.Context
import android.net.Uri
import org.json.JSONObject
import org.json.JSONArray

/**
 * Stores non-destructive photo edit parameters locally, keyed by source URI.
 * The original media is never modified.
 */
internal data class PhotoOverlayLayer(
    val id: String = java.util.UUID.randomUUID().toString(),
    val text: String,
    val kind: String = "text",
    val x: Float = 0.5f,
    val y: Float = 0.5f,
    val scale: Float = 1f,
    val rotation: Float = 0f,
    val opacity: Float = 1f,
    val blendMode: String = "NORMAL",
    val color: String = "#FFFFFFFF",
    val gradientStartColor: String = "",
    val gradientEndColor: String = "",
    val outlineWidth: Float = 0f,
    val outlineColor: String = "#FF000000",
    val shadowStrength: Float = 1f,
    val shadowBlur: Float = 0.12f,
    val shadowOffsetX: Float = 0.025f,
    val shadowOffsetY: Float = 0.04f,
    val fontFamily: String = "SANS",
    val textStyle: String = "BOLD",
    val textAlignment: String = "CENTER",
    val backgroundColor: String = "#FF000000",
    val backgroundOpacity: Float = 0f,
    val backgroundPadding: Float = 0.18f,
    val backgroundCornerRadius: Float = 0.22f,
    val lineSpacing: Float = 0f,
    val visible: Boolean = true,
    val locked: Boolean = false,
    val groupId: String? = null
)

internal data class PhotoBrushStroke(
    val points: List<Float>,
    val color: String = "#FFFFFFFF",
    val width: Float = 0.008f,
    val isEraser: Boolean = false,
    val visible: Boolean = true,
    val id: String = java.util.UUID.randomUUID().toString(),
    val locked: Boolean = false,
    val groupId: String? = null
)

internal data class PhotoShapeLayer(
    val kind: String,
    val startX: Float,
    val startY: Float,
    val endX: Float,
    val endY: Float,
    val color: String = "#FFFFFFFF",
    val width: Float = 0.008f,
    val visible: Boolean = true,
    val id: String = java.util.UUID.randomUUID().toString(),
    val locked: Boolean = false,
    val rotation: Float = 0f,
    val groupId: String? = null
)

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
    val jpegQuality: Float = 95f,
    val overlays: List<PhotoOverlayLayer> = emptyList(),
    val brushStrokes: List<PhotoBrushStroke> = emptyList(),
    val shapes: List<PhotoShapeLayer> = emptyList(),
    /** Bottom-to-top stack order using stroke:<id>, shape:<id>, and overlay:<id> keys. */
    val layerOrder: List<String> = emptyList(),
    val mask: PhotoLayerMask = PhotoLayerMask()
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
                jpegQuality = json.optDouble("jpegQuality", 95.0).toFloat(),
                brushStrokes = json.optJSONArray("brushStrokes")?.let { array ->
                    (0 until minOf(array.length(), 100)).mapNotNull { index ->
                        val item = array.optJSONObject(index) ?: return@mapNotNull null
                        val rawPoints = item.optJSONArray("points") ?: return@mapNotNull null
                        val points = (0 until minOf(rawPoints.length(), 2000)).mapNotNull { pointIndex ->
                            rawPoints.optDouble(pointIndex).toFloat().takeIf { it.isFinite() }
                        }
                        if (points.size < 4 || points.size % 2 != 0) null else PhotoBrushStroke(
                            points = points,
                            color = item.optString("color", "#FFFFFFFF"),
                            width = item.optDouble("width", 0.008).toFloat(),
                            isEraser = item.optBoolean("isEraser", false),
                            visible = item.optBoolean("visible", true),
                            id = item.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                            locked = item.optBoolean("locked", false),
                            groupId = item.optString("groupId").takeIf { it.isNotBlank() }
                        )
                    }
                }.orEmpty(),
                shapes = json.optJSONArray("shapes")?.let { array ->
                    (0 until minOf(array.length(), 100)).mapNotNull { index ->
                        val item = array.optJSONObject(index) ?: return@mapNotNull null
                        PhotoShapeLayer(
                            kind = item.optString("kind", "line"),
                            startX = item.optDouble("startX", 0.5).toFloat(),
                            startY = item.optDouble("startY", 0.5).toFloat(),
                            endX = item.optDouble("endX", 0.5).toFloat(),
                            endY = item.optDouble("endY", 0.5).toFloat(),
                            color = item.optString("color", "#FFFFFFFF"),
                            width = item.optDouble("width", 0.008).toFloat(),
                            visible = item.optBoolean("visible", true),
                            id = item.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                            locked = item.optBoolean("locked", false),
                            rotation = item.optDouble("rotation", 0.0).toFloat().coerceIn(-180f, 180f),
                            groupId = item.optString("groupId").takeIf { it.isNotBlank() }
                        )
                    }
                }.orEmpty(),
                overlays = json.optJSONArray("overlays")?.let { array ->
                    (0 until array.length()).mapNotNull { index ->
                        val item = array.optJSONObject(index) ?: return@mapNotNull null
                        PhotoOverlayLayer(
                            id = item.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                            text = item.optString("text").take(120),
                            kind = item.optString("kind", "text"),
                            x = item.optDouble("x", 0.5).toFloat(),
                            y = item.optDouble("y", 0.5).toFloat(),
                            scale = item.optDouble("scale", 1.0).toFloat(),
                            rotation = item.optDouble("rotation", 0.0).toFloat(),
                            opacity = item.optDouble("opacity", 1.0).toFloat(),
                            blendMode = item.optString("blendMode", "NORMAL"),
                            color = item.optString("color", "#FFFFFFFF"),
                            gradientStartColor = item.optString("gradientStartColor", ""),
                            gradientEndColor = item.optString("gradientEndColor", ""),
                            outlineWidth = item.optDouble("outlineWidth", 0.0).toFloat(),
                            outlineColor = item.optString("outlineColor", "#FF000000"),
                            shadowStrength = item.optDouble("shadowStrength", 1.0).toFloat(),
                            shadowBlur = item.optDouble("shadowBlur", 0.12).toFloat(),
                            shadowOffsetX = item.optDouble("shadowOffsetX", 0.025).toFloat(),
                            shadowOffsetY = item.optDouble("shadowOffsetY", 0.04).toFloat(),
                            fontFamily = normalizePhotoTextFontFamily(item.optString("fontFamily", "SANS")),
                            textStyle = normalizePhotoTextStyle(item.optString("textStyle", "BOLD")),
                            textAlignment = item.optString("textAlignment", "CENTER").takeIf { it in setOf("LEFT", "CENTER", "RIGHT") } ?: "CENTER",
                            backgroundColor = item.optString("backgroundColor", "#FF000000").takeIf { it.matches(Regex("#[0-9A-Fa-f]{8}")) } ?: "#FF000000",
                            backgroundOpacity = item.optDouble("backgroundOpacity", 0.0).toFloat(),
                            backgroundPadding = item.optDouble("backgroundPadding", 0.18).toFloat(),
                            backgroundCornerRadius = item.optDouble("backgroundCornerRadius", 0.22).toFloat(),
                            lineSpacing = item.optDouble("lineSpacing", 0.0).toFloat(),
                            visible = item.optBoolean("visible", true),
                            locked = item.optBoolean("locked", false),
                            groupId = item.optString("groupId").takeIf { it.isNotBlank() }
                        )
                    }
                }.orEmpty(),
                layerOrder = json.optJSONArray("layerOrder")?.let { array ->
                    (0 until minOf(array.length(), 240)).mapNotNull { index ->
                        array.optString(index).takeIf { it.isNotBlank() }
                    }
                }.orEmpty(),
                mask = json.optJSONObject("mask")?.let { maskJson ->
                    val strokes = maskJson.optJSONArray("strokes")?.let { array ->
                        (0 until minOf(array.length(), PhotoMaskOperations.MAX_STROKES)).mapNotNull { index ->
                            val item = array.optJSONObject(index) ?: return@mapNotNull null
                            val rawPoints = item.optJSONArray("points") ?: return@mapNotNull null
                            val points = (0 until minOf(rawPoints.length(), PhotoMaskOperations.MAX_POINTS_PER_STROKE))
                                .mapNotNull { pointIndex ->
                                    rawPoints.optDouble(pointIndex).toFloat().takeIf { it.isFinite() }
                                }
                            if (points.size < 2 || points.size % 2 != 0) null else PhotoMaskStroke(
                                points = points,
                                radius = item.optDouble("radius", 0.018).toFloat(),
                                opacity = item.optDouble("opacity", 1.0).toFloat(),
                                mode = item.optString("mode", PhotoMaskStroke.HIDE),
                                id = item.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                                visible = item.optBoolean("visible", true)
                            )
                        }
                    }.orEmpty()
                    PhotoLayerMask(
                        strokes = strokes,
                        opacity = maskJson.optDouble("opacity", 1.0).toFloat(),
                        inverted = maskJson.optBoolean("inverted", false),
                        enabled = maskJson.optBoolean("enabled", true),
                        feather = maskJson.optDouble("feather", 0.0).toFloat()
                    )
                } ?: PhotoLayerMask()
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
            put("brushStrokes", JSONArray().apply {
                safe.brushStrokes.forEach { stroke ->
                    put(JSONObject().apply {
                        put("points", JSONArray(stroke.points))
                        put("color", stroke.color)
                        put("width", stroke.width)
                        put("isEraser", stroke.isEraser)
                        put("visible", stroke.visible)
                        put("id", stroke.id)
                        put("locked", stroke.locked)
                        stroke.groupId?.let { put("groupId", it) }
                    })
                }
            })
            put("shapes", JSONArray().apply {
                safe.shapes.forEach { shape ->
                    put(JSONObject().apply {
                        put("kind", shape.kind)
                        put("startX", shape.startX)
                        put("startY", shape.startY)
                        put("endX", shape.endX)
                        put("endY", shape.endY)
                        put("color", shape.color)
                        put("width", shape.width)
                        put("visible", shape.visible)
                        put("id", shape.id)
                        put("locked", shape.locked)
                        put("rotation", shape.rotation.coerceIn(-180f, 180f))
                        shape.groupId?.let { put("groupId", it) }
                    })
                }
            })
            put("layerOrder", JSONArray().apply {
                safe.layerOrder.forEach { put(it) }
            })
            put("mask", JSONObject().apply {
                put("opacity", safe.mask.opacity)
                put("inverted", safe.mask.inverted)
                put("enabled", safe.mask.enabled)
                put("feather", safe.mask.feather)
                put("strokes", JSONArray().apply {
                    safe.mask.strokes.forEach { stroke ->
                        put(JSONObject().apply {
                            put("points", JSONArray(stroke.points))
                            put("radius", stroke.radius)
                            put("opacity", stroke.opacity)
                            put("mode", stroke.mode)
                            put("id", stroke.id)
                            put("visible", stroke.visible)
                        })
                    }
                })
            })
            put("overlays", JSONArray().apply {
                safe.overlays.forEach { layer ->
                    put(JSONObject().apply {
                        put("id", layer.id)
                        put("text", layer.text)
                        put("kind", layer.kind)
                        put("x", layer.x)
                        put("y", layer.y)
                        put("scale", layer.scale)
                        put("rotation", layer.rotation)
                        put("opacity", layer.opacity)
                        put("blendMode", layer.blendMode)
                        put("color", layer.color)
                        put("gradientStartColor", layer.gradientStartColor)
                        put("gradientEndColor", layer.gradientEndColor)
                        put("outlineWidth", layer.outlineWidth)
                        put("outlineColor", layer.outlineColor)
                        put("shadowStrength", layer.shadowStrength)
                        put("shadowBlur", layer.shadowBlur)
                        put("shadowOffsetX", layer.shadowOffsetX)
                        put("shadowOffsetY", layer.shadowOffsetY)
                        put("fontFamily", layer.fontFamily)
                        put("textStyle", layer.textStyle)
                        put("textAlignment", layer.textAlignment)
                        put("backgroundColor", layer.backgroundColor)
                        put("backgroundOpacity", layer.backgroundOpacity)
                        put("backgroundPadding", layer.backgroundPadding)
                        put("backgroundCornerRadius", layer.backgroundCornerRadius)
                        put("lineSpacing", layer.lineSpacing)
                        put("visible", layer.visible)
                        put("locked", layer.locked)
                        layer.groupId?.let { put("groupId", it) }
                    })
                }
            })
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PREFIX + source.toString(), json.toString())
            .apply()
    }

    private fun PhotoEditProject.sanitized(): PhotoEditProject {
        fun safe(value: Float, fallback: Float, minimum: Float, maximum: Float): Float =
            (if (value.isFinite()) value else fallback).coerceIn(minimum, maximum)
        return copy(
        brightness = safe(brightness, 0f, -100f, 100f),
        contrast = safe(contrast, 1f, 0.5f, 2f),
        saturation = safe(saturation, 1f, 0f, 2f),
        temperature = safe(temperature, 0f, -100f, 100f),
        tint = safe(tint, 0f, -100f, 100f),
        hue = safe(hue, 0f, -180f, 180f),
        vignette = safe(vignette, 0f, 0f, 1f),
        shadows = safe(shadows, 0f, -100f, 100f),
        highlights = safe(highlights, 0f, -100f, 100f),
        vibrance = safe(vibrance, 0f, -100f, 100f),
        exposure = safe(exposure, 0f, -3f, 3f),
        rotation = safe(rotation, 0f, -360f, 360f),
        cropRatio = safe(cropRatio, 0f, 0f, 4f),
        cropOffsetX = safe(cropOffsetX, 0f, -1f, 1f),
        cropOffsetY = safe(cropOffsetY, 0f, -1f, 1f),
        filterPreset = filterPreset.takeIf {
            it in setOf("Original", "Mono", "Warm", "Cool", "Vintage", "Fade", "Vivid")
        } ?: "Original",
        exportFormat = if (exportFormat == "PNG") "PNG" else "JPEG",
        jpegQuality = safe(jpegQuality, 95f, 60f, 100f),
        brushStrokes = brushStrokes.take(100).mapNotNull { stroke ->
            val points = stroke.points.take(2000).map { safe(it, 0.5f, 0f, 1f) }
            if (points.size < 4 || points.size % 2 != 0) null else stroke.copy(
                points = points,
                color = stroke.color.takeIf { it.matches(Regex("#[0-9A-Fa-f]{8}")) } ?: "#FFFFFFFF",
                width = safe(stroke.width, 0.008f, 0.001f, 0.05f),
                id = stroke.id.ifBlank { java.util.UUID.randomUUID().toString() }
            )
        },
        shapes = shapes.take(100).mapNotNull { shape ->
            if (shape.kind !in setOf("line", "rect", "ellipse")) null else shape.copy(
                startX = safe(shape.startX, 0.5f, 0f, 1f),
                startY = safe(shape.startY, 0.5f, 0f, 1f),
                endX = safe(shape.endX, 0.5f, 0f, 1f),
                endY = safe(shape.endY, 0.5f, 0f, 1f),
                color = shape.color.takeIf { it.matches(Regex("#[0-9A-Fa-f]{8}")) } ?: "#FFFFFFFF",
                width = safe(shape.width, 0.008f, 0.001f, 0.05f),
                id = shape.id.ifBlank { java.util.UUID.randomUUID().toString() }
            )
        },
        overlays = overlays.take(40).mapNotNull { layer ->
            val text = layer.text.trim().take(120)
            if (text.isEmpty()) null else layer.copy(
                text = text,
                kind = if (layer.kind == "sticker") "sticker" else "text",
                x = safe(layer.x, 0.5f, 0f, 1f),
                y = safe(layer.y, 0.5f, 0f, 1f),
                scale = safe(layer.scale, 1f, 0.5f, 3f),
                rotation = safe(layer.rotation, 0f, -180f, 180f),
                opacity = safe(layer.opacity, 1f, 0f, 1f),
                blendMode = normalizePhotoBlendMode(layer.blendMode),
                color = normalizePhotoTextColor(layer.color),
                gradientStartColor = normalizeOptionalPhotoTextColor(layer.gradientStartColor),
                gradientEndColor = normalizeOptionalPhotoTextColor(layer.gradientEndColor),
                outlineWidth = normalizePhotoTextOutlineWidth(layer.outlineWidth),
                outlineColor = normalizePhotoTextColor(layer.outlineColor, "#FF000000"),
                shadowStrength = normalizePhotoTextShadowStrength(layer.shadowStrength),
                shadowBlur = normalizePhotoTextShadowBlur(layer.shadowBlur),
                shadowOffsetX = normalizePhotoTextShadowOffset(layer.shadowOffsetX),
                shadowOffsetY = normalizePhotoTextShadowOffset(layer.shadowOffsetY),
                fontFamily = normalizePhotoTextFontFamily(layer.fontFamily),
                textStyle = normalizePhotoTextStyle(layer.textStyle),
                textAlignment = layer.textAlignment.takeIf { it in setOf("LEFT", "CENTER", "RIGHT") } ?: "CENTER",
                backgroundColor = layer.backgroundColor.takeIf { it.matches(Regex("#[0-9A-Fa-f]{8}")) } ?: "#FF000000",
                backgroundOpacity = safe(layer.backgroundOpacity, 0f, 0f, 1f),
                backgroundPadding = normalizePhotoTextBackgroundPadding(layer.backgroundPadding),
                backgroundCornerRadius = normalizePhotoTextBackgroundCornerRadius(layer.backgroundCornerRadius),
                lineSpacing = safe(layer.lineSpacing, 0f, -0.25f, 1f)
            )
        },
        mask = PhotoMaskOperations.sanitize(mask),
        layerOrder = run {
            val validKeys = buildList {
                brushStrokes.take(100).forEach { add("stroke:${it.id}") }
                shapes.take(100).forEach { add("shape:${it.id}") }
                overlays.take(40).forEach { add("overlay:${it.id}") }
            }
            val validSet = validKeys.toSet()
            (layerOrder.filter { it in validSet }.distinct() + validKeys.filterNot { it in layerOrder }).take(240)
        }
        )
    }
}


/** Keeps persisted blend modes compatible with the renderer and older project files. */
internal fun normalizePhotoBlendMode(value: String): String = when (value) {
    "NORMAL", "MULTIPLY", "SCREEN", "OVERLAY", "DARKEN", "LIGHTEN", "ADD" -> value
    else -> "NORMAL"
}


internal fun normalizePhotoTextOutlineWidth(value: Float): Float =
    (if (value.isFinite()) value else 0f).coerceIn(0f, 0.18f)

internal fun normalizeOptionalPhotoTextColor(value: String): String =
    value.takeIf { it.isBlank() || it.matches(Regex("#[0-9A-Fa-f]{8}")) }?.uppercase() ?: ""

internal fun normalizePhotoTextColor(value: String, fallback: String = "#FFFFFFFF"): String =
    value.takeIf { it.matches(Regex("#[0-9A-Fa-f]{8}")) }?.uppercase()
        ?: fallback.takeIf { it.matches(Regex("#[0-9A-Fa-f]{8}")) }?.uppercase()
        ?: "#FFFFFFFF"

internal fun normalizePhotoTextShadowBlur(value: Float): Float =
    (if (value.isFinite()) value else 0.12f).coerceIn(0f, 0.5f)

internal fun normalizePhotoTextShadowOffset(value: Float): Float =
    (if (value.isFinite()) value else 0f).coerceIn(-0.5f, 0.5f)

internal fun normalizePhotoTextShadowStrength(value: Float): Float =
    (if (value.isFinite()) value else 1f).coerceIn(0f, 1f)


internal fun normalizePhotoTextFontFamily(value: String): String =
    when (value.trim().uppercase().replace('-', '_').replace(' ', '_')) {
        "VAZIRMATN", "VAZIR_MATN" -> "VAZIRMATN"
        "NOTO_SANS_ARABIC", "NOTOSANSARABIC" -> "NOTO_SANS_ARABIC"
        "NOTO_NASKH_ARABIC", "NOTONASKHARABIC" -> "NOTO_NASKH_ARABIC"
        "LALEZAR" -> "LALEZAR"
        "MARKAZI_TEXT", "MARKAZITEXT" -> "MARKAZI_TEXT"
        "SERIF" -> "SERIF"
        "MONOSPACE", "MONO" -> "MONOSPACE"
        "CURSIVE" -> "CURSIVE"
        else -> "SANS"
    }

/** Bundled font asset used by both the on-screen preview and image export. */
internal fun photoTextFontAssetPath(value: String): String? = when (normalizePhotoTextFontFamily(value)) {
    "VAZIRMATN" -> "fonts/vazirmatn.ttf"
    "NOTO_SANS_ARABIC" -> "fonts/notosansarabic.ttf"
    "NOTO_NASKH_ARABIC" -> "fonts/notonaskharabic.ttf"
    "LALEZAR" -> "fonts/lalezar.ttf"
    "MARKAZI_TEXT" -> "fonts/markazitext.ttf"
    else -> null
}

/** System fallback used when no bundled family is selected or an asset cannot be loaded. */
internal fun photoTextFallbackTypefaceFamily(value: String, kind: String): String =
    when (normalizePhotoTextFontFamily(value)) {
        "SERIF" -> "serif"
        "MONOSPACE" -> "monospace"
        "CURSIVE" -> "cursive"
        else -> if (kind == "sticker") "sans-serif" else "sans-serif-medium"
    }


/** Normalizes persisted text emphasis without changing legacy bold rendering. */
internal fun normalizePhotoTextStyle(value: String): String {
    val normalized = value.trim().uppercase()
    return when (normalized) {
        "NORMAL", "BOLD", "ITALIC", "BOLD_ITALIC" -> normalized
        else -> "BOLD"
    }
}

internal fun normalizePhotoTextBackgroundPadding(value: Float): Float =
    (if (value.isFinite()) value else 0.18f).coerceIn(0f, 0.8f)

internal fun normalizePhotoTextBackgroundCornerRadius(value: Float): Float =
    (if (value.isFinite()) value else 0.22f).coerceIn(0f, 1f)


/** Truncates by Unicode code point so a limit never splits a surrogate pair. */
internal fun truncatePhotoOverlayText(value: String, maxCodePoints: Int = 120): String {
    if (maxCodePoints <= 0) return ""
    val codePointCount = value.codePointCount(0, value.length)
    if (codePointCount <= maxCodePoints) return value
    return value.substring(0, value.offsetByCodePoints(0, maxCodePoints))
}

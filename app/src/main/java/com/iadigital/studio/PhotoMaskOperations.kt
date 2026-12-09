package com.iadigital.studio

/**
 * One non-destructive brush pass on the photo's alpha mask.
 * Coordinates and radius are normalized to the source image's shorter dimension.
 */
internal data class PhotoMaskStroke(
    val points: List<Float>,
    val radius: Float = 0.018f,
    val opacity: Float = 1f,
    val mode: String = HIDE,
    val id: String = java.util.UUID.randomUUID().toString(),
    val visible: Boolean = true
) {
    companion object {
        const val HIDE = "HIDE"
        const val REVEAL = "REVEAL"
    }
}

/** Persistent mask attached to the source photo, independent from annotation layers. */
internal data class PhotoLayerMask(
    val strokes: List<PhotoMaskStroke> = emptyList(),
    val opacity: Float = 1f,
    val inverted: Boolean = false,
    val enabled: Boolean = true,
    /** Softness of the mask boundary, normalized to the image's shorter dimension. */
    val feather: Float = 0f
)

/** Geometry and alpha evaluation for photo masks. Kept platform-independent for testing. */
internal object PhotoMaskOperations {
    const val MAX_STROKES = 100
    const val MAX_POINTS_PER_STROKE = 2000

    fun removeLastStroke(mask: PhotoLayerMask): PhotoLayerMask = mask.copy(strokes = mask.strokes.dropLast(1))

    fun appendPoint(stroke: PhotoMaskStroke, x: Float, y: Float): PhotoMaskStroke {
        require(x.isFinite() && y.isFinite()) { "Mask coordinates must be finite" }
        if (stroke.points.size + 2 > MAX_POINTS_PER_STROKE) return stroke
        return stroke.copy(points = stroke.points + x.coerceIn(0f, 1f) + y.coerceIn(0f, 1f))
    }

    fun visibilityAt(
        mask: PhotoLayerMask,
        x: Float,
        y: Float,
        aspectRatio: Float = 1f
    ): Float {
        if (!mask.enabled || !x.isFinite() || !y.isFinite()) return 1f
        val safeX = x.coerceIn(0f, 1f)
        val safeY = y.coerceIn(0f, 1f)
        val ratio = if (aspectRatio.isFinite()) aspectRatio.coerceIn(0.1f, 10f) else 1f
        var visibility = 1f
        mask.strokes.take(MAX_STROKES).forEach { stroke ->
            if (!stroke.visible || stroke.points.size < 2 || stroke.points.size % 2 != 0) return@forEach
            val radius = (if (stroke.radius.isFinite()) stroke.radius else 0.018f).coerceIn(0.001f, 0.25f)
            val feather = mask.feather.coerceFinite(0f).coerceIn(0f, 0.08f)
            val coverage = (stroke.opacity.coerceFinite(1f).coerceIn(0f, 1f) *
                coverageAt(stroke.points, safeX, safeY, ratio, radius, feather)).coerceIn(0f, 1f)
            visibility = when (stroke.mode) {
                PhotoMaskStroke.HIDE -> visibility * (1f - coverage)
                PhotoMaskStroke.REVEAL -> visibility + (1f - visibility) * coverage
                else -> visibility
            }
        }
        val orientedVisibility = if (mask.inverted) 1f - visibility else visibility
        val strength = mask.opacity.coerceFinite(1f).coerceIn(0f, 1f)
        return (1f - (1f - orientedVisibility) * strength).coerceIn(0f, 1f)
    }

    fun sanitize(mask: PhotoLayerMask): PhotoLayerMask = mask.copy(
        opacity = mask.opacity.coerceFinite(1f).coerceIn(0f, 1f),
        feather = mask.feather.coerceFinite(0f).coerceIn(0f, 0.08f),
        strokes = mask.strokes.take(MAX_STROKES).mapNotNull { stroke ->
            val rawPoints = stroke.points.take(MAX_POINTS_PER_STROKE)
            val points = rawPoints.map { it.coerceIn(0f, 1f) }
            if (rawPoints.any { !it.isFinite() } || points.size < 2 || points.size % 2 != 0 || stroke.mode !in setOf(
                    PhotoMaskStroke.HIDE, PhotoMaskStroke.REVEAL
                )
            ) null else stroke.copy(
                points = points,
                radius = stroke.radius.coerceFinite(0.018f).coerceIn(0.001f, 0.25f),
                opacity = stroke.opacity.coerceFinite(1f).coerceIn(0f, 1f),
                id = stroke.id.ifBlank { java.util.UUID.randomUUID().toString() }
            )
        }
    )

    private fun coverageAt(
        points: List<Float>,
        x: Float,
        y: Float,
        aspectRatio: Float,
        radius: Float,
        feather: Float
    ): Float {
        fun distanceToSegment(ax: Float, ay: Float, bx: Float, by: Float): Float {
            val dx = (bx - ax) * aspectRatio
            val dy = by - ay
            val px = (x - ax) * aspectRatio
            val py = y - ay
            val lengthSquared = dx * dx + dy * dy
            val t = if (lengthSquared <= 0f) 0f else ((px * dx + py * dy) / lengthSquared).coerceIn(0f, 1f)
            return kotlin.math.hypot((px - t * dx).toDouble(), (py - t * dy).toDouble()).toFloat()
        }
        var distance = Float.POSITIVE_INFINITY
        var index = 0
        while (index + 1 < points.size) {
            val ax = points[index]
            val ay = points[index + 1]
            val bx = if (index + 3 < points.size) points[index + 2] else ax
            val by = if (index + 3 < points.size) points[index + 3] else ay
            distance = minOf(distance, distanceToSegment(ax, ay, bx, by))
            index += 2
        }
        if (feather <= 0.0001f) return (1f - distance / radius).coerceIn(0f, 1f)
        val inner = (radius - feather).coerceAtLeast(0f)
        val t = ((distance - inner) / (radius - inner).coerceAtLeast(0.0001f)).coerceIn(0f, 1f)
        val smooth = t * t * (3f - 2f * t)
        return (1f - smooth).coerceIn(0f, 1f)
    }

    private fun Float.coerceFinite(fallback: Float): Float = if (isFinite()) this else fallback
}

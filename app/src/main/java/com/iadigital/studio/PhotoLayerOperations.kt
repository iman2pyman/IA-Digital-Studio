package com.iadigital.studio

/**
 * Creates an independent copy of a photo layer with a small normalized offset.
 * The source object is never mutated; every copy receives a fresh identity.
 */
internal object PhotoLayerOperations {
    const val DEFAULT_DUPLICATE_OFFSET = 0.04f

    fun duplicateOverlay(
        layer: PhotoOverlayLayer,
        newId: String,
        offset: Float = DEFAULT_DUPLICATE_OFFSET
    ): PhotoOverlayLayer = layer.copy(
        id = newId,
        x = (layer.x + offset).coerceIn(0f, 1f),
        y = (layer.y + offset).coerceIn(0f, 1f),
        locked = false
    )

    fun duplicateShape(
        layer: PhotoShapeLayer,
        newId: String,
        offset: Float = DEFAULT_DUPLICATE_OFFSET
    ): PhotoShapeLayer = layer.copy(
        id = newId,
        startX = (layer.startX + offset).coerceIn(0f, 1f),
        startY = (layer.startY + offset).coerceIn(0f, 1f),
        endX = (layer.endX + offset).coerceIn(0f, 1f),
        endY = (layer.endY + offset).coerceIn(0f, 1f),
        locked = false
    )

    fun duplicateStroke(
        layer: PhotoBrushStroke,
        newId: String,
        offset: Float = DEFAULT_DUPLICATE_OFFSET
    ): PhotoBrushStroke = layer.copy(
        id = newId,
        points = layer.points.mapIndexed { index, value ->
            if (index % 2 == 0) (value + offset).coerceIn(0f, 1f)
            else (value + offset).coerceIn(0f, 1f)
        },
        locked = false
    )
}

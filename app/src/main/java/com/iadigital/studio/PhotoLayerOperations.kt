package com.iadigital.studio

/** Result of applying one normalized canvas translation to selected editable layers. */
internal data class PhotoLayerTransformResult(
    val overlays: List<PhotoOverlayLayer>,
    val shapes: List<PhotoShapeLayer>,
    val strokes: List<PhotoBrushStroke>
)

/** Pure, non-destructive transforms shared by multi-selected photo layers. */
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
        points = layer.points.map { (it + offset).coerceIn(0f, 1f) },
        locked = false
    )

    fun assignGroup(
        overlays: List<PhotoOverlayLayer>,
        shapes: List<PhotoShapeLayer>,
        strokes: List<PhotoBrushStroke>,
        selectedKeys: Set<String>,
        groupId: String?
    ): PhotoLayerTransformResult = PhotoLayerTransformResult(
        overlays = overlays.map { layer ->
            if ("overlay:${layer.id}" in selectedKeys && !layer.locked) layer.copy(groupId = groupId) else layer
        },
        shapes = shapes.map { layer ->
            if ("shape:${layer.id}" in selectedKeys && !layer.locked) layer.copy(groupId = groupId) else layer
        },
        strokes = strokes.map { layer ->
            if ("stroke:${layer.id}" in selectedKeys && !layer.locked) layer.copy(groupId = groupId) else layer
        }
    )

    fun translateSelected(
        overlays: List<PhotoOverlayLayer>,
        shapes: List<PhotoShapeLayer>,
        strokes: List<PhotoBrushStroke>,
        selectedKeys: Set<String>,
        deltaX: Float,
        deltaY: Float
    ): PhotoLayerTransformResult {
        require(deltaX.isFinite() && deltaY.isFinite()) { "Translation must be finite" }
        return PhotoLayerTransformResult(
            overlays = overlays.map { layer ->
                if ("overlay:${layer.id}" in selectedKeys && !layer.locked) {
                    layer.copy(
                        x = (layer.x + deltaX).coerceIn(0f, 1f),
                        y = (layer.y + deltaY).coerceIn(0f, 1f)
                    )
                } else layer
            },
            shapes = shapes.map { layer ->
                if ("shape:${layer.id}" in selectedKeys && !layer.locked) {
                    layer.copy(
                        startX = (layer.startX + deltaX).coerceIn(0f, 1f),
                        startY = (layer.startY + deltaY).coerceIn(0f, 1f),
                        endX = (layer.endX + deltaX).coerceIn(0f, 1f),
                        endY = (layer.endY + deltaY).coerceIn(0f, 1f)
                    )
                } else layer
            },
            strokes = strokes.map { layer ->
                if ("stroke:${layer.id}" in selectedKeys && !layer.locked) {
                    layer.copy(points = layer.points.mapIndexed { index, value ->
                        (value + if (index % 2 == 0) deltaX else deltaY).coerceIn(0f, 1f)
                    })
                } else layer
            }
        )
    }
}

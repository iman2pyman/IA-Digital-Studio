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

    /**
     * Resizes selected editable layers around the center of their combined bounds.
     * Coordinates remain normalized to the canvas and are clamped to its edges.
     */
    fun scaleSelected(
        overlays: List<PhotoOverlayLayer>,
        shapes: List<PhotoShapeLayer>,
        strokes: List<PhotoBrushStroke>,
        selectedKeys: Set<String>,
        factor: Float
    ): PhotoLayerTransformResult {
        require(factor.isFinite() && factor > 0f) { "Scale factor must be finite and positive" }
        val points = buildList {
            overlays.filter { "overlay:${it.id}" in selectedKeys && !it.locked }
                .forEach { add(it.x to it.y) }
            shapes.filter { "shape:${it.id}" in selectedKeys && !it.locked }
                .forEach {
                    add(it.startX to it.startY)
                    add(it.endX to it.endY)
                }
            strokes.filter { "stroke:${it.id}" in selectedKeys && !it.locked }
                .forEach { layer ->
                    layer.points.chunked(2).filter { it.size == 2 }
                        .forEach { add(it[0] to it[1]) }
                }
        }
        if (points.isEmpty()) return PhotoLayerTransformResult(overlays, shapes, strokes)
        val centerX = (points.minOf { it.first } + points.maxOf { it.first }) / 2f
        val centerY = (points.minOf { it.second } + points.maxOf { it.second }) / 2f
        fun scaledX(value: Float) = (centerX + (value - centerX) * factor).coerceIn(0f, 1f)
        fun scaledY(value: Float) = (centerY + (value - centerY) * factor).coerceIn(0f, 1f)
        return PhotoLayerTransformResult(
            overlays = overlays.map { layer ->
                if ("overlay:${layer.id}" in selectedKeys && !layer.locked) layer.copy(
                    x = scaledX(layer.x),
                    y = scaledY(layer.y),
                    scale = (layer.scale * factor).coerceIn(0.5f, 3f)
                ) else layer
            },
            shapes = shapes.map { layer ->
                if ("shape:${layer.id}" in selectedKeys && !layer.locked) layer.copy(
                    startX = scaledX(layer.startX),
                    startY = scaledY(layer.startY),
                    endX = scaledX(layer.endX),
                    endY = scaledY(layer.endY),
                    width = (layer.width * factor).coerceIn(0.001f, 0.05f)
                ) else layer
            },
            strokes = strokes.map { layer ->
                if ("stroke:${layer.id}" in selectedKeys && !layer.locked) layer.copy(
                    points = layer.points.mapIndexed { index, value ->
                        if (index % 2 == 0) scaledX(value) else scaledY(value)
                    },
                    width = (layer.width * factor).coerceIn(0.001f, 0.05f)
                ) else layer
            }
        )
    }

    /**
     * Rotates selected editable layer geometry around the center of the combined bounds.
     * Rotation is expressed in degrees; all canvas coordinates remain normalized.
     */
    fun rotateSelected(
        overlays: List<PhotoOverlayLayer>,
        shapes: List<PhotoShapeLayer>,
        strokes: List<PhotoBrushStroke>,
        selectedKeys: Set<String>,
        degrees: Float
    ): PhotoLayerTransformResult {
        require(degrees.isFinite()) { "Rotation must be finite" }
        val points = buildList {
            overlays.filter { "overlay:${it.id}" in selectedKeys && !it.locked }
                .forEach { add(it.x to it.y) }
            shapes.filter { "shape:${it.id}" in selectedKeys && !it.locked }
                .forEach {
                    add(it.startX to it.startY)
                    add(it.endX to it.endY)
                }
            strokes.filter { "stroke:${it.id}" in selectedKeys && !it.locked }
                .forEach { layer ->
                    layer.points.chunked(2).filter { it.size == 2 }
                        .forEach { add(it[0] to it[1]) }
                }
        }
        if (points.isEmpty() || degrees % 360f == 0f) {
            return PhotoLayerTransformResult(overlays, shapes, strokes)
        }
        val centerX = (points.minOf { it.first } + points.maxOf { it.first }) / 2f
        val centerY = (points.minOf { it.second } + points.maxOf { it.second }) / 2f
        val radians = Math.toRadians(degrees.toDouble())
        val cosine = kotlin.math.cos(radians).toFloat()
        val sine = kotlin.math.sin(radians).toFloat()
        fun rotate(x: Float, y: Float): Pair<Float, Float> {
            val dx = x - centerX
            val dy = y - centerY
            return Pair(
                (centerX + dx * cosine - dy * sine).coerceIn(0f, 1f),
                (centerY + dx * sine + dy * cosine).coerceIn(0f, 1f)
            )
        }
        return PhotoLayerTransformResult(
            overlays = overlays.map { layer ->
                if ("overlay:${layer.id}" in selectedKeys && !layer.locked) {
                    val point = rotate(layer.x, layer.y)
                    layer.copy(
                        x = point.first,
                        y = point.second,
                        rotation = (layer.rotation + degrees).let { ((it + 180f) % 360f + 360f) % 360f - 180f }
                    )
                } else layer
            },
            shapes = shapes.map { layer ->
                if ("shape:${layer.id}" in selectedKeys && !layer.locked) {
                    val center = rotate(
                        (layer.startX + layer.endX) / 2f,
                        (layer.startY + layer.endY) / 2f
                    )
                    val oldCenterX = (layer.startX + layer.endX) / 2f
                    val oldCenterY = (layer.startY + layer.endY) / 2f
                    val shiftX = center.first - oldCenterX
                    val shiftY = center.second - oldCenterY
                    layer.copy(
                        startX = (layer.startX + shiftX).coerceIn(0f, 1f),
                        startY = (layer.startY + shiftY).coerceIn(0f, 1f),
                        endX = (layer.endX + shiftX).coerceIn(0f, 1f),
                        endY = (layer.endY + shiftY).coerceIn(0f, 1f),
                        rotation = (layer.rotation + degrees).let { ((it + 180f) % 360f + 360f) % 360f - 180f }
                    )
                } else layer
            },
            strokes = strokes.map { layer ->
                if ("stroke:${layer.id}" in selectedKeys && !layer.locked) {
                    val transformed = layer.points.chunked(2).mapNotNull { pair ->
                        if (pair.size != 2) null else rotate(pair[0], pair[1])
                    }.flatMap { listOf(it.first, it.second) }
                    layer.copy(points = transformed)
                } else layer
            }
        )
    }
}
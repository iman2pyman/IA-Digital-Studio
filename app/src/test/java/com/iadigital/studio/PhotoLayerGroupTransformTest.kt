package com.iadigital.studio

import org.junit.Assert.assertEquals
import org.junit.Test

class PhotoLayerGroupTransformTest {
    @Test
    fun translatesMixedSelectedLayersTogetherAndLeavesUnselectedLayersUntouched() {
        val overlay = PhotoOverlayLayer(id = "text", text = "Hello", x = 0.2f, y = 0.3f)
        val shape = PhotoShapeLayer(id = "shape", kind = "line", startX = 0.1f, startY = 0.2f, endX = 0.7f, endY = 0.8f)
        val stroke = PhotoBrushStroke(id = "stroke", points = listOf(0.1f, 0.2f, 0.4f, 0.5f))
        val untouched = PhotoOverlayLayer(id = "other", text = "Other", x = 0.6f, y = 0.6f)

        val result = PhotoLayerOperations.translateSelected(
            listOf(overlay, untouched), listOf(shape), listOf(stroke),
            setOf("overlay:text", "shape:shape", "stroke:stroke"), 0.05f, -0.1f
        )

        assertEquals(0.25f, result.overlays[0].x, 0.0001f)
        assertEquals(0.2f, result.overlays[0].y, 0.0001f)
        assertEquals(0.6f, result.overlays[1].x, 0.0001f)
        assertEquals(0.15f, result.shapes[0].startX, 0.0001f)
        assertEquals(0.1f, result.shapes[0].startY, 0.0001f)
        assertEquals(0.15f, result.strokes[0].points[0], 0.0001f)
        assertEquals(0.1f, result.strokes[0].points[1], 0.0001f)
        assertEquals(0.45f, result.strokes[0].points[2], 0.0001f)
        assertEquals(0.4f, result.strokes[0].points[3], 0.0001f)
    }

    @Test
    fun lockedLayersDoNotMoveAndCoordinatesStayInsideCanvas() {
        val locked = PhotoOverlayLayer(id = "locked", text = "Locked", x = 0.98f, y = 0.02f, locked = true)
        val edgeShape = PhotoShapeLayer(id = "edge", kind = "rect", startX = 0.95f, startY = 0.05f, endX = 1f, endY = 0.9f)
        val result = PhotoLayerOperations.translateSelected(
            listOf(locked), listOf(edgeShape), emptyList(),
            setOf("overlay:locked", "shape:edge"), 0.1f, -0.1f
        )
        assertEquals(0.98f, result.overlays.single().x, 0f)
        assertEquals(0.02f, result.overlays.single().y, 0f)
        assertEquals(1f, result.shapes.single().startX, 0f)
        assertEquals(0f, result.shapes.single().startY, 0f)
        assertEquals(1f, result.shapes.single().endX, 0f)
    }
}

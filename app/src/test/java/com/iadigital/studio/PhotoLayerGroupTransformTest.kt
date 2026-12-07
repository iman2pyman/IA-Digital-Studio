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
    fun assignsAndClearsOneGroupAcrossMixedLayerTypesWithoutTouchingLockedLayers() {
        val overlay = PhotoOverlayLayer(id = "text", text = "Hello")
        val shape = PhotoShapeLayer(id = "shape", kind = "line", startX = 0f, startY = 0f, endX = 1f, endY = 1f)
        val stroke = PhotoBrushStroke(id = "stroke", points = listOf(0.1f, 0.2f, 0.3f, 0.4f))
        val locked = PhotoOverlayLayer(id = "locked", text = "Protected", locked = true)
        val selected = setOf("overlay:text", "shape:shape", "stroke:stroke", "overlay:locked")

        val grouped = PhotoLayerOperations.assignGroup(
            listOf(overlay, locked), listOf(shape), listOf(stroke), selected, "group-1"
        )
        assertEquals("group-1", grouped.overlays[0].groupId)
        assertEquals("group-1", grouped.shapes[0].groupId)
        assertEquals("group-1", grouped.strokes[0].groupId)
        assertEquals(null, grouped.overlays[1].groupId)

        val ungrouped = PhotoLayerOperations.assignGroup(
            grouped.overlays, grouped.shapes, grouped.strokes,
            setOf("overlay:text", "shape:shape", "stroke:stroke"), null
        )
        assertEquals(null, ungrouped.overlays[0].groupId)
        assertEquals(null, ungrouped.shapes[0].groupId)
        assertEquals(null, ungrouped.strokes[0].groupId)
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

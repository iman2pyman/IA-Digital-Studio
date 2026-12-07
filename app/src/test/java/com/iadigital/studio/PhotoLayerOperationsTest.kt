package com.iadigital.studio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Test

class PhotoLayerOperationsTest {
    @Test
    fun duplicateOverlayKeepsStyleAndCreatesOffsetUnlockedCopy() {
        val source = PhotoOverlayLayer(id = "original", text = "سلام", x = 0.3f, y = 0.4f, locked = true)
        val copy = PhotoLayerOperations.duplicateOverlay(source, "copy")

        assertEquals("سلام", copy.text)
        assertEquals(0.34f, copy.x, 0.0001f)
        assertEquals(0.44f, copy.y, 0.0001f)
        assertEquals("copy", copy.id)
        assertFalse(copy.locked)
        assertEquals("original", source.id)
        assertEquals(0.3f, source.x, 0.0001f)
    }

    @Test
    fun duplicateShapeOffsetsBothEndpointsAndPreservesAppearance() {
        val source = PhotoShapeLayer(
            kind = "ellipse", startX = 0.2f, startY = 0.3f,
            endX = 0.8f, endY = 0.9f, color = "#FF00FFFF", locked = true
        )
        val copy = PhotoLayerOperations.duplicateShape(source, "shape-copy")

        assertEquals(0.24f, copy.startX, 0.0001f)
        assertEquals(0.34f, copy.startY, 0.0001f)
        assertEquals(0.84f, copy.endX, 0.0001f)
        assertEquals(0.94f, copy.endY, 0.0001f)
        assertEquals(source.color, copy.color)
        assertFalse(copy.locked)
        assertNotEquals(source.id, copy.id)
    }

    @Test
    fun duplicateStrokeOffsetsCoordinatesAndPreservesBrushSettings() {
        val source = PhotoBrushStroke(
            points = listOf(0.1f, 0.2f, 0.9f, 0.95f),
            color = "#FFFF0000", width = 0.02f, isEraser = false, locked = true
        )
        val copy = PhotoLayerOperations.duplicateStroke(source, "stroke-copy")

        assertEquals(4, copy.points.size)
        assertEquals(0.14f, copy.points[0], 0.0001f)
        assertEquals(0.24f, copy.points[1], 0.0001f)
        assertEquals(0.94f, copy.points[2], 0.0001f)
        assertEquals(0.99f, copy.points[3], 0.0001f)
        assertEquals(source.color, copy.color)
        assertEquals(source.width, copy.width, 0.0001f)
        assertFalse(copy.locked)
        assertEquals("stroke-copy", copy.id)
        assertEquals(listOf(0.1f, 0.2f, 0.9f, 0.95f), source.points)
    }

    @Test
    fun duplicateCoordinatesAreClampedToCanvasBounds() {
        val source = PhotoOverlayLayer(text = "edge", x = 0.99f, y = 1f)
        val copy = PhotoLayerOperations.duplicateOverlay(source, "edge-copy")

        assertEquals(1f, copy.x, 0f)
        assertEquals(1f, copy.y, 0f)
    }
}

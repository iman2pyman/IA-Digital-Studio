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

    @Test
    fun scaleSelectedResizesMixedLayersAroundSharedBoundsCenter() {
        val overlay = PhotoOverlayLayer(id = "o", text = "title", x = 0.3f, y = 0.3f, scale = 1f)
        val shape = PhotoShapeLayer(
            kind = "rect", startX = 0.4f, startY = 0.4f,
            endX = 0.6f, endY = 0.6f, width = 0.01f, id = "s"
        )
        val stroke = PhotoBrushStroke(
            points = listOf(0.7f, 0.7f, 0.5f, 0.5f), width = 0.01f, id = "b"
        )
        val locked = PhotoOverlayLayer(id = "locked", text = "fixed", x = 0.2f, y = 0.8f, locked = true)
        val untouched = PhotoOverlayLayer(id = "other", text = "other", x = 0.9f, y = 0.1f)

        val result = PhotoLayerOperations.scaleSelected(
            listOf(overlay, locked, untouched), listOf(shape), listOf(stroke),
            setOf("overlay:o", "overlay:locked", "shape:s", "stroke:b"), 2f
        )

        assertEquals(0.1f, result.overlays[0].x, 0.0001f)
        assertEquals(0.1f, result.overlays[0].y, 0.0001f)
        assertEquals(2f, result.overlays[0].scale, 0.0001f)
        assertEquals(0.3f, result.shapes[0].startX, 0.0001f)
        assertEquals(0.3f, result.shapes[0].startY, 0.0001f)
        assertEquals(0.7f, result.shapes[0].endX, 0.0001f)
        assertEquals(0.7f, result.shapes[0].endY, 0.0001f)
        assertEquals(0.9f, result.strokes[0].points[0], 0.0001f)
        assertEquals(0.9f, result.strokes[0].points[1], 0.0001f)
        assertEquals(locked, result.overlays[1])
        assertEquals(untouched, result.overlays[2])
    }

    @Test
    fun scaleSelectedClampsCoordinatesAndIgnoresLockedLayers() {
        val editable = PhotoOverlayLayer(id = "edge", text = "edge", x = 0.9f, y = 0.9f)
        val second = PhotoOverlayLayer(id = "anchor", text = "anchor", x = 0.7f, y = 0.7f)
        val locked = PhotoOverlayLayer(id = "fixed", text = "fixed", x = 0.1f, y = 0.1f, locked = true)
        val result = PhotoLayerOperations.scaleSelected(
            listOf(editable, second, locked), emptyList(), emptyList(),
            setOf("overlay:edge", "overlay:anchor", "overlay:fixed"), 4f
        )
        assertEquals(1f, result.overlays[0].x, 0f)
        assertEquals(1f, result.overlays[0].y, 0f)
        assertEquals(0.4f, result.overlays[1].x, 0.0001f)
        assertEquals(0.4f, result.overlays[1].y, 0.0001f)
        assertEquals(locked, result.overlays[2])
    }

    @Test
    fun rotateSelectedMovesMixedLayerCentersAroundSharedPivot() {
        val left = PhotoOverlayLayer(id = "left", text = "left", x = 0.25f, y = 0.5f)
        val right = PhotoOverlayLayer(id = "right", text = "right", x = 0.75f, y = 0.5f)
        val shape = PhotoShapeLayer(
            id = "shape", kind = "rect", startX = 0.4f, startY = 0.4f,
            endX = 0.6f, endY = 0.6f, rotation = 10f
        )
        val locked = PhotoOverlayLayer(id = "locked", text = "locked", x = 0.5f, y = 0.9f, locked = true)

        val result = PhotoLayerOperations.rotateSelected(
            listOf(left, right, locked), listOf(shape), emptyList(),
            setOf("overlay:left", "overlay:right", "shape:shape", "overlay:locked"), 90f
        )

        assertEquals(0.5f, result.overlays[0].x, 0.0001f)
        assertEquals(0.25f, result.overlays[0].y, 0.0001f)
        assertEquals(90f, result.overlays[0].rotation, 0.0001f)
        assertEquals(0.5f, result.overlays[1].x, 0.0001f)
        assertEquals(0.75f, result.overlays[1].y, 0.0001f)
        assertEquals(90f, result.overlays[1].rotation, 0.0001f)
        assertEquals(0.4f, result.shapes[0].startX, 0.0001f)
        assertEquals(0.4f, result.shapes[0].startY, 0.0001f)
        assertEquals(0.6f, result.shapes[0].endX, 0.0001f)
        assertEquals(0.6f, result.shapes[0].endY, 0.0001f)
        assertEquals(100f, result.shapes[0].rotation, 0.0001f)
        assertEquals(locked, result.overlays[2])
    }

    @Test
    fun rotateSelectedPreservesUnselectedLayersAndClampsCanvasCoordinates() {
        val selectedA = PhotoOverlayLayer(id = "a", text = "a", x = 0.9f, y = 0.9f)
        val selectedB = PhotoOverlayLayer(id = "b", text = "b", x = 0.7f, y = 0.7f)
        val other = PhotoOverlayLayer(id = "other", text = "other", x = 0.1f, y = 0.1f)
        val result = PhotoLayerOperations.rotateSelected(
            listOf(selectedA, selectedB, other), emptyList(), emptyList(),
            setOf("overlay:a", "overlay:b"), 180f
        )
        assertEquals(0.7f, result.overlays[0].x, 0.0001f)
        assertEquals(0.7f, result.overlays[0].y, 0.0001f)
        assertEquals(0.9f, result.overlays[1].x, 0.0001f)
        assertEquals(0.9f, result.overlays[1].y, 0.0001f)
        assertEquals(other, result.overlays[2])
    }

    @Test
    fun alignSelectedAlignsMixedLayersAndPreservesLockedAndUnselectedLayers() {
        val overlay = PhotoOverlayLayer(id = "o", text = "title", x = 0.2f, y = 0.3f)
        val shape = PhotoShapeLayer(id = "s", kind = "rect", startX = 0.4f, startY = 0.5f, endX = 0.6f, endY = 0.7f)
        val stroke = PhotoBrushStroke(id = "b", points = listOf(0.3f, 0.2f, 0.8f, 0.9f))
        val locked = PhotoOverlayLayer(id = "locked", text = "fixed", x = 0.95f, y = 0.95f, locked = true)
        val other = PhotoOverlayLayer(id = "other", text = "other", x = 0.1f, y = 0.1f)
        val result = PhotoLayerOperations.alignSelected(
            listOf(overlay, locked, other), listOf(shape), listOf(stroke),
            setOf("overlay:o", "overlay:locked", "shape:s", "stroke:b"),
            axis = "horizontal", alignment = "start"
        )
        assertEquals(0.2f, result.overlays[0].x, 0.0001f)
        assertEquals(0.2f, result.shapes[0].startX, 0.0001f)
        assertEquals(0.4f, result.shapes[0].endX, 0.0001f)
        assertEquals(0.2f, result.strokes[0].points[0], 0.0001f)
        assertEquals(0.7f, result.strokes[0].points[2], 0.0001f)
        assertEquals(locked, result.overlays[1])
        assertEquals(other, result.overlays[2])
    }

    @Test
    fun alignSelectedCentersEachLayerForVerticalAlignment() {
        val first = PhotoOverlayLayer(id = "first", text = "first", x = 0.2f, y = 0.2f)
        val second = PhotoOverlayLayer(id = "second", text = "second", x = 0.8f, y = 0.8f)
        val shape = PhotoShapeLayer(id = "shape", kind = "rect", startX = 0.3f, startY = 0.3f, endX = 0.7f, endY = 0.7f)
        val result = PhotoLayerOperations.alignSelected(
            listOf(first, second), listOf(shape), emptyList(),
            setOf("overlay:first", "overlay:second", "shape:shape"),
            axis = "vertical", alignment = "center"
        )
        assertEquals(0.2f, result.overlays[0].y, 0.0001f)
        assertEquals(0.8f, result.overlays[1].y, 0.0001f)
        assertEquals(0.2f, result.shapes[0].startY, 0.0001f)
        assertEquals(0.6f, result.shapes[0].endY, 0.0001f)
    }

}
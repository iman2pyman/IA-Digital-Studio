package com.iadigital.studio

import org.junit.Assert.assertEquals
import org.junit.Test

class PhotoLayerSelectionTest {
    @Test
    fun toggleAddsAndRemovesWithoutReorderingOtherSelections() {
        val first = PhotoLayerSelection.toggle(emptySet(), "overlay:a")
        val both = PhotoLayerSelection.toggle(first, "shape:b")
        val backToOne = PhotoLayerSelection.toggle(both, "overlay:a")

        assertEquals(linkedSetOf("overlay:a", "shape:b"), both)
        assertEquals(setOf("shape:b"), backToOne)
    }

    @Test
    fun toggleManySelectsAndClearsWholeGroupAtomically() {
        val members = listOf("overlay:a", "shape:b", "stroke:c")
        val selected = PhotoLayerSelection.toggleMany(emptySet(), members)
        assertEquals(linkedSetOf("overlay:a", "shape:b", "stroke:c"), selected)
        assertEquals(emptySet<String>(), PhotoLayerSelection.toggleMany(selected, members))
        assertEquals(
            linkedSetOf("overlay:a", "shape:b", "stroke:c"),
            PhotoLayerSelection.toggleMany(setOf("overlay:a"), members)
        )
    }

    @Test
    fun selectAllKeepsLayerStackOrderAndSkipsBlankKeys() {
        assertEquals(
            linkedSetOf("stroke:a", "shape:b", "overlay:c"),
            PhotoLayerSelection.selectAll(listOf("stroke:a", "", "shape:b", "overlay:c"))
        )
    }

    @Test
    fun lassoSelectsAnchorsInsideConcavePolygonInStackOrder() {
        val keys = listOf("text:a", "shape:b", "stroke:c", "overlay:d")
        val anchors = mapOf(
            "text:a" to (0.2f to 0.2f),
            "shape:b" to (0.5f to 0.2f),
            "stroke:c" to (0.8f to 0.8f),
            "overlay:d" to (0.5f to 0.5f)
        )
        val polygon = listOf(
            0.1f, 0.1f, 0.9f, 0.1f, 0.9f, 0.3f,
            0.6f, 0.3f, 0.6f, 0.7f, 0.1f, 0.7f
        )
        assertEquals(
            linkedSetOf("text:a", "shape:b", "overlay:d"),
            PhotoLayerSelection.selectByLasso(keys, anchors, polygon)
        )
    }

    @Test
    fun lassoIncludesBoundaryAnchorsAndIgnoresInvalidGeometry() {
        val keys = listOf("edge", "inside", "outside", "invalid")
        val anchors = mapOf(
            "edge" to (0.2f to 0.5f),
            "inside" to (0.5f to 0.5f),
            "outside" to (0.95f to 0.95f),
            "invalid" to (Float.NaN to 0.5f)
        )
        val polygon = listOf(0.2f, 0.2f, 0.8f, 0.2f, 0.8f, 0.8f, 0.2f, 0.8f)
        assertEquals(
            linkedSetOf("edge", "inside"),
            PhotoLayerSelection.selectByLasso(keys, anchors, polygon)
        )
        assertEquals(emptySet<String>(), PhotoLayerSelection.selectByLasso(keys, anchors, listOf(0f, 0f, 1f)))
        assertEquals(emptySet<String>(), PhotoLayerSelection.selectByLasso(keys, anchors, listOf(0f, 0f, Float.NaN, 1f, 1f, 1f)))
    }

    @Test
    fun pruneRemovesKeysForDeletedLayers() {
        assertEquals(
            setOf("shape:kept"),
            PhotoLayerSelection.prune(setOf("shape:kept", "overlay:deleted"), listOf("shape:kept"))
        )
    }

    @Test
    fun lockedLayersAreExcludedFromBulkOperations() {
        assertEquals(
            setOf("overlay:editable"),
            PhotoLayerSelection.unlockedOnly(
                linkedSetOf("overlay:editable", "shape:locked"),
                setOf("shape:locked")
            )
        )
    }

    @Test
    fun moveInStackMovesSelectedLayersOneSlotAndKeepsTheirRelativeOrder() {
        val stack = listOf("a", "b", "c", "d", "e")
        val selected = linkedSetOf("b", "d")

        assertEquals(
            listOf("b", "a", "d", "c", "e"),
            PhotoLayerSelection.moveInStack(stack, selected, -1)
        )
        assertEquals(
            listOf("a", "c", "b", "e", "d"),
            PhotoLayerSelection.moveInStack(stack, selected, 1)
        )
    }

    @Test
    fun moveInStackDoesNotMoveWhenSelectionAlreadyAtBoundary() {
        val stack = listOf("a", "b", "c")
        assertEquals(stack, PhotoLayerSelection.moveInStack(stack, setOf("a"), -1))
        assertEquals(stack, PhotoLayerSelection.moveInStack(stack, setOf("c"), 1))
    }
}
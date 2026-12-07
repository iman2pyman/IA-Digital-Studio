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
}

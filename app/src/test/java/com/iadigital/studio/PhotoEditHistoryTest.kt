package com.iadigital.studio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PhotoEditHistoryTest {

    @Test
    fun undoAndRedoMoveBetweenImmutableSnapshots() {
        val original = PhotoEditProject(brightness = 0f)
        val edited = original.copy(brightness = 0.4f)
        val history = PhotoEditHistory(original)

        assertTrue(history.record(edited))
        assertEquals(original, history.undo())
        assertEquals(original, history.current())
        assertEquals(edited, history.redo())
        assertEquals(edited, history.current())
    }

    @Test
    fun recordingAfterUndoDiscardsRedoBranch() {
        val original = PhotoEditProject()
        val first = original.copy(contrast = 1.2f)
        val replacement = original.copy(saturation = 1.4f)
        val history = PhotoEditHistory(original)

        history.record(first)
        history.undo()
        history.record(replacement)

        assertFalse(history.canRedo)
        assertEquals(replacement, history.current())
        assertNull(history.redo())
    }

    @Test
    fun duplicateSnapshotsDoNotConsumeHistoryEntries() {
        val initial = PhotoEditProject()
        val history = PhotoEditHistory(initial)

        assertFalse(history.record(initial))
        assertEquals(1, history.size)
        assertFalse(history.canUndo)
    }

    @Test
    fun oldestSnapshotsAreEvictedAtCapacity() {
        val history = PhotoEditHistory(PhotoEditProject(brightness = 0f), capacity = 3)
        history.record(PhotoEditProject(brightness = 0.1f))
        history.record(PhotoEditProject(brightness = 0.2f))
        history.record(PhotoEditProject(brightness = 0.3f))

        assertEquals(3, history.size)
        assertEquals(PhotoEditProject(brightness = 0.3f), history.current())
        assertEquals(PhotoEditProject(brightness = 0.2f), history.undo())
        assertEquals(PhotoEditProject(brightness = 0.1f), history.undo())
        assertNull(history.undo())
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsCapacitySmallerThanTwo() {
        PhotoEditHistory(PhotoEditProject(), capacity = 1)
    }
}

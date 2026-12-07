package com.iadigital.studio

/**
 * Bounded, in-memory history for immutable photo-edit snapshots.
 *
 * The history stores edit decisions only; media bytes are never copied. A new
 * edit after undo discards the redo branch, and the oldest snapshots are
 * evicted when the configured capacity is reached.
 */
internal class PhotoEditHistory(
    initial: PhotoEditProject,
    private val capacity: Int = DEFAULT_CAPACITY
) {
    private val snapshots = mutableListOf(initial)
    private var cursor = 0

    init {
        require(capacity >= 2) { "History capacity must be at least two snapshots." }
    }

    val canUndo: Boolean
        get() = cursor > 0

    val canRedo: Boolean
        get() = cursor < snapshots.lastIndex

    val size: Int
        get() = snapshots.size

    fun current(): PhotoEditProject = snapshots[cursor]

    /** Records a new state, ignoring duplicates and replacing any redo branch. */
    fun record(snapshot: PhotoEditProject): Boolean {
        if (snapshot == current()) return false

        while (snapshots.lastIndex > cursor) {
            snapshots.removeAt(snapshots.lastIndex)
        }
        snapshots.add(snapshot)
        cursor = snapshots.lastIndex

        if (snapshots.size > capacity) {
            snapshots.removeAt(0)
            cursor--
        }
        return true
    }

    fun undo(): PhotoEditProject? {
        if (!canUndo) return null
        cursor--
        return current()
    }

    fun redo(): PhotoEditProject? {
        if (!canRedo) return null
        cursor++
        return current()
    }

    companion object {
        const val DEFAULT_CAPACITY = 50
    }
}

package com.iadigital.studio

/** Pure helpers for stable multi-selection in the mixed photo-layer stack. */
internal object PhotoLayerSelection {
    fun toggle(selected: Set<String>, key: String): Set<String> {
        if (key.isBlank()) return selected
        return LinkedHashSet(selected).apply {
            if (!add(key)) remove(key)
        }
    }

    fun toggleMany(selected: Set<String>, keys: Collection<String>): Set<String> {
        val validKeys = keys.filter { it.isNotBlank() }.distinct()
        if (validKeys.isEmpty()) return selected
        return LinkedHashSet(selected).apply {
            if (validKeys.all { it in this }) removeAll(validKeys.toSet())
            else addAll(validKeys)
        }
    }

    fun selectAll(availableKeys: List<String>): Set<String> =
        LinkedHashSet(availableKeys.filter { it.isNotBlank() })

    fun prune(selected: Set<String>, availableKeys: Collection<String>): Set<String> {
        val available = availableKeys.toHashSet()
        return LinkedHashSet(selected.filter { it in available })
    }

    fun unlockedOnly(selected: Set<String>, lockedKeys: Set<String>): Set<String> =
        LinkedHashSet(selected.filterNot { it in lockedKeys })

    /**
     * Moves every selected stack entry one slot while preserving selected order.
     * Direction -1 moves toward the bottom; +1 moves toward the top.
     */
    fun moveInStack(layerOrder: List<String>, selected: Set<String>, direction: Int): List<String> {
        require(direction == -1 || direction == 1) { "Direction must be -1 or 1" }
        val result = layerOrder.toMutableList()
        if (selected.isEmpty() || result.size < 2) return result
        if (direction < 0) {
            for (index in 1 until result.size) {
                if (result[index] in selected && result[index - 1] !in selected) {
                    val previous = result[index - 1]
                    result[index - 1] = result[index]
                    result[index] = previous
                }
            }
        } else {
            for (index in result.lastIndex - 1 downTo 0) {
                if (result[index] in selected && result[index + 1] !in selected) {
                    val next = result[index + 1]
                    result[index + 1] = result[index]
                    result[index] = next
                }
            }
        }
        return result
    }
}
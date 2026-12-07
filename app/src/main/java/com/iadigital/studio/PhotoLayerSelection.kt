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
}

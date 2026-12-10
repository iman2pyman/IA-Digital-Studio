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

    /**
     * Selects layer anchors enclosed by a normalized lasso polygon.
     * Polygon coordinates are x/y pairs in image space (0..1).
     * Results preserve the layer-stack order and ignore invalid anchors.
     */
    fun selectByLasso(
        availableKeys: List<String>,
        anchors: Map<String, Pair<Float, Float>>,
        polygon: List<Float>
    ): Set<String> {
        if (polygon.size < 6 || polygon.size % 2 != 0 ||
            polygon.any { !it.isFinite() }
        ) return emptySet()
        val points = polygon.chunked(2).map { it[0].coerceIn(0f, 1f) to it[1].coerceIn(0f, 1f) }
        if (points.size < 3) return emptySet()
        return LinkedHashSet(availableKeys.filter { key ->
            val anchor = anchors[key] ?: return@filter false
            anchor.first.isFinite() && anchor.second.isFinite() &&
                isInsideOrOnBoundary(anchor.first.coerceIn(0f, 1f), anchor.second.coerceIn(0f, 1f), points)
        })
    }

    private fun isInsideOrOnBoundary(
        x: Float,
        y: Float,
        polygon: List<Pair<Float, Float>>
    ): Boolean {
        var inside = false
        for (index in polygon.indices) {
            val (ax, ay) = polygon[index]
            val (bx, by) = polygon[(index + 1) % polygon.size]
            val cross = (x - ax) * (by - ay) - (y - ay) * (bx - ax)
            val withinSegment = x >= minOf(ax, bx) - 0.00001f &&
                x <= maxOf(ax, bx) + 0.00001f &&
                y >= minOf(ay, by) - 0.00001f &&
                y <= maxOf(ay, by) + 0.00001f
            if (kotlin.math.abs(cross) <= 0.00001f && withinSegment) return true
            if ((ay > y) != (by > y)) {
                val crossingX = ax + (y - ay) * (bx - ax) / (by - ay)
                if (x < crossingX) inside = !inside
            }
        }
        return inside
    }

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
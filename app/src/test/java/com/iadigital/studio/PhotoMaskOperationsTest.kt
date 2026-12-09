package com.iadigital.studio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PhotoMaskOperationsTest {
    @Test
    fun removeLastStrokeOnlyRemovesMostRecentMaskOperation() {
        val first = PhotoMaskStroke(points = listOf(0.2f, 0.5f))
        val second = first.copy(points = listOf(0.8f, 0.5f))
        val mask = PhotoLayerMask(strokes = listOf(first, second), inverted = true)
        val updated = PhotoMaskOperations.removeLastStroke(mask)
        assertEquals(listOf(first), updated.strokes)
        assertTrue(updated.inverted)
        assertEquals(emptyList<PhotoMaskStroke>(), PhotoMaskOperations.removeLastStroke(updated).strokes)
    }

    @Test
    fun featherSoftensMaskBoundaryWithoutChangingItsCenter() {
        val stroke = PhotoMaskStroke(points = listOf(0.5f, 0.5f), radius = 0.1f)
        val hard = PhotoLayerMask(strokes = listOf(stroke))
        val soft = hard.copy(feather = 0.05f)
        assertEquals(0f, PhotoMaskOperations.visibilityAt(soft, 0.5f, 0.5f), 0.0001f)
        assertTrue(PhotoMaskOperations.visibilityAt(soft, 0.59f, 0.5f) > 0f)
        assertTrue(PhotoMaskOperations.visibilityAt(soft, 0.59f, 0.5f) < 1f)
        assertEquals(1f, PhotoMaskOperations.visibilityAt(
            PhotoMaskOperations.sanitize(soft.copy(feather = 1f)), 0.7f, 0.5f
        ), 0.0001f)
    }

    @Test
    fun hideStrokeReducesVisibilityAtItsPath() {
        val mask = PhotoLayerMask(strokes = listOf(
            PhotoMaskStroke(points = listOf(0.2f, 0.5f, 0.8f, 0.5f), radius = 0.1f)
        ))
        assertEquals(0f, PhotoMaskOperations.visibilityAt(mask, 0.5f, 0.5f), 0.0001f)
        assertEquals(1f, PhotoMaskOperations.visibilityAt(mask, 0.5f, 0.9f), 0.0001f)
    }

    @Test
    fun opacityControlsMaskStrengthAndRevealRestoresHiddenPixels() {
        val hide = PhotoMaskStroke(points = listOf(0.5f, 0.5f), radius = 0.1f, opacity = 0.5f)
        val reveal = PhotoMaskStroke(
            points = listOf(0.5f, 0.5f), radius = 0.1f, mode = PhotoMaskStroke.REVEAL
        )
        val partial = PhotoLayerMask(strokes = listOf(hide))
        assertEquals(0.5f, PhotoMaskOperations.visibilityAt(partial, 0.5f, 0.5f), 0.0001f)
        assertEquals(1f, PhotoMaskOperations.visibilityAt(
            partial.copy(strokes = listOf(hide, reveal)), 0.5f, 0.5f
        ), 0.0001f)
    }

    @Test
    fun invertedAndDisabledMasksHaveExpectedVisibility() {
        val hidden = PhotoMaskStroke(points = listOf(0.5f, 0.5f), radius = 0.1f)
        val mask = PhotoLayerMask(strokes = listOf(hidden))
        assertEquals(1f, PhotoMaskOperations.visibilityAt(mask.copy(inverted = true), 0.5f, 0.5f), 0.0001f)
        assertEquals(1f, PhotoMaskOperations.visibilityAt(mask.copy(enabled = false), 0.5f, 0.5f), 0.0001f)
    }

    @Test
    fun globalMaskOpacityFadesTheMaskWithoutBreakingInversion() {
        val stroke = PhotoMaskStroke(points = listOf(0.5f, 0.5f), radius = 0.1f)
        val mask = PhotoLayerMask(strokes = listOf(stroke), opacity = 0f)
        assertEquals(1f, PhotoMaskOperations.visibilityAt(mask, 0.5f, 0.5f), 0.0001f)
        assertEquals(0.5f, PhotoMaskOperations.visibilityAt(
            mask.copy(opacity = 0.5f), 0.5f, 0.5f
        ), 0.0001f)
        assertEquals(1f, PhotoMaskOperations.visibilityAt(
            mask.copy(opacity = 1f, inverted = true), 0.5f, 0.5f
        ), 0.0001f)
    }

    @Test
    fun appendPointClampsCoordinatesAndRejectsNonFiniteValues() {
        val initial = PhotoMaskStroke(points = listOf(0.2f, 0.3f))
        val appended = PhotoMaskOperations.appendPoint(initial, 2f, -1f)
        assertEquals(listOf(0.2f, 0.3f, 1f, 0f), appended.points)
        assertTrue(runCatching { PhotoMaskOperations.appendPoint(initial, Float.NaN, 0f) }.isFailure)
    }

    @Test
    fun sanitizeDropsInvalidStrokesAndClampsSettings() {
        val safe = PhotoMaskOperations.sanitize(PhotoLayerMask(
            opacity = 4f,
            strokes = listOf(
                PhotoMaskStroke(points = listOf(0.1f, 0.2f), radius = 4f, opacity = -1f),
                PhotoMaskStroke(points = listOf(Float.NaN, 0.2f))
            )
        ))
        assertEquals(1f, safe.opacity, 0f)
        assertEquals(1, safe.strokes.size)
        assertEquals(0.25f, safe.strokes.single().radius, 0f)
        assertEquals(0f, safe.strokes.single().opacity, 0f)
        assertTrue(safe.strokes.single().visible)
    }
    @Test
    fun strokeOrderAppliesHideRevealAndHideSequentially() {
        val hide = PhotoMaskStroke(points = listOf(0.5f, 0.5f), radius = 0.1f)
        val reveal = hide.copy(mode = PhotoMaskStroke.REVEAL)
        val mask = PhotoLayerMask(strokes = listOf(hide, reveal, hide))
        assertEquals(0f, PhotoMaskOperations.visibilityAt(mask, 0.5f, 0.5f), 0.0001f)
    }

    @Test
    fun aspectRatioUsesImageSpaceDistance() {
        val stroke = PhotoMaskStroke(points = listOf(0.5f, 0.5f), radius = 0.08f)
        val mask = PhotoLayerMask(strokes = listOf(stroke))
        assertEquals(0.625f, PhotoMaskOperations.visibilityAt(mask, 0.55f, 0.5f, aspectRatio = 1f), 0.0001f)
        assertEquals(1f, PhotoMaskOperations.visibilityAt(mask, 0.55f, 0.5f, aspectRatio = 2f), 0.0001f)
    }

    @Test
    fun sanitizeEnforcesStrokeAndPointLimits() {
        val tooManyStrokes = List(PhotoMaskOperations.MAX_STROKES + 5) { index ->
            PhotoMaskStroke(points = listOf(index / 200f, 0.5f))
        }
        val safe = PhotoMaskOperations.sanitize(PhotoLayerMask(strokes = tooManyStrokes))
        assertEquals(PhotoMaskOperations.MAX_STROKES, safe.strokes.size)

        val tooManyPoints = PhotoMaskStroke(
            points = List(PhotoMaskOperations.MAX_POINTS_PER_STROKE + 40) { 0.5f }
        )
        val sanitized = PhotoMaskOperations.sanitize(PhotoLayerMask(strokes = listOf(tooManyPoints)))
        assertEquals(PhotoMaskOperations.MAX_POINTS_PER_STROKE, sanitized.strokes.single().points.size)
    }

}

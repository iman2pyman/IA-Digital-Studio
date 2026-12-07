package com.iadigital.studio

import org.junit.Assert.assertEquals
import org.junit.Test

class PhotoTextStyleTest {

    @Test
    fun outlineWidthIsClampedAndNonFiniteValuesUseSafeDefault() {
        assertEquals(0f, normalizePhotoTextOutlineWidth(Float.NaN))
        assertEquals(0f, normalizePhotoTextOutlineWidth(-0.2f))
        assertEquals(0.18f, normalizePhotoTextOutlineWidth(0.5f))
        assertEquals(0.08f, normalizePhotoTextOutlineWidth(0.08f))
    }

    @Test
    fun shadowStrengthIsClampedAndNonFiniteValuesUseSafeDefault() {
        assertEquals(1f, normalizePhotoTextShadowStrength(Float.NaN))
        assertEquals(0f, normalizePhotoTextShadowStrength(-1f))
        assertEquals(1f, normalizePhotoTextShadowStrength(2f))
        assertEquals(0.4f, normalizePhotoTextShadowStrength(0.4f))
    }
    @Test
    fun textColorAcceptsArgbHexAndFallsBackForInvalidValues() {
        assertEquals("#FF12ABEF", normalizePhotoTextColor("#ff12abef"))
        assertEquals("#FF000000", normalizePhotoTextColor("not-a-color", "#FF000000"))
        assertEquals("#FFFFFFFF", normalizePhotoTextColor("bad"))
    }

    @Test
    fun customHexColorAcceptsRgbAndArgbButRejectsIncompleteOrInvalidInput() {
        assertEquals("#FFFF00AA", normalizePhotoTextColorInput("#ff00aa"))
        assertEquals("#8012ABEF", normalizePhotoTextColorInput("#8012abef"))
        assertEquals(null, normalizePhotoTextColorInput("#12AB"))
        assertEquals(null, normalizePhotoTextColorInput("#GG12AA"))
        assertEquals(null, normalizePhotoTextColorInput(""))
    }

    @Test
    fun optionalGradientColorsPreserveValidArgbAndDisableInvalidValues() {
        assertEquals("#FFFF00AA", normalizeOptionalPhotoTextColor("#ffff00aa"))
        assertEquals("", normalizeOptionalPhotoTextColor(""))
        assertEquals("", normalizeOptionalPhotoTextColor("invalid"))
    }

    @Test
    fun customGradientInputsNormalizeRgbToArgbAndRejectInvalidValues() {
        val start = normalizePhotoTextColorInput("#12abef")
        val end = normalizePhotoTextColorInput("#80445566")

        assertEquals("#FF12ABEF", start)
        assertEquals("#80445566", end)
        assertEquals("#FF12ABEF", normalizeOptionalPhotoTextColor(start ?: ""))
        assertEquals("#80445566", normalizeOptionalPhotoTextColor(end ?: ""))
        assertEquals("", normalizeOptionalPhotoTextColor("#12ABEF"))
        assertEquals("", normalizeOptionalPhotoTextColor("invalid"))
    }

    @Test
    fun shadowBlurAndOffsetsAreClampedAndUseSafeDefaults() {
        assertEquals(0.12f, normalizePhotoTextShadowBlur(Float.NaN))
        assertEquals(0f, normalizePhotoTextShadowBlur(-1f))
        assertEquals(0.5f, normalizePhotoTextShadowBlur(1f))
        assertEquals(0f, normalizePhotoTextShadowOffset(Float.NaN))
        assertEquals(-0.5f, normalizePhotoTextShadowOffset(-1f))
        assertEquals(0.5f, normalizePhotoTextShadowOffset(1f))
    }

    @Test
    fun textStyleAcceptsSupportedWeightsAndFallsBackSafely() {
        assertEquals("NORMAL", normalizePhotoTextStyle("normal"))
        assertEquals("BOLD", normalizePhotoTextStyle("BOLD"))
        assertEquals("ITALIC", normalizePhotoTextStyle("italic"))
        assertEquals("BOLD_ITALIC", normalizePhotoTextStyle("bold_italic"))
        assertEquals("BOLD", normalizePhotoTextStyle("unknown"))
    }

    @Test
    fun backgroundPaddingIsClampedAndNonFiniteValuesUseDefault() {
        assertEquals(0.18f, normalizePhotoTextBackgroundPadding(Float.NaN))
        assertEquals(0f, normalizePhotoTextBackgroundPadding(-1f))
        assertEquals(0.8f, normalizePhotoTextBackgroundPadding(1f))
        assertEquals(0.35f, normalizePhotoTextBackgroundPadding(0.35f))
    }

    @Test
    fun backgroundCornerRadiusIsClampedAndNonFiniteValuesUseDefault() {
        assertEquals(0.22f, normalizePhotoTextBackgroundCornerRadius(Float.POSITIVE_INFINITY))
        assertEquals(0f, normalizePhotoTextBackgroundCornerRadius(-0.2f))
        assertEquals(1f, normalizePhotoTextBackgroundCornerRadius(1.5f))
        assertEquals(0.6f, normalizePhotoTextBackgroundCornerRadius(0.6f))
    }

}

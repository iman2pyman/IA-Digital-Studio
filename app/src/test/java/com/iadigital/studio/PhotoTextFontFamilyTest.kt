package com.iadigital.studio

import org.junit.Assert.assertEquals
import org.junit.Test

class PhotoTextFontFamilyTest {

    @Test
    fun supportedFontFamiliesArePreserved() {
        assertEquals("SANS", normalizePhotoTextFontFamily("SANS"))
        assertEquals("VAZIRMATN", normalizePhotoTextFontFamily("VAZIRMATN"))
        assertEquals("NOTO_SANS_ARABIC", normalizePhotoTextFontFamily("NOTO_SANS_ARABIC"))
        assertEquals("NOTO_NASKH_ARABIC", normalizePhotoTextFontFamily("NOTO_NASKH_ARABIC"))
        assertEquals("LALEZAR", normalizePhotoTextFontFamily("LALEZAR"))
        assertEquals("MARKAZI_TEXT", normalizePhotoTextFontFamily("MARKAZI_TEXT"))
        assertEquals("SERIF", normalizePhotoTextFontFamily("SERIF"))
        assertEquals("MONOSPACE", normalizePhotoTextFontFamily("MONOSPACE"))
        assertEquals("CURSIVE", normalizePhotoTextFontFamily("CURSIVE"))
    }

    @Test
    fun bundledArabicFontFamiliesResolveToTheirPackagedAssets() {
        assertEquals("fonts/vazirmatn.ttf", photoTextFontAssetPath("VAZIRMATN"))
        assertEquals("fonts/notosansarabic.ttf", photoTextFontAssetPath("NOTO_SANS_ARABIC"))
        assertEquals("fonts/notonaskharabic.ttf", photoTextFontAssetPath("NOTO_NASKH_ARABIC"))
        assertEquals("fonts/lalezar.ttf", photoTextFontAssetPath("LALEZAR"))
        assertEquals("fonts/markazitext.ttf", photoTextFontAssetPath("MARKAZI_TEXT"))
        assertEquals(null, photoTextFontAssetPath("SERIF"))
        assertEquals(null, photoTextFontAssetPath("unknown"))
    }

    @Test
    fun unknownAndMixedCaseFontFamiliesFallBackToSans() {
        assertEquals("SANS", normalizePhotoTextFontFamily("unknown"))
        assertEquals("SERIF", normalizePhotoTextFontFamily("serif"))
        assertEquals("VAZIRMATN", normalizePhotoTextFontFamily("vazirmatn"))
        assertEquals("VAZIRMATN", normalizePhotoTextFontFamily("  vazirmatn  "))
        assertEquals("NOTO_NASKH_ARABIC", normalizePhotoTextFontFamily("noto_naskh_arabic"))
        assertEquals("LALEZAR", normalizePhotoTextFontFamily("lalezar"))
        assertEquals("MARKAZI_TEXT", normalizePhotoTextFontFamily("markazi_text"))
        assertEquals("SANS", normalizePhotoTextFontFamily(""))
    }
    @Test
    fun systemFallbackFamiliesRemainPredictable() {
        assertEquals("serif", photoTextFallbackTypefaceFamily("SERIF", "text"))
        assertEquals("monospace", photoTextFallbackTypefaceFamily("MONOSPACE", "text"))
        assertEquals("cursive", photoTextFallbackTypefaceFamily("CURSIVE", "text"))
        assertEquals("sans-serif-medium", photoTextFallbackTypefaceFamily("VAZIRMATN", "text"))
        assertEquals("sans-serif", photoTextFallbackTypefaceFamily("unknown", "sticker"))
        assertEquals("sans-serif-medium", photoTextFallbackTypefaceFamily("unknown", "text"))
    }

    @Test
    fun friendlyFontNamesAndSeparatorsNormalizeConsistently() {
        assertEquals("VAZIRMATN", normalizePhotoTextFontFamily("Vazir Matn"))
        assertEquals("NOTO_SANS_ARABIC", normalizePhotoTextFontFamily("Noto Sans Arabic"))
        assertEquals("NOTO_NASKH_ARABIC", normalizePhotoTextFontFamily("Noto-Naskh-Arabic"))
        assertEquals("MARKAZI_TEXT", normalizePhotoTextFontFamily("MarkaziText"))
        assertEquals("MONOSPACE", normalizePhotoTextFontFamily("mono"))
    }

    @Test
    fun textStyleNormalizationIgnoresSurroundingWhitespace() {
        assertEquals("BOLD_ITALIC", normalizePhotoTextStyle("  bold_italic  "))
        assertEquals("NORMAL", normalizePhotoTextStyle(" normal "))
        assertEquals("BOLD", normalizePhotoTextStyle(" unknown "))
    }

    @Test
    fun overlayTextTruncationNeverSplitsEmojiOrSurrogatePairs() {
        val emoji = "A".repeat(119) + "🙂" + "B"
        assertEquals("A".repeat(119) + "🙂", truncatePhotoOverlayText(emoji))
        assertEquals("سلام", truncatePhotoOverlayText("سلام", 120))
        assertEquals("", truncatePhotoOverlayText("سلام", 0))
        assertEquals("", truncatePhotoOverlayText("سلام", -1))
    }

}

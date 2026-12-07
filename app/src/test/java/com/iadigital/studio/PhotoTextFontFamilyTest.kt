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
        assertEquals("SERIF", normalizePhotoTextFontFamily("SERIF"))
        assertEquals("MONOSPACE", normalizePhotoTextFontFamily("MONOSPACE"))
        assertEquals("CURSIVE", normalizePhotoTextFontFamily("CURSIVE"))
    }

    @Test
    fun unknownAndMixedCaseFontFamiliesFallBackToSans() {
        assertEquals("SANS", normalizePhotoTextFontFamily("unknown"))
        assertEquals("SERIF", normalizePhotoTextFontFamily("serif"))
        assertEquals("VAZIRMATN", normalizePhotoTextFontFamily("vazirmatn"))
        assertEquals("NOTO_NASKH_ARABIC", normalizePhotoTextFontFamily("noto_naskh_arabic"))
        assertEquals("SANS", normalizePhotoTextFontFamily(""))
    }
}

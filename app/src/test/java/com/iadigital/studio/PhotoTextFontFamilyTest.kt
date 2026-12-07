package com.iadigital.studio

import org.junit.Assert.assertEquals
import org.junit.Test

class PhotoTextFontFamilyTest {

    @Test
    fun supportedFontFamiliesArePreserved() {
        assertEquals("SANS", normalizePhotoTextFontFamily("SANS"))
        assertEquals("SERIF", normalizePhotoTextFontFamily("SERIF"))
        assertEquals("MONOSPACE", normalizePhotoTextFontFamily("MONOSPACE"))
        assertEquals("CURSIVE", normalizePhotoTextFontFamily("CURSIVE"))
    }

    @Test
    fun unknownAndMixedCaseFontFamiliesFallBackToSans() {
        assertEquals("SANS", normalizePhotoTextFontFamily("unknown"))
        assertEquals("SERIF", normalizePhotoTextFontFamily("serif"))
        assertEquals("SANS", normalizePhotoTextFontFamily(""))
    }
}

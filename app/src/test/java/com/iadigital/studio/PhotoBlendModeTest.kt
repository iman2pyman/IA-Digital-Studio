package com.iadigital.studio

import org.junit.Assert.assertEquals
import org.junit.Test

class PhotoBlendModeTest {

    @Test
    fun acceptsEverySupportedPhotoBlendMode() {
        listOf("NORMAL", "MULTIPLY", "SCREEN", "OVERLAY", "DARKEN", "LIGHTEN", "ADD")
            .forEach { mode -> assertEquals(mode, normalizePhotoBlendMode(mode)) }
    }

    @Test
    fun unknownOrMalformedBlendModesFallBackToNormal() {
        listOf("", "normal", "COLOR_DODGE", "multiply", "unknown")
            .forEach { mode -> assertEquals("NORMAL", normalizePhotoBlendMode(mode)) }
    }
}

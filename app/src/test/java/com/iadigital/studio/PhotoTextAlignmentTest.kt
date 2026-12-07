package com.iadigital.studio

import org.junit.Assert.assertEquals
import org.junit.Test

class PhotoTextAlignmentTest {

    @Test
    fun leftAndRightArePhysicalDirectionsForPersianText() {
        assertEquals("OPPOSITE", resolvePhotoTextParagraphAlignment("LEFT", "سلام دنیا"))
        assertEquals("NORMAL", resolvePhotoTextParagraphAlignment("RIGHT", "سلام دنیا"))
    }

    @Test
    fun leftAndRightArePhysicalDirectionsForLatinText() {
        assertEquals("NORMAL", resolvePhotoTextParagraphAlignment("LEFT", "Hello world"))
        assertEquals("OPPOSITE", resolvePhotoTextParagraphAlignment("RIGHT", "Hello world"))
    }

    @Test
    fun firstStrongCharacterDeterminesMixedParagraphDirection() {
        // Leading punctuation, digits, and emoji must not override the first strong script.
        assertEquals("OPPOSITE", resolvePhotoTextParagraphAlignment("LEFT", "2026 - سلام دنیا"))
        assertEquals("NORMAL", resolvePhotoTextParagraphAlignment("LEFT", "Hello - سلام دنیا"))
        assertEquals("OPPOSITE", resolvePhotoTextParagraphAlignment("LEFT", "!!! שלום"))
        assertEquals("OPPOSITE", resolvePhotoTextParagraphAlignment("LEFT", "🙂 123 سلام"))
    }

    @Test
    fun centerAndUnknownValuesRemainCentered() {
        assertEquals("CENTER", resolvePhotoTextParagraphAlignment("CENTER", "سلام"))
        assertEquals("CENTER", resolvePhotoTextParagraphAlignment("unknown", "Hello"))
        assertEquals("CENTER", resolvePhotoTextParagraphAlignment("LEFT", ""))
    }
}

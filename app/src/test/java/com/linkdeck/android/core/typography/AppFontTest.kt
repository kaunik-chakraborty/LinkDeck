package com.linkdeck.android.core.typography

import org.junit.Assert.assertEquals
import org.junit.Test

class AppFontTest {
    @Test
    fun retiredFontSelectionsMapToTheirReplacements() {
        assertEquals(AppFont.INTER, AppFont.fromKey("satoshi"))
        assertEquals(AppFont.MANROPE, AppFont.fromKey("GENERAL_SANS"))
        assertEquals(AppFont.DM_SANS, AppFont.fromKey("cabinet_grotesk"))
    }

    @Test
    fun existingSelectionsRemainAvailable() {
        for (font in AppFont.entries) assertEquals(font, AppFont.fromKey(font.key.uppercase()))
    }

    @Test
    fun missingAndUnknownSelectionsUseTheDefaultFont() {
        assertEquals(AppFont.INTER, AppFont.fromKey(null))
        assertEquals(AppFont.INTER, AppFont.fromKey("unknown-font"))
    }
}

package app.ourdays.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PremiumUiTest {
    @Test
    fun freeThemesAreSystemLightDark() {
        val free = AppThemes.forPicker(premiumAvailable = false, isPremium = false)
        assertEquals(listOf("system", "light", "dark"), free.map { it.id })
        assertTrue(free.none { it.premium })
    }

    @Test
    fun premiumThemesAreFlagged() {
        val premium = AppThemes.all.filter { it.premium }.map { it.id }
        assertEquals(listOf("rose", "ocean", "forest"), premium)
        // Without Premium the picker never shows them; with Premium they all show.
        assertEquals(3, AppThemes.forPicker(premiumAvailable = true, isPremium = false).count { it.premium })
        assertEquals(AppThemes.all.size, AppThemes.forPicker(premiumAvailable = true, isPremium = true).size)
    }

    @Test
    fun storedPremiumThemeStillResolves() {
        assertEquals("rose", AppThemes.find("rose").id)
        assertEquals("ocean", AppThemes.find("ocean").id)
    }

    @Test
    fun freeFontsAreClassicFunnelFredokaPoppins() {
        val free = AppFonts.forPicker(premiumAvailable = false, isPremium = false)
        assertEquals(listOf("standard", "fredoka", "funnel", "poppins"), free.map { it.id })
        assertTrue(free.none { it.premium })
    }

    @Test
    fun premiumFontsAreFlagged() {
        val premium = AppFonts.all.filter { it.premium }.map { it.id }
        assertEquals(
            listOf("urbanist", "familjen_grotesk", "host_grotesk", "abril_fatface", "italiana", "gloock", "kalam"),
            premium,
        )
        assertEquals(AppFonts.all.size, AppFonts.forPicker(premiumAvailable = true, isPremium = false).size)
    }

    @Test
    fun storedPremiumFontStillResolves() {
        assertEquals("kalam", AppFonts.find("kalam").id)
        assertEquals("italiana", AppFonts.find("italiana").id)
    }

    @Test
    fun allBackgroundPresetsArePremium() {
        assertFalse(Presets.isEmpty())
        assertTrue(Presets.all { it.premium })
    }
}

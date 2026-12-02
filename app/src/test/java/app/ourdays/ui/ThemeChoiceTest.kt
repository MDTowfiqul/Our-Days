package app.ourdays.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Combined themes: one row sets colour + background together. */
class ThemeChoiceTest {

    @Test
    fun allPresetsCoveredOnce() {
        val paletteRows = ThemeChoices.filter { it.themeId == AppThemes.LIGHT }
        assertEquals(listOf(0, 1, 2, 3, 4, 5), paletteRows.map { it.presetIndex })
    }

    @Test
    fun paletteRowsArePremiumExceptDefault() {
        val paletteRows = ThemeChoices.filter { it.themeId == AppThemes.LIGHT }
        assertTrue(paletteRows.first { it.presetIndex == 0 }.premium.not())
        assertTrue(paletteRows.filter { it.presetIndex != 0 }.all { it.premium })
    }

    @Test
    fun darkRowIsFreeAndDark() {
        val dark = ThemeChoices.first { it.themeId == AppThemes.DARK }
        assertEquals(ourdays.app.R.string.theme_dark, dark.label)
        assertTrue(!dark.premium)
    }

    @Test
    fun lookupFindsExactPairOnly() {
        assertEquals(1, themeChoiceFor(AppThemes.LIGHT, 1)?.presetIndex)
        // A stored legacy scheme (rose/ocean/forest/system) matches no row.
        assertNull(themeChoiceFor("rose", 1))
        assertNull(themeChoiceFor("system", 0))
    }

    @Test
    fun everyRowHasSixDotsAndABaseHex() {
        assertTrue(ThemeChoices.all { it.dots.size == 6 })
        assertTrue(ThemeChoices.all { it.baseHex.matches(Regex("#[0-9A-F]{6}")) })
    }
}

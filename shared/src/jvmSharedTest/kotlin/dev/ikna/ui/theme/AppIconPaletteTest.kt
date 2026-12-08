package dev.ikna.ui.theme

import androidx.compose.ui.graphics.Color
import dev.ikna.data.export.SettingsBackup
import dev.ikna.data.prefs.APP_ICON_FOLLOW_PALETTE
import dev.ikna.data.prefs.DEFAULT_PALETTE_ID
import dev.ikna.data.prefs.IknaSettings
import dev.ikna.data.prefs.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Test

class AppIconPaletteTest {

    @Test
    fun explicitAppIconResolvesIndependentlyOfActivePalette() {
        val settings = IknaSettings(paletteId = "cobalt", appIconId = "rose")
        assertEquals("rose", resolveAppIconPaletteId(settings))
        assertEquals(paletteSpec("rose").dark, resolveAppIconPalette(settings))
    }

    @Test
    fun matchPaletteFollowsBuiltInAndCustomThemes() {
        val builtIn = IknaSettings(paletteId = "ultraviolet", appIconId = APP_ICON_FOLLOW_PALETTE)
        assertEquals("ultraviolet", resolveAppIconPaletteId(builtIn))
        assertEquals(paletteSpec("ultraviolet").dark, resolveAppIconPalette(builtIn))

        val custom = IknaSettings(
            theme = ThemeMode.CUSTOM,
            paletteId = "ink",
            appIconId = APP_ICON_FOLLOW_PALETTE,
            customBackground = 0xFF102030.toInt(),
            customInk = 0xFFF0E8D8.toInt(),
            customMuted = 0xFF908878.toInt(),
            customAccent = 0xFF55AA77.toInt()
        )
        val resolved = resolveAppIconPalette(custom)
        assertEquals(Color(0xFF102030), resolved.background)
        assertEquals(Color(0xFFF0E8D8), resolved.ink)
        assertEquals(Color(0xFF55AA77), resolved.accent)
    }

    @Test
    fun unknownAppIconFallsBackToDefaultCoffee() {
        val settings = IknaSettings(paletteId = "plum", appIconId = "removed-future-palette")
        assertEquals(DEFAULT_PALETTE_ID, resolveAppIconPaletteId(settings))
    }

    @Test
    fun settingsBackupRoundTripsAppIconId() {
        val original = IknaSettings(paletteId = "cobalt", appIconId = APP_ICON_FOLLOW_PALETTE)
        val encoded = SettingsBackup.encode(original)
        val decoded = SettingsBackup.decode(encoded)
        assertEquals(APP_ICON_FOLLOW_PALETTE, decoded?.appIconId)
    }
}

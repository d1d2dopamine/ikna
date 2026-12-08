package dev.ikna

import dev.ikna.data.prefs.DEFAULT_PALETTE_ID
import dev.ikna.ui.theme.IknaPalettes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AndroidAppIconManagerTest {

    @Test
    fun everyBuiltInPaletteHasUniqueLauncherAlias() {
        val paletteIds = IknaPalettes.map { it.id }.toSet()
        assertEquals(paletteIds, AndroidAppIconManager.ALIAS_BY_PALETTE_ID.keys)
        assertEquals(paletteIds.size, AndroidAppIconManager.ALIAS_BY_PALETTE_ID.values.toSet().size)
        assertTrue(AndroidAppIconManager.aliasClassName("unknown") == AndroidAppIconManager.aliasClassName(DEFAULT_PALETTE_ID))
    }
}

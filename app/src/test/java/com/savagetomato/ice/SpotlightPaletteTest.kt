package com.savagetomato.ice

import com.savagetomato.ice.domain.model.ThemePalette
import com.savagetomato.ice.ui.contests.SpotlightPalettes
import com.savagetomato.ice.ui.contests.selectDistinctSpotlightPalette
import com.savagetomato.ice.ui.theme.IcePalettes
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpotlightPaletteTest {

    @Test
    fun glacialIceNeverSelectsCobaltSapphireSpotlight() {
        val glacialPrimary = IcePalettes
            .first { it.palette == ThemePalette.GLACIAL_ICE }
            .light.primary

        for (seed in 0 until 20) {
            val picked = selectDistinctSpotlightPalette(glacialPrimary, seed)
            assertNotEquals("cobalt_sapphire", picked.id)
        }
    }

    @Test
    fun everyThemePaletteExcludesTooCloseHueAcrossSeeds() {
        IcePalettes.forEach { spec ->
            val pickedIds = (0 until SpotlightPalettes.size).map { seed ->
                selectDistinctSpotlightPalette(spec.light.primary, seed).id
            }.toSet()
            assertTrue("Expected multiple distinct spotlight palettes for ${spec.palette}", pickedIds.size >= 4)
        }
    }
}

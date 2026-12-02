package com.github.damontecres.stashapp

import androidx.compose.ui.unit.dp
import com.github.damontecres.stashapp.ui.theme.NavActiveIndicatorStyle
import com.github.damontecres.stashapp.ui.theme.ThemeMotif
import com.github.damontecres.stashapp.ui.theme.ThemePreset
import com.github.damontecres.stashapp.ui.theme.builtInThemePresets
import com.github.damontecres.stashapp.ui.theme.resolveBuiltInTheme
import org.junit.Assert
import org.junit.Test

class ThemeSystemTest {
    @Test
    fun `resolveBuiltInTheme resolves all aliases and built-in presets`() {
        Assert.assertEquals(ThemePreset.STASH_UI_MIDNIGHT, resolveBuiltInTheme(null)?.preset)
        Assert.assertEquals(ThemePreset.STASH_UI_MIDNIGHT, resolveBuiltInTheme("")?.preset)
        Assert.assertEquals(ThemePreset.STASH_UI_MIDNIGHT, resolveBuiltInTheme("default")?.preset)
        Assert.assertEquals(ThemePreset.STASH_UI_MIDNIGHT, resolveBuiltInTheme("stashui-midnight")?.preset)
        Assert.assertEquals(ThemePreset.STASH_UI_MIDNIGHT, resolveBuiltInTheme("STASHUI-MIDNIGHT")?.preset)

        Assert.assertEquals(ThemePreset.STASH_UI_FOREST, resolveBuiltInTheme("stashui-forest")?.preset)
        Assert.assertEquals(ThemePreset.STASH_UI_FOREST, resolveBuiltInTheme("STASHUI-FOREST")?.preset)

        Assert.assertEquals(ThemePreset.STASH_UI_OCEAN, resolveBuiltInTheme("stashui-ocean")?.preset)
        Assert.assertEquals(ThemePreset.STASH_UI_OCEAN, resolveBuiltInTheme("STASHUI-OCEAN")?.preset)

        Assert.assertEquals(ThemePreset.STASH_UI_PLUM, resolveBuiltInTheme("stashui")?.preset)
        Assert.assertEquals(ThemePreset.STASH_UI_PLUM, resolveBuiltInTheme("STASHUI")?.preset)

        Assert.assertEquals(ThemePreset.APPLE_TV, resolveBuiltInTheme("appletv")?.preset)
        Assert.assertEquals(ThemePreset.APPLE_TV, resolveBuiltInTheme("AppleTV")?.preset)

        Assert.assertEquals(ThemePreset.PLEX, resolveBuiltInTheme("plex")?.preset)
        Assert.assertEquals(ThemePreset.PLEX, resolveBuiltInTheme("PLEX")?.preset)

        Assert.assertEquals(ThemePreset.CLASSIC, resolveBuiltInTheme("classic")?.preset)
        Assert.assertNull(resolveBuiltInTheme("my-custom-json-theme"))
    }

    @Test
    fun `builtInThemePresets have distinct ids, valid schemes, and matching tokens`() {
        val presets = builtInThemePresets()
        Assert.assertEquals(7, presets.size)

        val ids = presets.map { it.preset.id }
        Assert.assertEquals(ids.size, ids.toSet().size)

        presets.forEach { def ->
            Assert.assertTrue(def.preset.displayName.isNotBlank())
            Assert.assertTrue(def.preset.subtitle.isNotBlank())
            Assert.assertTrue(def.swatchColors.size >= 3)

            Assert.assertTrue("${def.preset.id} dark token should have isDark=true", def.colorSchemeSet.dark.tokens.isDark)
            Assert.assertFalse("${def.preset.id} light token should have isDark=false", def.colorSchemeSet.light.tokens.isDark)
            Assert.assertEquals(def.preset, def.colorSchemeSet.dark.tokens.preset)
            Assert.assertEquals(def.preset, def.colorSchemeSet.light.tokens.preset)
        }
    }

    @Test
    fun `theme presets preserve distinct visual motifs and geometry`() {
        val plum = resolveBuiltInTheme("stashui")!!.colorSchemeSet.dark.tokens
        Assert.assertEquals(ThemeMotif.STASH_HALFTONE, plum.motif)
        Assert.assertEquals(NavActiveIndicatorStyle.HATCHED_BAR, plum.navActiveStyle)
        Assert.assertEquals(6.dp, plum.cardCornerRadius)

        val midnight = resolveBuiltInTheme("stashui-midnight")!!.colorSchemeSet.dark.tokens
        Assert.assertEquals(ThemeMotif.STASH_HALFTONE, midnight.motif)
        Assert.assertEquals(NavActiveIndicatorStyle.HATCHED_BAR, midnight.navActiveStyle)
        Assert.assertEquals(6.dp, midnight.cardCornerRadius)

        val forest = resolveBuiltInTheme("stashui-forest")!!.colorSchemeSet.dark.tokens
        Assert.assertEquals(ThemeMotif.STASH_HALFTONE, forest.motif)
        Assert.assertEquals(NavActiveIndicatorStyle.HATCHED_BAR, forest.navActiveStyle)
        Assert.assertEquals(6.dp, forest.cardCornerRadius)

        val ocean = resolveBuiltInTheme("stashui-ocean")!!.colorSchemeSet.dark.tokens
        Assert.assertEquals(ThemeMotif.STASH_HALFTONE, ocean.motif)
        Assert.assertEquals(NavActiveIndicatorStyle.HATCHED_BAR, ocean.navActiveStyle)
        Assert.assertEquals(6.dp, ocean.cardCornerRadius)

        val appleTv = resolveBuiltInTheme("appletv")!!.colorSchemeSet.dark.tokens
        Assert.assertEquals(ThemeMotif.APPLE_GLASS, appleTv.motif)
        Assert.assertEquals(NavActiveIndicatorStyle.PILL_GLASS, appleTv.navActiveStyle)
        Assert.assertEquals(14.dp, appleTv.cardCornerRadius)

        val plex = resolveBuiltInTheme("plex")!!.colorSchemeSet.dark.tokens
        Assert.assertEquals(ThemeMotif.PLEX_SPOTLIGHT, plex.motif)
        Assert.assertEquals(NavActiveIndicatorStyle.LEFT_ACCENT_BAR, plex.navActiveStyle)
        Assert.assertEquals(8.dp, plex.cardCornerRadius)
    }
}

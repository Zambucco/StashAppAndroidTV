package com.github.damontecres.stashapp

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.github.damontecres.stashapp.ui.theme.NavActiveIndicatorStyle
import com.github.damontecres.stashapp.ui.theme.ThemeCategory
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

        Assert.assertEquals(ThemePreset.STASH_UI_OLED_BLACK, resolveBuiltInTheme("stashui-oled")?.preset)
        Assert.assertEquals(ThemePreset.STASH_UI_OLED_BLACK, resolveBuiltInTheme("STASHUI-OLED")?.preset)

        Assert.assertEquals(ThemePreset.STASH_UI_FOREST, resolveBuiltInTheme("stashui-forest")?.preset)
        Assert.assertEquals(ThemePreset.STASH_UI_FOREST, resolveBuiltInTheme("STASHUI-FOREST")?.preset)

        Assert.assertEquals(ThemePreset.STASH_UI_EMBER, resolveBuiltInTheme("stashui-ember")?.preset)
        Assert.assertEquals(ThemePreset.STASH_UI_EMBER, resolveBuiltInTheme("STASHUI-EMBER")?.preset)

        Assert.assertEquals(ThemePreset.STASH_UI_OCEAN, resolveBuiltInTheme("stashui-ocean")?.preset)
        Assert.assertEquals(ThemePreset.STASH_UI_OCEAN, resolveBuiltInTheme("STASHUI-OCEAN")?.preset)

        Assert.assertEquals(ThemePreset.STASH_UI_VIOLET, resolveBuiltInTheme("stashui-violet")?.preset)
        Assert.assertEquals(ThemePreset.STASH_UI_VIOLET, resolveBuiltInTheme("STASHUI-VIOLET")?.preset)

        Assert.assertEquals(ThemePreset.STASH_UI_CLASSIC, resolveBuiltInTheme("stashui-classic")?.preset)
        Assert.assertEquals(ThemePreset.STASH_UI_CLASSIC, resolveBuiltInTheme("STASHUI-CLASSIC")?.preset)

        Assert.assertEquals(ThemePreset.STASH_UI_PLUM, resolveBuiltInTheme("stashui")?.preset)
        Assert.assertEquals(ThemePreset.STASH_UI_PLUM, resolveBuiltInTheme("STASHUI")?.preset)

        Assert.assertEquals(ThemePreset.NETFLIX, resolveBuiltInTheme("netflix")?.preset)
        Assert.assertEquals(ThemePreset.NETFLIX, resolveBuiltInTheme("NETFLIX")?.preset)

        Assert.assertEquals(ThemePreset.PRIME_VIDEO, resolveBuiltInTheme("prime")?.preset)
        Assert.assertEquals(ThemePreset.PRIME_VIDEO, resolveBuiltInTheme("PRIME")?.preset)

        Assert.assertEquals(ThemePreset.APPLE_TV, resolveBuiltInTheme("appletv")?.preset)
        Assert.assertEquals(ThemePreset.APPLE_TV, resolveBuiltInTheme("AppleTV")?.preset)

        Assert.assertEquals(ThemePreset.DISNEY_PLUS, resolveBuiltInTheme("disney")?.preset)
        Assert.assertEquals(ThemePreset.DISNEY_PLUS, resolveBuiltInTheme("DISNEY")?.preset)

        Assert.assertEquals(ThemePreset.PLEX, resolveBuiltInTheme("plex")?.preset)
        Assert.assertEquals(ThemePreset.PLEX, resolveBuiltInTheme("PLEX")?.preset)

        Assert.assertEquals(ThemePreset.YOUTUBE, resolveBuiltInTheme("youtube")?.preset)
        Assert.assertEquals(ThemePreset.YOUTUBE, resolveBuiltInTheme("YOUTUBE")?.preset)

        Assert.assertEquals(ThemePreset.JELLYFIN, resolveBuiltInTheme("jellyfin")?.preset)
        Assert.assertEquals(ThemePreset.JELLYFIN, resolveBuiltInTheme("JELLYFIN")?.preset)

        Assert.assertEquals(ThemePreset.GIGVAULT_STAGE, resolveBuiltInTheme("gigvault-stage")?.preset)
        Assert.assertEquals(ThemePreset.GIGVAULT_STAGE, resolveBuiltInTheme("GIGVAULT-STAGE")?.preset)

        Assert.assertEquals(ThemePreset.CLASSIC, resolveBuiltInTheme("classic")?.preset)
        Assert.assertNull(resolveBuiltInTheme("my-custom-json-theme"))
    }

    @Test
    fun `builtInThemePresets have distinct ids, categories, valid schemes, and matching tokens`() {
        val presets = builtInThemePresets()
        Assert.assertEquals(17, presets.size)
        Assert.assertEquals(8, presets.count { it.preset.category == ThemeCategory.STASH_UI })
        Assert.assertEquals(9, presets.count { it.preset.category == ThemeCategory.STREAMING })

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
        listOf(
            "stashui",
            "stashui-midnight",
            "stashui-oled",
            "stashui-forest",
            "stashui-ember",
            "stashui-ocean",
            "stashui-violet",
            "stashui-classic",
        ).forEach { id ->
            val tokens = resolveBuiltInTheme(id)!!.colorSchemeSet.dark.tokens
            Assert.assertEquals("$id motif", ThemeMotif.STASH_HALFTONE, tokens.motif)
            Assert.assertEquals("$id navActiveStyle", NavActiveIndicatorStyle.HATCHED_BAR, tokens.navActiveStyle)
            Assert.assertEquals("$id cardCornerRadius", 6.dp, tokens.cardCornerRadius)
        }

        val netflix = resolveBuiltInTheme("netflix")!!.colorSchemeSet.dark.tokens
        Assert.assertEquals(ThemeMotif.PLEX_SPOTLIGHT, netflix.motif)
        Assert.assertEquals(NavActiveIndicatorStyle.LEFT_ACCENT_BAR, netflix.navActiveStyle)
        Assert.assertEquals(6.dp, netflix.cardCornerRadius)

        val prime = resolveBuiltInTheme("prime")!!.colorSchemeSet.dark.tokens
        Assert.assertEquals(ThemeMotif.APPLE_GLASS, prime.motif)
        Assert.assertEquals(NavActiveIndicatorStyle.PILL_GLASS, prime.navActiveStyle)
        Assert.assertEquals(10.dp, prime.cardCornerRadius)

        val appleTv = resolveBuiltInTheme("appletv")!!.colorSchemeSet.dark.tokens
        Assert.assertEquals(ThemeMotif.APPLE_GLASS, appleTv.motif)
        Assert.assertEquals(NavActiveIndicatorStyle.PILL_GLASS, appleTv.navActiveStyle)
        Assert.assertEquals(14.dp, appleTv.cardCornerRadius)

        val disney = resolveBuiltInTheme("disney")!!.colorSchemeSet.dark.tokens
        Assert.assertEquals(ThemeMotif.APPLE_GLASS, disney.motif)
        Assert.assertEquals(NavActiveIndicatorStyle.PILL_GLASS, disney.navActiveStyle)
        Assert.assertEquals(12.dp, disney.cardCornerRadius)

        val plex = resolveBuiltInTheme("plex")!!.colorSchemeSet.dark.tokens
        Assert.assertEquals(ThemeMotif.PLEX_SPOTLIGHT, plex.motif)
        Assert.assertEquals(NavActiveIndicatorStyle.LEFT_ACCENT_BAR, plex.navActiveStyle)
        Assert.assertEquals(8.dp, plex.cardCornerRadius)

        val youtube = resolveBuiltInTheme("youtube")!!.colorSchemeSet.dark.tokens
        Assert.assertEquals(ThemeMotif.CLEAN, youtube.motif)
        Assert.assertEquals(NavActiveIndicatorStyle.LEFT_ACCENT_BAR, youtube.navActiveStyle)
        Assert.assertEquals(12.dp, youtube.cardCornerRadius)

        val jellyfin = resolveBuiltInTheme("jellyfin")!!.colorSchemeSet.dark.tokens
        Assert.assertEquals(ThemeMotif.PLEX_SPOTLIGHT, jellyfin.motif)
        Assert.assertEquals(NavActiveIndicatorStyle.LEFT_ACCENT_BAR, jellyfin.navActiveStyle)
        Assert.assertEquals(8.dp, jellyfin.cardCornerRadius)
    }

    @Test
    fun `new Stash UI and streaming themes match authentic hex values`() {
        val oled = resolveBuiltInTheme("stashui-oled")!!.colorSchemeSet.dark.colorScheme
        Assert.assertEquals(Color(0xFF000000), oled.background)
        Assert.assertEquals(Color(0xFFFF3E8A), oled.primary)

        val ember = resolveBuiltInTheme("stashui-ember")!!.colorSchemeSet.dark.colorScheme
        Assert.assertEquals(Color(0xFF1F130D), ember.background)
        Assert.assertEquals(Color(0xFFFF7A2E), ember.primary)

        val violet = resolveBuiltInTheme("stashui-violet")!!.colorSchemeSet.dark.colorScheme
        Assert.assertEquals(Color(0xFF16112A), violet.background)
        Assert.assertEquals(Color(0xFFA78BFA), violet.primary)

        val classicStash = resolveBuiltInTheme("stashui-classic")!!.colorSchemeSet.dark.colorScheme
        Assert.assertEquals(Color(0xFF202B33), classicStash.background)
        Assert.assertEquals(Color(0xFF137CBD), classicStash.primary)
        Assert.assertEquals(Color(0xFFF5F8FA), classicStash.onPrimary)

        val netflix = resolveBuiltInTheme("netflix")!!.colorSchemeSet.dark.colorScheme
        Assert.assertEquals(Color(0xFF141414), netflix.background)
        Assert.assertEquals(Color(0xFFE50914), netflix.primary)
        Assert.assertEquals(Color(0xFFFFFFFF), netflix.onPrimary)

        val prime = resolveBuiltInTheme("prime")!!.colorSchemeSet.dark.colorScheme
        Assert.assertEquals(Color(0xFF0F171E), prime.background)
        Assert.assertEquals(Color(0xFF00A8E1), prime.primary)

        val disney = resolveBuiltInTheme("disney")!!.colorSchemeSet.dark.colorScheme
        Assert.assertEquals(Color(0xFF090D1A), disney.background)
        Assert.assertEquals(Color(0xFF0063E5), disney.primary)
        Assert.assertEquals(Color(0xFFFFFFFF), disney.onPrimary)

        val youtube = resolveBuiltInTheme("youtube")!!.colorSchemeSet.dark.colorScheme
        Assert.assertEquals(Color(0xFF0F0F0F), youtube.background)
        Assert.assertEquals(Color(0xFFFF0033), youtube.primary)
        Assert.assertEquals(Color(0xFFFFFFFF), youtube.onPrimary)

        val jellyfin = resolveBuiltInTheme("jellyfin")!!.colorSchemeSet.dark.colorScheme
        Assert.assertEquals(Color(0xFF101016), jellyfin.background)
        Assert.assertEquals(Color(0xFF00A4DC), jellyfin.primary)
    }
}

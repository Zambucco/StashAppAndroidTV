package com.github.damontecres.stashapp.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class GigVaultStageThemeTest {
    @Test
    fun resolveEffectiveThemeName_defaultsToGigVaultStageInMusicMode() {
        assertEquals(GIGVAULT_STAGE_THEME_NAME, resolveEffectiveThemeName(null, musicEventsMode = true))
        assertEquals(GIGVAULT_STAGE_THEME_NAME, resolveEffectiveThemeName("", musicEventsMode = true))
        assertEquals(GIGVAULT_STAGE_THEME_NAME, resolveEffectiveThemeName("default", musicEventsMode = true))
    }

    @Test
    fun resolveEffectiveThemeName_respectsExplicitUserThemeInMusicMode() {
        assertEquals(PLEX_THEME_NAME, resolveEffectiveThemeName(PLEX_THEME_NAME, musicEventsMode = true))
        assertEquals(APPLE_TV_THEME_NAME, resolveEffectiveThemeName(APPLE_TV_THEME_NAME, musicEventsMode = true))
    }

    @Test
    fun resolveEffectiveThemeName_leavesStashoidUnchangedWhenNotMusicMode() {
        assertEquals(null, resolveEffectiveThemeName(null, musicEventsMode = false))
        assertEquals("default", resolveEffectiveThemeName("default", musicEventsMode = false))
        assertEquals(STASH_UI_THEME_NAME, resolveEffectiveThemeName(STASH_UI_THEME_NAME, musicEventsMode = false))
    }

    @Test
    fun gigVaultStagePresetIsRegisteredAndResolvable() {
        val def = resolveBuiltInTheme(GIGVAULT_STAGE_THEME_NAME)
        assertNotNull(def)
        assertEquals(ThemePreset.GIGVAULT_STAGE, def?.preset)
        assertEquals(GigVaultStageColors.Accent, def?.colorSchemeSet?.dark?.tokens?.accent)
    }
}

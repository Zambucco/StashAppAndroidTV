package com.github.damontecres.stashapp.ui.components.prefs

import com.github.damontecres.stashapp.PreferenceScreenOption
import org.junit.Assert
import org.junit.Test

class SettingsCategoriesTest {
    @Test
    fun `settingsCategories has expected 8 categories with exact counts summing to 88`() {
        val counts = settingsCategories.map { it.id to it.settingCount }
        Assert.assertEquals(
            listOf(
                SettingsCategoryId.SERVER to 11,
                SettingsCategoryId.APPEARANCE to 14,
                SettingsCategoryId.NAVIGATION to 14,
                SettingsCategoryId.PLAYBACK to 15,
                SettingsCategoryId.STREAMING to 12,
                SettingsCategoryId.SLIDESHOW to 5,
                SettingsCategoryId.STORAGE to 6,
                SettingsCategoryId.ABOUT to 11,
            ),
            counts,
        )
        Assert.assertEquals(88, settingsCategories.sumOf { it.settingCount })
    }

    @Test
    fun `settingsCategories has zero duplicate preferences including SidebarTabs`() {
        val allPrefs = settingsCategories.flatMap { cat -> cat.groups.flatMap { it.preferences } }
        Assert.assertEquals(88, allPrefs.size)
        Assert.assertEquals(88, allPrefs.toSet().size)
        Assert.assertEquals(1, allPrefs.count { it === StashPreference.SidebarTabs })
    }

    @Test
    fun `settingsCategories preserves 100 percent of active legacy Compose preferences`() {
        val legacyPrefs =
            (basicPreferences + uiPreferences + advancedPreferences)
                .flatMap { it.preferences }
                .toSet() - setOf(StashPreference.MoreUiSettings, StashPreference.AdvancedSettings)

        val newPrefs =
            settingsCategories
                .flatMap { cat -> cat.groups.flatMap { it.preferences } }
                .toSet() - setOf(StashPreference.MusicEventsMode, StashPreference.BandTag)

        Assert.assertEquals(legacyPrefs, newPrefs)
    }

    @Test
    fun `initialSettingsCategoryFor maps legacy entry options cleanly`() {
        Assert.assertEquals(
            SettingsCategoryId.SERVER,
            initialSettingsCategoryFor(PreferenceScreenOption.BASIC),
        )
        Assert.assertEquals(
            SettingsCategoryId.APPEARANCE,
            initialSettingsCategoryFor(PreferenceScreenOption.USER_INTERFACE),
        )
        Assert.assertEquals(
            SettingsCategoryId.STREAMING,
            initialSettingsCategoryFor(PreferenceScreenOption.ADVANCED),
        )
    }
}

package com.github.damontecres.stashapp

import com.github.damontecres.stashapp.data.DataType
import com.github.damontecres.stashapp.ui.nav.DEFAULT_SIDEBAR_TABS
import com.github.damontecres.stashapp.ui.nav.DrawerPage
import com.github.damontecres.stashapp.ui.nav.SidebarTab
import com.github.damontecres.stashapp.ui.nav.buildEditableSidebarEntries
import com.github.damontecres.stashapp.ui.nav.extractEnabledSidebarKeys
import com.github.damontecres.stashapp.ui.nav.moveSidebarEntry
import com.github.damontecres.stashapp.ui.nav.resolveEnabledSidebarTabs
import com.github.damontecres.stashapp.ui.nav.resolveSidebarDrawerPages
import com.github.damontecres.stashapp.ui.nav.toggleSidebarEntry
import org.junit.Assert
import org.junit.Test

class SidebarTabsTest {
    @Test
    fun `default sidebar order matches requested order and excludes images and markers`() {
        val expected =
            listOf(
                SidebarTab.SEARCH,
                SidebarTab.HOME,
                SidebarTab.SCENES,
                SidebarTab.GALLERIES,
                SidebarTab.PERFORMERS,
                SidebarTab.STUDIOS,
                SidebarTab.TAGS,
                SidebarTab.GROUPS,
                SidebarTab.UTILITIES,
                SidebarTab.SETTINGS,
            )
        Assert.assertEquals(expected, DEFAULT_SIDEBAR_TABS)
        Assert.assertEquals(
            expected,
            resolveEnabledSidebarTabs(emptyList(), customized = false),
        )
        Assert.assertFalse(SidebarTab.IMAGES in DEFAULT_SIDEBAR_TABS)
        Assert.assertFalse(SidebarTab.MARKERS in DEFAULT_SIDEBAR_TABS)
    }

    @Test
    fun `resolveSidebarDrawerPages respects custom order reenables images and enforces settings and server filter`() {
        val pages =
            resolveSidebarDrawerPages(
                savedKeys = listOf("PERFORMERS", "IMAGES", "SCENES", "UNKNOWN_KEY"),
                customized = true,
                showDataType = { it != DataType.PERFORMER },
            )
        Assert.assertEquals(
            listOf(
                DrawerPage.DataTypePage(DataType.IMAGE),
                DrawerPage.DataTypePage(DataType.SCENE),
                DrawerPage.SettingPage,
            ),
            pages,
        )
    }

    @Test
    fun `editor helpers move toggle lock settings and extract enabled keys`() {
        val initial = buildEditableSidebarEntries(emptyList(), customized = false)
        Assert.assertEquals(SidebarTab.entries.size, initial.size)
        Assert.assertFalse(initial.first { it.first == SidebarTab.IMAGES }.second)

        val scenesIndex = initial.indexOfFirst { it.first == SidebarTab.SCENES }
        val moved = moveSidebarEntry(initial, scenesIndex, -1)
        Assert.assertEquals(SidebarTab.SCENES, moved[scenesIndex - 1].first)

        val imagesIndex = moved.indexOfFirst { it.first == SidebarTab.IMAGES }
        val toggledImages = toggleSidebarEntry(moved, imagesIndex)
        Assert.assertTrue(toggledImages[imagesIndex].second)

        val settingsIndex = toggledImages.indexOfFirst { it.first == SidebarTab.SETTINGS }
        val toggledSettings = toggleSidebarEntry(toggledImages, settingsIndex)
        Assert.assertTrue(toggledSettings[settingsIndex].second)

        val enabledKeys = extractEnabledSidebarKeys(toggledSettings)
        Assert.assertTrue(SidebarTab.IMAGES.key in enabledKeys)
        Assert.assertTrue(SidebarTab.SETTINGS.key in enabledKeys)
    }
}

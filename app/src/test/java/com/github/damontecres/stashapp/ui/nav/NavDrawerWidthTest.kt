package com.github.damontecres.stashapp.ui.nav

import androidx.compose.ui.unit.dp
import com.github.damontecres.stashapp.data.DataType
import com.github.damontecres.stashapp.ui.theme.SafeArea
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NavDrawerWidthTest {
    @Test
    fun `closed drawer resolves to compact collapsed width`() {
        assertEquals(NAV_DRAWER_COLLAPSED_WIDTH, resolveNavDrawerWidth(DrawerValue.Closed))
        assertEquals(96.dp, resolveNavDrawerWidth(DrawerValue.Closed))
    }

    @Test
    fun `open drawer resolves to narrower expanded width`() {
        assertEquals(NAV_DRAWER_EXPANDED_WIDTH, resolveNavDrawerWidth(DrawerValue.Open))
        assertEquals(216.dp, resolveNavDrawerWidth(DrawerValue.Open))
        assertTrue(NAV_DRAWER_EXPANDED_WIDTH < 256.dp + SafeArea.horizontal)
        assertTrue(NAV_DRAWER_EXPANDED_WIDTH > NAV_DRAWER_COLLAPSED_WIDTH)
    }

    @Test
    fun `resolveNavDrawerFocusTarget prioritizes Home even when Search is first`() {
        val pages =
            listOf(
                DrawerPage.SearchPage,
                DrawerPage.HomePage,
                DrawerPage.DataTypePage(DataType.SCENE),
                DrawerPage.SettingPage,
            )
        assertEquals(DrawerPage.HomePage, resolveNavDrawerFocusTarget(pages))
        assertEquals(
            DrawerPage.DataTypePage(DataType.SCENE),
            resolveNavDrawerFocusTarget(listOf(DrawerPage.DataTypePage(DataType.SCENE), DrawerPage.SettingPage)),
        )
        assertNull(resolveNavDrawerFocusTarget(emptyList()))
    }

    @Test
    fun `resolveNavDrawerFocusTarget lands on the current section`() {
        val galleries = DrawerPage.DataTypePage(DataType.GALLERY)
        val pages =
            listOf(
                DrawerPage.SearchPage,
                DrawerPage.HomePage,
                DrawerPage.DataTypePage(DataType.PERFORMER),
                galleries,
                DrawerPage.SettingPage,
            )
        assertEquals(galleries, resolveNavDrawerFocusTarget(pages, galleries))
        assertEquals(
            DrawerPage.DataTypePage(DataType.PERFORMER),
            resolveNavDrawerFocusTarget(pages, DrawerPage.DataTypePage(DataType.PERFORMER)),
        )
        // A section that isn't in the sidebar falls back to Home
        assertEquals(DrawerPage.HomePage, resolveNavDrawerFocusTarget(pages, DrawerPage.DataTypePage(DataType.TAG)))
        assertEquals(DrawerPage.HomePage, resolveNavDrawerFocusTarget(pages, null))
    }

    @Test
    fun `drawerPageKey produces distinct stable keys across all drawer pages`() {
        val allPages =
            listOf(
                DrawerPage.SearchPage,
                DrawerPage.HomePage,
                DrawerPage.SettingPage,
                DrawerPage.UtilitiesPage,
                DrawerPage.DiscoverPage,
                DrawerPage.BrowsePage,
            ) + DataType.entries.map { DrawerPage.DataTypePage(it) }
        val keys = allPages.map { drawerPageKey(it) }
        assertEquals(allPages.size, keys.distinct().size)
    }
}

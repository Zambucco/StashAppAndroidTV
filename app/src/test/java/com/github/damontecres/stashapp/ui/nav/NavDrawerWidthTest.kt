package com.github.damontecres.stashapp.ui.nav

import androidx.compose.ui.unit.dp
import androidx.tv.material3.DrawerValue
import com.github.damontecres.stashapp.data.DataType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NavDrawerWidthTest {
    @Test
    fun `closed drawer resolves to compact collapsed width`() {
        assertEquals(NAV_DRAWER_COLLAPSED_WIDTH, resolveNavDrawerWidth(DrawerValue.Closed))
        assertEquals(48.dp, resolveNavDrawerWidth(DrawerValue.Closed))
    }

    @Test
    fun `open drawer resolves to narrower expanded width`() {
        assertEquals(NAV_DRAWER_EXPANDED_WIDTH, resolveNavDrawerWidth(DrawerValue.Open))
        assertEquals(168.dp, resolveNavDrawerWidth(DrawerValue.Open))
        assertTrue(NAV_DRAWER_EXPANDED_WIDTH < 256.dp)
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

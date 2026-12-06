package com.github.damontecres.stashapp.ui.nav

import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.github.damontecres.stashapp.data.DataType
import com.github.damontecres.stashapp.navigation.Destination
import com.github.damontecres.stashapp.ui.theme.SafeArea
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SafeAreaPaddingTest {
    @Test
    fun `safe area is 5 percent of a 960x540 dp screen`() {
        assertEquals(48.dp, SafeArea.horizontal)
        assertEquals(27.dp, SafeArea.vertical)
        // The drawer rail insets its items by the start inset, so both widths include it
        assertEquals(SafeArea.horizontal + COMPACT_NAV_DRAWER_ITEM_WIDTH, NAV_DRAWER_COLLAPSED_WIDTH)
        assertTrue(NAV_DRAWER_COLLAPSED_WIDTH - SafeArea.horizontal >= 40.dp)
        assertTrue(NAV_DRAWER_EXPANDED_WIDTH > SafeArea.horizontal + COMPACT_NAV_DRAWER_ITEM_WIDTH)
    }

    @Test
    fun `drawer pages get end, top and bottom insets`() {
        listOf(
            Destination.Search,
            Destination.Browse,
            Destination.Item(DataType.PERFORMER, "1"),
            Destination.Item(DataType.GROUP, "1"),
        ).forEach { destination ->
            assertFalse(destinationDrawsOwnSafeArea(destination))
            val padding = resolveDestinationSafeAreaPadding(destination)
            assertEquals(0.dp, padding.calculateStartPadding(LayoutDirection.Ltr))
            assertEquals(SafeArea.horizontal, padding.calculateEndPadding(LayoutDirection.Ltr))
            assertEquals(SafeArea.vertical, padding.calculateTopPadding())
            assertEquals(SafeArea.vertical, padding.calculateBottomPadding())
        }
    }

    @Test
    fun `hero art pages handle their own insets`() {
        listOf(Destination.Main, Destination.Item(DataType.SCENE, "1")).forEach { destination ->
            assertTrue(destinationDrawsOwnSafeArea(destination))
            val padding = resolveDestinationSafeAreaPadding(destination)
            assertEquals(0.dp, padding.calculateEndPadding(LayoutDirection.Ltr))
            assertEquals(0.dp, padding.calculateTopPadding())
        }
    }
}

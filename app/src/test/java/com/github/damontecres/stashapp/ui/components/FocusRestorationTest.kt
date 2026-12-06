package com.github.damontecres.stashapp.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class FocusRestorationTest {
    @Test
    fun `savedFocusedIndex wins on first composition and on restore`() {
        assertEquals(2, resolveRestoreFocusIndex(2, 5, itemCount = 10, isRestoredFromBackStack = false))
        assertEquals(2, resolveRestoreFocusIndex(2, 5, itemCount = 10, isRestoredFromBackStack = true))
    }

    @Test
    fun `restore after paging past two pages falls back to the still-saved focusedIndex`() {
        // e.g. 5 columns x 10 rows per page: card 123 sits on the third page
        assertEquals(123, resolveRestoreFocusIndex(-1, 123, itemCount = 400, isRestoredFromBackStack = true))
    }

    @Test
    fun `first composition never uses focusedIndex so non-focus grids don't steal focus`() {
        assertEquals(-1, resolveRestoreFocusIndex(-1, 0, itemCount = 10, isRestoredFromBackStack = false))
        assertEquals(-1, resolveRestoreFocusIndex(-1, -1, itemCount = 10, isRestoredFromBackStack = true))
    }

    @Test
    fun `out-of-bounds indices are ignored`() {
        assertEquals(-1, resolveRestoreFocusIndex(10, 10, itemCount = 10, isRestoredFromBackStack = true))
        assertEquals(4, resolveRestoreFocusIndex(12, 4, itemCount = 10, isRestoredFromBackStack = true))
        assertEquals(-1, resolveRestoreFocusIndex(0, 0, itemCount = 0, isRestoredFromBackStack = true))
    }

    @Test
    fun `tab state keys are distinct per tab and stable per index and name`() {
        assertEquals(tabStateKey(1, "Scenes"), tabStateKey(1, "Scenes"))
        assertNotEquals(tabStateKey(1, "Scenes"), tabStateKey(2, "Scenes"))
        assertNotEquals(tabStateKey(1, "Scenes"), tabStateKey(1, "Galleries"))
    }
}

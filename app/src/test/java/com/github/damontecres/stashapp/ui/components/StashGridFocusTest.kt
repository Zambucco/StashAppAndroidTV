package com.github.damontecres.stashapp.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StashGridFocusTest {
    @Test
    fun `returns -1 when itemCount is zero or negative`() {
        assertEquals(-1, resolveGridFocusTarget(0, 0, 0, itemCount = 0))
        assertEquals(-1, resolveGridFocusTarget(2, 1, 3, itemCount = -5))
    }

    @Test
    fun `prioritizes savedFocusedIndex over focusedIndex and focusedIndexOnExit`() {
        assertEquals(
            4,
            resolveGridFocusTarget(
                savedFocusedIndex = 4,
                focusedIndex = 2,
                focusedIndexOnExit = 7,
                itemCount = 10,
            ),
        )
    }

    @Test
    fun `falls back to focusedIndex when savedFocusedIndex is -1`() {
        assertEquals(
            6,
            resolveGridFocusTarget(
                savedFocusedIndex = -1,
                focusedIndex = 6,
                focusedIndexOnExit = 3,
                itemCount = 10,
            ),
        )
    }

    @Test
    fun `falls back to focusedIndexOnExit when savedFocusedIndex and focusedIndex are -1`() {
        assertEquals(
            8,
            resolveGridFocusTarget(
                savedFocusedIndex = -1,
                focusedIndex = -1,
                focusedIndexOnExit = 8,
                itemCount = 10,
            ),
        )
    }

    @Test
    fun `ignores out-of-bounds indices and falls back to 0`() {
        assertEquals(
            0,
            resolveGridFocusTarget(
                savedFocusedIndex = 12,
                focusedIndex = 10,
                focusedIndexOnExit = -1,
                itemCount = 10,
            ),
        )
        assertEquals(
            5,
            resolveGridFocusTarget(
                savedFocusedIndex = 15,
                focusedIndex = -1,
                focusedIndexOnExit = 5,
                itemCount = 10,
            ),
        )
    }

    @Test
    fun `resolveFocusedItemIndex returns -1 when itemCount is zero or negative`() {
        assertEquals(-1, resolveFocusedItemIndex(0, 0, 0, itemCount = 0))
        assertEquals(-1, resolveFocusedItemIndex(2, 1, 3, itemCount = -4))
    }

    @Test
    fun `resolveFocusedItemIndex prioritizes focusedIndex over focusedIndexOnExit and savedFocusedIndex`() {
        assertEquals(
            7,
            resolveFocusedItemIndex(
                focusedIndex = 7,
                savedFocusedIndex = 2,
                focusedIndexOnExit = 4,
                itemCount = 10,
            ),
        )
    }

    @Test
    fun `resolveFocusedItemIndex falls back to focusedIndexOnExit when focusedIndex is -1`() {
        assertEquals(
            4,
            resolveFocusedItemIndex(
                focusedIndex = -1,
                savedFocusedIndex = 2,
                focusedIndexOnExit = 4,
                itemCount = 10,
            ),
        )
    }

    @Test
    fun `resolveFocusedItemIndex falls back to savedFocusedIndex when focusedIndex and focusedIndexOnExit are -1`() {
        assertEquals(
            2,
            resolveFocusedItemIndex(
                focusedIndex = -1,
                savedFocusedIndex = 2,
                focusedIndexOnExit = -1,
                itemCount = 10,
            ),
        )
    }

    @Test
    fun `resolveFocusedItemIndex ignores out-of-bounds indices and falls back to 0`() {
        assertEquals(
            0,
            resolveFocusedItemIndex(
                focusedIndex = 12,
                savedFocusedIndex = 10,
                focusedIndexOnExit = -1,
                itemCount = 10,
            ),
        )
        assertEquals(
            5,
            resolveFocusedItemIndex(
                focusedIndex = -1,
                savedFocusedIndex = 15,
                focusedIndexOnExit = 5,
                itemCount = 10,
            ),
        )
    }

    @Test
    fun `shouldScrollGridToTopOnBack triggers only when enabled and scrolled or focused past top`() {
        assertFalse(shouldScrollGridToTopOnBack(scrollTopOnBackEnabled = false, focusedIndex = 10, firstVisibleItemIndex = 8))
        assertFalse(shouldScrollGridToTopOnBack(scrollTopOnBackEnabled = true, focusedIndex = 0, firstVisibleItemIndex = 0))
        assertFalse(shouldScrollGridToTopOnBack(scrollTopOnBackEnabled = true, focusedIndex = -1, firstVisibleItemIndex = 0))
        assertTrue(shouldScrollGridToTopOnBack(scrollTopOnBackEnabled = true, focusedIndex = 1, firstVisibleItemIndex = 0))
        assertTrue(shouldScrollGridToTopOnBack(scrollTopOnBackEnabled = true, focusedIndex = 0, firstVisibleItemIndex = 4))
        assertTrue(shouldScrollGridToTopOnBack(scrollTopOnBackEnabled = true, focusedIndex = -1, firstVisibleItemIndex = 4))
    }
}

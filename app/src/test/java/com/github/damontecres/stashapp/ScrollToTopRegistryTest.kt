package com.github.damontecres.stashapp

import com.github.damontecres.stashapp.ui.components.ScrollToTopRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ScrollToTopRegistryTest {
    @After
    fun tearDown() {
        ScrollToTopRegistry.clearForTest()
    }

    @Test
    fun `returns null when empty or top entry is already at top`() {
        assertNull(ScrollToTopRegistry.activeScrollToTopAction())

        val token = Any()
        var atTop = true
        ScrollToTopRegistry.register(token, isAtTop = { atTop }, scrollToTop = {})
        assertNull(ScrollToTopRegistry.activeScrollToTopAction())

        atTop = false
        assertNotNull(ScrollToTopRegistry.activeScrollToTopAction())
    }

    @Test
    fun `respects LIFO stacking and restores previous screen on unregister`() {
        val log = mutableListOf<String>()
        val screen1 = Any()
        val screen2 = Any()
        var screen2AtTop = false

        ScrollToTopRegistry.register(screen1, isAtTop = { false }, scrollToTop = { log.add("s1") })
        ScrollToTopRegistry.register(screen2, isAtTop = { screen2AtTop }, scrollToTop = { log.add("s2") })

        ScrollToTopRegistry.activeScrollToTopAction()?.invoke()
        assertEquals(listOf("s2"), log)

        screen2AtTop = true
        assertNull(ScrollToTopRegistry.activeScrollToTopAction())

        ScrollToTopRegistry.unregister(screen2)
        ScrollToTopRegistry.activeScrollToTopAction()?.invoke()
        assertEquals(listOf("s2", "s1"), log)
    }

    @Test
    fun `updates dynamically when state changes from top to scrolled`() {
        val token = Any()
        var firstVisible = 0
        var scrolledCalls = 0
        ScrollToTopRegistry.register(
            token = token,
            isAtTop = { firstVisible == 0 },
            scrollToTop = {
                firstVisible = 0
                scrolledCalls++
            },
        )

        assertNull(ScrollToTopRegistry.activeScrollToTopAction())
        firstVisible = 12
        ScrollToTopRegistry.activeScrollToTopAction()?.invoke()
        assertEquals(1, scrolledCalls)
        assertNull(ScrollToTopRegistry.activeScrollToTopAction())
    }
}

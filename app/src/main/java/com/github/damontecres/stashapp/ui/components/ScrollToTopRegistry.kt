package com.github.damontecres.stashapp.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState

/**
 * Tracks the currently active vertically scrollable screen/grid so long-press action menus
 * can offer a contextual "Back to top" action without threading callbacks through every card.
 */
object ScrollToTopRegistry {
    private data class Entry(
        val token: Any,
        val isAtTop: () -> Boolean,
        val scrollToTop: () -> Unit,
    )

    private val lock = Any()
    private val entries = mutableListOf<Entry>()

    fun register(
        token: Any,
        isAtTop: () -> Boolean,
        scrollToTop: () -> Unit,
    ) {
        synchronized(lock) {
            entries.removeAll { it.token === token }
            entries.add(Entry(token = token, isAtTop = isAtTop, scrollToTop = scrollToTop))
        }
    }

    fun unregister(token: Any) {
        synchronized(lock) {
            entries.removeAll { it.token === token }
        }
    }

    fun activeScrollToTopAction(): (() -> Unit)? {
        val current =
            synchronized(lock) {
                entries.lastOrNull()
            } ?: return null
        return if (!current.isAtTop()) current.scrollToTop else null
    }

    internal fun clearForTest() {
        synchronized(lock) {
            entries.clear()
        }
    }
}

@Composable
fun RegisterScrollToTop(
    isAtTop: () -> Boolean,
    scrollToTop: () -> Unit,
) {
    val token = remember { Any() }
    val latestIsAtTop by rememberUpdatedState(isAtTop)
    val latestScrollToTop by rememberUpdatedState(scrollToTop)

    DisposableEffect(token) {
        ScrollToTopRegistry.register(
            token = token,
            isAtTop = { latestIsAtTop() },
            scrollToTop = { latestScrollToTop() },
        )
        onDispose {
            ScrollToTopRegistry.unregister(token)
        }
    }
}

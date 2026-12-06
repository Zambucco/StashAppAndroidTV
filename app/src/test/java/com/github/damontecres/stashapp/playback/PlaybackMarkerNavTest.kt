package com.github.damontecres.stashapp.playback

import androidx.compose.ui.input.key.Key
import com.github.damontecres.stashapp.ui.components.playback.BasicMarker
import com.github.damontecres.stashapp.ui.components.playback.digitKeyValue
import com.github.damontecres.stashapp.ui.components.playback.digitSeekTargetMs
import com.github.damontecres.stashapp.ui.components.playback.nextMarkerIndex
import com.github.damontecres.stashapp.ui.components.playback.sortMarkersByStart
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.time.Duration.Companion.seconds

class PlaybackMarkerNavTest {
    // Markers at 10s, 60s, 120s
    private val starts = listOf(10_000L, 60_000L, 120_000L)

    @Test
    fun empty_returnsNull() {
        assertNull(nextMarkerIndex(0, emptyList(), forward = true))
        assertNull(nextMarkerIndex(50_000, emptyList(), forward = false))
    }

    @Test
    fun forward_fromStart_goesToFirst() {
        assertEquals(0, nextMarkerIndex(0, starts, forward = true))
    }

    @Test
    fun forward_fromMarkerStart_goesToNext() {
        assertEquals(1, nextMarkerIndex(10_000, starts, forward = true))
        // Imprecise seek slightly before the marker still counts as at the marker
        assertEquals(1, nextMarkerIndex(9_800, starts, forward = true))
    }

    @Test
    fun forward_betweenMarkers() {
        assertEquals(2, nextMarkerIndex(70_000, starts, forward = true))
    }

    @Test
    fun forward_afterLast_returnsNull() {
        assertNull(nextMarkerIndex(120_000, starts, forward = true))
        assertNull(nextMarkerIndex(500_000, starts, forward = true))
    }

    @Test
    fun backward_beforeFirst_returnsNull() {
        assertNull(nextMarkerIndex(5_000, starts, forward = false))
    }

    @Test
    fun backward_moreThan3sPastMarker_goesToItsStart() {
        assertEquals(1, nextMarkerIndex(64_000, starts, forward = false))
        assertEquals(2, nextMarkerIndex(500_000, starts, forward = false))
    }

    @Test
    fun backward_within3s_goesToPrevious() {
        assertEquals(0, nextMarkerIndex(62_000, starts, forward = false))
        assertEquals(0, nextMarkerIndex(60_000, starts, forward = false))
        assertEquals(1, nextMarkerIndex(123_000, starts, forward = false))
    }

    @Test
    fun backward_within3sOfFirst_returnsNull() {
        assertNull(nextMarkerIndex(11_000, starts, forward = false))
    }

    @Test
    fun everyMarkerReachableForward() {
        var position = 0L
        val visited = mutableListOf<Int>()
        while (true) {
            val index = nextMarkerIndex(position, starts, forward = true) ?: break
            visited.add(index)
            position = starts[index]
        }
        assertEquals(listOf(0, 1, 2), visited)
    }

    @Test
    fun sortMarkersByStart_sortsUnorderedMarkers() {
        val markers =
            listOf(
                BasicMarker("b", "B", 60.seconds, "", null),
                BasicMarker("a", "A", 10.seconds, "", null),
            )
        assertEquals(listOf("a", "b"), sortMarkersByStart(markers).map { it.id })
    }

    @Test
    fun digitSeekTarget() {
        assertEquals(0L, digitSeekTargetMs(0, 100_000))
        assertEquals(50_000L, digitSeekTargetMs(5, 100_000))
        assertEquals(90_000L, digitSeekTargetMs(9, 100_000))
    }

    @Test
    fun digitKeyValue_mapsRowAndNumpad() {
        assertEquals(0, digitKeyValue(Key.Zero))
        assertEquals(7, digitKeyValue(Key.Seven))
        assertEquals(3, digitKeyValue(Key.NumPad3))
        assertNull(digitKeyValue(Key.ChannelUp))
    }
}

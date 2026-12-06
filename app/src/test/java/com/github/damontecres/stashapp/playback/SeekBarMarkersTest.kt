package com.github.damontecres.stashapp.playback

import com.github.damontecres.stashapp.ui.components.playback.BasicMarker
import com.github.damontecres.stashapp.ui.components.playback.MARKER_COLOR_NEUTRAL
import com.github.damontecres.stashapp.ui.components.playback.markerColor
import com.github.damontecres.stashapp.ui.components.playback.markerFractions
import com.github.damontecres.stashapp.ui.components.playback.seekStepWithSnap
import com.github.damontecres.stashapp.ui.components.playback.snapToMarker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

class SeekBarMarkersTest {
    private fun marker(
        id: String,
        start: Duration,
        end: Duration? = null,
        tag: String = "",
    ) = BasicMarker(id, "Marker $id", start, "", null, endSeconds = end, primaryTagId = tag)

    // Colours

    @Test
    fun markerColor_emptyTagIsNeutral() {
        assertEquals(MARKER_COLOR_NEUTRAL, markerColor(""))
    }

    @Test
    fun markerColor_stableForSameTag() {
        assertEquals(markerColor("42"), markerColor("42"))
        // Equal content in a different String instance gives the same colour
        assertEquals(markerColor(StringBuilder("4").append("2").toString()), markerColor("42"))
    }

    @Test
    fun markerColor_isOpaque() {
        listOf("1", "2", "abc", "999999").forEach {
            assertEquals(0xFFL, (markerColor(it) shr 24) and 0xFF)
        }
    }

    @Test
    fun markerColor_sequentialIdsDiffer() {
        val colors = (1..20).map { markerColor(it.toString()) }.toSet()
        // Hashes are mixed, so sequential numeric ids should almost always get distinct colours
        assertTrue("Expected mostly distinct colours, got ${colors.size}", colors.size >= 15)
        assertNotEquals(markerColor("12"), markerColor("13"))
    }

    // Snapping

    @Test
    fun snap_insideTolerance() {
        val m = marker("1", 10_000.milliseconds)
        val result = snapToMarker(11_000L, listOf(m))
        assertEquals(10_000L, result.positionMs)
        assertEquals(m, result.marker)
    }

    @Test
    fun snap_atToleranceBoundaryIsInclusive() {
        val m = marker("1", 10_000.milliseconds)
        assertEquals(m, snapToMarker(11_500L, listOf(m)).marker)
        assertEquals(m, snapToMarker(8_500L, listOf(m)).marker)
    }

    @Test
    fun snap_outsideTolerance() {
        val m = marker("1", 10_000.milliseconds)
        val result = snapToMarker(11_501L, listOf(m))
        assertEquals(11_501L, result.positionMs)
        assertNull(result.marker)
    }

    @Test
    fun snap_picksNearest() {
        val a = marker("a", 10_000.milliseconds)
        val b = marker("b", 11_000.milliseconds)
        assertEquals(b, snapToMarker(10_800L, listOf(a, b)).marker)
    }

    @Test
    fun snap_tieGoesToFirstInList() {
        val a = marker("a", 9_000.milliseconds)
        val b = marker("b", 11_000.milliseconds)
        val result = snapToMarker(10_000L, listOf(a, b))
        assertEquals(a, result.marker)
        assertEquals(9_000L, result.positionMs)
    }

    @Test
    fun snap_emptyList() {
        val result = snapToMarker(5_000L, emptyList())
        assertEquals(5_000L, result.positionMs)
        assertNull(result.marker)
    }

    // Directional scrub step

    @Test
    fun step_snapsForwardToMarker() {
        val m = marker("1", 31_000.milliseconds)
        // 100 s video, from 20% step to 30% (30 s); marker at 31 s is within 1.5 s
        val (progress, snapped) = seekStepWithSnap(0.2f, 0.3f, true, 100_000L, listOf(m))
        assertEquals(0.31f, progress, 0.0001f)
        assertEquals(m, snapped)
    }

    @Test
    fun step_doesNotSnapBackOntoCurrentMarker() {
        val m = marker("1", 10_000.milliseconds)
        // Small step (1 s) from the marker itself must not get stuck on it
        val (progress, snapped) = seekStepWithSnap(0.1f, 0.11f, true, 100_000L, listOf(m))
        assertEquals(0.11f, progress, 0.0001f)
        assertNull(snapped)
    }

    @Test
    fun step_backwardSnapsOnlyBehind() {
        val m = marker("1", 49_000.milliseconds)
        val (progress, snapped) = seekStepWithSnap(0.6f, 0.5f, false, 100_000L, listOf(m))
        assertEquals(0.49f, progress, 0.0001f)
        assertEquals(m, snapped)
    }

    @Test
    fun step_noMarkersOrDurationClampsOnly() {
        assertEquals(1f to null, seekStepWithSnap(0.95f, 1.05f, true, 100_000L, emptyList()))
        val m = marker("1", 0.milliseconds)
        assertEquals(0f to null, seekStepWithSnap(0.05f, -0.05f, false, 0L, listOf(m)))
    }

    // Fractions

    @Test
    fun fractions_mapStartAndEnd() {
        val fractions =
            markerFractions(
                listOf(
                    marker("1", 2_000.milliseconds, 4_000.milliseconds, "t1"),
                    marker("2", 6_000.milliseconds, null, "t2"),
                ),
                10_000L,
            )
        assertEquals(2, fractions.size)
        assertEquals(0.2f, fractions[0].start, 0.0001f)
        assertEquals(0.4f, fractions[0].end!!, 0.0001f)
        assertEquals(markerColor("t1"), fractions[0].color)
        assertEquals(0.6f, fractions[1].start, 0.0001f)
        assertNull(fractions[1].end)
        assertEquals(markerColor("t2"), fractions[1].color)
    }

    @Test
    fun fractions_clampToBar() {
        val f = markerFractions(listOf(marker("1", 9_000.milliseconds, 15_000.milliseconds)), 10_000L).single()
        assertEquals(0.9f, f.start, 0.0001f)
        assertEquals(1f, f.end!!, 0.0001f)
        val beyond = markerFractions(listOf(marker("2", 12_000.milliseconds)), 10_000L).single()
        assertEquals(1f, beyond.start, 0.0001f)
    }

    @Test
    fun fractions_invalidEndIsNull() {
        val fractions =
            markerFractions(
                listOf(
                    marker("1", 2_000.milliseconds, 1_000.milliseconds),
                    marker("2", 2_000.milliseconds, 2_000.milliseconds),
                ),
                10_000L,
            )
        assertNull(fractions[0].end)
        assertNull(fractions[1].end)
    }

    @Test
    fun fractions_unknownDurationIsEmpty() {
        val markers = listOf(marker("1", 1_000.milliseconds))
        assertTrue(markerFractions(markers, 0L).isEmpty())
        assertTrue(markerFractions(markers, -1L).isEmpty())
        assertTrue(markerFractions(emptyList(), 10_000L).isEmpty())
    }

    @Test
    fun fractions_manyMarkers() {
        val markers = List(200) { marker(it.toString(), (it * 1_000L).milliseconds, tag = (it % 7).toString()) }
        val fractions = markerFractions(markers, 200_000L)
        assertEquals(200, fractions.size)
        assertEquals(0.5f, fractions[100].start, 0.0001f)
        assertEquals(fractions[0].color, fractions[7].color)
    }
}

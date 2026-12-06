package com.github.damontecres.stashapp.playback

import com.github.damontecres.stashapp.ui.components.playback.DEFAULT_MARKER_PREVIEW_DURATION_SECONDS
import com.github.damontecres.stashapp.ui.components.playback.LoopRange
import com.github.damontecres.stashapp.ui.components.playback.formatLoopTime
import com.github.damontecres.stashapp.ui.components.playback.loopLabel
import com.github.damontecres.stashapp.ui.components.playback.loopRangeFractions
import com.github.damontecres.stashapp.ui.components.playback.loopSeekTarget
import com.github.damontecres.stashapp.ui.components.playback.markerLoopRange
import com.github.damontecres.stashapp.ui.components.playback.shouldAutoLoop
import com.github.damontecres.stashapp.ui.components.playback.trackIndexToRestore
import com.github.damontecres.stashapp.ui.components.playback.withA
import com.github.damontecres.stashapp.ui.components.playback.withB
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LoopAndStreamTest {
    // --- Marker loop end resolution ---

    @Test
    fun markerLoop_usesEndSeconds() {
        assertEquals(LoopRange(5_000L, 15_000L), markerLoopRange(5_000, 15_000, null, 60_000))
    }

    @Test
    fun markerLoop_withoutEnd_usesClientDefault20s() {
        assertEquals(20, DEFAULT_MARKER_PREVIEW_DURATION_SECONDS)
        assertEquals(LoopRange(5_000L, 25_000L), markerLoopRange(5_000, null, null, 60_000))
    }

    @Test
    fun markerLoop_withoutEnd_usesServerValue() {
        assertEquals(LoopRange(5_000L, 35_000L), markerLoopRange(5_000, null, 30, 60_000))
    }

    @Test
    fun markerLoop_ignoresNonPositiveServerValue() {
        assertEquals(LoopRange(5_000L, 25_000L), markerLoopRange(5_000, null, 0, 60_000))
    }

    @Test
    fun markerLoop_endNotAfterStart_usesDefault() {
        assertEquals(LoopRange(5_000L, 25_000L), markerLoopRange(5_000, 5_000, null, 60_000))
    }

    @Test
    fun markerLoop_clampedToDuration() {
        assertEquals(LoopRange(5_000L, 20_000L), markerLoopRange(5_000, null, 30, 20_000))
    }

    @Test
    fun markerLoop_unknownDuration_notClamped() {
        assertEquals(LoopRange(5_000L, 25_000L), markerLoopRange(5_000, null, null, 0))
    }

    // --- Auto-loop predicate ---

    @Test
    fun autoLoop_shortSingleScene() {
        assertTrue(shouldAutoLoop(false, 30.0, 60))
    }

    @Test
    fun autoLoop_neverInPlaylist() {
        assertFalse(shouldAutoLoop(true, 30.0, 60))
    }

    @Test
    fun autoLoop_offWhenZero() {
        assertFalse(shouldAutoLoop(false, 30.0, 0))
    }

    @Test
    fun autoLoop_durationEqualToMax_isFalse() {
        assertFalse(shouldAutoLoop(false, 60.0, 60))
    }

    @Test
    fun autoLoop_unknownOrZeroDuration_isFalse() {
        assertFalse(shouldAutoLoop(false, null, 60))
        assertFalse(shouldAutoLoop(false, 0.0, 60))
    }

    // --- A-B transitions ---

    @Test
    fun withA_fromOff() {
        assertEquals(LoopRange(4_000L, null), LoopRange.OFF.withA(4_000))
    }

    @Test
    fun withA_clearsEndAtOrBeforeStart() {
        assertEquals(LoopRange(5_000L, null), LoopRange(1_000L, 3_000L).withA(5_000))
        assertEquals(LoopRange(3_000L, null), LoopRange(1_000L, 3_000L).withA(3_000))
    }

    @Test
    fun withA_keepsLaterEnd() {
        assertEquals(LoopRange(2_000L, 3_000L), LoopRange(1_000L, 3_000L).withA(2_000))
    }

    @Test
    fun withA_negativeCoercedToZero() {
        assertEquals(LoopRange(0L, 2_000L), LoopRange(1_000L, 2_000L).withA(-500))
    }

    @Test
    fun withB_withoutA_startsAtZero() {
        assertEquals(LoopRange(0L, 5_000L), LoopRange.OFF.withB(5_000, 60_000))
    }

    @Test
    fun withB_clampedBeforeEndOfVideo() {
        assertEquals(LoopRange(1_000L, 14_750L), LoopRange(1_000L, null).withB(20_000, 15_000))
    }

    @Test
    fun withB_notAfterA_isInvalid() {
        assertNull(LoopRange(5_000L, null).withB(3_000, 60_000))
        assertNull(LoopRange(5_000L, null).withB(5_000, 60_000))
    }

    @Test
    fun withB_unknownDuration_notClamped() {
        assertEquals(LoopRange(5_000L, 10_000L), LoopRange(5_000L, null).withB(10_000, 0))
    }

    // --- Loop enforcement ---

    @Test
    fun loopSeekTarget_atOrPastEnd_returnsStart() {
        val range = LoopRange(1_000L, 5_000L)
        assertEquals(1_000L, loopSeekTarget(5_000, range))
        assertEquals(1_000L, loopSeekTarget(7_000, range))
    }

    @Test
    fun loopSeekTarget_insideRange_isNull() {
        assertNull(loopSeekTarget(4_999, LoopRange(1_000L, 5_000L)))
        assertNull(loopSeekTarget(500, LoopRange(1_000L, 5_000L)))
    }

    @Test
    fun loopSeekTarget_inactive_isNull() {
        assertNull(loopSeekTarget(5_000, LoopRange.OFF))
        assertNull(loopSeekTarget(5_000, LoopRange(1_000L, null)))
        assertNull(loopSeekTarget(5_000, LoopRange(1_000L, 1_000L)))
    }

    // --- Labels and seek bar pill ---

    @Test
    fun formatLoopTime_minutesAndHours() {
        assertEquals("0:00", formatLoopTime(-1_000))
        assertEquals("1:02", formatLoopTime(62_000))
        assertEquals("59:59", formatLoopTime(3_599_000))
        assertEquals("1:01:01", formatLoopTime(3_661_000))
    }

    @Test
    fun loopLabel_states() {
        assertNull(loopLabel(LoopRange.OFF))
        assertEquals("A 1:02 – B ?", loopLabel(LoopRange(62_000L, null)))
        assertEquals("A 1:02 – B 1:30", loopLabel(LoopRange(62_000L, 90_000L)))
    }

    @Test
    fun loopRangeFractions_activeOnly() {
        val fractions = loopRangeFractions(LoopRange(2_000L, 8_000L), 10_000)
        assertNotNull(fractions)
        assertEquals(0.2f, fractions!!.first, 0.0001f)
        assertEquals(0.8f, fractions.second, 0.0001f)
        assertNull(loopRangeFractions(LoopRange(2_000L, null), 10_000))
        assertNull(loopRangeFractions(LoopRange(2_000L, 8_000L), 0))
    }

    // --- Track restore after a stream switch ---

    @Test
    fun trackIndexToRestore_sameCount() {
        assertEquals(2, trackIndexToRestore(2, 3, 3))
    }

    @Test
    fun trackIndexToRestore_differentCountOrNoChoice() {
        assertNull(trackIndexToRestore(2, 3, 1))
        assertNull(trackIndexToRestore(null, 3, 3))
        assertNull(trackIndexToRestore(3, 3, 3))
    }

    // --- Current stream label mapping ---

    @Test
    fun currentStreamLabel_directIsNull() {
        assertNull(currentStreamLabel(TranscodeDecision.DirectPlay, "HLS", "HLS"))
        assertNull(currentStreamLabel(TranscodeDecision.ForcedDirectPlay, "HLS", "HLS"))
    }

    @Test
    fun currentStreamLabel_forcedTranscodeUsesItsLabel() {
        assertEquals("HLS (720p)", currentStreamLabel(TranscodeDecision.ForcedTranscode("HLS (720p)"), null, "HLS"))
    }

    @Test
    fun currentStreamLabel_autoTranscodeUsesResolvedKey() {
        assertEquals("HLS (1080p)", currentStreamLabel(TranscodeDecision.Transcode, "HLS (1080p)", "HLS"))
        assertEquals("HLS", currentStreamLabel(TranscodeDecision.Transcode, null, "HLS"))
    }

    @Test
    fun switchableStreamLabels_dropsDirectStream() {
        val streams =
            linkedMapOf(
                "Direct stream" to "u0",
                "HLS" to "u1",
                "HLS (720p)" to "u2",
                "MP4" to "u3",
            )
        assertEquals(listOf("HLS", "HLS (720p)", "MP4"), switchableStreamLabels(streams))
        assertTrue(switchableStreamLabels(emptyMap()).isEmpty())
    }

    @Test
    fun playbackModeForStreamLabel_mapsDirectAndTranscode() {
        assertEquals(PlaybackMode.ForcedDirectPlay, playbackModeForStreamLabel(null))
        assertEquals(PlaybackMode.ForcedTranscode("HLS"), playbackModeForStreamLabel("HLS"))
    }

    @Test
    fun streamRefreshAge_is3_5Hours() {
        assertEquals((3.5 * 60 * 60 * 1000).toLong(), STREAM_URL_REFRESH_AGE_MS)
    }
}

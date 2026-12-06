package com.github.damontecres.stashapp.ui.components.scene

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneOffset
import java.util.Locale

class SceneHistoryTest {
    @Test
    fun sortsNewestFirstAcrossOffsets() {
        val history =
            sceneHistoryOf(
                plays =
                    listOf(
                        "2024-01-01T10:00:00Z",
                        // 2024-03-01T08:00Z, newest despite the earlier local hour
                        "2024-03-01T10:00:00+02:00",
                        "2024-02-01T10:00:00Z",
                    ),
                os = listOf(),
            )
        assertEquals(
            listOf("2024-03-01T10:00:00+02:00", "2024-02-01T10:00:00Z", "2024-01-01T10:00:00Z"),
            history.plays,
        )
    }

    @Test
    fun dropsBlankAndKeepsUnparsableLast() {
        val history =
            sceneHistoryOf(
                plays = listOf(),
                os = listOf("bad-b", null, "2024-01-01T10:00:00Z", " ", "bad-a", "2025-01-01T10:00:00Z"),
            )
        assertEquals(
            listOf("2025-01-01T10:00:00Z", "2024-01-01T10:00:00Z", "bad-b", "bad-a"),
            history.os,
        )
    }

    @Test
    fun emptyWhenBothEmpty() {
        assertTrue(sceneHistoryOf(listOf(), listOf()).isEmpty)
        assertTrue(SceneHistory.EMPTY.isEmpty)
        assertFalse(sceneHistoryOf(listOf(), listOf("2024-01-01T10:00:00Z")).isEmpty)
    }

    @Test
    fun formatsInZoneAndLocale() {
        val formatted = formatHistoryTimestamp("2024-03-01T23:30:00-02:00", Locale.US, ZoneOffset.UTC)
        // 23:30 at -02:00 is 01:30 UTC on the next day
        assertTrue(formatted, formatted.contains("Mar 2, 2024"))
        assertTrue(formatted, formatted.contains("1:30"))
    }

    @Test
    fun formatReturnsInputWhenUnparsable() {
        assertEquals("not a date", formatHistoryTimestamp("not a date", Locale.US, ZoneOffset.UTC))
    }

    @Test
    fun formatUsesLocale() {
        val ts = "2024-03-01T10:00:00Z"
        assertNotEquals(
            formatHistoryTimestamp(ts, Locale.US, ZoneOffset.UTC),
            formatHistoryTimestamp(ts, Locale.GERMANY, ZoneOffset.UTC),
        )
    }
}

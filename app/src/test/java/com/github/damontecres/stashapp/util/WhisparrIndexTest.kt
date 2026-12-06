package com.github.damontecres.stashapp.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.nio.charset.StandardCharsets

class WhisparrIndexTest {
    @Test
    fun `WhisparrIndexParser streams array with extra fields and resolves status priority`() {
        val json =
            """
            [
              {
                "id": 1,
                "title": "Scene A",
                "overview": "Long description here...",
                "stashId": "736190C5-A9C0-4195-A903-F80CCCD02755",
                "hasFile": false,
                "monitored": true,
                "credits": [{"performer": "Alice"}],
                "images": [{"coverType": "screenshot"}]
              },
              {
                "id": 2,
                "title": "Scene B (foreignId fallback)",
                "stashId": "",
                "foreignId": "abc-123",
                "hasFile": true,
                "monitored": false
              },
              {
                "id": 3,
                "title": "Scene C (unmonitored)",
                "stashId": "unmon-99",
                "hasFile": false,
                "monitored": false
              }
            ]
            """.trimIndent()

        val stream = ByteArrayInputStream(json.toByteArray(StandardCharsets.UTF_8))
        val map = WhisparrIndexParser.parseStatusMap(stream)

        assertEquals(3, map.size)
        assertEquals(
            WhisparrSceneStatus.MONITORED,
            map["736190c5-a9c0-4195-a903-f80cccd02755"],
        )
        assertEquals(WhisparrSceneStatus.HAS_FILE, map["abc-123"])
        assertEquals(WhisparrSceneStatus.UNMONITORED, map["unmon-99"])
    }

    @Test
    fun `WhisparrStatusCache statusFor handles populated, absent, and empty maps`() {
        val populated =
            mapOf(
                "scene-mon" to WhisparrSceneStatus.MONITORED,
                "scene-file" to WhisparrSceneStatus.HAS_FILE,
                "scene-unmon" to WhisparrSceneStatus.UNMONITORED,
            )

        assertEquals(
            WhisparrSceneStatus.MONITORED,
            WhisparrStatusCache.statusFor(populated, "SCENE-MON"),
        )
        assertEquals(
            WhisparrSceneStatus.HAS_FILE,
            WhisparrStatusCache.statusFor(populated, "scene-file"),
        )
        assertEquals(
            WhisparrSceneStatus.UNMONITORED,
            WhisparrStatusCache.statusFor(populated, "scene-unmon"),
        )
        assertEquals(
            WhisparrSceneStatus.NOT_IN_WHISPARR,
            WhisparrStatusCache.statusFor(populated, "not-there"),
        )
        assertEquals(
            WhisparrSceneStatus.UNKNOWN,
            WhisparrStatusCache.statusFor(emptyMap(), "scene-mon"),
        )
    }

    @Test
    fun `WhisparrSceneStatus isInWhisparr distinguishes present vs absent states`() {
        assertTrue(WhisparrSceneStatus.MONITORED.isInWhisparr)
        assertTrue(WhisparrSceneStatus.HAS_FILE.isInWhisparr)
        assertTrue(WhisparrSceneStatus.UNMONITORED.isInWhisparr)
        assertFalse(WhisparrSceneStatus.NOT_IN_WHISPARR.isInWhisparr)
        assertFalse(WhisparrSceneStatus.UNKNOWN.isInWhisparr)
    }
}

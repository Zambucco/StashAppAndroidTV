package com.github.damontecres.stashapp.util

import org.junit.Assert
import org.junit.Test

class SubtitleGeneratorUtilsTest {
    @Test
    fun `buildGenerateSubtitlesArgs defaults to translate mode and supports transcribe`() {
        Assert.assertEquals(
            mapOf("scene_id" to "123", "mode" to SUBTITLE_GEN_MODE_TRANSLATE),
            buildGenerateSubtitlesArgs("123"),
        )
        Assert.assertEquals(
            mapOf("scene_id" to "456", "mode" to SUBTITLE_GEN_MODE_TRANSCRIBE),
            buildGenerateSubtitlesArgs("456", SUBTITLE_GEN_MODE_TRANSCRIBE),
        )
    }

    @Test
    fun `formatSubtitleJobProgress formats percentage, null progress, and clamped bounds`() {
        Assert.assertEquals(
            "Generating subtitles (42%)",
            formatSubtitleJobProgress(0.42, "Generating subtitles"),
        )
        Assert.assertEquals(
            "Running subtitleGen",
            formatSubtitleJobProgress(null, "Running subtitleGen"),
        )
        Assert.assertEquals(
            "Generating subtitles (0%)",
            formatSubtitleJobProgress(-0.2, null),
        )
        Assert.assertEquals(
            "Generating subtitles (100%)",
            formatSubtitleJobProgress(1.5, ""),
        )
    }

    @Test
    fun `tryAcquireSubtitleJob deduplicates concurrent jobs until released`() {
        val sceneId = "test-scene-999"
        releaseSubtitleJob(sceneId)
        try {
            Assert.assertTrue(tryAcquireSubtitleJob(sceneId))
            Assert.assertFalse(tryAcquireSubtitleJob(sceneId))
            releaseSubtitleJob(sceneId)
            Assert.assertTrue(tryAcquireSubtitleJob(sceneId))
        } finally {
            releaseSubtitleJob(sceneId)
        }
    }

    @Test
    fun `parseAutoSubtitlesEnabled matches server defaults and explicit values`() {
        Assert.assertTrue(parseAutoSubtitlesEnabled(null))
        Assert.assertTrue(parseAutoSubtitlesEnabled(emptyMap()))
        Assert.assertTrue(parseAutoSubtitlesEnabled(mapOf(SUBTITLE_GEN_AUTO_NEW_KEY to true)))
        Assert.assertFalse(parseAutoSubtitlesEnabled(mapOf(SUBTITLE_GEN_AUTO_NEW_KEY to false)))
        Assert.assertFalse(parseAutoSubtitlesEnabled(mapOf(SUBTITLE_GEN_AUTO_NEW_KEY to "false")))
        Assert.assertFalse(parseAutoSubtitlesEnabled(mapOf(SUBTITLE_GEN_AUTO_NEW_KEY to "0")))
        Assert.assertFalse(parseAutoSubtitlesEnabled(mapOf(SUBTITLE_GEN_AUTO_NEW_KEY to "off")))
        Assert.assertTrue(parseAutoSubtitlesEnabled(mapOf(SUBTITLE_GEN_AUTO_NEW_KEY to "true")))
    }

    @Test
    fun `buildAutoSubtitlesPluginSettings preserves existing keys while updating toggle`() {
        val existing =
            mapOf<String, Any?>(
                "whisper_url" to "http://192.168.1.172:9091",
                "model" to "small",
                SUBTITLE_GEN_AUTO_NEW_PATH_KEY to "/data/videos/(NEW)",
                SUBTITLE_GEN_AUTO_NEW_KEY to true,
            )
        val updated = buildAutoSubtitlesPluginSettings(existing, enabled = false)
        Assert.assertEquals("http://192.168.1.172:9091", updated["whisper_url"])
        Assert.assertEquals("small", updated["model"])
        Assert.assertEquals("/data/videos/(NEW)", updated[SUBTITLE_GEN_AUTO_NEW_PATH_KEY])
        Assert.assertEquals(false, updated[SUBTITLE_GEN_AUTO_NEW_KEY])
    }

    @Test
    fun `extractAutoSubtitlesPath returns configured path or default`() {
        Assert.assertEquals(SUBTITLE_GEN_DEFAULT_NEW_PATH, extractAutoSubtitlesPath(null))
        Assert.assertEquals(SUBTITLE_GEN_DEFAULT_NEW_PATH, extractAutoSubtitlesPath(mapOf(SUBTITLE_GEN_AUTO_NEW_PATH_KEY to "  ")))
        Assert.assertEquals(
            "/data/videos/Inbox",
            extractAutoSubtitlesPath(mapOf(SUBTITLE_GEN_AUTO_NEW_PATH_KEY to " /data/videos/Inbox ")),
        )
    }
}

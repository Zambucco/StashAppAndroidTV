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
}

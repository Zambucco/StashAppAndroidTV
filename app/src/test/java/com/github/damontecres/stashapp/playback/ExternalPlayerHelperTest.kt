package com.github.damontecres.stashapp.playback

import com.github.damontecres.stashapp.data.Scene
import com.github.damontecres.stashapp.proto.StreamChoice
import org.junit.Assert
import org.junit.Test

class ExternalPlayerHelperTest {
    @Test
    fun `is4KOrHigher detects standard, portrait, ultrawide, and 8K above threshold`() {
        Assert.assertTrue(ExternalPlayerRouting.is4KOrHigher(3840, 2160))
        Assert.assertTrue(ExternalPlayerRouting.is4KOrHigher(4096, 2160))
        Assert.assertTrue(ExternalPlayerRouting.is4KOrHigher(3840, 1600))
        Assert.assertTrue(ExternalPlayerRouting.is4KOrHigher(2160, 3840))
        Assert.assertTrue(ExternalPlayerRouting.is4KOrHigher(7680, 4320))
        Assert.assertTrue(ExternalPlayerRouting.is4KOrHigher(null, 2160))
        Assert.assertTrue(ExternalPlayerRouting.is4KOrHigher(3840, null))

        Assert.assertFalse(ExternalPlayerRouting.is4KOrHigher(2560, 1440))
        Assert.assertFalse(ExternalPlayerRouting.is4KOrHigher(1920, 1080))
        Assert.assertFalse(ExternalPlayerRouting.is4KOrHigher(1280, 720))
        Assert.assertFalse(ExternalPlayerRouting.is4KOrHigher(null, null))
    }

    @Test
    fun `shouldUseExternalPlayer handles all routing modes`() {
        Assert.assertFalse(ExternalPlayerRouting.shouldUseExternalPlayer(ExternalPlayerMode.OFF, 3840, 2160))
        Assert.assertFalse(ExternalPlayerRouting.shouldUseExternalPlayer(ExternalPlayerMode.OFF, 1920, 1080))

        Assert.assertTrue(ExternalPlayerRouting.shouldUseExternalPlayer(ExternalPlayerMode.FOUR_K_ONLY, 3840, 2160))
        Assert.assertFalse(ExternalPlayerRouting.shouldUseExternalPlayer(ExternalPlayerMode.FOUR_K_ONLY, 1920, 1080))
        Assert.assertFalse(ExternalPlayerRouting.shouldUseExternalPlayer(ExternalPlayerMode.FOUR_K_ONLY, null, null))

        Assert.assertTrue(ExternalPlayerRouting.shouldUseExternalPlayer(ExternalPlayerMode.ALWAYS, 3840, 2160))
        Assert.assertTrue(ExternalPlayerRouting.shouldUseExternalPlayer(ExternalPlayerMode.ALWAYS, 1920, 1080))
        Assert.assertTrue(ExternalPlayerRouting.shouldUseExternalPlayer(ExternalPlayerMode.ALWAYS, null, null))
    }

    @Test
    fun `buildExternalStreamUrl appends apikey cleanly and resolves relative paths`() {
        Assert.assertEquals(
            "http://192.168.1.172:9999/scene/42/stream?apikey=secret123",
            ExternalPlayerRouting.buildExternalStreamUrl(
                rawUrl = "http://192.168.1.172:9999/scene/42/stream",
                serverUrl = "http://192.168.1.172:9999/graphql",
                apiKey = "secret123",
            ),
        )

        Assert.assertEquals(
            "http://192.168.1.172:9999/scene/42/stream?foo=bar&apikey=secret123",
            ExternalPlayerRouting.buildExternalStreamUrl(
                rawUrl = "http://192.168.1.172:9999/scene/42/stream?foo=bar",
                serverUrl = "http://192.168.1.172:9999/graphql",
                apiKey = "secret123",
            ),
        )

        Assert.assertEquals(
            "http://192.168.1.172:9999/scene/42/stream?ApiKey=already",
            ExternalPlayerRouting.buildExternalStreamUrl(
                rawUrl = "http://192.168.1.172:9999/scene/42/stream?ApiKey=already",
                serverUrl = "http://192.168.1.172:9999/graphql",
                apiKey = "secret123",
            ),
        )

        Assert.assertEquals(
            "http://192.168.1.172:9999/scene/42/stream?apikey=secret123",
            ExternalPlayerRouting.buildExternalStreamUrl(
                rawUrl = "/scene/42/stream",
                serverUrl = "http://192.168.1.172:9999/graphql",
                apiKey = "secret123",
            ),
        )

        Assert.assertEquals(
            "http://192.168.1.172:9999/scene/42/stream",
            ExternalPlayerRouting.buildExternalStreamUrl(
                rawUrl = "http://192.168.1.172:9999/scene/42/stream",
                serverUrl = "http://192.168.1.172:9999/graphql",
                apiKey = "   ",
            ),
        )
    }

    @Test
    fun `prioritizePlayers puts Just Player first, excludes stubs and self, and deduplicates`() {
        val input =
            listOf(
                InstalledVideoPlayer("com.android.tv.frameworkpackagestubs", "Stub", "Media Stub"),
                InstalledVideoPlayer("com.github.damontecres.stashapp.debug", "Self", "Stashoid"),
                InstalledVideoPlayer("com.cxinventor.file.explorer", "CxVideo", "Cx File Explorer"),
                InstalledVideoPlayer("org.videolan.vlc", "VlcMain", "VLC"),
                InstalledVideoPlayer("com.brouken.player", "PlayerActivity", "Just Player"),
                InstalledVideoPlayer("com.brouken.player", "OtherActivity", "Just Player Duplicate"),
                InstalledVideoPlayer("com.alpha.player", "AlphaAct", "Alpha Player"),
            )

        val prioritized =
            ExternalPlayerRouting.prioritizePlayers(
                players = input,
                selfPackage = "com.github.damontecres.stashapp.debug",
            )

        Assert.assertEquals(
            listOf(
                "com.brouken.player",
                "org.videolan.vlc",
                "com.alpha.player",
                "com.cxinventor.file.explorer",
            ),
            prioritized.map { it.packageName },
        )
    }

    @Test
    fun `parseResumeResult handles Int, Long, completion, negative, and null values`() {
        Assert.assertEquals(
            ExternalPlaybackResult(resumePositionMs = 45000L, completed = false),
            ExternalPlayerRouting.parseResumeResult(45000, null),
        )
        Assert.assertEquals(
            ExternalPlaybackResult(resumePositionMs = 123456L, completed = false),
            ExternalPlayerRouting.parseResumeResult(123456L, "user"),
        )
        Assert.assertEquals(
            ExternalPlaybackResult(resumePositionMs = 0L, completed = true),
            ExternalPlayerRouting.parseResumeResult(99999, "playback_completion"),
        )
        Assert.assertEquals(
            ExternalPlaybackResult(resumePositionMs = null, completed = false),
            ExternalPlayerRouting.parseResumeResult(-1, null),
        )
        Assert.assertEquals(
            ExternalPlaybackResult(resumePositionMs = null, completed = false),
            ExternalPlayerRouting.parseResumeResult(null, null),
        )
    }

    @Test
    fun `resolveExternalStream selects Direct Stream when supported and 1080p HLS when 4K exceeds hardware decoder`() {
        val scene4k =
            Scene(
                id = "100",
                title = "New Talent Giana Sue",
                subtitle = null,
                streamUrl = "http://stash/scene/100/stream",
                screenshotUrl = null,
                streams =
                    linkedMapOf(
                        "direct stream" to "http://stash/scene/100/stream",
                        "hls 4k (2160p)" to "http://stash/scene/100/stream.m3u8?res=2160",
                        "hls full hd (1080p)" to "http://stash/scene/100/stream.m3u8?res=1080",
                        "hls hd (720p)" to "http://stash/scene/100/stream.m3u8?res=720",
                    ),
                spriteUrl = null,
                vttUrl = null,
                duration = 374.0,
                resumeTime = null,
                videoCodec = "h264",
                videoWidth = 3840,
                videoHeight = 2160,
                audioCodec = "aac",
                format = "mp4",
                oCounter = 0,
                captionUrl = null,
                captions = emptyList(),
                frameRate = 59.94,
                bitRate = 42_233_573,
            )

        val directDecision =
            StreamDecision(
                sceneId = "100",
                transcodeDecision = TranscodeDecision.DirectPlay,
                streamChoice = StreamChoice.HLS,
                videoSupported = true,
                audioSupported = true,
                containerSupported = true,
            )
        val directResult =
            ExternalPlayerRouting.resolveExternalStream(
                scene = scene4k,
                decision = directDecision,
                preferredStreamChoice = StreamChoice.HLS,
            )
        Assert.assertEquals("http://stash/scene/100/stream", directResult?.url)
        Assert.assertFalse(directResult?.isTranscoded ?: true)

        val transcodeDecision =
            StreamDecision(
                sceneId = "100",
                transcodeDecision = TranscodeDecision.Transcode,
                streamChoice = StreamChoice.HLS,
                videoSupported = false,
                audioSupported = true,
                containerSupported = true,
            )
        val transcodeResult =
            ExternalPlayerRouting.resolveExternalStream(
                scene = scene4k,
                decision = transcodeDecision,
                preferredStreamChoice = StreamChoice.HLS,
                targetPackage = ExternalPlayerRouting.JUST_PLAYER_PACKAGE,
            )
        Assert.assertEquals("http://stash/scene/100/stream.m3u8?res=1080", transcodeResult?.url)
        Assert.assertTrue(transcodeResult?.isTranscoded ?: false)
        Assert.assertEquals("hls full hd (1080p)", transcodeResult?.label)

        val vlcDirectResult =
            ExternalPlayerRouting.resolveExternalStream(
                scene = scene4k,
                decision = transcodeDecision,
                preferredStreamChoice = StreamChoice.HLS,
                targetPackage = ExternalPlayerRouting.VLC_PACKAGE,
            )
        Assert.assertEquals("http://stash/scene/100/stream", vlcDirectResult?.url)
        Assert.assertFalse(vlcDirectResult?.isTranscoded ?: true)
    }

    @Test
    fun `parseResumeResult handles VLC extra_position and extra_duration`() {
        Assert.assertEquals(
            ExternalPlaybackResult(resumePositionMs = 95_000L, completed = false),
            ExternalPlayerRouting.parseResumeResult(
                positionValue = null,
                endBy = null,
                extraPositionValue = 95_000L,
                extraDurationValue = 300_000L,
            ),
        )
        Assert.assertEquals(
            ExternalPlaybackResult(resumePositionMs = 0L, completed = true),
            ExternalPlayerRouting.parseResumeResult(
                positionValue = null,
                endBy = null,
                extraPositionValue = 295_000L,
                extraDurationValue = 300_000L,
            ),
        )
    }

    @Test
    fun `parseResumeResult handles VLC EOF sentinel, Just Player duration, short clips, and zero start`() {
        // VLC EOF with RESULT_OK and duration
        Assert.assertEquals(
            ExternalPlaybackResult(resumePositionMs = 0L, completed = true),
            ExternalPlayerRouting.parseResumeResult(
                positionValue = null,
                endBy = null,
                extraPositionValue = -1L,
                extraDurationValue = 300_000L,
                isResultOk = true,
            ),
        )
        // VLC EOF with RESULT_OK even without extra_duration
        Assert.assertEquals(
            ExternalPlaybackResult(resumePositionMs = 0L, completed = true),
            ExternalPlayerRouting.parseResumeResult(
                positionValue = null,
                endBy = null,
                extraPositionValue = -1L,
                extraDurationValue = null,
                isResultOk = true,
            ),
        )
        // Just Player duration extra near end
        Assert.assertEquals(
            ExternalPlaybackResult(resumePositionMs = 0L, completed = true),
            ExternalPlayerRouting.parseResumeResult(
                positionValue = 295_000,
                endBy = "user",
                durationValue = 300_000,
            ),
        )
        // Short clip >= 95% completion using sceneDurationMs fallback
        Assert.assertEquals(
            ExternalPlaybackResult(resumePositionMs = 0L, completed = true),
            ExternalPlayerRouting.parseResumeResult(
                positionValue = 19_200,
                endBy = null,
                sceneDurationMs = 20_000L,
            ),
        )
        // Immediate exit at 0L is NOT completed
        Assert.assertEquals(
            ExternalPlaybackResult(resumePositionMs = 0L, completed = false),
            ExternalPlayerRouting.parseResumeResult(
                positionValue = 0L,
                endBy = null,
                sceneDurationMs = 300_000L,
            ),
        )
        // Case-insensitive playback_completion
        Assert.assertEquals(
            ExternalPlaybackResult(resumePositionMs = 0L, completed = true),
            ExternalPlayerRouting.parseResumeResult(
                positionValue = 1_000L,
                endBy = "PLAYBACK_COMPLETION",
            ),
        )
    }

    @Test
    fun `fromPrefValue defaults to OFF so built-in native player is used by default`() {
        Assert.assertEquals(ExternalPlayerMode.OFF, ExternalPlayerMode.fromPrefValue(null))
        Assert.assertEquals(ExternalPlayerMode.OFF, ExternalPlayerMode.fromPrefValue(""))
        Assert.assertEquals(ExternalPlayerMode.OFF, ExternalPlayerMode.fromPrefValue("unknown"))
        Assert.assertEquals(ExternalPlayerMode.FOUR_K_ONLY, ExternalPlayerMode.fromPrefValue("4k_only"))
        Assert.assertEquals(ExternalPlayerMode.ALWAYS, ExternalPlayerMode.fromPrefValue("always"))
    }
}

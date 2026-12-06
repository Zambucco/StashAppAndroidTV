package com.github.damontecres.stashapp

import com.github.damontecres.stashapp.playback.CodecSupport
import com.github.damontecres.stashapp.playback.TranscodeDecision
import com.github.damontecres.stashapp.playback.VideoDecoderCapability
import com.github.damontecres.stashapp.playback.resolveTranscodeStreamKey
import com.github.damontecres.stashapp.playback.shouldFallbackFromSoftwareDecoder
import com.github.damontecres.stashapp.proto.Resolution
import org.junit.Assert
import org.junit.Test

class CodecSupportTest {
    private val homaticsLikeSupport =
        CodecSupport(
            videoCodecs = setOf("h264", "hevc", "av1", "vp9"),
            audioCodecs = setOf("aac", "ac3", "eac3"),
            containers = setOf("mp4", "matroska,webm"),
            videoCapabilities =
                mapOf(
                    "hevc" to
                        listOf(
                            VideoDecoderCapability(
                                codecName = "OMX.amlogic.hevc.decoder.awesome",
                                isHardwareAccelerated = true,
                                maxWidth = 3840,
                                maxHeight = 2160,
                                maxBitrate = 80_000_000,
                                supportsResolution = { w, h -> w <= 3840 && h <= 2160 },
                                supportsSizeAndRate = { w, h, fps ->
                                    w <= 3840 && h <= 2160 && fps <= 60.0
                                },
                            ),
                        ),
                    "av1" to
                        listOf(
                            VideoDecoderCapability(
                                codecName = "c2.amlogic.av1.decoder",
                                isHardwareAccelerated = true,
                                maxWidth = 3840,
                                maxHeight = 2160,
                                maxBitrate = 60_000_000,
                                supportsResolution = { w, h -> w <= 3840 && h <= 2160 },
                                supportsSizeAndRate = { w, h, fps ->
                                    w <= 3840 && h <= 2160 && fps <= 60.0
                                },
                            ),
                        ),
                    "h264" to
                        listOf(
                            VideoDecoderCapability(
                                codecName = "OMX.amlogic.avc.decoder.awesome",
                                isHardwareAccelerated = true,
                                maxWidth = 3840,
                                maxHeight = 2160,
                                maxBitrate = 60_000_000,
                                supportsResolution = { w, h -> w <= 3840 && h <= 2160 },
                                supportsSizeAndRate = { w, h, fps ->
                                    if (w > 1920 || h > 1080) {
                                        fps <= 30.0
                                    } else {
                                        fps <= 60.0
                                    }
                                },
                            ),
                        ),
                ),
        )

    private val chromecastSoftwareAv1Support =
        CodecSupport(
            videoCodecs = setOf("h264", "hevc", "av1"),
            audioCodecs = setOf("aac"),
            containers = setOf("mp4"),
            videoCapabilities =
                mapOf(
                    "av1" to
                        listOf(
                            VideoDecoderCapability(
                                codecName = "c2.android.av1.decoder",
                                isHardwareAccelerated = false,
                                maxWidth = 1920,
                                maxHeight = 1080,
                                maxBitrate = 20_000_000,
                                supportsResolution = { w, h -> w <= 1920 && h <= 1080 },
                                supportsSizeAndRate = { w, h, fps ->
                                    w <= 1920 && h <= 1080 && fps <= 30.0
                                },
                            ),
                        ),
                ),
        )

    @Test
    fun `hardware 4K 60fps HEVC and AV1 direct play accepted`() {
        Assert.assertTrue(
            homaticsLikeSupport.isVideoSupported("hevc", 3840, 2160, 59.94, 45_000_000),
        )
        Assert.assertTrue(
            homaticsLikeSupport.isVideoSupported("av1", 3840, 2160, 60.0, 30_000_000),
        )
    }

    @Test
    fun `hardware 4K 30fps H264 rejects 4K 60fps H264`() {
        Assert.assertTrue(
            homaticsLikeSupport.isVideoSupported("h264", 3840, 2160, 30.0, 40_000_000),
        )
        Assert.assertFalse(
            homaticsLikeSupport.isVideoSupported("h264", 3840, 2160, 60.0, 40_000_000),
        )
    }

    @Test
    fun `software-only AV1 rejects 4K and 1080p60 while allowing 1080p30`() {
        Assert.assertFalse(
            chromecastSoftwareAv1Support.isVideoSupported("av1", 3840, 2160, 24.0, 15_000_000),
        )
        Assert.assertFalse(
            chromecastSoftwareAv1Support.isVideoSupported("av1", 1920, 1080, 60.0, 10_000_000),
        )
        Assert.assertTrue(
            chromecastSoftwareAv1Support.isVideoSupported("av1", 1920, 1080, 29.97, 8_000_000),
        )
    }

    @Test
    fun `portrait 4K accepted by landscape 4K hardware decoder`() {
        Assert.assertTrue(
            homaticsLikeSupport.isVideoSupported("hevc", 2160, 3840, 30.0, 25_000_000),
        )
    }

    @Test
    fun `bitrate exceeding decoder maxBitrate with headroom is rejected`() {
        Assert.assertFalse(
            homaticsLikeSupport.isVideoSupported("hevc", 3840, 2160, 30.0, 120_000_000),
        )
    }

    @Test
    fun `forced direct play video codec overrides capability rejection`() {
        val forced =
            chromecastSoftwareAv1Support.copy(
                forcedVideoCodecs = setOf("av1"),
            )
        Assert.assertTrue(
            forced.isVideoSupported("av1", 3840, 2160, 60.0, 50_000_000),
        )
    }

    @Test
    fun `normalizeVideoCodec maps common codec aliases`() {
        Assert.assertEquals("hevc", CodecSupport.normalizeVideoCodec("h265"))
        Assert.assertEquals("hevc", CodecSupport.normalizeVideoCodec("hev1"))
        Assert.assertEquals("hevc", CodecSupport.normalizeVideoCodec("HVC1"))
        Assert.assertEquals("h264", CodecSupport.normalizeVideoCodec("avc1"))
        Assert.assertEquals("av1", CodecSupport.normalizeVideoCodec("av01"))
    }

    @Test
    fun `resolveTranscodeStreamKey handles exact, 1080p downgrade, fallback, and empty`() {
        val streams =
            linkedMapOf(
                "direct stream" to "http://stash/direct",
                "mp4" to "http://stash/mp4",
                "hls" to "http://stash/hls",
                "hls 4k (2160p)" to "http://stash/hls2160",
                "hls full hd (1080p)" to "http://stash/hls1080",
                "hls hd (720p)" to "http://stash/hls720",
            )

        Assert.assertEquals("hls", resolveTranscodeStreamKey(streams, "HLS"))
        Assert.assertEquals(
            "hls full hd (1080p)",
            resolveTranscodeStreamKey(streams, "HLS", Resolution.RES_1080P),
        )
        Assert.assertEquals(
            "hls",
            resolveTranscodeStreamKey(streams, "Disabled"),
        )
        Assert.assertEquals(
            "hls",
            resolveTranscodeStreamKey(streams, "DASH"),
        )
        Assert.assertNull(
            resolveTranscodeStreamKey(mapOf("direct stream" to "http://stash/direct"), "HLS"),
        )
    }

    @Test
    fun `H264 Level 5_1 hardware decoder rejects 4K 60fps while allowing 4K 30fps and 1080p 60fps`() {
        val level51H264Only =
            CodecSupport(
                videoCodecs = setOf("h264"),
                audioCodecs = setOf("aac"),
                containers = setOf("mp4"),
                videoCapabilities =
                    mapOf(
                        "h264" to
                            listOf(
                                VideoDecoderCapability(
                                    codecName = "c2.amlogic.avc.decoder",
                                    isHardwareAccelerated = true,
                                    maxWidth = 3840,
                                    maxHeight = 2160,
                                    maxBitrate = 80_000_000,
                                    supportsResolution = { w, h -> w <= 3840 && h <= 2160 },
                                    supportsSizeAndRate = null,
                                    maxLevel = CodecSupport.AVC_LEVEL_51,
                                ),
                            ),
                    ),
            )

        Assert.assertFalse(level51H264Only.isVideoSupported("h264", 3840, 2160, 59.94, 42_000_000))
        Assert.assertTrue(level51H264Only.isVideoSupported("h264", 3840, 2160, 30.0, 42_000_000))
        Assert.assertTrue(level51H264Only.isVideoSupported("h264", 1920, 1080, 59.94, 42_000_000))
    }

    @Test
    fun `shouldFallbackFromSoftwareDecoder triggers only for UHD DirectPlay on software decoders`() {
        Assert.assertTrue(
            shouldFallbackFromSoftwareDecoder("c2.android.avc.decoder", 3840, 2160, TranscodeDecision.DirectPlay),
        )
        Assert.assertTrue(
            shouldFallbackFromSoftwareDecoder("c2.android.hevc.decoder", 2160, 3840, TranscodeDecision.DirectPlay),
        )
        Assert.assertTrue(
            shouldFallbackFromSoftwareDecoder("OMX.google.h264.decoder", 3840, 2160, TranscodeDecision.DirectPlay),
        )

        Assert.assertFalse(
            shouldFallbackFromSoftwareDecoder("c2.amlogic.hevc.decoder", 3840, 2160, TranscodeDecision.DirectPlay),
        )
        Assert.assertFalse(
            shouldFallbackFromSoftwareDecoder("c2.android.avc.decoder", 1920, 1080, TranscodeDecision.DirectPlay),
        )
        Assert.assertFalse(
            shouldFallbackFromSoftwareDecoder("c2.android.avc.decoder", 3840, 2160, TranscodeDecision.ForcedDirectPlay),
        )
        Assert.assertFalse(
            shouldFallbackFromSoftwareDecoder("c2.android.avc.decoder", 3840, 2160, TranscodeDecision.Transcode),
        )
        Assert.assertFalse(
            shouldFallbackFromSoftwareDecoder(null, 3840, 2160, TranscodeDecision.DirectPlay),
        )
    }
}

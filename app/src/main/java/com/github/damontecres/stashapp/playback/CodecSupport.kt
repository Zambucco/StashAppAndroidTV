package com.github.damontecres.stashapp.playback

import android.content.Context
import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.media.MediaFormat
import android.os.Build
import android.util.Log
import androidx.preference.PreferenceManager
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.proto.PlaybackPreferences

data class VideoDecoderCapability(
    val codecName: String,
    val isHardwareAccelerated: Boolean,
    val maxWidth: Int,
    val maxHeight: Int,
    val maxBitrate: Int? = null,
    val supportsResolution: ((Int, Int) -> Boolean)? = null,
    val supportsSizeAndRate: ((Int, Int, Double) -> Boolean)? = null,
    val supportedProfiles: Set<Int> = emptySet(),
    val maxLevel: Int = 0,
) {
    fun supports(
        width: Int?,
        height: Int?,
        frameRate: Double?,
        bitRate: Int?,
        normalizedCodec: String? = null,
    ): Boolean {
        if (bitRate != null && bitRate > 0 && maxBitrate != null && maxBitrate > 0) {
            // Allow 15% headroom above reported peak bitrate
            if (bitRate > (maxBitrate * 1.15).toLong()) {
                return false
            }
        }
        if (normalizedCodec == "h264" && maxLevel > 0 && CodecSupport.requiresAvcLevel52(width, height, frameRate)) {
            if (maxLevel < CodecSupport.AVC_LEVEL_52) {
                return false
            }
        }
        if (width != null && width > 0 && height != null && height > 0) {
            val sizeSupported =
                supportsResolution?.let { checkFn ->
                    checkFn(width, height) || checkFn(height, width)
                } ?: (
                    (width <= maxWidth && height <= maxHeight) ||
                        (height <= maxWidth && width <= maxHeight)
                )
            if (!sizeSupported) {
                return false
            }

            if (frameRate != null && frameRate > 0.0 && supportsSizeAndRate != null) {
                // 2% rounding tolerance (e.g. 59.94 vs 60.0)
                val adjustedFps = (frameRate * 0.98).coerceAtLeast(1.0)
                val rateSupported =
                    supportsSizeAndRate.invoke(width, height, adjustedFps) ||
                        supportsSizeAndRate.invoke(height, width, adjustedFps)
                if (!rateSupported) {
                    return false
                }
            }
        }
        return true
    }
}

/**
 * List the supported video and audio codecs
 */
data class CodecSupport(
    val videoCodecs: Set<String>,
    val audioCodecs: Set<String>,
    val containers: Set<String>,
    val videoCapabilities: Map<String, List<VideoDecoderCapability>> = emptyMap(),
    val forcedVideoCodecs: Set<String> = emptySet(),
) {
    fun isVideoSupported(videoCodec: String?): Boolean {
        val normalized = normalizeVideoCodec(videoCodec) ?: return false
        return videoCodecs.contains(normalized)
    }

    fun isVideoSupported(
        videoCodec: String?,
        width: Int?,
        height: Int?,
        frameRate: Double? = null,
        bitRate: Int? = null,
    ): Boolean {
        val normalized = normalizeVideoCodec(videoCodec) ?: return false
        if (normalized in forcedVideoCodecs) {
            return true
        }
        val decoders = videoCapabilities[normalized]
        if (decoders.isNullOrEmpty()) {
            return videoCodecs.contains(normalized)
        }

        val hardwareDecoders = decoders.filter { it.isHardwareAccelerated }
        if (hardwareDecoders.any { it.supports(width, height, frameRate, bitRate, normalized) }) {
            return true
        }

        val isUhd = width != null && height != null && maxOf(width, height) > 1920
        if (isUhd) {
            Log.d(
                TAG,
                "Rejecting UHD DirectPlay for codec=$normalized (${width}x$height @ $frameRate fps, bitrate=$bitRate): no hardware decoder supports it",
            )
            return false
        }

        // For <=1080p, allow software decoder only up to ~30fps
        val swFpsOk = frameRate == null || frameRate <= 30.5
        val swSupported =
            swFpsOk &&
                decoders.any {
                    !it.isHardwareAccelerated && it.supports(width, height, frameRate, bitRate, normalized)
                }
        if (!swSupported) {
            Log.d(
                TAG,
                "Rejecting DirectPlay for codec=$normalized (${width}x$height @ $frameRate fps, bitrate=$bitRate)",
            )
        }
        return swSupported
    }

    fun isAudioSupported(audioCodec: String?): Boolean = audioCodec.isNullOrBlank() || audioCodecs.contains(audioCodec)

    fun isContainerFormatSupported(format: String?): Boolean = containers.contains(format)

    companion object {
        private const val TAG = "CodecSupport"
        const val AVC_LEVEL_51 = 0x10000
        const val AVC_LEVEL_52 = 0x20000
        private const val AVC_LEVEL_51_MAX_MB_PER_SEC = 983_040.0

        fun requiresAvcLevel52(
            width: Int?,
            height: Int?,
            frameRate: Double?,
        ): Boolean {
            if (width == null || height == null || width <= 0 || height <= 0 || frameRate == null || frameRate <= 0.0) {
                return false
            }
            val mbWidth = (width + 15) / 16
            val mbHeight = (height + 15) / 16
            val mbPerSec = mbWidth.toDouble() * mbHeight.toDouble() * frameRate
            return mbPerSec > AVC_LEVEL_51_MAX_MB_PER_SEC * 1.03
        }

        private val softwareCodecPrefixes =
            listOf(
                "omx.google.",
                "c2.android.",
                "c2.google.",
                "omx.ffmpeg.",
                "omx.sec.avc.sw.",
                "omx.sec.hevc.sw.",
            )

        fun normalizeVideoCodec(videoCodec: String?): String? {
            val cleaned = videoCodec?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: return null
            return when (cleaned) {
                "h265", "hev1", "hvc1" -> "hevc"
                "avc", "avc1" -> "h264"
                "av01" -> "av1"
                else -> cleaned
            }
        }

        fun isSoftwareCodecName(name: String): Boolean {
            val lower = name.lowercase()
            return softwareCodecPrefixes.any { lower.startsWith(it) }
        }

        private fun isHardwareDecoder(codecInfo: MediaCodecInfo): Boolean =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                codecInfo.isHardwareAccelerated && !codecInfo.isSoftwareOnly
            } else {
                !isSoftwareCodecName(codecInfo.name)
            }

        private val videoCodecMapping =
            buildMap {
                put(MediaFormat.MIMETYPE_VIDEO_MPEG2, "mpeg2video")
                put(MediaFormat.MIMETYPE_VIDEO_MPEG4, "mpeg4")
                put(MediaFormat.MIMETYPE_VIDEO_H263, "h263")
                put(MediaFormat.MIMETYPE_VIDEO_AVC, "h264")
                put(MediaFormat.MIMETYPE_VIDEO_HEVC, "hevc")
                put(MediaFormat.MIMETYPE_VIDEO_VP8, "vp8")
                put(MediaFormat.MIMETYPE_VIDEO_VP9, "vp9")
                put("video/wvc1", "vc1")
                put("video/x-ms-wmv", "vc1")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaFormat.MIMETYPE_VIDEO_AV1, "av1")
                }
            }.toMap()

        private val audioCodecMapping =
            buildMap {
                put(MediaFormat.MIMETYPE_AUDIO_AAC, "aac")
                put(MediaFormat.MIMETYPE_AUDIO_AC3, "ac3")
                put(MediaFormat.MIMETYPE_AUDIO_EAC3, "eac3")
                put(MediaFormat.MIMETYPE_AUDIO_MPEG, "mp3")
                put(MediaFormat.MIMETYPE_AUDIO_FLAC, "flac")
                put(MediaFormat.MIMETYPE_AUDIO_OPUS, "opus")
                put(MediaFormat.MIMETYPE_AUDIO_VORBIS, "vorbis")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaFormat.MIMETYPE_AUDIO_AC4, "ac4")
                }
            }.toMap()

        fun getSupportedCodecs(prefs: PlaybackPreferences): CodecSupport {
            val videoCodecs = prefs.directPlayVideoList.toMutableSet()
            val audioCodecs = prefs.directPlayAudioList.toMutableSet()
            val containers = prefs.directPlayFormatList.toMutableSet()
            return getSupportedCodecs(videoCodecs, audioCodecs, containers)
        }

        fun getSupportedCodecs(context: Context): CodecSupport {
            val manager = PreferenceManager.getDefaultSharedPreferences(context)

            // Some codecs aren't listed in MediaCodecList, but should be direct played anyway
            // The user can override this in settings
            val videoCodecs = mutableSetOf<String>()
            videoCodecs.addAll(
                manager.getStringSet(
                    context.getString(R.string.pref_key_default_forced_direct_video),
                    setOf(*context.resources.getStringArray(R.array.default_force_video_codecs)),
                )!!,
            )
            val audioCodecs = mutableSetOf<String>()
            audioCodecs.addAll(
                manager.getStringSet(
                    context.getString(R.string.pref_key_default_forced_direct_audio),
                    setOf(*context.resources.getStringArray(R.array.default_force_audio_codecs)),
                )!!,
            )
            val containers =
                manager.getStringSet(
                    context.getString(R.string.pref_key_default_forced_direct_containers),
                    setOf(*context.resources.getStringArray(R.array.default_force_container_formats)),
                )!!
            return getSupportedCodecs(videoCodecs, audioCodecs, containers)
        }

        private fun getSupportedCodecs(
            videoCodecs: MutableSet<String>,
            audioCodecs: MutableSet<String>,
            containers: MutableSet<String>,
        ): CodecSupport {
            val forcedVideoCodecs = videoCodecs.mapNotNull { normalizeVideoCodec(it) }.toSet()
            val videoCapabilities = mutableMapOf<String, MutableList<VideoDecoderCapability>>()
            Log.v(
                TAG,
                "Default forced direct: video=$videoCodecs, audio=$audioCodecs, containers=$containers",
            )

            val androidCodecs = MediaCodecList(MediaCodecList.REGULAR_CODECS)
            for (codecInfo in androidCodecs.codecInfos) {
                if (!codecInfo.isEncoder) {
                    val isHardware = isHardwareDecoder(codecInfo)
                    for (type in codecInfo.supportedTypes) {
                        val video = videoCodecMapping[type]
                        if (video != null) {
                            videoCodecs.add(video)
                            try {
                                val caps = codecInfo.getCapabilitiesForType(type)
                                val videoCaps = caps.videoCapabilities
                                if (videoCaps != null) {
                                    val supportedWidths = videoCaps.supportedWidths
                                    val supportedHeights = videoCaps.supportedHeights
                                    val bitrateRange = videoCaps.bitrateRange
                                    val profiles =
                                        caps.profileLevels?.map { it.profile }?.toSet() ?: emptySet()
                                    val maxLevel =
                                        caps.profileLevels?.maxOfOrNull { it.level } ?: 0
                                    val cap =
                                        VideoDecoderCapability(
                                            codecName = codecInfo.name,
                                            isHardwareAccelerated = isHardware,
                                            maxWidth = supportedWidths.upper,
                                            maxHeight = supportedHeights.upper,
                                            maxBitrate = bitrateRange.upper,
                                            supportsResolution = { w, h ->
                                                videoCaps.isSizeSupported(w, h)
                                            },
                                            supportsSizeAndRate = { w, h, fps ->
                                                videoCaps.areSizeAndRateSupported(w, h, fps)
                                            },
                                            supportedProfiles = profiles,
                                            maxLevel = maxLevel,
                                        )
                                    videoCapabilities.getOrPut(video) { mutableListOf() }.add(cap)
                                }
                            } catch (ex: Exception) {
                                Log.w(TAG, "Failed reading capabilities for ${codecInfo.name} ($type): ${ex.message}")
                            }
                        }
                        val audio = audioCodecMapping[type]
                        if (audio != null) {
                            audioCodecs.add(audio)
                        }
                    }
                }
            }
            Log.v(
                TAG,
                "Supported codecs: video=$videoCodecs, audio=$audioCodecs, containers=$containers",
            )
            return CodecSupport(
                videoCodecs = videoCodecs,
                audioCodecs = audioCodecs,
                containers = containers,
                videoCapabilities = videoCapabilities,
                forcedVideoCodecs = forcedVideoCodecs,
            )
        }
    }
}

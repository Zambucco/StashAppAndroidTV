package com.github.damontecres.stashapp.playback

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.preference.PreferenceManager
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.api.fragment.Caption
import com.github.damontecres.stashapp.api.fragment.FullSceneData
import com.github.damontecres.stashapp.data.Scene
import com.github.damontecres.stashapp.proto.PlaybackPreferences
import com.github.damontecres.stashapp.proto.Resolution
import com.github.damontecres.stashapp.proto.StashPreferences
import com.github.damontecres.stashapp.proto.StreamChoice
import com.github.damontecres.stashapp.util.getPreference
import com.github.damontecres.stashapp.util.isNotNullOrBlank
import kotlinx.serialization.Serializable
import java.util.Locale

private const val TAG = "StreamUtils"

data class StreamLabel(
    val readableName: String,
    val label: String,
)

@Serializable
sealed interface PlaybackMode {
    @Serializable
    data object ForcedDirectPlay : PlaybackMode

    @Serializable
    data class ForcedTranscode(
        val streamLabel: String,
    ) : PlaybackMode

    @Serializable
    data object Choose : PlaybackMode
}

sealed interface TranscodeDecision {
    data object DirectPlay : TranscodeDecision

    data object ForcedDirectPlay : TranscodeDecision

    data object Transcode : TranscodeDecision

    data class ForcedTranscode(
        val streamLabel: String,
    ) : TranscodeDecision
}

data class StreamDecision(
    val sceneId: String,
    val transcodeDecision: TranscodeDecision,
    val streamChoice: StreamChoice,
    val videoSupported: Boolean,
    val audioSupported: Boolean,
    val containerSupported: Boolean,
)

/** Max resolution used for an automatic [TranscodeDecision.Transcode] (4K that the device cannot decode drops to 1080p) */
private fun autoTranscodeMaxResolution(
    streamDecision: StreamDecision,
    scene: Scene,
): Resolution =
    if (!streamDecision.videoSupported &&
        ((scene.videoHeight ?: 0) >= 2160 || (scene.videoWidth ?: 0) >= 3840)
    ) {
        Resolution.RES_1080P
    } else {
        Resolution.UNSPECIFIED
    }

/** Signed stream URLs expire after 4 h, so refetch the scene before switching streams if it is older than this */
const val STREAM_URL_REFRESH_AGE_MS: Long = 12_600_000L

/** Stream labels (`sceneStreams` keys) offered by the player's Quality / Source row, besides "Direct" */
fun switchableStreamLabels(streams: Map<String, String>): List<String> = streams.keys.filterNot { it.equals("direct stream", ignoreCase = true) }

/**
 * The `sceneStreams` label currently playing, or null for direct play.
 *
 * [resolvedTranscodeKey] is the stream key an automatic [TranscodeDecision.Transcode] resolved to, if known.
 */
fun currentStreamLabel(
    decision: TranscodeDecision,
    resolvedTranscodeKey: String?,
    streamChoiceLabel: String,
): String? =
    when (decision) {
        TranscodeDecision.DirectPlay, TranscodeDecision.ForcedDirectPlay -> null
        is TranscodeDecision.ForcedTranscode -> decision.streamLabel
        TranscodeDecision.Transcode -> resolvedTranscodeKey ?: streamChoiceLabel
    }

/** [currentStreamLabel] for a playing item */
fun currentStreamLabel(
    streamDecision: StreamDecision,
    scene: Scene,
): String? =
    currentStreamLabel(
        decision = streamDecision.transcodeDecision,
        resolvedTranscodeKey =
            if (streamDecision.transcodeDecision == TranscodeDecision.Transcode) {
                resolveTranscodeStreamKey(scene.streams, streamDecision.streamChoice.label, autoTranscodeMaxResolution(streamDecision, scene))
            } else {
                null
            },
        streamChoiceLabel = streamDecision.streamChoice.label,
    )

/** Playback mode for a user's Quality / Source choice: null = Direct */
fun playbackModeForStreamLabel(label: String?): PlaybackMode = if (label == null) PlaybackMode.ForcedDirectPlay else PlaybackMode.ForcedTranscode(label)

fun buildMediaItem(
    context: Context,
    streamDecision: StreamDecision,
    scene: Scene,
    builderCallback: (MediaItem.Builder.() -> Unit)? = null,
): MediaItem {
    if (streamDecision.sceneId != scene.id) {
        throw IllegalArgumentException("Scene IDs do not match: streamSupport.sceneId=${streamDecision.sceneId}, scene.id=${scene.id}")
    }
    val resolvedTranscodeKey =
        when (val decision = streamDecision.transcodeDecision) {
            TranscodeDecision.Transcode -> {
                resolveTranscodeStreamKey(scene.streams, streamDecision.streamChoice.label, autoTranscodeMaxResolution(streamDecision, scene))
            }

            is TranscodeDecision.ForcedTranscode -> {
                resolveTranscodeStreamKey(scene.streams, decision.streamLabel)
            }

            TranscodeDecision.DirectPlay, TranscodeDecision.ForcedDirectPlay -> {
                null
            }
        }
    val format =
        when (streamDecision.transcodeDecision) {
            TranscodeDecision.Transcode, is TranscodeDecision.ForcedTranscode -> {
                resolvedTranscodeKey ?: streamDecision.streamChoice.label
            }

            TranscodeDecision.DirectPlay, TranscodeDecision.ForcedDirectPlay -> {
                scene.format
            }
        }
    val url =
        when (val decision = streamDecision.transcodeDecision) {
            TranscodeDecision.Transcode, is TranscodeDecision.ForcedTranscode -> {
                if (decision is TranscodeDecision.ForcedTranscode && decision.streamLabel !in scene.streams) {
                    Log.w(TAG, "Couldn't find ${decision.streamLabel} for scene ${scene.id}, resolved=$resolvedTranscodeKey")
                }
                resolvedTranscodeKey?.let { scene.streams[it] } ?: scene.streamUrl!!
            }

            TranscodeDecision.DirectPlay, TranscodeDecision.ForcedDirectPlay -> {
                scene.streamUrl!!
            }
        }

    val mimeType =
        when {
            // As recommended by https://developer.android.com/media/media3/exoplayer/hls#using-mediaitem
            // Specify the mimetype for HLS & DASH streams
            format.equals("hls", ignoreCase = true) || format?.lowercase()?.startsWith("hls ") == true -> {
                MimeTypes.APPLICATION_M3U8
            }

            format.equals("dash", ignoreCase = true) || format?.lowercase()?.startsWith("dash ") == true -> {
                MimeTypes.APPLICATION_MPD
            }

            format.equals("mp4", ignoreCase = true) || format?.lowercase()?.startsWith("mp4 ") == true -> {
                MimeTypes.APPLICATION_MP4
            }

            else -> {
                null
            }
        }
    val builder =
        MediaItem
            .Builder()
            .setUri(url)
            .setMimeType(mimeType)
            .setMediaId(scene.id)

    if (scene.hasCaptions) {
        val baseUrl = Uri.parse(scene.captionUrl)
        val subtitles =
            scene.captions.map {
                val uri =
                    baseUrl
                        .buildUpon()
                        .appendQueryParameter("lang", it.language_code)
                        .appendQueryParameter("type", it.caption_type)
                        .build()
                MediaItem.SubtitleConfiguration
                    .Builder(uri)
                    // The server always provides subtitles as VTT: https://github.com/stashapp/stash/blob/v0.26.2/internal/api/routes_scene.go#L439
                    .setMimeType(MimeTypes.TEXT_VTT)
                    .setLabel(it.displayString(context))
                    .setSelectionFlags(C.SELECTION_FLAG_AUTOSELECT)
                    .setLanguage(it.language_code)
                    .build()
            }
        Log.v(TAG, "Got ${subtitles.size} subtitle options for scene ${scene.id}")
        builder.setSubtitleConfigurations(subtitles)
    }
    builderCallback?.invoke(builder)

    return builder.build()
}

fun getStreamDecision(
    context: Context,
    scene: Scene,
    mode: PlaybackMode,
    streamChoice: StreamChoice,
    alwaysTranscodeAbove: Resolution,
    supportedCodecs: CodecSupport = CodecSupport.getSupportedCodecs(context),
): StreamDecision {
    Log.d(
        TAG,
        "getStreamDecision: mode=$mode, " +
            "sceneId=${scene.id}, " +
            "videoCodec=${scene.videoCodec}, " +
            "videoWidth=${scene.videoWidth}, " +
            "videoHeight=${scene.videoHeight}, " +
            "frameRate=${scene.frameRate}, " +
            "bitRate=${scene.bitRate}, " +
            "audioCodec=${scene.audioCodec}, " +
            "format=${scene.format}, " +
            "alwaysTranscodeAbove=$alwaysTranscodeAbove",
    )
    val videoSupported =
        supportedCodecs.isVideoSupported(
            scene.videoCodec,
            scene.videoWidth,
            scene.videoHeight,
            scene.frameRate,
            scene.bitRate,
        )
    val audioSupported = supportedCodecs.isAudioSupported(scene.audioCodec)
    val containerSupported = supportedCodecs.isContainerFormatSupported(scene.format)
    Log.d(
        TAG,
        "getStreamDecision support: videoSupported=$videoSupported, audioSupported=$audioSupported, containerSupported=$containerSupported",
    )

    val alwaysTranscode =
        checkIfAlwaysTranscode(scene.videoHeight, scene.streams, streamChoice, alwaysTranscodeAbove)
    Log.d(TAG, "alwaysTranscode=$alwaysTranscode")
    if (mode != PlaybackMode.ForcedDirectPlay &&
        mode !is PlaybackMode.ForcedTranscode &&
        alwaysTranscode != null
    ) {
        return StreamDecision(
            scene.id,
            TranscodeDecision.ForcedTranscode(alwaysTranscode),
            streamChoice,
            videoSupported,
            audioSupported,
            containerSupported,
        )
    }

    if (
        mode == PlaybackMode.Choose &&
        videoSupported &&
        audioSupported &&
        containerSupported &&
        scene.streamUrl != null
    ) {
        Log.v(
            PlaybackSceneFragment.TAG,
            "Video (${scene.videoCodec}), audio (${scene.audioCodec}), & container (${scene.format}) supported",
        )
        return StreamDecision(
            scene.id,
            TranscodeDecision.DirectPlay,
            streamChoice,
            true,
            true,
            true,
        )
    } else if (mode == PlaybackMode.ForcedDirectPlay) {
        Log.v(
            PlaybackSceneFragment.TAG,
            "Forcing direct play for video (${scene.videoCodec}), audio (${scene.audioCodec}), & container (${scene.format})",
        )
        return StreamDecision(
            scene.id,
            TranscodeDecision.ForcedDirectPlay,
            streamChoice,
            videoSupported,
            audioSupported,
            containerSupported,
        )
    } else {
        // Transcode
        Log.v(
            PlaybackSceneFragment.TAG,
            "Transcoding video (${scene.videoCodec}), audio (${scene.audioCodec}), & container (${scene.format})",
        )
        return StreamDecision(
            scene.id,
            if (mode is PlaybackMode.ForcedTranscode) TranscodeDecision.ForcedTranscode(mode.streamLabel) else TranscodeDecision.Transcode,
            streamChoice,
            videoSupported,
            audioSupported,
            containerSupported,
        )
    }
}

fun checkIfAlwaysTranscode(
    videoResolution: Int?,
    streams: Map<String, String>,
    streamChoice: StreamChoice,
    alwaysTarget: Resolution,
): String? {
    videoResolution ?: return null
    val maxRes =
        when (alwaysTarget) {
            Resolution.UNSPECIFIED,
            Resolution.UNRECOGNIZED,
            -> return null

            Resolution.RES_2160P -> 2160

            Resolution.RES_1080P -> 1080

            Resolution.RES_720P -> 720

            Resolution.RES_480P -> 480

            Resolution.RES_240P -> 240
        }
    if (videoResolution > maxRes) {
        val regex = Regex("\\((\\d+)p?\\)")
        val candidateStreams =
            streams.keys
                .filter { it.lowercase().startsWith(streamChoice.label.lowercase()) }
                .mapNotNull { stream ->
                    regex.find(stream)?.let { Pair(stream, it.groups[1]!!.value.toInt()) }
                }.sortedByDescending { it.second }
        val streamKey = candidateStreams.firstOrNull { it.second <= maxRes }?.first
        return streamKey
    } else {
        return null
    }
}

fun Caption.displayString(context: Context): String {
    val languageName = languageName(context, language_code)
    return "$languageName ($caption_type)"
}

fun languageName(
    context: Context,
    code: String?,
) = if (code != null && code != "00") {
    try {
        Locale(code).displayLanguage
    } catch (ex: Exception) {
        Log.w(TAG, "Error in locale for '$code'", ex)
        code.uppercase()
    }
} else {
    context.getString(R.string.stashapp_display_mode_unknown)
}

enum class TrackSupportReason {
    HANDLED,
    EXCEEDS_CAPABILITIES,
    UNSUPPORTED_DRM,
    UNSUPPORTED_SUBTYPE,
    UNSUPPORTED_TYPE,
    UNKNOWN,
    ;

    companion object {
        @OptIn(UnstableApi::class)
        fun fromInt(
            @C.FormatSupport value: Int,
        ): TrackSupportReason =
            when (value) {
                C.FORMAT_HANDLED -> HANDLED
                C.FORMAT_EXCEEDS_CAPABILITIES -> EXCEEDS_CAPABILITIES
                C.FORMAT_UNSUPPORTED_DRM -> UNSUPPORTED_DRM
                C.FORMAT_UNSUPPORTED_SUBTYPE -> UNSUPPORTED_SUBTYPE
                C.FORMAT_UNSUPPORTED_TYPE -> UNSUPPORTED_TYPE
                else -> UNKNOWN
            }
    }
}

enum class TrackType {
    UNKNOWN,
    DEFAULT,
    AUDIO,
    VIDEO,
    TEXT,
    IMAGE,
    METADATA,
    CAMERA_MOTION,
    NONE,
    ;

    companion object {
        @OptIn(UnstableApi::class)
        fun fromInt(value: Int): TrackType =
            when (value) {
                C.TRACK_TYPE_UNKNOWN -> UNKNOWN
                C.TRACK_TYPE_DEFAULT -> DEFAULT
                C.TRACK_TYPE_AUDIO -> AUDIO
                C.TRACK_TYPE_VIDEO -> VIDEO
                C.TRACK_TYPE_TEXT -> TEXT
                C.TRACK_TYPE_IMAGE -> IMAGE
                C.TRACK_TYPE_METADATA -> METADATA
                C.TRACK_TYPE_CAMERA_MOTION -> CAMERA_MOTION
                C.TRACK_TYPE_NONE -> NONE
                else -> UNKNOWN
            }
    }
}

data class TrackSupport(
    val id: String?,
    val type: TrackType,
    val supported: TrackSupportReason,
    val selected: Boolean,
    val labels: List<String>,
    val codecs: String?,
    val format: Format,
) {
    @OptIn(UnstableApi::class)
    fun displayString(context: Context): String =
        if (labels.isNotEmpty()) {
            labels.joinToString(", ")
        } else {
            val type =
                when (codecs) {
                    MimeTypes.TEXT_VTT -> {
                        "vtt"
                    }

                    MimeTypes.APPLICATION_VOBSUB -> {
                        "vobsub"
                    }

                    MimeTypes.APPLICATION_SUBRIP -> {
                        "srt"
                    }

                    MimeTypes.TEXT_SSA -> {
                        "ssa"
                    }

                    MimeTypes.APPLICATION_PGS -> {
                        "pgs"
                    }

                    MimeTypes.APPLICATION_DVBSUBS -> {
                        "dvd"
                    }

                    MimeTypes.APPLICATION_TTML -> {
                        "ttml"
                    }

                    MimeTypes.TEXT_UNKNOWN -> {
                        "unknown"
                    }

                    null -> {
                        "unknown"
                    }

                    else -> {
                        val split = codecs.split("/")
                        if (split.size > 1) split[1] else codecs
                    }
                }
            val language = languageName(context, format.language)
            "$language ($type)"
        }
}

@OptIn(UnstableApi::class)
fun checkForSupport(tracks: Tracks): List<TrackSupport> =
    tracks.groups.flatMap {
        buildList {
            val type = TrackType.fromInt(it.type)
            for (i in 0..<it.length) {
                val format = it.getTrackFormat(i)
                val labels =
                    format.labels
                        .map {
                            if (it.language != null) {
                                "${it.value} (${it.language})"
                            } else {
                                it.value
                            }
                        }
                val reason = TrackSupportReason.fromInt(it.getTrackSupport(i))
                add(
                    TrackSupport(
                        format.id,
                        type,
                        reason,
                        it.isSelected,
                        labels,
                        format.codecs,
                        format,
                    ),
                )
            }
        }
    }

fun maybeMuteAudio(
    preferences: StashPreferences,
    checkPreviewAudioPref: Boolean,
    player: Player?,
) {
    maybeMuteAudio(
        preferences.interfacePreferences.videoPreviewAudio,
        preferences.playbackPreferences.startPlaybackMuted,
        checkPreviewAudioPref,
        player,
    )
}

/**
 * If [R.string.pref_key_playback_start_muted] is true, disable selection of audio tracks by default on the given [Player]
 */
fun maybeMuteAudio(
    context: Context,
    checkPreviewAudioPref: Boolean,
    player: Player?,
) {
    val playAudioPreview =
        getPreference(
            context,
            R.string.pref_key_video_preview_audio,
            false,
        )
    val startMuted = getPreference(context, R.string.pref_key_playback_start_muted, false)
    maybeMuteAudio(playAudioPreview, startMuted, checkPreviewAudioPref, player)
}

fun maybeMuteAudio(
    playAudioPreview: Boolean,
    startMuted: Boolean,
    checkPreviewAudioPref: Boolean,
    player: Player?,
) {
    player?.let {
        Log.v(
            TAG,
            "maybeMuteAudio: playAudioPreview=$playAudioPreview, startMuted=$startMuted, checkPreviewAudioPref=$checkPreviewAudioPref",
        )
        if ((!playAudioPreview && checkPreviewAudioPref) || startMuted) {
            if (C.TRACK_TYPE_AUDIO !in it.trackSelectionParameters.disabledTrackTypes) {
                Log.v(TAG, "Disabling audio")
                it.trackSelectionParameters =
                    it.trackSelectionParameters
                        .buildUpon()
                        .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, true)
                        .build()
            }
        } else if (C.TRACK_TYPE_AUDIO in it.trackSelectionParameters.disabledTrackTypes) {
            Log.v(TAG, "Enabling audio")
            it.trackSelectionParameters =
                it.trackSelectionParameters
                    .buildUpon()
                    .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, false)
                    .build()
        }
    }
}

fun findPossibleTranscodeLabels(
    context: Context,
    streamChoice: StreamChoice,
    streams: List<FullSceneData.SceneStream>?,
): List<StreamLabel> {
    if (streams == null) {
        return listOf()
    }
    return streams
        .filter { it.label.isNotNullOrBlank() && it.label.startsWith(streamChoice.label) }
        .mapNotNull {
            if (it.label.isNotNullOrBlank()) {
                StreamLabel(
                    if (it.label == streamChoice.label) "${it.label} (Original)" else it.label,
                    it.label,
                )
            } else {
                null
            }
        }
}

fun resolveTranscodeStreamKey(
    streams: Map<String, String>,
    preferredLabel: String,
    maxResolution: Resolution = Resolution.UNSPECIFIED,
): String? {
    val transcodeStreams =
        streams.filterKeys { !it.equals("direct stream", ignoreCase = true) }
    if (transcodeStreams.isEmpty()) {
        return null
    }

    val maxRes =
        when (maxResolution) {
            Resolution.RES_2160P -> 2160
            Resolution.RES_1080P -> 1080
            Resolution.RES_720P -> 720
            Resolution.RES_480P -> 480
            Resolution.RES_240P -> 240
            Resolution.UNSPECIFIED, Resolution.UNRECOGNIZED -> null
        }

    if (maxRes != null) {
        val preferredChoice = streamChoiceFromLabel(preferredLabel)
        if (preferredChoice != StreamChoice.UNRECOGNIZED) {
            val resMatch =
                checkIfAlwaysTranscode(
                    videoResolution = Int.MAX_VALUE,
                    streams = transcodeStreams,
                    streamChoice = preferredChoice,
                    alwaysTarget = maxResolution,
                )
            if (resMatch != null) {
                return resMatch
            }
        }
        val regex = Regex("\\((\\d+)p?\\)")
        val fallbackByRes =
            transcodeStreams.keys
                .mapNotNull { key ->
                    regex.find(key)?.groups?.get(1)?.value?.toIntOrNull()?.let { key to it }
                }.filter { it.second <= maxRes }
                .sortedByDescending { it.second }
                .firstOrNull()
                ?.first
        if (fallbackByRes != null) {
            return fallbackByRes
        }
    }

    if (!preferredLabel.equals("Disabled", ignoreCase = true) && preferredLabel.isNotBlank()) {
        transcodeStreams.keys.firstOrNull { it.equals(preferredLabel, ignoreCase = true) }?.let {
            return it
        }
        transcodeStreams.keys
            .firstOrNull { it.lowercase().startsWith(preferredLabel.lowercase()) }
            ?.let { return it }
    }

    val fallbackPrefixes = listOf("hls", "mp4", "dash", "webm")
    for (prefix in fallbackPrefixes) {
        transcodeStreams.keys.firstOrNull { it.equals(prefix, ignoreCase = true) }?.let { return it }
        transcodeStreams.keys.firstOrNull { it.lowercase().startsWith(prefix) }?.let { return it }
    }

    return transcodeStreams.keys.firstOrNull()
}

fun shouldFallbackFromSoftwareDecoder(
    decoderName: String?,
    videoWidth: Int?,
    videoHeight: Int?,
    decision: TranscodeDecision?,
): Boolean {
    if (decoderName.isNullOrBlank()) return false
    if (decision != TranscodeDecision.DirectPlay) return false
    if (!CodecSupport.isSoftwareCodecName(decoderName)) return false
    return maxOf(videoWidth ?: 0, videoHeight ?: 0) > 1920
}

fun switchToTranscode(
    context: Context,
    current: MediaItem,
    prefs: PlaybackPreferences,
    freshScene: Scene? = null,
    maxResolution: Resolution = Resolution.UNSPECIFIED,
): MediaItem? {
    val currScene = freshScene ?: (current.localConfiguration!!.tag as PlaylistFragment.MediaItemTag).item
    val targetLabel =
        resolveTranscodeStreamKey(currScene.streams, prefs.streamChoice.label, maxResolution)
            ?: return null
    val transcodeDecision =
        getStreamDecision(
            context,
            currScene,
            PlaybackMode.ForcedTranscode(targetLabel),
            prefs.streamChoice,
            Resolution.UNSPECIFIED,
            CodecSupport.getSupportedCodecs(prefs),
        )
    return buildMediaItem(context, transcodeDecision, currScene) {
        setTag(PlaylistFragment.MediaItemTag(currScene, transcodeDecision))
        if (current.clippingConfiguration != MediaItem.ClippingConfiguration.UNSET) {
            setClippingConfiguration(current.clippingConfiguration)
        }
    }
}

val StreamChoice.label: String
    get() =
        when (this) {
            StreamChoice.HLS -> "HLS"
            StreamChoice.DASH -> "DASH"
            StreamChoice.MP4 -> "MP4"
            StreamChoice.WEBM -> "WEBM"
            StreamChoice.UNRECOGNIZED -> "Disabled"
        }

fun streamChoiceFromLabel(label: String): StreamChoice =
    when (label.uppercase(Locale.getDefault())) {
        "HLS" -> StreamChoice.HLS
        "DASH" -> StreamChoice.DASH
        "MP4" -> StreamChoice.MP4
        "WEBM" -> StreamChoice.WEBM
        else -> StreamChoice.UNRECOGNIZED
    }

val Resolution.label: String
    get() =
        when (this) {
            Resolution.RES_2160P -> "2160p"
            Resolution.RES_1080P -> "1080p"
            Resolution.RES_720P -> "720p"
            Resolution.RES_480P -> "480p"
            Resolution.RES_240P -> "240p"
            Resolution.UNRECOGNIZED -> "Unrecognized"
            Resolution.UNSPECIFIED -> "Unspecified"
        }

fun resolutionFromLabel(label: String): Resolution =
    when (label.uppercase(Locale.getDefault())) {
        "2160P" -> Resolution.RES_2160P
        "1080P" -> Resolution.RES_1080P
        "720P" -> Resolution.RES_720P
        "480P" -> Resolution.RES_480P
        "240P" -> Resolution.RES_240P
        else -> Resolution.UNSPECIFIED
    }

fun getStreamChoiceFromPreferences(context: Context): StreamChoice {
    val streamChoice =
        PreferenceManager
            .getDefaultSharedPreferences(context)
            .getString("stream_choice", "HLS") ?: "HLS"
    return streamChoiceFromLabel(streamChoice)
}

fun getTranscodeAboveFromPreferences(context: Context): Resolution {
    val resolution =
        PreferenceManager
            .getDefaultSharedPreferences(context)
            .getString(
                context.getString(R.string.pref_key_playback_always_transcode),
                Resolution.UNSPECIFIED.label,
            )
    return resolutionFromLabel(resolution ?: Resolution.UNSPECIFIED.label)
}

data class SubtitleTrackCandidate(
    val language: String?,
    val labels: List<String>,
    val selected: Boolean = false,
)

fun chooseDefaultSubtitleIndex(
    tracks: List<SubtitleTrackCandidate>,
    locale: Locale = Locale.getDefault(),
): Int? {
    if (tracks.isEmpty()) return null
    val lang2 = locale.language.lowercase(Locale.ROOT)
    val lang3 =
        try {
            locale.isO3Language.lowercase(Locale.ROOT)
        } catch (_: Exception) {
            ""
        }
    val displayEn = locale.getDisplayLanguage(Locale.ENGLISH).lowercase(Locale.ROOT)
    val displayLocal = locale.displayLanguage.lowercase(Locale.ROOT)

    val localeMatch =
        tracks.indexOfFirst { track ->
            val raw = track.language?.trim()?.lowercase(Locale.ROOT).orEmpty()
            val langMatches =
                raw.isNotEmpty() &&
                    raw != "und" &&
                    (
                        raw == lang2 ||
                            (lang3.isNotEmpty() && raw == lang3) ||
                            (lang2.isNotEmpty() && (raw.startsWith("$lang2-") || raw.startsWith("${lang2}_")))
                    )
            val labelMatches =
                track.labels.any { label ->
                    val lower = label.lowercase(Locale.ROOT)
                    (displayEn.isNotEmpty() && lower.contains(displayEn)) ||
                        (displayLocal.isNotEmpty() && lower.contains(displayLocal))
                }
            langMatches || labelMatches
        }
    if (localeMatch >= 0) return localeMatch

    val selectedIndex = tracks.indexOfFirst { it.selected }
    if (selectedIndex >= 0) return selectedIndex

    return 0
}

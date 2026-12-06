package com.github.damontecres.stashapp.ui.components.playback

/**
 * Pure helpers for the player's A-B loop, marker loop and auto-loop (G12) and for restoring tracks after a stream
 * switch (G14). Kept free of Android/Compose types so they can be unit tested on the JVM.
 */

/** Client default loop length for markers without `end_seconds` (servers before v0.32 do not report one) */
const val DEFAULT_MARKER_PREVIEW_DURATION_SECONDS = 20

/** An A-B loop range in milliseconds; either end may be unset while the user is still picking points */
data class LoopRange(
    val startMs: Long?,
    val endMs: Long?,
) {
    /** Whether both ends are set and form a valid range, i.e. playback is actually looping */
    val isActive get() = startMs != null && endMs != null && endMs > startMs

    companion object {
        val OFF = LoopRange(null, null)
    }
}

/** Sets the loop start (A). An end at or before the new start is cleared. */
fun LoopRange.withA(positionMs: Long): LoopRange {
    val newStart = positionMs.coerceAtLeast(0)
    val newEnd = if (endMs != null && endMs <= newStart) null else endMs
    return LoopRange(newStart, newEnd)
}

/**
 * Sets the loop end (B); the start defaults to 0 when unset. The end is kept slightly before the end of the video
 * so playback never reaches the ended state first. Returns null if B would not be after A.
 */
fun LoopRange.withB(
    positionMs: Long,
    durationMs: Long,
): LoopRange? {
    val start = startMs ?: 0L
    val maxEnd = if (durationMs > 0) durationMs - 250 else Long.MAX_VALUE
    val end = positionMs.coerceAtMost(maxEnd)
    if (end <= start) return null
    return LoopRange(start, end)
}

/** Position to seek back to when playback reached the end of an active loop, else null */
fun loopSeekTarget(
    positionMs: Long,
    range: LoopRange,
): Long? = if (range.isActive && positionMs >= range.endMs!!) range.startMs else null

/**
 * Loop range for "Loop this marker": the marker's own end if it has one, else start + the server's
 * `defaultMarkerPreviewDuration` (v0.32+) or the 20 s client default. Clamped to the video duration when known.
 */
fun markerLoopRange(
    markerStartMs: Long,
    markerEndMs: Long?,
    defaultPreviewSeconds: Int?,
    durationMs: Long,
): LoopRange {
    val start = markerStartMs.coerceAtLeast(0)
    val end =
        if (markerEndMs != null && markerEndMs > start) {
            markerEndMs
        } else {
            val previewSeconds = defaultPreviewSeconds?.takeIf { it > 0 } ?: DEFAULT_MARKER_PREVIEW_DURATION_SECONDS
            start + previewSeconds * 1000L
        }
    val clampedEnd = if (durationMs > 0) end.coerceAtMost(durationMs) else end
    return LoopRange(start, clampedEnd)
}

/**
 * Auto-loop (server `interface.maximumLoopDuration`): only a single scene (not a playlist) shorter than the maximum
 * repeats. 0 means off.
 */
fun shouldAutoLoop(
    isPlaylist: Boolean,
    sceneDurationSeconds: Double?,
    maximumLoopDurationSeconds: Int,
): Boolean =
    !isPlaylist &&
        maximumLoopDurationSeconds > 0 &&
        sceneDurationSeconds != null &&
        sceneDurationSeconds > 0 &&
        sceneDurationSeconds < maximumLoopDurationSeconds

/** Formats a position as `m:ss`, or `h:mm:ss` from one hour; negative values count as 0 */
fun formatLoopTime(ms: Long): String {
    val totalSeconds = ms.coerceAtLeast(0) / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    val ss = seconds.toString().padStart(2, '0')
    return if (hours > 0) {
        "$hours:${minutes.toString().padStart(2, '0')}:$ss"
    } else {
        "$minutes:$ss"
    }
}

/** Drawer label such as "A 1:02 – B 1:30", or null when no loop point is set */
fun loopLabel(range: LoopRange): String? {
    if (range.startMs == null && range.endMs == null) return null
    val a = formatLoopTime(range.startMs ?: 0L)
    val b = range.endMs?.let { formatLoopTime(it) } ?: "?"
    return "A $a – B $b"
}

/** Start/end of an active loop as fractions of the duration, for the seek bar pill */
fun loopRangeFractions(
    range: LoopRange,
    durationMs: Long,
): Pair<Float, Float>? {
    if (!range.isActive || durationMs <= 0) return null
    val start = (range.startMs!!.toFloat() / durationMs).coerceIn(0f, 1f)
    val end = (range.endMs!!.toFloat() / durationMs).coerceIn(0f, 1f)
    return start to end
}

/**
 * Track (audio or subtitle) index to re-select after the stream was switched: the previous choice, but only when
 * the new stream exposes the same number of tracks (otherwise indices may point at different tracks).
 */
fun trackIndexToRestore(
    previousIndex: Int?,
    previousCount: Int,
    newCount: Int,
): Int? =
    if (previousIndex != null && previousCount == newCount && previousIndex in 0 until newCount) {
        previousIndex
    } else {
        null
    }

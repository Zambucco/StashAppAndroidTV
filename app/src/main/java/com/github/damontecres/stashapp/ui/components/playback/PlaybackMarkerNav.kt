package com.github.damontecres.stashapp.ui.components.playback

/** Within this many ms past a marker's start, "previous" goes to the marker before it (like seekToPrevious) */
const val MARKER_REWIND_THRESHOLD_MS = 3_000L

/**
 * Slack for imprecise seeks: a position this close before a marker start counts as being at that marker,
 * so "next" doesn't land on the same marker again.
 */
const val MARKER_POSITION_TOLERANCE_MS = 500L

/** Markers sorted by start time, the order used for next/previous navigation and the "(3/12)" OSD */
fun sortMarkersByStart(markers: List<BasicMarker>): List<BasicMarker> = markers.sortedBy { it.seconds }

/**
 * Index into [startsMs] (sorted ascending) of the marker to jump to from [positionMs], or null if there is none.
 *
 * - Forward: the first marker starting after the current position.
 * - Backward: the start of the current marker if more than [rewindThresholdMs] past it, otherwise the marker before.
 */
fun nextMarkerIndex(
    positionMs: Long,
    startsMs: List<Long>,
    forward: Boolean,
    rewindThresholdMs: Long = MARKER_REWIND_THRESHOLD_MS,
    toleranceMs: Long = MARKER_POSITION_TOLERANCE_MS,
): Int? {
    if (startsMs.isEmpty()) return null
    return if (forward) {
        startsMs.indexOfFirst { it > positionMs + toleranceMs }.takeIf { it >= 0 }
    } else {
        val current = startsMs.indexOfLast { it <= positionMs + toleranceMs }
        when {
            current < 0 -> null
            positionMs - startsMs[current] > rewindThresholdMs -> current
            current > 0 -> current - 1
            else -> null
        }
    }
}

/** Digit seek: [digit] 0-9 maps to 0-90% of [durationMs] */
fun digitSeekTargetMs(
    digit: Int,
    durationMs: Long,
): Long = durationMs * digit.coerceIn(0, 9) / 10

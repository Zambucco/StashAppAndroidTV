package com.github.damontecres.stashapp.ui.components.playback

import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Pure helpers for drawing scene markers on the playback seek bar and snapping D-pad scrubbing to them.
 *
 * Kept free of Android/Compose types so they can be unit tested on the JVM.
 */

/** Colour used for markers without a primary tag */
const val MARKER_COLOR_NEUTRAL: Long = 0xFFFFFFFFL

/**
 * Returns an opaque ARGB colour (0xFFRRGGBB) for a marker's primary tag, so every tag keeps the same colour
 * across sessions and devices.
 *
 * The hue comes from [String.hashCode], whose algorithm is fixed by the Java Language Specification (so it is
 * deterministic across runs, unlike identity hashes), passed through the MurmurHash3 32-bit finaliser so that
 * sequential numeric ids such as "12" and "13" do not end up with almost identical hues.
 * Saturation and value are fixed so ticks stay readable on the dark player overlay.
 */
fun markerColor(tagId: String): Long {
    if (tagId.isEmpty()) return MARKER_COLOR_NEUTRAL
    val mixed = fmix32(tagId.hashCode())
    val hue = ((mixed ushr 1) % 360).toFloat()
    return hsvToArgb(hue, 0.65f, 0.95f)
}

private fun fmix32(input: Int): Int {
    var h = input
    h = h xor (h ushr 16)
    h *= -0x7a143595 // 0x85ebca6b
    h = h xor (h ushr 13)
    h *= -0x3d4d51cb // 0xc2b2ae35
    h = h xor (h ushr 16)
    return h
}

/** Converts HSV (h in 0..360, s/v in 0..1) to a packed opaque ARGB Long */
internal fun hsvToArgb(
    h: Float,
    s: Float,
    v: Float,
): Long {
    val c = v * s
    val x = c * (1 - abs((h / 60f) % 2 - 1))
    val m = v - c
    val (r, g, b) =
        when {
            h < 60 -> Triple(c, x, 0f)
            h < 120 -> Triple(x, c, 0f)
            h < 180 -> Triple(0f, c, x)
            h < 240 -> Triple(0f, x, c)
            h < 300 -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
    val red = ((r + m) * 255).roundToInt().coerceIn(0, 255)
    val green = ((g + m) * 255).roundToInt().coerceIn(0, 255)
    val blue = ((b + m) * 255).roundToInt().coerceIn(0, 255)
    return (0xFFL shl 24) or (red.toLong() shl 16) or (green.toLong() shl 8) or blue.toLong()
}

/**
 * Result of snapping a seek target to a marker
 *
 * @property positionMs the marker start if snapped, otherwise the original target
 * @property marker the snapped marker, or null if none was within tolerance
 */
data class MarkerSnap(
    val positionMs: Long,
    val marker: BasicMarker?,
)

const val MARKER_SNAP_TOLERANCE_MS = 1500L

/**
 * Snaps [targetMs] to the nearest marker start within [toleranceMs] (inclusive).
 * Ties (equal distance) resolve to the marker that comes first in [markers].
 */
fun snapToMarker(
    targetMs: Long,
    markers: List<BasicMarker>,
    toleranceMs: Long = MARKER_SNAP_TOLERANCE_MS,
): MarkerSnap {
    var best: BasicMarker? = null
    var bestDistance = Long.MAX_VALUE
    for (marker in markers) {
        val startMs = marker.seconds.inWholeMilliseconds
        val dist = abs(targetMs - startMs)
        if (dist <= toleranceMs && dist < bestDistance) {
            bestDistance = dist
            best = marker
        }
    }
    return if (best != null) MarkerSnap(best.seconds.inWholeMilliseconds, best) else MarkerSnap(targetMs, null)
}

/**
 * Computes one D-pad scrub step on the seek bar: moves to [targetProgress], then snaps to a nearby marker
 * start, but only if the snapped position still moves in the pressed direction relative to [currentProgress].
 * This keeps the cursor from getting stuck on a marker when the step is smaller than the tolerance.
 *
 * @return the new progress (0..1) and the marker snapped to, if any
 */
fun seekStepWithSnap(
    currentProgress: Float,
    targetProgress: Float,
    forward: Boolean,
    durationMs: Long,
    markers: List<BasicMarker>,
    toleranceMs: Long = MARKER_SNAP_TOLERANCE_MS,
): Pair<Float, BasicMarker?> {
    val newProgress = targetProgress.coerceIn(0f, 1f)
    if (markers.isEmpty() || durationMs <= 0) return newProgress to null
    val snap = snapToMarker((newProgress.toDouble() * durationMs).toLong(), markers, toleranceMs)
    if (snap.marker == null) return newProgress to null
    val snapProgress = (snap.positionMs.toFloat() / durationMs).coerceIn(0f, 1f)
    val movesForward = if (forward) snapProgress > currentProgress else snapProgress < currentProgress
    return if (movesForward) snapProgress to snap.marker else newProgress to null
}

/**
 * A marker's position on the seek bar
 *
 * @property start start fraction of the duration, clamped to 0..1
 * @property end end fraction clamped to 0..1, or null for point markers
 * @property color opaque ARGB colour from [markerColor]
 */
data class MarkerFraction(
    val start: Float,
    val end: Float?,
    val color: Long,
)

/**
 * Maps markers to seek bar fractions of [durationMs]. Returns an empty list if the duration is unknown.
 */
fun markerFractions(
    markers: List<BasicMarker>,
    durationMs: Long,
): List<MarkerFraction> {
    if (durationMs <= 0) return emptyList()
    return markers.map { marker ->
        val start = (marker.seconds.inWholeMilliseconds.toFloat() / durationMs).coerceIn(0f, 1f)
        val end =
            marker.endSeconds?.takeIf { it > marker.seconds }?.let {
                (it.inWholeMilliseconds.toFloat() / durationMs).coerceIn(0f, 1f)
            }
        MarkerFraction(start, end, markerColor(marker.primaryTagId))
    }
}

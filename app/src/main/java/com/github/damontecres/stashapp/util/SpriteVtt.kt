package com.github.damontecres.stashapp.util

import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * One scrubber thumbnail: the sprite sheet [url] region ([x], [y], [w], [h]) shown between [start] and [end]
 */
data class SpriteData(
    val start: Duration,
    val end: Duration,
    val url: String,
    val x: Int,
    val y: Int,
    val w: Int,
    val h: Int,
)

private val SPRITE_CUE_REGEX = Regex("(\\w+\\.\\w+)#xywh=(\\d+),(\\d+),(\\d+),(\\d+)")
private val TIMESTAMP_REGEX = Regex("(?:(\\d+):)?(\\d{1,2}):(\\d{1,2})[.,](\\d{1,3})")

/**
 * Parse a Stash scene sprite WebVTT file (cues like `abc_sprite.jpg#xywh=0,0,160,90`) into [SpriteData].
 *
 * This is a plain JVM parser (no android/media3 classes) so it can be shared by the Compose and legacy
 * playback UIs and unit tested. Cues whose text doesn't match the `#xywh=` format are skipped.
 *
 * @param baseUrl the server root, sprite URLs are resolved as `$baseUrl/scene/<file>`
 */
fun parseSpriteVtt(
    bytes: ByteArray,
    baseUrl: String,
): List<SpriteData> = parseSpriteVtt(bytes.toString(Charsets.UTF_8), baseUrl)

/**
 * See [parseSpriteVtt]
 */
fun parseSpriteVtt(
    text: String,
    baseUrl: String,
): List<SpriteData> {
    val lines = text.removePrefix("\uFEFF").replace("\r\n", "\n").replace('\r', '\n').split('\n')
    val result = mutableListOf<SpriteData>()
    var index = 0
    while (index < lines.size) {
        // Collect one block of non-blank lines
        while (index < lines.size && lines[index].isBlank()) index++
        val block = mutableListOf<String>()
        while (index < lines.size && lines[index].isNotBlank()) {
            block.add(lines[index])
            index++
        }
        if (block.isEmpty()) continue
        val timingIndex = block.indexOfFirst { it.contains("-->") }
        // Header (WEBVTT), NOTE, STYLE & REGION blocks have no timing line
        if (timingIndex < 0 || timingIndex > 1) continue
        val timing = block[timingIndex].split("-->")
        if (timing.size != 2) continue
        val start = parseVttTimestamp(timing[0].trim()) ?: continue
        val end = parseVttTimestamp(timing[1].trim().substringBefore(' ').substringBefore('\t')) ?: continue
        val payload = block.drop(timingIndex + 1).joinToString("\n").trim()
        parseSpriteCue(start, end, payload, baseUrl)?.let(result::add)
    }
    return result
}

/**
 * Parse a single cue's text, returns null if it is not a sprite `#xywh=` cue
 */
fun parseSpriteCue(
    start: Duration,
    end: Duration,
    cueText: String,
    baseUrl: String,
): SpriteData? {
    val m = SPRITE_CUE_REGEX.matchEntire(cueText) ?: return null
    return SpriteData(
        start = start,
        end = end,
        url = "$baseUrl/scene/${m.groupValues[1]}",
        x = m.groupValues[2].toInt(),
        y = m.groupValues[3].toInt(),
        w = m.groupValues[4].toInt(),
        h = m.groupValues[5].toInt(),
    )
}

/**
 * Parse a WebVTT timestamp (`[hh:]mm:ss.ttt`), returns null if malformed
 */
internal fun parseVttTimestamp(s: String): Duration? {
    val m = TIMESTAMP_REGEX.matchEntire(s) ?: return null
    val hours = m.groupValues[1].ifEmpty { "0" }.toLongOrNull() ?: return null
    val minutes = m.groupValues[2].toLong()
    val seconds = m.groupValues[3].toLong()
    val millis = m.groupValues[4].padEnd(3, '0').toLong()
    return hours.hours + minutes.minutes + seconds.seconds + millis.milliseconds
}

/**
 * Find the cue to show for [position]: the cue containing it, else the last cue starting before it,
 * else the first cue. Null if there are no cues.
 */
fun List<SpriteData>.findCue(position: Duration): SpriteData? {
    if (isEmpty()) return null
    return firstOrNull { position >= it.start && position < it.end }
        ?: lastOrNull { it.start <= position }
        ?: first()
}

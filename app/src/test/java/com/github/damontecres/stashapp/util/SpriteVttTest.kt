package com.github.damontecres.stashapp.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class SpriteVttTest {
    private val baseUrl = "http://stash:9999"

    // Same layout as the server's generator: non-9x9 (here 4 columns of 160x90)
    private val sampleVtt =
        "WEBVTT\n" +
            "\n" +
            "00:00:00.000 --> 00:00:05.000\n" +
            "abc123_sprite.jpg#xywh=0,0,160,90\n" +
            "\n" +
            "00:00:05.000 --> 00:00:10.000\n" +
            "abc123_sprite.jpg#xywh=160,0,160,90\n" +
            "\n" +
            "00:00:10.000 --> 00:00:15.500\n" +
            "abc123_sprite.jpg#xywh=480,90,160,90\n"

    @Test
    fun parsesStartEndAndXywh() {
        val sprites = parseSpriteVtt(sampleVtt.toByteArray(), baseUrl)
        assertEquals(3, sprites.size)
        assertEquals(
            SpriteData(0.seconds, 5.seconds, "$baseUrl/scene/abc123_sprite.jpg", 0, 0, 160, 90),
            sprites[0],
        )
        assertEquals(5.seconds, sprites[1].start)
        assertEquals(10.seconds, sprites[1].end)
        assertEquals(160, sprites[1].x)
        val last = sprites[2]
        assertEquals(10.seconds, last.start)
        assertEquals(15.seconds + 500.milliseconds, last.end)
        assertEquals(480, last.x)
        assertEquals(90, last.y)
        assertEquals(160, last.w)
        assertEquals(90, last.h)
    }

    @Test
    fun handlesCrlfBomIdentifiersAndSettings() {
        val vtt =
            "\uFEFFWEBVTT\r\n\r\nNOTE a comment\r\n\r\ncue-1\r\n01:02.250 --> 01:03.000 align:start\r\n" +
                "s.jpg#xywh=1,2,3,4\r\n\r\n00:00:01.000 --> 00:00:02.000\r\nnot a sprite cue\r\n"
        val sprites = parseSpriteVtt(vtt, baseUrl)
        assertEquals(1, sprites.size)
        assertEquals(1.minutes + 2.seconds + 250.milliseconds, sprites[0].start)
        assertEquals(1.minutes + 3.seconds, sprites[0].end)
        assertEquals(SpriteData(sprites[0].start, sprites[0].end, "$baseUrl/scene/s.jpg", 1, 2, 3, 4), sprites[0])
    }

    @Test
    fun emptyOrGarbageReturnsEmpty() {
        assertTrue(parseSpriteVtt("", baseUrl).isEmpty())
        assertTrue(parseSpriteVtt("garbage\n\nmore garbage", baseUrl).isEmpty())
    }

    @Test
    fun timestamps() {
        assertEquals(1.hours + 2.minutes + 3.seconds + 4.milliseconds, parseVttTimestamp("01:02:03.004"))
        assertEquals(2.minutes + 3.seconds + 400.milliseconds, parseVttTimestamp("02:03.4"))
        assertNull(parseVttTimestamp("abc"))
    }

    @Test
    fun findCue() {
        val sprites = parseSpriteVtt(sampleVtt, baseUrl)
        assertEquals(0, sprites.findCue(0.seconds)!!.x)
        assertEquals(160, sprites.findCue(7.seconds)!!.x)
        assertEquals(480, sprites.findCue(10.seconds)!!.x)
        // Past the end: last cue
        assertEquals(480, sprites.findCue(100.seconds)!!.x)
        assertNull(emptyList<SpriteData>().findCue(1.seconds))
    }
}

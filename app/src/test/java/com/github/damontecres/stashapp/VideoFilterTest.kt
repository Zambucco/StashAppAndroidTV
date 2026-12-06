package com.github.damontecres.stashapp

import com.github.damontecres.stashapp.data.VideoFilter
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoFilterTest {
    private val identity =
        floatArrayOf(
            1f, 0f, 0f, 0f, 0f,
            0f, 1f, 0f, 0f, 0f,
            0f, 0f, 1f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f,
        )

    @Test
    fun hueMatrixIdentityAtZeroAnd360() {
        assertArrayEquals(identity, VideoFilter.hueRotationMatrix(0f), 1e-4f)
        assertArrayEquals(identity, VideoFilter.hueRotationMatrix(360f), 1e-4f)
    }

    @Test
    fun hueMatrixPreservesGrey() {
        // Each colour row sums to 1 so greys are unchanged by any rotation
        val m = VideoFilter.hueRotationMatrix(123f)
        for (row in 0..2) {
            assertEquals(1f, m[row * 5] + m[row * 5 + 1] + m[row * 5 + 2], 1e-3f)
        }
    }

    @Test
    fun imageFilterFlags() {
        assertFalse(VideoFilter().hasImageFilter())
        assertFalse(VideoFilter().hasImageBlur())
        assertTrue(VideoFilter(hue = 90).hasImageFilter())
        assertFalse(VideoFilter(hue = 360).hasImageFilter())
        val blurOnly = VideoFilter(blur = 20)
        assertFalse(blurOnly.hasImageFilter())
        assertTrue(blurOnly.hasImageBlur())
    }
}

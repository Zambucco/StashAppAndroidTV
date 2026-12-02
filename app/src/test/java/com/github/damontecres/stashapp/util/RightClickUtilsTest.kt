package com.github.damontecres.stashapp.util

import org.junit.Assert
import org.junit.Test

class RightClickUtilsTest {
    @Test
    fun `appendUniqueId appends missing id preserving order`() {
        val result = appendUniqueId(listOf("10", "20", "30"), "40")
        Assert.assertEquals(listOf("10", "20", "30", "40"), result)
    }

    @Test
    fun `appendUniqueId does not duplicate existing id`() {
        val result = appendUniqueId(listOf("10", "20", "30"), "20")
        Assert.assertEquals(listOf("10", "20", "30"), result)
    }

    @Test
    fun `appendUniqueId handles empty collection`() {
        val result = appendUniqueId(emptyList(), "7")
        Assert.assertEquals(listOf("7"), result)
    }
}

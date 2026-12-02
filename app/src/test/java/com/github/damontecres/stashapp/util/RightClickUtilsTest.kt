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

    @Test
    fun `mergeUniquePerformers deduplicates preserving order and ignores blank ids`() {
        val imagePerformers = listOf("1" to "Alice", "" to "Blank")
        val galleryPerformers = listOf("1" to "Alice Duplicate", "2" to "Bob")
        val result = mergeUniquePerformers(imagePerformers, galleryPerformers)
        Assert.assertEquals(listOf("1" to "Alice", "2" to "Bob"), result)
    }

    @Test
    fun `resolvePerformerImageAction selects expected path by candidate count`() {
        Assert.assertEquals(
            PerformerImageTargetAction.SEARCH_PERFORMER,
            resolvePerformerImageAction(emptyList()),
        )
        Assert.assertEquals(
            PerformerImageTargetAction.UPDATE_DIRECTLY,
            resolvePerformerImageAction(listOf("1" to "Alice")),
        )
        Assert.assertEquals(
            PerformerImageTargetAction.CHOOSE_FROM_ATTACHED,
            resolvePerformerImageAction(listOf("1" to "Alice", "2" to "Bob")),
        )
    }
}

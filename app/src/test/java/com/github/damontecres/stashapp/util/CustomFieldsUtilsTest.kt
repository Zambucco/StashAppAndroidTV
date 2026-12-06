package com.github.damontecres.stashapp.util

import org.junit.Assert
import org.junit.Test

class CustomFieldsUtilsTest {
    @Test
    fun `null and non-map input return empty list`() {
        Assert.assertEquals(emptyList<Pair<String, String>>(), customFieldEntries(null))
        Assert.assertEquals(emptyList<Pair<String, String>>(), customFieldEntries(Unit))
        Assert.assertEquals(emptyList<Pair<String, String>>(), customFieldEntries("text"))
        Assert.assertEquals(emptyList<Pair<String, String>>(), customFieldEntries(listOf("a", "b")))
    }

    @Test
    fun `empty map returns empty list`() {
        Assert.assertEquals(emptyList<Pair<String, String>>(), customFieldEntries(emptyMap<String, Any>()))
    }

    @Test
    fun `lists are joined and nulls or blanks dropped`() {
        val result = customFieldEntries(mapOf("list" to listOf("a", null, "", 2, 3.0, listOf("x", "y"))))
        Assert.assertEquals(listOf("list" to "a, 2, 3, x, y"), result)
    }

    @Test
    fun `booleans become Yes or No`() {
        val result = customFieldEntries(mapOf("a" to true, "b" to false))
        Assert.assertEquals(listOf("a" to "Yes", "b" to "No"), result)
    }

    @Test
    fun `numbers are formatted`() {
        val result =
            customFieldEntries(
                mapOf(
                    "whole" to 5.0,
                    "fraction" to 2.5,
                    "int" to 42,
                    "long" to 10_000_000_000L,
                    "negative" to -3.0,
                ),
            )
        Assert.assertEquals(
            listOf(
                "fraction" to "2.5",
                "int" to "42",
                "long" to "10000000000",
                "negative" to "-3",
                "whole" to "5",
            ),
            result,
        )
    }

    @Test
    fun `floats and non-string keys are handled`() {
        Assert.assertEquals(
            listOf("floatFrac" to "5.5", "floatWhole" to "5"),
            customFieldEntries(mapOf("floatWhole" to 5.0f, "floatFrac" to 5.5f)),
        )
        Assert.assertEquals(
            listOf("1" to "one", "2" to "two"),
            customFieldEntries(mapOf(2 to "two", 1 to "one")),
        )
    }

    @Test
    fun `keys sorted case-insensitively`() {
        val result = customFieldEntries(mapOf("b" to "2", "C" to "3", "a" to "1", "B2" to "4"))
        Assert.assertEquals(listOf("a", "b", "B2", "C"), result.map { it.first })
    }

    @Test
    fun `null and blank values are dropped`() {
        val result =
            customFieldEntries(
                mapOf(
                    "null" to null,
                    "blank" to "   ",
                    "emptyList" to emptyList<String>(),
                    "kept" to " value ",
                ),
            )
        Assert.assertEquals(listOf("kept" to "value"), result)
    }
}

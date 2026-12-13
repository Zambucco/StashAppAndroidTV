package com.github.damontecres.stashapp.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The fuzzy matcher behind the title splitter is reused by the music-service tagger and the venue/location finder,
 * so these tests pin the rules those callers rely on: exact wins, ambiguous names are refused, and single words are
 * never matched on a hunch.
 */
class NameMatchTest {
    @Test
    fun `exact name wins over a fuzzy lookalike`() {
        assertEquals(
            "Rocking Chair Festival",
            NameMatch.best("Rocking Chair Festival", listOf("Rockin Chair Fest", "Rocking Chair Festival")),
        )
        assertTrue(NameMatch.matches("rocking chair festival", "Rocking Chair Festival"))
    }

    @Test
    fun `a misspelt venue still resolves to the stored one`() {
        assertEquals(
            "Rocking Chair Festival",
            NameMatch.best("Rockin Chair 2016", listOf("Rocking Chair Festival", "The Two Pigs")),
        )
        assertEquals(
            "Backwater Roll Blues Band",
            NameMatch.best("The Backwater Roll Blues Band", listOf("Backwater Roll Blues Band", "Big Boss Man")),
        )
    }

    @Test
    fun `ambiguous names are refused instead of guessed`() {
        assertNull(
            NameMatch.best(
                "Rockin Chair Festival",
                listOf("Rocking Chair Festival 2019", "Rockin Chair Festival 2020"),
            ),
        )
        assertNull(NameMatch.best("Rockin Chair Festival", emptyList()))
        assertNull(NameMatch.best("Shake Your Money Maker", listOf("Rocking Chair Festival", "The Two Pigs")))
    }

    @Test
    fun `single word names are never fuzzy matched`() {
        assertNull(NameMatch.best("Tavrn", listOf("Tavern")))
        assertNull(NameMatch.best("Chair", listOf("Rocking Chair Festival")))
        assertNull(NameMatch.best("The", listOf("The Two Pigs")))
    }

    @Test
    fun `similarity ranks the closest online result first`() {
        val query = "Two Pigs Alton"
        val closest = NameMatch.similarity(query, "The Two Pigs, Alton, Hampshire")
        val further = NameMatch.similarity(query, "The Pig & Whistle, Alton")
        val unrelated = NameMatch.similarity(query, "Rocking Chair Festival, Alton")
        assertTrue("closest should outrank the pub: $closest vs $further", closest > further)
        assertTrue("closest should outrank the festival: $closest vs $unrelated", closest > unrelated)
        assertEquals(0.0, NameMatch.similarity(query, ""), 0.0)
        assertTrue(NameMatch.similarity("Alton", "Alton") > 0.9)
    }

    @Test
    fun `search term finds both spellings on the server`() {
        assertEquals("rockin", NameMatch.searchTerm("Rockin Chair 2016"))
        assertEquals("rockin", NameMatch.searchTerm("Rocking Chair Festival"))
        assertEquals("backwa", NameMatch.searchTerm("Backwater Roll Blues Band"))
        assertNull(NameMatch.searchTerm("Live at The"))
    }
}

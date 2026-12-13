package com.github.damontecres.stashapp.util

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Checks [PerformanceTitleParser] against `src/test/resources/title-cases.json`, the same fixture
 * `tools/TitleSplit/Invoke-TitleSplit.ps1` uses, so the Kotlin parser and the PowerShell tool cannot drift apart.
 */
class PerformanceTitleParserTest {
    private val fixture: JsonObject by lazy {
        val stream =
            javaClass.classLoader?.getResourceAsStream("title-cases.json")
                ?: error("title-cases.json is missing from the test resources")
        Json.parseToJsonElement(stream.bufferedReader().use { it.readText() }).jsonObject
    }

    private val knownEntities: KnownEntities by lazy {
        val known = fixture.getValue("known").jsonObject
        KnownEntities(
            artists = known.strings("artists"),
            venues = known.strings("venues"),
            festivals = known.strings("festivals"),
        )
    }

    private val cases: List<JsonObject> get() = fixture.getValue("cases").jsonArray.map { it.jsonObject }

    @Test
    fun `fixture cases are split as expected`() {
        val titles = cases.map { it.string("title") }
        val results = PerformanceTitleParser.derive(titles, knownEntities)
        assertEquals(titles.size, results.size)
        cases.forEachIndexed { index, case ->
            val actual = results[index]
            val expect = case.getValue("expect").jsonObject
            val label = "${case.string("name")} :: ${actual.rawTitle}"

            expect["status"]?.let { assertEquals(label, it.jsonPrimitive.content, actual.status.name) }
            expect["confidence"]?.let { assertEquals(label, it.jsonPrimitive.content, actual.confidence.name) }
            expect["precision"]?.let { assertEquals(label, it.jsonPrimitive.content, actual.precision.name) }
            expect["song"]?.let { assertEquals(label, it.nullableString(), actual.song) }
            expect["venue"]?.let { assertEquals(label, it.nullableString(), actual.venue) }
            expect["festival"]?.let { assertEquals(label, it.nullableString(), actual.festival) }
            expect["date"]?.let { assertEquals(label, it.nullableString(), actual.date) }
            expect["artists"]?.let { assertEquals(label, it.strings(), actual.artists) }
            expect["leftovers"]?.let { assertEquals(label, it.strings(), actual.leftovers) }
            expect["proposed"]?.let {
                val proposed = actual.proposedEntities.map { entity -> "${entity.type}:${entity.name}" }
                assertEquals(label, it.strings(), proposed)
            }
            expect["needsSong"]?.let { assertEquals(label, it.jsonPrimitive.content.toBoolean(), actual.needsSong) }
            expect["notesContain"]?.let { expected ->
                expected.strings().forEach { note ->
                    assertTrue("$label missing note $note in ${actual.notes}", actual.notes.any { it.contains(note) })
                }
            }
        }
    }

    @Test
    fun `cleanTitle strips clip numbers resolutions extensions and duplicate markers`() {
        assertEquals(
            "Backwater Roll Blues Band - The Platform Tavern",
            PerformanceTitleParser.cleanTitle(
                "Clip 002 - Backwater Roll Blues Band - The Platform Tavern - 1920x1080 (1)",
            ),
        )
        assertEquals(
            "Backwater Roll Blues Band - The Platform Tavern",
            PerformanceTitleParser.cleanTitle("Backwater Roll Blues Band - The Platform Tavern (Festie Man)"),
        )
        assertEquals("Song", PerformanceTitleParser.cleanTitle("Song.mp4"))
        assertEquals("", PerformanceTitleParser.cleanTitle("Clip 003"))
        assertEquals(
            "Backwater Roll Blues Band - The 1865 - 24/06/2016",
            PerformanceTitleParser.cleanTitle("  Backwater Roll Blues Band  -  The 1865  -  24/06/2016  "),
        )
    }

    @Test
    fun `extractDate understands the formats used by the library`() {
        mapOf(
            "2016-05-01" to ("2016-05-01" to DatePrecision.DAY),
            "2016-09" to ("2016-09-01" to DatePrecision.MONTH),
            "September 2016" to ("2016-09-01" to DatePrecision.MONTH),
            "Sept 2016" to ("2016-09-01" to DatePrecision.MONTH),
            "jan 2017" to ("2017-01-01" to DatePrecision.MONTH),
            "24/06/2016" to ("2016-06-24" to DatePrecision.DAY),
            "05/13/2016" to ("2016-05-13" to DatePrecision.DAY),
            "1.7.16" to ("2016-07-01" to DatePrecision.DAY),
            "2016" to ("2016-01-01" to DatePrecision.YEAR),
        ).forEach { (input, expected) ->
            val parsed = PerformanceTitleParser.extractDate(input)?.first
            assertEquals(input, expected, parsed?.iso to parsed?.precision)
        }
    }

    @Test
    fun `names and garbage are not treated as dates`() {
        assertNull(PerformanceTitleParser.extractDate("The 1865"))
        assertNull(PerformanceTitleParser.extractDate("Various Artists"))
        assertNull(PerformanceTitleParser.extractDate("22.0-7.-17"))
        assertNull(PerformanceTitleParser.extractDate("2016-13-01"))
        assertNull(PerformanceTitleParser.extractDate("Clip 001"))
    }

    @Test
    fun `extractDate keeps the text around the date`() {
        val parsed = PerformanceTitleParser.extractDate("The Platform Tavern 2016-05-01")
        assertEquals("2016-05-01", parsed?.first?.iso)
        assertEquals("The Platform Tavern", parsed?.second)
    }

    @Test
    fun `entityKey ignores case punctuation and a leading the`() {
        assertEquals(
            PerformanceTitleParser.entityKey("The Great British Rhythm & Blues Festival"),
            PerformanceTitleParser.entityKey("great british rhythm and blues festival"),
        )
        assertEquals("The 1865", "The ${PerformanceTitleParser.entityKey("The 1865")}")
    }

    @Test
    fun `fuzzy tokens drop filler type words and numbers`() {
        assertEquals(listOf("rockin", "chair"), PerformanceTitleParser.fuzzyTokens("Rockin Chair 2016"))
        assertEquals(listOf("rocking", "chair"), PerformanceTitleParser.fuzzyTokens("Rocking Chair Festival"))
        assertEquals(listOf("two", "pigs"), PerformanceTitleParser.fuzzyTokens("The Two Pigs"))
    }

    @Test
    fun `fuzzy names tolerate a missing letter but not a different name`() {
        assertTrue(PerformanceTitleParser.fuzzyNameMatches("Rockin Chair 2016", "Rocking Chair Festival"))
        assertTrue(PerformanceTitleParser.fuzzyNameMatches("Backwater Roll Blues Band", "the backwater roll blues bands"))
        assertTrue(PerformanceTitleParser.fuzzyNameMatches("Rockin Chair Fest 2016", "Rocking Chair Festival"))
        // different names never become one
        assertFalse(PerformanceTitleParser.fuzzyNameMatches("Shake Your Money Maker", "Backwater Roll Blues Band"))
        assertFalse(PerformanceTitleParser.fuzzyNameMatches("Big Boss Man", "Rocking Chair Festival"))
        // too short / too small a share of the longer name
        assertFalse(PerformanceTitleParser.fuzzyNameMatches("Chair", "Rocking Chair Festival"))
        assertFalse(PerformanceTitleParser.fuzzyNameMatches("Blues Band", "Backwater Roll Blues Band"))
    }

    @Test
    fun `fuzzy matching only breaks exact-pass ties`() {
        // A clean exact split is never revisited
        val alone =
            PerformanceTitleParser
                .derive(listOf("Big Boss Man - The Two Pigs"), knownEntities)
                .single()
        assertEquals("Big Boss Man", alone.song)
        assertEquals("The Two Pigs", alone.venue)
        assertEquals(TitleStatus.READY, alone.status)

        // Two candidates: the fuzzy pass resolves the repeated festival and leaves one song
        val ambiguous =
            PerformanceTitleParser
                .derive(
                    listOf(
                        "Rockin Chair 2016 - Big Boss Man - Backwater Roll Blues Band - " +
                            "Backwater Roll Blues Band @ Rocking Chair Festival (August 2016)",
                    ),
                    knownEntities,
                ).single()
        assertEquals(TitleStatus.READY, ambiguous.status)
        assertEquals("Big Boss Man", ambiguous.song)
        assertEquals(listOf("Backwater Roll Blues Band"), ambiguous.artists)
        assertEquals("Rocking Chair Festival", ambiguous.festival)
        assertEquals("2016-08-01", ambiguous.date)
        assertEquals(TitleConfidence.HIGH, ambiguous.confidence)
        assertTrue(ambiguous.notes.contains("fuzzy_festival:Rocking Chair Festival"))
        assertTrue(ambiguous.notes.any { it.startsWith("second_festival") })

        // The fuzzy pass may never swallow the song: two festival mentions and nothing left stays for review
        val swallowed =
            PerformanceTitleParser
                .derive(
                    listOf("Rockin Chair 2019 - Rocking Chair 2021 - Backwater Roll Blues Band"),
                    knownEntities,
                ).single()
        assertEquals(TitleStatus.REVIEW, swallowed.status)
        assertNull(swallowed.song)
        assertTrue(swallowed.notes.contains("multiple_song_candidates"))
    }

    @Test
    fun `song artist venue and full date is a clean split`() {
        val result =
            PerformanceTitleParser
                .derive(
                    listOf("Shake Your Money Maker - Backwater Roll Blues Band - The Two Pigs - 2015-12-28"),
                    knownEntities,
                ).single()
        assertEquals(TitleStatus.READY, result.status)
        assertEquals("Shake Your Money Maker", result.song)
        assertEquals(listOf("Backwater Roll Blues Band"), result.artists)
        assertEquals("The Two Pigs", result.venue)
        assertNull(result.festival)
        assertEquals("2015-12-28", result.date)
        assertEquals(DatePrecision.DAY, result.precision)
        assertEquals("Shake Your Money Maker", result.titleToApply)
    }

    @Test
    fun `repeats at the threshold become entities instead of songs`() {
        val titles = listOf("Song A - The Boathouse Inn", "Song B - The Boathouse Inn")

        val loose = PerformanceTitleParser.derive(titles, minRepeats = 2)
        assertEquals(listOf("Song A", "Song B"), loose.map { it.song })
        assertEquals(listOf("The Boathouse Inn", "The Boathouse Inn"), loose.map { it.venue })
        assertTrue(loose.all { it.status == TitleStatus.READY })

        val strict = PerformanceTitleParser.derive(titles, minRepeats = 5)
        assertNull(strict[0].venue)
        assertNull(strict[0].song)
        assertEquals(TitleStatus.REVIEW, strict[0].status)
        assertTrue(strict[0].notes.contains("multiple_song_candidates"))
    }

    @Test
    fun `ready rows without a song get the unknown marker`() {
        val result =
            PerformanceTitleParser
                .derive(
                    listOf("Backwater Roll Blues Band - The Platform Tavern - 2016-05-01"),
                    knownEntities,
                ).single()
        assertEquals(TitleStatus.READY, result.status)
        assertTrue(result.needsSong)
        assertEquals(UNKNOWN_SONG_MARKER, result.titleToApply)
        assertTrue(result.hasChanges)
    }

    @Test
    fun `review rows are never written`() {
        val result = PerformanceTitleParser.derive(List(3) { "The Running Man" }).first()
        assertEquals(TitleStatus.REVIEW, result.status)
        assertNull(result.titleToApply)
        assertFalse(result.needsSong)
        assertFalse(result.hasChanges)
    }

    @Test
    fun `already marked titles are recognised`() {
        assertTrue(isUnknownSongTitle("♪ Unknown"))
        assertTrue(isUnknownSongTitle("  ♪ Nobody knows "))
        assertFalse(isUnknownSongTitle("Unknown"))
        assertFalse(isUnknownSongTitle(null))
    }

    @Test
    fun `humanReadableNote formats machine notes cleanly`() {
        assertEquals("Matched festival: Rocking Chair Festival", PerformanceTitleParser.humanReadableNote("fuzzy_festival:Rocking Chair Festival"))
        assertEquals("Matched venue: The Two Pigs", PerformanceTitleParser.humanReadableNote("fuzzy_venue:The Two Pigs"))
        assertEquals("Matched artist: Big Boss Man", PerformanceTitleParser.humanReadableNote("fuzzy_artist:Big Boss Man"))
        assertEquals("Extra festival ignored", PerformanceTitleParser.humanReadableNote("second_festival:rocking chair festival"))
        assertEquals("Artist missing", PerformanceTitleParser.humanReadableNote("artist_missing"))
        assertEquals("Multiple song candidates", PerformanceTitleParser.humanReadableNote("multiple_song_candidates"))
        assertEquals(
            "Matched festival: Rocking Chair Festival • Artist missing",
            PerformanceTitleParser.humanReadableNotes(listOf("fuzzy_festival:Rocking Chair Festival", "artist_missing")),
        )
    }
}

private fun JsonObject.string(key: String): String = getValue(key).jsonPrimitive.content

private fun JsonObject.strings(key: String): List<String> = getValue(key).jsonArray.map { it.jsonPrimitive.content }

private fun JsonElement.strings(): List<String> = jsonArray.map { it.jsonPrimitive.content }

private fun JsonElement?.nullableString(): String? = if (this == null || this is JsonNull) null else jsonPrimitive.content

package com.github.damontecres.stashapp

import com.apollographql.apollo.api.Optional
import com.github.damontecres.stashapp.api.ScrapeSinglePerformerQuery
import com.github.damontecres.stashapp.api.ScrapeSingleSceneQuery
import com.github.damontecres.stashapp.api.type.CircumcisedEnum
import com.github.damontecres.stashapp.api.type.GenderEnum
import com.github.damontecres.stashapp.api.type.StashIDInput
import com.github.damontecres.stashapp.util.BatchIdentifyOptions
import com.github.damontecres.stashapp.util.BatchSceneItem
import com.github.damontecres.stashapp.util.SceneApplyOptions
import com.github.damontecres.stashapp.util.SceneScrapeContext
import com.github.damontecres.stashapp.util.TaggerSource
import com.github.damontecres.stashapp.util.TaggerUtils
import org.junit.Assert
import org.junit.Test

class TaggerEngineTest {
    @Test
    fun `sortSceneSources prioritizes StashDB then PornDB then JavStash then others`() {
        val input =
            listOf(
                TaggerSource(id = "scraper:other", name = "Aylo Scraper", scraperId = "aylo"),
                TaggerSource(id = "stashbox:jav", name = "JavStash", stashBoxEndpoint = "https://javstash.org/graphql"),
                TaggerSource(id = "stashbox:tpdb", name = "ThePornDB", stashBoxEndpoint = "https://theporndb.net/graphql"),
                TaggerSource(id = "scraper:nude", name = "TheNude", scraperId = "thenude"),
                TaggerSource(id = "stashbox:stashdb", name = "StashDB", stashBoxEndpoint = "https://stashdb.org/graphql"),
                TaggerSource(id = "stashbox:fans", name = "FansDB", stashBoxEndpoint = "https://fansdb.cc/graphql"),
            )

        val sorted = TaggerUtils.sortSceneSources(input).map { it.name }
        Assert.assertEquals(
            listOf("StashDB", "ThePornDB", "JavStash", "FansDB", "Aylo Scraper", "TheNude"),
            sorted,
        )
    }

    @Test
    fun `sortPerformerSources prioritizes StashDB then TheNude then PornDB then JavStash`() {
        val input =
            listOf(
                TaggerSource(id = "scraper:iafd", name = "IAFD", scraperId = "iafd"),
                TaggerSource(id = "stashbox:jav", name = "JavStash", stashBoxEndpoint = "https://javstash.org/graphql"),
                TaggerSource(id = "stashbox:tpdb", name = "PornDB", stashBoxEndpoint = "https://theporndb.net/graphql"),
                TaggerSource(id = "scraper:thenude", name = "TheNude", scraperId = "thenude"),
                TaggerSource(id = "stashbox:stashdb", name = "StashDB", stashBoxEndpoint = "https://stashdb.org/graphql"),
                TaggerSource(id = "stashbox:pmv", name = "PMVStash", stashBoxEndpoint = "https://pmvstash.org/graphql"),
            )

        val sorted = TaggerUtils.sortPerformerSources(input).map { it.name }
        Assert.assertEquals(
            listOf("StashDB", "TheNude", "PornDB", "JavStash", "PMVStash", "IAFD"),
            sorted,
        )
    }

    @Test
    fun `parseGender normalizes common scraper values`() {
        Assert.assertEquals(GenderEnum.FEMALE, TaggerUtils.parseGender("Female"))
        Assert.assertEquals(GenderEnum.MALE, TaggerUtils.parseGender("m"))
        Assert.assertEquals(GenderEnum.TRANSGENDER_FEMALE, TaggerUtils.parseGender("trans-female"))
        Assert.assertEquals(GenderEnum.TRANSGENDER_MALE, TaggerUtils.parseGender("Transgender Male"))
        Assert.assertEquals(GenderEnum.NON_BINARY, TaggerUtils.parseGender("nonbinary"))
        Assert.assertEquals(GenderEnum.INTERSEX, TaggerUtils.parseGender("INTERSEX"))
        Assert.assertNull(TaggerUtils.parseGender("unknown"))
        Assert.assertNull(TaggerUtils.parseGender(null))
    }

    @Test
    fun `parseCircumcised handles cut uncut and invalid`() {
        Assert.assertEquals(CircumcisedEnum.CUT, TaggerUtils.parseCircumcised("cut"))
        Assert.assertEquals(CircumcisedEnum.UNCUT, TaggerUtils.parseCircumcised("UNCUT"))
        Assert.assertNull(TaggerUtils.parseCircumcised("n/a"))
        Assert.assertNull(TaggerUtils.parseCircumcised(null))
    }

    @Test
    fun `parseIntMetric and parseFloatMetric extract positive values`() {
        Assert.assertEquals(168, TaggerUtils.parseIntMetric("168 cm"))
        Assert.assertEquals(52, TaggerUtils.parseIntMetric("52"))
        Assert.assertNull(TaggerUtils.parseIntMetric("0"))
        Assert.assertNull(TaggerUtils.parseIntMetric("unknown"))

        Assert.assertEquals(15.5, TaggerUtils.parseFloatMetric("15.5 cm")!!, 0.001)
        Assert.assertNull(TaggerUtils.parseFloatMetric("0.0"))
        Assert.assertNull(TaggerUtils.parseFloatMetric(null))
    }

    @Test
    fun `parseAliases and mergeUniqueStrings deduplicate case-insensitively`() {
        val parsed = TaggerUtils.parseAliases("Jane Doe, jane doe, Janey\nJ. Doe, ")
        Assert.assertEquals(listOf("Jane Doe", "Janey", "J. Doe"), parsed)

        val merged =
            TaggerUtils.mergeUniqueStrings(
                existing = listOf("https://stashdb.org/scenes/1", "Alice"),
                added = listOf("alice", "https://theporndb.net/scenes/2", ""),
            )
        Assert.assertEquals(
            listOf("https://stashdb.org/scenes/1", "Alice", "https://theporndb.net/scenes/2"),
            merged,
        )
    }

    @Test
    fun `mergeStashIds preserves existing endpoints and updates matching endpoint`() {
        val merged =
            TaggerUtils.mergeStashIds(
                existing =
                    listOf(
                        "https://stashdb.org/graphql" to "old-id",
                        "https://theporndb.net/graphql" to "tpdb-1",
                    ),
                endpoint = "https://stashdb.org/graphql",
                remoteSiteId = "new-id",
            )
        Assert.assertEquals(
            listOf(
                StashIDInput(endpoint = "https://stashdb.org/graphql", stash_id = "new-id"),
                StashIDInput(endpoint = "https://theporndb.net/graphql", stash_id = "tpdb-1"),
            ),
            merged,
        )
    }

    @Test
    fun `needsPerformerHydration handles StashBox, local stubs, and complete results`() {
        val stashBox =
            TaggerSource(
                id = "stashbox:stashdb",
                name = "StashDB",
                stashBoxEndpoint = "https://stashdb.org/graphql",
                supportsFragment = true,
                supportsName = true,
            )
        val theNude =
            TaggerSource(
                id = "scraper:TheNude_Performer",
                name = "TheNude Performer",
                scraperId = "TheNude_Performer",
                supportsFragment = false,
                supportsName = true,
                supportsUrl = true,
            )
        val nameOnly =
            TaggerSource(
                id = "scraper:name_only",
                name = "NameOnly",
                scraperId = "name_only",
                supportsFragment = false,
                supportsName = true,
                supportsUrl = false,
            )

        val stub =
            performerResult(
                name = "Riley Reid",
                urls = listOf("https://www.thenude.com/Riley Reid_22294.htm"),
            )
        val complete =
            stub.copy(
                birthdate = "1991-07-09",
                images = listOf("data:image/jpeg;base64,AAA"),
            )
        val missingImageOnly =
            stub.copy(
                birthdate = "1991-07-09",
                images = emptyList(),
            )

        Assert.assertFalse(TaggerUtils.needsPerformerHydration(stashBox, stub))
        Assert.assertTrue(TaggerUtils.needsPerformerHydration(theNude, stub))
        Assert.assertTrue(TaggerUtils.needsPerformerHydration(theNude, missingImageOnly))
        Assert.assertFalse(TaggerUtils.needsPerformerHydration(theNude, complete))
        Assert.assertFalse(TaggerUtils.needsPerformerHydration(nameOnly, stub))
    }

    @Test
    fun `needsSceneHydration handles StashBox, local stubs, and rich results`() {
        val stashBox =
            TaggerSource(
                id = "stashbox:stashdb",
                name = "StashDB",
                stashBoxEndpoint = "https://stashdb.org/graphql",
            )
        val freeones =
            TaggerSource(
                id = "scraper:FreeonesCommunity",
                name = "FreeonesCommunity",
                scraperId = "FreeonesCommunity",
                supportsFragment = false,
                supportsName = true,
                supportsUrl = true,
            )

        val stub =
            sceneResult(
                title = "Sample Scene",
                urls = listOf("https://www.freeones.com/vod/sample"),
                image = "https://example.com/thumb.jpg",
            )
        val rich = stub.copy(date = "2024-01-01", details = "Full description")

        Assert.assertFalse(TaggerUtils.needsSceneHydration(stashBox, stub))
        Assert.assertTrue(TaggerUtils.needsSceneHydration(freeones, stub))
        Assert.assertFalse(TaggerUtils.needsSceneHydration(freeones, rich))
    }

    @Test
    fun `buildPerformerHydrationInput and buildSceneHydrationInput populate urls, legacy url, and remote_site_id`() {
        val perfInput =
            TaggerUtils.buildPerformerHydrationInput(
                performerResult(
                    name = "Riley Reid",
                    urls = listOf("https://www.thenude.com/Riley Reid_22294.htm"),
                    remoteSiteId = "22294",
                ),
            )
        Assert.assertEquals(Optional.present("Riley Reid"), perfInput.name)
        Assert.assertEquals(Optional.present("https://www.thenude.com/Riley Reid_22294.htm"), perfInput.url)
        Assert.assertEquals(
            Optional.present(listOf("https://www.thenude.com/Riley Reid_22294.htm")),
            perfInput.urls,
        )
        Assert.assertEquals(Optional.present("22294"), perfInput.remote_site_id)

        val sceneInput =
            TaggerUtils.buildSceneHydrationInput(
                sceneResult(
                    title = "Sample Scene",
                    urls = listOf("https://www.freeones.com/vod/sample"),
                    remoteSiteId = "vod-123",
                ),
            )
        Assert.assertEquals(Optional.present("Sample Scene"), sceneInput.title)
        Assert.assertEquals(Optional.present("https://www.freeones.com/vod/sample"), sceneInput.url)
        Assert.assertEquals(
            Optional.present(listOf("https://www.freeones.com/vod/sample")),
            sceneInput.urls,
        )
        Assert.assertEquals(Optional.present("vod-123"), sceneInput.remote_site_id)
    }

    @Test
    fun `formatScrapeError maps 403, script EOF, and unsupported errors to readable messages`() {
        Assert.assertEquals(
            "Freeones was blocked by the remote site (HTTP 403) on your Stash server.",
            TaggerUtils.formatScrapeError(
                "Freeones",
                "Error in ScrapeSinglePerformer: error while name scraping: http error 403:Forbidden",
            ),
        )
        Assert.assertEquals(
            "Babepedia (Docker) failed to execute on your Stash server. Check the scraper setup in Stash.",
            TaggerUtils.formatScrapeError(
                "Babepedia (Docker)",
                "Error in ScrapeSinglePerformer: could not unmarshal json from script output: EOF",
            ),
        )
        Assert.assertEquals(
            "Local Scraper does not support this scrape mode on your Stash server.",
            TaggerUtils.formatScrapeError("Local Scraper", "not implemented"),
        )
    }

    @Test
    fun `normalizeScrapedPerformerIdentity extracts TheNude main name from URL and keeps aliases separate`() {
        val identity =
            TaggerUtils.normalizeScrapedPerformerIdentity(
                rawName = "Elena D , Mia I , Mila , Mila Azil , Mila Azul , Milla , Milla Azul , Mylen Branna",
                rawAliases = null,
                urls = listOf("https://www.thenude.com/Mila Azul_31305.htm"),
            )
        Assert.assertEquals("Mila Azul", identity.name)
        Assert.assertFalse(identity.aliases.any { it.equals("Mila Azul", ignoreCase = true) })
        Assert.assertEquals(
            listOf("Elena D", "Mia I", "Mila", "Mila Azil", "Milla", "Milla Azul", "Mylen Branna"),
            identity.aliases,
        )
    }

    @Test
    fun `normalizeScrapedPerformerIdentity separates unhydrated Abril alias list and deduplicates hydrated main name`() {
        val unhydrated =
            TaggerUtils.normalizeScrapedPerformerIdentity(
                rawName = "Abril , Joana Melo",
                rawAliases = null,
                urls = listOf("https://www.thenude.com/Abril_44365.htm"),
            )
        Assert.assertEquals("Abril", unhydrated.name)
        Assert.assertEquals(listOf("Joana Melo"), unhydrated.aliases)

        val hydrated =
            TaggerUtils.normalizeScrapedPerformerIdentity(
                rawName = "Abril",
                rawAliases = "Abril, Joana Melo",
                urls = listOf("https://www.thenude.com/Abril_44365.htm"),
            )
        Assert.assertEquals("Abril", hydrated.name)
        Assert.assertEquals(listOf("Joana Melo"), hydrated.aliases)
    }

    @Test
    fun `normalizeScrapedPerformerIdentity falls back to existing name or first entry without URL and preserves single names`() {
        val matchedFallback =
            TaggerUtils.normalizeScrapedPerformerIdentity(
                rawName = "Alias One, Stage Name, Alias Two",
                rawAliases = "Extra Alias",
                urls = emptyList(),
                fallbackName = "Stage Name",
            )
        Assert.assertEquals("Stage Name", matchedFallback.name)
        Assert.assertEquals(listOf("Extra Alias", "Alias One", "Alias Two"), matchedFallback.aliases)

        val firstFallback =
            TaggerUtils.normalizeScrapedPerformerIdentity(
                rawName = "Primary Name, Second Name",
                rawAliases = null,
                urls = null,
                fallbackName = null,
            )
        Assert.assertEquals("Primary Name", firstFallback.name)
        Assert.assertEquals(listOf("Second Name"), firstFallback.aliases)

        val cleanSingle =
            TaggerUtils.normalizeScrapedPerformerIdentity(
                rawName = "Jane Doe",
                rawAliases = "Jane Doe, J. Doe",
            )
        Assert.assertEquals("Jane Doe", cleanSingle.name)
        Assert.assertEquals(listOf("J. Doe"), cleanSingle.aliases)
    }

    private fun performerResult(
        name: String? = null,
        urls: List<String>? = null,
        birthdate: String? = null,
        images: List<String>? = null,
        remoteSiteId: String? = null,
    ) = ScrapeSinglePerformerQuery.ScrapeSinglePerformer(
        stored_id = null,
        name = name,
        disambiguation = null,
        gender = null,
        urls = urls,
        birthdate = birthdate,
        death_date = null,
        ethnicity = null,
        country = null,
        eye_color = null,
        hair_color = null,
        height = null,
        weight = null,
        measurements = null,
        fake_tits = null,
        penis_length = null,
        circumcised = null,
        career_start = null,
        career_end = null,
        tattoos = null,
        piercings = null,
        aliases = null,
        images = images,
        details = null,
        remote_site_id = remoteSiteId,
        tags = null,
    )

    private fun sceneResult(
        title: String? = null,
        urls: List<String>? = null,
        date: String? = null,
        details: String? = null,
        image: String? = null,
        remoteSiteId: String? = null,
    ) = ScrapeSingleSceneQuery.ScrapeSingleScene(
        title = title,
        code = null,
        details = details,
        director = null,
        urls = urls,
        date = date,
        image = image,
        remote_site_id = remoteSiteId,
        duration = null,
        studio = null,
        tags = null,
        performers = null,
    )

    @Test
    fun `SceneApplyOptions and BatchIdentifyOptions default markOrganized to true`() {
        Assert.assertTrue(SceneApplyOptions().markOrganized)
        Assert.assertTrue(BatchIdentifyOptions().setOrganized)
    }

    @Test
    fun `BatchSceneItem displayTitle prefers title then basename then id`() {
        Assert.assertEquals(
            "My Scene",
            BatchSceneItem("1", "My Scene", "file.mp4", null, false).displayTitle,
        )
        Assert.assertEquals(
            "file.mp4",
            BatchSceneItem("2", "  ", "file.mp4", null, false).displayTitle,
        )
        Assert.assertEquals(
            "Scene #3",
            BatchSceneItem("3", null, null, null, false).displayTitle,
        )
    }

    @Test
    fun `TaggerSource toIdentifySourceInput maps stashbox and scraper sources`() {
        val stashBox = TaggerSource(id = "sb1", name = "StashDB", stashBoxEndpoint = "https://stashdb.org/graphql")
        val scraper = TaggerSource(id = "sc1", name = "Custom", scraperId = "custom_scraper")

        Assert.assertEquals(
            Optional.present("https://stashdb.org/graphql"),
            stashBox.toIdentifySourceInput().source.stash_box_endpoint,
        )
        Assert.assertEquals(
            Optional.present("custom_scraper"),
            scraper.toIdentifySourceInput().source.scraper_id,
        )
    }

    @Test
    fun `extractSceneCode and cleanSceneSearchQuery clean filenames and extract JAV codes`() {
        Assert.assertEquals("SSIS-123", TaggerUtils.extractSceneCode("[Studio] SSIS-123.1080p.mp4"))
        Assert.assertEquals("ABP-987", TaggerUtils.extractSceneCode("abp-987_uncensored.mkv"))
        Assert.assertNull(TaggerUtils.extractSceneCode("Regular Scene Title.mp4"))

        Assert.assertEquals(
            "My Scene 2024",
            TaggerUtils.cleanSceneSearchQuery("My.Scene_2024.1080p.x264.mp4"),
        )
    }

    @Test
    fun `buildSceneFragmentInput populates code, title, and urls from context and fallback`() {
        val input =
            TaggerUtils.buildSceneFragmentInput(
                context = SceneScrapeContext(urls = listOf("https://www.javlibrary.com/en/?v=javli123")),
                fallbackQuery = "SSIS-456.1080p.mp4",
            )
        Assert.assertEquals(Optional.present("SSIS-456"), input.title)
        Assert.assertEquals(Optional.present("SSIS-456"), input.code)
        Assert.assertEquals(
            Optional.present(listOf("https://www.javlibrary.com/en/?v=javli123")),
            input.urls,
        )
    }

    @Test
    fun `needsSceneHydration supports URL-only scrapers and date-only stubs`() {
        val urlOnly =
            TaggerSource(
                id = "scraper:babepedia",
                name = "Babepedia",
                scraperId = "babepedia",
                supportsFragment = false,
                supportsName = false,
                supportsUrl = true,
            )
        val dateOnlyStub =
            sceneResult(
                title = "Sample",
                urls = listOf("https://www.babepedia.com/scene/1"),
                date = "2024-05-01",
            )
        Assert.assertTrue(TaggerUtils.needsSceneHydration(urlOnly, dateOnlyStub))
    }

    @Test
    fun `musicEventsMode excludes adult sources and prioritizes music and event scrapers`() {
        val sources =
            listOf(
                TaggerSource("stashbox:https://stashdb.org/graphql", "StashDB.org", stashBoxEndpoint = "https://stashdb.org/graphql"),
                TaggerSource("stashbox:https://theporndb.net/graphql", "PornDB", stashBoxEndpoint = "https://theporndb.net/graphql"),
                TaggerSource("scraper:javlibrary", "JavLibrary", scraperId = "javlibrary"),
                TaggerSource("scraper:thenude", "TheNude", scraperId = "thenude"),
                TaggerSource("scraper:babepedia", "Babepedia", scraperId = "babepedia"),
                TaggerSource("scraper:youtube", "YouTube (yt-dlp)", scraperId = "youtube"),
                TaggerSource("scraper:tmdb", "TMDB", scraperId = "tmdb"),
                TaggerSource("scraper:discogs", "Discogs", scraperId = "discogs"),
                TaggerSource("scraper:setlistfm", "Setlist.fm", scraperId = "setlistfm"),
                TaggerSource("scraper:musicbrainz", "MusicBrainz", scraperId = "musicbrainz"),
            )

        val sceneSorted = TaggerUtils.sortSceneSources(sources, musicEventsMode = true)
        Assert.assertEquals(
            listOf("MusicBrainz", "Setlist.fm", "Discogs", "TMDB", "YouTube (yt-dlp)"),
            sceneSorted.map { it.name },
        )

        val performerSorted = TaggerUtils.sortPerformerSources(sources, musicEventsMode = true)
        Assert.assertEquals(
            listOf("MusicBrainz", "Setlist.fm", "Discogs", "TMDB", "YouTube (yt-dlp)"),
            performerSorted.map { it.name },
        )
    }

    @Test
    fun `buildSceneFragmentInput skips JAV code extraction in musicEventsMode`() {
        val input =
            TaggerUtils.buildSceneFragmentInput(
                context = null,
                fallbackQuery = "LIVE-2024 Glastonbury Festival.1080p.mp4",
                musicEventsMode = true,
            )
        Assert.assertEquals(Optional.absent(), input.code)
        Assert.assertEquals(Optional.present("LIVE-2024 Glastonbury Festival"), input.title)
    }
}

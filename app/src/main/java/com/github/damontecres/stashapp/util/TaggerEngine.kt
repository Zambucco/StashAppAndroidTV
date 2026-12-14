package com.github.damontecres.stashapp.util

import android.util.Log
import com.apollographql.apollo.api.Optional
import com.github.damontecres.stashapp.api.FindBatchScenesQuery
import com.github.damontecres.stashapp.api.GetSceneQuery
import com.github.damontecres.stashapp.api.PerformerStashIdsQuery
import com.github.damontecres.stashapp.api.SceneStashIdsQuery
import com.github.damontecres.stashapp.api.ScrapeMultiScenesQuery
import com.github.damontecres.stashapp.api.ScrapeSceneURLQuery
import com.github.damontecres.stashapp.api.ScrapeSinglePerformerQuery
import com.github.damontecres.stashapp.api.ScrapeSingleSceneQuery
import com.github.damontecres.stashapp.api.TaggerSourcesQuery
import com.github.damontecres.stashapp.api.fragment.FullSceneData
import com.github.damontecres.stashapp.api.fragment.PerformerData
import com.github.damontecres.stashapp.api.fragment.StudioData
import com.github.damontecres.stashapp.api.fragment.TagData
import com.github.damontecres.stashapp.api.type.CircumcisedEnum
import com.github.damontecres.stashapp.api.type.CriterionModifier
import com.github.damontecres.stashapp.api.type.FindFilterType
import com.github.damontecres.stashapp.api.type.GenderEnum
import com.github.damontecres.stashapp.api.type.IdentifyMetadataInput
import com.github.damontecres.stashapp.api.type.IdentifyMetadataOptionsInput
import com.github.damontecres.stashapp.api.type.IdentifySourceInput
import com.github.damontecres.stashapp.api.type.PerformerCreateInput
import com.github.damontecres.stashapp.api.type.PerformerFilterType
import com.github.damontecres.stashapp.api.type.PerformerUpdateInput
import com.github.damontecres.stashapp.api.type.SceneFilterType
import com.github.damontecres.stashapp.api.type.SceneUpdateInput
import com.github.damontecres.stashapp.api.type.ScrapeContentType
import com.github.damontecres.stashapp.api.type.ScrapeMultiScenesInput
import com.github.damontecres.stashapp.api.type.ScrapeSinglePerformerInput
import com.github.damontecres.stashapp.api.type.ScrapeSingleSceneInput
import com.github.damontecres.stashapp.api.type.ScrapeType
import com.github.damontecres.stashapp.api.type.ScrapedPerformerInput
import com.github.damontecres.stashapp.api.type.ScrapedSceneInput
import com.github.damontecres.stashapp.api.type.ScraperSourceInput
import com.github.damontecres.stashapp.api.type.StashIDInput
import com.github.damontecres.stashapp.api.type.StringCriterionInput
import com.github.damontecres.stashapp.api.type.StudioCreateInput
import com.github.damontecres.stashapp.api.type.StudioFilterType
import com.github.damontecres.stashapp.api.type.TagCreateInput
import com.github.damontecres.stashapp.api.type.TagFilterType
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

data class NormalizedPerformerIdentity(
    val name: String?,
    val aliases: List<String>,
)

data class TaggerSource(
    val id: String,
    val name: String,
    val stashBoxEndpoint: String? = null,
    val scraperId: String? = null,
    val supportsFragment: Boolean = true,
    val supportsName: Boolean = true,
    val supportsUrl: Boolean = false,
) {
    val isStashBox: Boolean get() = stashBoxEndpoint != null

    fun toScraperSourceInput(): ScraperSourceInput =
        if (stashBoxEndpoint != null) {
            ScraperSourceInput(stash_box_endpoint = Optional.present(stashBoxEndpoint))
        } else {
            ScraperSourceInput(scraper_id = Optional.present(scraperId!!))
        }

    fun toIdentifySourceInput(options: IdentifyMetadataOptionsInput? = null): IdentifySourceInput =
        IdentifySourceInput(
            source = toScraperSourceInput(),
            options = Optional.presentIfNotNull(options),
        )
}

data class BatchSceneItem(
    val id: String,
    val title: String?,
    val basename: String?,
    val screenshot: String?,
    val organized: Boolean,
) {
    val displayTitle: String
        get() = title?.takeIf { it.isNotBlank() } ?: basename?.takeIf { it.isNotBlank() } ?: "Scene #$id"
}

data class BatchIdentifyOptions(
    val setOrganized: Boolean = true,
    val setCoverImage: Boolean = true,
    val skipMultipleMatches: Boolean = true,
    val skipSingleNamePerformers: Boolean = true,
)

data class SceneScrapeContext(
    val title: String? = null,
    val code: String? = null,
    val urls: List<String> = emptyList(),
    val date: String? = null,
    val details: String? = null,
    val director: String? = null,
)

fun FullSceneData.toScrapeContext(): SceneScrapeContext =
    SceneScrapeContext(
        title = titleOrFilename?.takeIf { it.isNotBlank() },
        code = code?.takeIf { it.isNotBlank() },
        urls = urls,
        date = date?.takeIf { it.isNotBlank() },
        details = details?.takeIf { it.isNotBlank() },
        director = director?.takeIf { it.isNotBlank() },
    )

data class SceneApplyOptions(
    val applyTitle: Boolean = true,
    val applyDate: Boolean = true,
    val applyCode: Boolean = true,
    val applyDirector: Boolean = true,
    val applyStudio: Boolean = true,
    val applyPerformers: Boolean = true,
    val applyTags: Boolean = true,
    val applyDetails: Boolean = true,
    val applyCover: Boolean = true,
    val applyUrls: Boolean = true,
    val applyStashId: Boolean = true,
    val createMissing: Boolean = true,
    val markOrganized: Boolean = true,
)

data class PerformerApplyOptions(
    val applyName: Boolean = true,
    val applyDisambiguation: Boolean = true,
    val applyAliases: Boolean = true,
    val applyBio: Boolean = true,
    val applyDetails: Boolean = true,
    val applyImage: Boolean = true,
    val applyTags: Boolean = true,
    val applyUrls: Boolean = true,
    val applyStashId: Boolean = true,
    val createMissing: Boolean = true,
)

object TaggerUtils {
    private val INT_REGEX = Regex("""(\d+)""")
    private val FLOAT_REGEX = Regex("""(\d+(?:\.\d+)?)""")
    private val THENUDE_SUFFIX_REGEX = Regex("""_\d+\.html?$""", RegexOption.IGNORE_CASE)
    private val WHITESPACE_REGEX = Regex("""\s+""")

    private fun TaggerSource.haystack(): String =
        buildString {
            append(name)
            append(' ')
            append(id)
            if (!stashBoxEndpoint.isNullOrBlank()) {
                append(' ')
                append(stashBoxEndpoint)
            }
            if (!scraperId.isNullOrBlank()) {
                append(' ')
                append(scraperId)
            }
        }.lowercase()

    fun sortSceneSources(
        sources: List<TaggerSource>,
        musicEventsMode: Boolean = false,
    ): List<TaggerSource> {
        if (musicEventsMode) return sortMusicSources(sources)
        return sources.sortedWith(
            compareBy<TaggerSource> { source ->
                val text = source.haystack()
                when {
                    "stashdb" in text -> 0
                    "porndb" in text || "tpdb" in text -> 1
                    "javstash" in text || "jav" in text -> 2
                    source.isStashBox -> 3
                    else -> 4
                }
            }.thenByDescending { it.isStashBox }.thenBy { it.name.lowercase() },
        )
    }

    /** TMDB / IMDB scrapers only know actors, so they are never offered as performer/artist tagger sources */
    private fun isMovieDbSource(source: TaggerSource): Boolean {
        val text = source.haystack()
        return "tmdb" in text || "imdb" in text || "themoviedb" in text
    }

    fun sortPerformerSources(
        sources: List<TaggerSource>,
        musicEventsMode: Boolean = false,
    ): List<TaggerSource> {
        val sources = sources.filterNot(::isMovieDbSource)
        if (musicEventsMode) return sortMusicSources(sources)
        return sources.sortedWith(
            compareBy<TaggerSource> { source ->
                val text = source.haystack()
                when {
                    "stashdb" in text -> 0
                    "thenude" in text || "the nude" in text -> 1
                    "porndb" in text || "tpdb" in text -> 2
                    "javstash" in text || "jav" in text -> 3
                    source.isStashBox -> 4
                    else -> 5
                }
            }.thenByDescending { it.isStashBox }.thenBy { it.name.lowercase() },
        )
    }

    private val ADULT_SOURCE_KEYWORDS =
        listOf(
            "stashdb",
            "porndb",
            "tpdb",
            "javstash",
            "javlibrary",
            "javbus",
            "r18",
            "thenude",
            "the nude",
            "iafd",
            "babepedia",
            "freeones",
            "indexxx",
            "adult",
            "nsfw",
            "xxx",
        )

    private fun isAdultSource(source: TaggerSource): Boolean {
        val text = source.haystack()
        return ADULT_SOURCE_KEYWORDS.any { it in text } || Regex("""\bjav\b""").containsMatchIn(text)
    }

    private fun sortMusicSources(sources: List<TaggerSource>): List<TaggerSource> =
        sources
            .filterNot(::isAdultSource)
            .sortedWith(
                compareBy<TaggerSource> { source ->
                    val text = source.haystack()
                    when {
                        // Deezer gives the best matches for the GigVault library so far
                        "deezer" in text -> -1
                        "musicbrainz" in text -> 0
                        "setlist" in text -> 1
                        "discogs" in text -> 2
                        "bandcamp" in text -> 3
                        "lastfm" in text || "last.fm" in text -> 4
                        "spotify" in text -> 5
                        "allmusic" in text -> 6
                        "tmdb" in text -> 7
                        "wikipedia" in text -> 8
                        "youtube" in text || "ytdlp" in text || "yt-dlp" in text -> 9
                        else -> 10
                    }
                }.thenBy { it.name.lowercase() },
            )

    fun parseGender(raw: String?): GenderEnum? =
        when (raw?.trim()?.uppercase()?.replace('-', '_')?.replace(' ', '_')) {
            "MALE", "M" -> GenderEnum.MALE
            "FEMALE", "F" -> GenderEnum.FEMALE
            "TRANSGENDER_MALE", "TRANS_MALE", "FTM" -> GenderEnum.TRANSGENDER_MALE
            "TRANSGENDER_FEMALE", "TRANS_FEMALE", "MTF" -> GenderEnum.TRANSGENDER_FEMALE
            "INTERSEX" -> GenderEnum.INTERSEX
            "NON_BINARY", "NONBINARY", "NB" -> GenderEnum.NON_BINARY
            else -> null
        }

    fun parseCircumcised(raw: String?): CircumcisedEnum? =
        when (raw?.trim()?.uppercase()) {
            "CUT" -> CircumcisedEnum.CUT
            "UNCUT" -> CircumcisedEnum.UNCUT
            else -> null
        }

    fun parseIntMetric(raw: String?): Int? {
        if (raw.isNullOrBlank()) return null
        val value = INT_REGEX.find(raw)?.groupValues?.get(1)?.toIntOrNull() ?: return null
        return value.takeIf { it > 0 }
    }

    fun parseFloatMetric(raw: String?): Double? {
        if (raw.isNullOrBlank()) return null
        val value = FLOAT_REGEX.find(raw)?.groupValues?.get(1)?.toDoubleOrNull() ?: return null
        return value.takeIf { it > 0.0 }
    }

    fun parseAliases(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return mergeUniqueStrings(
            emptyList(),
            raw.split(',', ';', '\n', '\r'),
        )
    }

    fun extractTheNudeMainName(urls: List<String>?): String? {
        val rawUrl =
            urls
                .orEmpty()
                .firstOrNull { it.contains("thenude.com", ignoreCase = true) }
                ?: return null
        val withoutQueryOrFragment = rawUrl.substringBefore('?').substringBefore('#').trimEnd('/')
        val segment = withoutQueryOrFragment.substringAfterLast('/')
        if (segment.isBlank()) return null
        val withoutSuffix = THENUDE_SUFFIX_REGEX.replace(segment, "")
        val decoded =
            runCatching {
                URLDecoder.decode(withoutSuffix.replace("+", " "), StandardCharsets.UTF_8.name())
            }.getOrDefault(withoutSuffix.replace("%20", " "))
        return decoded
            .replace(WHITESPACE_REGEX, " ")
            .trim()
            .takeIf { it.isNotEmpty() }
    }

    fun normalizeScrapedPerformerIdentity(
        rawName: String?,
        rawAliases: String?,
        urls: List<String>? = null,
        fallbackName: String? = null,
    ): NormalizedPerformerIdentity {
        val nameCandidates =
            rawName
                ?.split(',', ';', '\n', '\r')
                ?.let { mergeUniqueStrings(emptyList(), it) }
                .orEmpty()

        val mainName: String?
        val extraAliases: List<String>
        if (nameCandidates.size <= 1) {
            mainName = nameCandidates.firstOrNull()
            extraAliases = emptyList()
        } else {
            val urlMainName = extractTheNudeMainName(urls)
            val fallbackTrimmed = fallbackName?.trim()?.takeIf { it.isNotEmpty() }
            mainName =
                when {
                    urlMainName != null -> {
                        val normalizedUrlName = urlMainName.replace('-', ' ')
                        nameCandidates.firstOrNull { candidate ->
                            candidate.equals(urlMainName, ignoreCase = true) ||
                                candidate.replace('-', ' ').equals(normalizedUrlName, ignoreCase = true)
                        } ?: urlMainName
                    }

                    fallbackTrimmed != null -> {
                        nameCandidates.firstOrNull { it.equals(fallbackTrimmed, ignoreCase = true) }
                            ?: nameCandidates.first()
                    }

                    else -> nameCandidates.first()
                }
            extraAliases = nameCandidates.filterNot { it.equals(mainName, ignoreCase = true) }
        }

        val combinedAliases =
            mergeUniqueStrings(parseAliases(rawAliases), extraAliases)
                .filterNot { alias -> mainName != null && alias.equals(mainName, ignoreCase = true) }

        return NormalizedPerformerIdentity(
            name = mainName,
            aliases = combinedAliases,
        )
    }

    fun mergeUniqueStrings(
        existing: List<String>,
        added: List<String>,
    ): List<String> {
        val seen = linkedMapOf<String, String>()
        for (item in existing + added) {
            val trimmed = item.trim()
            if (trimmed.isNotEmpty()) {
                val key = trimmed.lowercase()
                if (!seen.containsKey(key)) {
                    seen[key] = trimmed
                }
            }
        }
        return seen.values.toList()
    }

    fun mergeStashIds(
        existing: List<Pair<String, String>>,
        endpoint: String?,
        remoteSiteId: String?,
    ): List<StashIDInput> {
        val result = linkedMapOf<String, String>()
        for ((ep, id) in existing) {
            if (ep.isNotBlank() && id.isNotBlank()) {
                result[ep] = id
            }
        }
        if (!endpoint.isNullOrBlank() && !remoteSiteId.isNullOrBlank()) {
            result[endpoint] = remoteSiteId
        }
        return result.map { (ep, id) -> StashIDInput(endpoint = ep, stash_id = id) }
    }

    private fun String?.nonBlankOrNull(): String? = this?.trim()?.takeIf { it.isNotEmpty() }

    private fun List<String>?.nonEmptyListOrNull(): List<String>? =
        this?.mapNotNull { it.nonBlankOrNull() }?.takeIf { it.isNotEmpty() }

    fun buildPerformerFragmentInput(
        performer: PerformerData,
        urls: List<String> = emptyList(),
    ): ScrapedPerformerInput {
        val cleanUrls = urls.nonEmptyListOrNull()
        val aliases = performer.alias_list.mapNotNull { it.nonBlankOrNull() }.joinToString(", ").nonBlankOrNull()
        return ScrapedPerformerInput(
            stored_id = Optional.present(performer.id),
            name = Optional.presentIfNotNull(performer.name.nonBlankOrNull()),
            disambiguation = Optional.presentIfNotNull(performer.disambiguation.nonBlankOrNull()),
            gender = Optional.presentIfNotNull(performer.gender?.rawValue?.nonBlankOrNull()),
            url = Optional.presentIfNotNull(cleanUrls?.firstOrNull()),
            urls = Optional.presentIfNotNull(cleanUrls),
            birthdate = Optional.presentIfNotNull(performer.birthdate.nonBlankOrNull()),
            death_date = Optional.presentIfNotNull(performer.death_date.nonBlankOrNull()),
            ethnicity = Optional.presentIfNotNull(performer.ethnicity.nonBlankOrNull()),
            country = Optional.presentIfNotNull(performer.country.nonBlankOrNull()),
            eye_color = Optional.presentIfNotNull(performer.eye_color.nonBlankOrNull()),
            hair_color = Optional.presentIfNotNull(performer.hair_color.nonBlankOrNull()),
            height = Optional.presentIfNotNull(performer.height_cm?.toString()),
            weight = Optional.presentIfNotNull(performer.weight?.toString()),
            measurements = Optional.presentIfNotNull(performer.measurements.nonBlankOrNull()),
            fake_tits = Optional.presentIfNotNull(performer.fake_tits.nonBlankOrNull()),
            penis_length = Optional.presentIfNotNull(performer.penis_length?.toString()),
            circumcised = Optional.presentIfNotNull(performer.circumcised?.rawValue?.nonBlankOrNull()),
            career_start = Optional.presentIfNotNull(performer.career_start?.toString()),
            career_end = Optional.presentIfNotNull(performer.career_end?.toString()),
            tattoos = Optional.presentIfNotNull(performer.tattoos.nonBlankOrNull()),
            piercings = Optional.presentIfNotNull(performer.piercings.nonBlankOrNull()),
            aliases = Optional.presentIfNotNull(aliases),
            details = Optional.presentIfNotNull(performer.details.nonBlankOrNull()),
        )
    }

    fun buildPerformerHydrationInput(match: ScrapeSinglePerformerQuery.ScrapeSinglePerformer): ScrapedPerformerInput {
        val cleanUrls = match.urls.nonEmptyListOrNull()
        return ScrapedPerformerInput(
            stored_id = Optional.presentIfNotNull(match.stored_id.nonBlankOrNull()),
            name = Optional.presentIfNotNull(match.name.nonBlankOrNull()),
            disambiguation = Optional.presentIfNotNull(match.disambiguation.nonBlankOrNull()),
            gender = Optional.presentIfNotNull(match.gender.nonBlankOrNull()),
            url = Optional.presentIfNotNull(cleanUrls?.firstOrNull()),
            urls = Optional.presentIfNotNull(cleanUrls),
            birthdate = Optional.presentIfNotNull(match.birthdate.nonBlankOrNull()),
            death_date = Optional.presentIfNotNull(match.death_date.nonBlankOrNull()),
            ethnicity = Optional.presentIfNotNull(match.ethnicity.nonBlankOrNull()),
            country = Optional.presentIfNotNull(match.country.nonBlankOrNull()),
            eye_color = Optional.presentIfNotNull(match.eye_color.nonBlankOrNull()),
            hair_color = Optional.presentIfNotNull(match.hair_color.nonBlankOrNull()),
            height = Optional.presentIfNotNull(match.height.nonBlankOrNull()),
            weight = Optional.presentIfNotNull(match.weight.nonBlankOrNull()),
            measurements = Optional.presentIfNotNull(match.measurements.nonBlankOrNull()),
            fake_tits = Optional.presentIfNotNull(match.fake_tits.nonBlankOrNull()),
            penis_length = Optional.presentIfNotNull(match.penis_length.nonBlankOrNull()),
            circumcised = Optional.presentIfNotNull(match.circumcised.nonBlankOrNull()),
            career_start = Optional.presentIfNotNull(match.career_start.nonBlankOrNull()),
            career_end = Optional.presentIfNotNull(match.career_end.nonBlankOrNull()),
            tattoos = Optional.presentIfNotNull(match.tattoos.nonBlankOrNull()),
            piercings = Optional.presentIfNotNull(match.piercings.nonBlankOrNull()),
            aliases = Optional.presentIfNotNull(match.aliases.nonBlankOrNull()),
            details = Optional.presentIfNotNull(match.details.nonBlankOrNull()),
            remote_site_id = Optional.presentIfNotNull(match.remote_site_id.nonBlankOrNull()),
        )
    }

    fun buildSceneHydrationInput(match: ScrapeSingleSceneQuery.ScrapeSingleScene): ScrapedSceneInput {
        val cleanUrls = match.urls.nonEmptyListOrNull()
        return ScrapedSceneInput(
            title = Optional.presentIfNotNull(match.title.nonBlankOrNull()),
            code = Optional.presentIfNotNull(match.code.nonBlankOrNull()),
            details = Optional.presentIfNotNull(match.details.nonBlankOrNull()),
            director = Optional.presentIfNotNull(match.director.nonBlankOrNull()),
            url = Optional.presentIfNotNull(cleanUrls?.firstOrNull()),
            urls = Optional.presentIfNotNull(cleanUrls),
            date = Optional.presentIfNotNull(match.date.nonBlankOrNull()),
            remote_site_id = Optional.presentIfNotNull(match.remote_site_id.nonBlankOrNull()),
        )
    }

    fun needsPerformerHydration(
        source: TaggerSource,
        match: ScrapeSinglePerformerQuery.ScrapeSinglePerformer,
    ): Boolean {
        if (source.isStashBox) return false
        if (!source.supportsFragment && !source.supportsUrl) return false
        val hasHandle =
            !match.urls.isNullOrEmpty() ||
                !match.remote_site_id.isNullOrBlank() ||
                (source.supportsFragment && !match.name.isNullOrBlank())
        if (!hasHandle) return false
        val hasBio =
            !match.birthdate.isNullOrBlank() ||
                !match.details.isNullOrBlank() ||
                !match.country.isNullOrBlank() ||
                !match.measurements.isNullOrBlank() ||
                !match.ethnicity.isNullOrBlank() ||
                !match.hair_color.isNullOrBlank() ||
                !match.eye_color.isNullOrBlank() ||
                !match.height.isNullOrBlank() ||
                !match.tags.isNullOrEmpty()
        val hasImages = !match.images.isNullOrEmpty()
        return !hasBio || !hasImages
    }

    fun needsSceneHydration(
        source: TaggerSource,
        match: ScrapeSingleSceneQuery.ScrapeSingleScene,
    ): Boolean {
        if (source.isStashBox) return false
        if (!source.supportsFragment && !source.supportsUrl) return false
        val hasHandle = !match.urls.isNullOrEmpty() || !match.remote_site_id.isNullOrBlank()
        if (!hasHandle) return false
        val hasRichData =
            match.studio != null ||
                !match.performers.isNullOrEmpty() ||
                !match.tags.isNullOrEmpty() ||
                !match.details.isNullOrBlank()
        return !hasRichData
    }

    private val SCENE_EXT_REGEX = Regex("""\.(mp4|mkv|avi|wmv|mov|m4v|ts|webm|flv|iso)$""", RegexOption.IGNORE_CASE)
    private val SCENE_NOISE_REGEX =
        Regex("""\b(2160p|1080p|720p|480p|4k|x264|x265|h264|h265|hevc|web-dl|webrip|bluray|uncensored)\b""", RegexOption.IGNORE_CASE)
    private val JAV_CODE_REGEX = Regex("""(?:^|[^A-Za-z0-9])([A-Za-z]{2,10}-\d{2,6})(?:$|[^A-Za-z0-9])""")

    fun extractSceneCode(raw: String?): String? {
        val text = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val noExt = SCENE_EXT_REGEX.replace(text, "")
        return JAV_CODE_REGEX.find(noExt)?.groupValues?.getOrNull(1)?.uppercase()
    }

    fun cleanSceneSearchQuery(raw: String?): String? {
        val text = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val noExt = SCENE_EXT_REGEX.replace(text, "")
        val noNoise = SCENE_NOISE_REGEX.replace(noExt, " ")
        val normalized =
            noNoise
                .replace('.', ' ')
                .replace('_', ' ')
                .replace(WHITESPACE_REGEX, " ")
                .trim()
        return normalized.takeIf { it.isNotEmpty() } ?: text
    }

    fun buildSceneFragmentInput(
        context: SceneScrapeContext?,
        fallbackQuery: String?,
        musicEventsMode: Boolean = false,
    ): ScrapedSceneInput {
        val cleanTitle =
            context?.title?.nonBlankOrNull()?.let { cleanSceneSearchQuery(it) }
                ?: cleanSceneSearchQuery(fallbackQuery)
        val extractedCode =
            context?.code?.nonBlankOrNull()
                ?: if (musicEventsMode) null else extractSceneCode(context?.title) ?: extractSceneCode(fallbackQuery)
        val cleanUrls = context?.urls?.mapNotNull { it.nonBlankOrNull() }?.takeIf { it.isNotEmpty() }
        return ScrapedSceneInput(
            title = Optional.presentIfNotNull(cleanTitle),
            code = Optional.presentIfNotNull(extractedCode),
            details = Optional.presentIfNotNull(context?.details.nonBlankOrNull()),
            director = Optional.presentIfNotNull(context?.director.nonBlankOrNull()),
            url = Optional.presentIfNotNull(cleanUrls?.firstOrNull()),
            urls = Optional.presentIfNotNull(cleanUrls),
            date = Optional.presentIfNotNull(context?.date.nonBlankOrNull()),
        )
    }

    fun formatScrapeError(
        sourceName: String,
        rawMessage: String?,
    ): String {
        val cleaned =
            rawMessage
                ?.trim()
                ?.removePrefix("Error in ScrapeSinglePerformer:")
                ?.removePrefix("Error in ScrapeSingleScene:")
                ?.trim()
                .orEmpty()
        return when {
            cleaned.contains("403", ignoreCase = true) || cleaned.contains("Forbidden", ignoreCase = true) ->
                "$sourceName was blocked by the remote site (HTTP 403) on your Stash server."
            cleaned.contains("unmarshal json", ignoreCase = true) ||
                cleaned.contains("EOF", ignoreCase = true) ||
                cleaned.contains("exit status", ignoreCase = true) ->
                "$sourceName failed to execute on your Stash server. Check the scraper setup in Stash."
            cleaned.contains("not implemented", ignoreCase = true) ||
                cleaned.contains("not supported", ignoreCase = true) ->
                "$sourceName does not support this scrape mode on your Stash server."
            cleaned.isNotEmpty() -> cleaned
            else -> "Failed to scrape from $sourceName"
        }
    }
}

class TaggerEngine(
    private val server: StashServer,
) {
    private val queryEngine = QueryEngine(server)
    private val mutationEngine = MutationEngine(server)

    suspend fun listSceneSources(musicEventsMode: Boolean = false): List<TaggerSource> {
        val data = queryEngine.executeQuery(TaggerSourcesQuery(listOf(ScrapeContentType.SCENE))).data
        val sources = mutableListOf<TaggerSource>()
        data?.configuration?.general?.stashBoxes?.forEach { box ->
            sources +=
                TaggerSource(
                    id = "stashbox:${box.endpoint}",
                    name = box.name,
                    stashBoxEndpoint = box.endpoint,
                    supportsFragment = true,
                    supportsName = true,
                )
        }
        data?.listScrapers?.forEach { scraper ->
            val supported = scraper.scene?.supported_scrapes.orEmpty()
            if (supported.isNotEmpty()) {
                sources +=
                    TaggerSource(
                        id = "scraper:${scraper.id}",
                        name = scraper.name,
                        scraperId = scraper.id,
                        supportsFragment = ScrapeType.FRAGMENT in supported,
                        supportsName = ScrapeType.NAME in supported,
                        supportsUrl = ScrapeType.URL in supported,
                    )
            }
        }
        return TaggerUtils.sortSceneSources(sources, musicEventsMode = musicEventsMode)
    }

    suspend fun listPerformerSources(musicEventsMode: Boolean = false): List<TaggerSource> {
        val data = queryEngine.executeQuery(TaggerSourcesQuery(listOf(ScrapeContentType.PERFORMER))).data
        val sources = mutableListOf<TaggerSource>()
        data?.configuration?.general?.stashBoxes?.forEach { box ->
            sources +=
                TaggerSource(
                    id = "stashbox:${box.endpoint}",
                    name = box.name,
                    stashBoxEndpoint = box.endpoint,
                    supportsFragment = true,
                    supportsName = true,
                )
        }
        data?.listScrapers?.forEach { scraper ->
            val supported = scraper.performer?.supported_scrapes.orEmpty()
            if (ScrapeType.FRAGMENT in supported || ScrapeType.NAME in supported) {
                sources +=
                    TaggerSource(
                        id = "scraper:${scraper.id}",
                        name = scraper.name,
                        scraperId = scraper.id,
                        supportsFragment = ScrapeType.FRAGMENT in supported,
                        supportsName = ScrapeType.NAME in supported,
                        supportsUrl = ScrapeType.URL in supported,
                    )
            }
        }
        return TaggerUtils.sortPerformerSources(sources, musicEventsMode = musicEventsMode)
    }

    suspend fun scrapeScene(
        source: TaggerSource,
        sceneId: String,
        fallbackQuery: String?,
        explicitQuery: String? = null,
        sceneContext: SceneScrapeContext? = null,
        musicEventsMode: Boolean = false,
    ): List<ScrapeSingleSceneQuery.ScrapeSingleScene> {
        val sourceInput = source.toScraperSourceInput()
        if (!explicitQuery.isNullOrBlank()) {
            val trimmed = explicitQuery.trim()
            if (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) {
                if (source.supportsUrl) {
                    scrapeSceneByUrl(trimmed)?.let { return listOf(it) }
                }
                if (source.supportsFragment) {
                    return queryEngine
                        .executeQuery(
                            ScrapeSingleSceneQuery(
                                source = sourceInput,
                                input =
                                    ScrapeSingleSceneInput(
                                        scene_input =
                                            Optional.present(
                                                ScrapedSceneInput(
                                                    url = Optional.present(trimmed),
                                                    urls = Optional.present(listOf(trimmed)),
                                                ),
                                            ),
                                    ),
                            ),
                        ).data
                        ?.scrapeSingleScene
                        .orEmpty()
                }
            }
            if (source.isStashBox || source.supportsName) {
                return queryEngine
                    .executeQuery(
                        ScrapeSingleSceneQuery(
                            source = sourceInput,
                            input = ScrapeSingleSceneInput(query = Optional.present(trimmed)),
                        ),
                    ).data
                    ?.scrapeSingleScene
                    .orEmpty()
            }
            if (source.supportsFragment) {
                val extractedCode = if (musicEventsMode) null else TaggerUtils.extractSceneCode(trimmed)
                return queryEngine
                    .executeQuery(
                        ScrapeSingleSceneQuery(
                            source = sourceInput,
                            input =
                                ScrapeSingleSceneInput(
                                    scene_input =
                                        Optional.present(
                                            ScrapedSceneInput(
                                                title = Optional.present(trimmed),
                                                code = Optional.present(extractedCode ?: trimmed),
                                            ),
                                        ),
                                ),
                        ),
                    ).data
                    ?.scrapeSingleScene
                    .orEmpty()
            }
            error("${source.name} does not support Search by Name")
        }

        var firstError: Throwable? = null
        if (source.isStashBox) {
            val fragmentResults =
                runCatching {
                    queryEngine
                        .executeQuery(
                            ScrapeSingleSceneQuery(
                                source = sourceInput,
                                input = ScrapeSingleSceneInput(scene_id = Optional.present(sceneId)),
                            ),
                        ).data
                        ?.scrapeSingleScene
                        .orEmpty()
                }.onFailure { err ->
                    firstError = err
                    Log.w(TAG, "Scene fragment scrape failed for ${source.name}", err)
                }.getOrNull()
            if (!fragmentResults.isNullOrEmpty()) {
                return fragmentResults
            }
            val cleaned = TaggerUtils.cleanSceneSearchQuery(fallbackQuery)
            if (!cleaned.isNullOrBlank() && source.supportsName) {
                return queryEngine
                    .executeQuery(
                        ScrapeSingleSceneQuery(
                            source = sourceInput,
                            input = ScrapeSingleSceneInput(query = Optional.present(cleaned)),
                        ),
                    ).data
                    ?.scrapeSingleScene
                    .orEmpty()
            }
            firstError?.let { throw it }
            return emptyList()
        }

        // Community/local scrapers (JavLibrary, Babepedia, IAFD, Freeones, etc.):
        // 1. Try URL scrape if scene already has URLs and scraper supports URL
        if (source.supportsUrl && !sceneContext?.urls.isNullOrEmpty()) {
            for (url in sceneContext!!.urls) {
                val urlMatch =
                    runCatching { scrapeSceneByUrl(url) }
                        .onFailure { err ->
                            if (firstError == null) firstError = err
                            Log.w(TAG, "Scene URL scrape failed for ${source.name}", err)
                        }.getOrNull()
                if (urlMatch != null) {
                    return listOf(urlMatch)
                }
            }
        }

        // 2. Try FRAGMENT scrape using scene_input (not scene_id fingerprint lookup)
        if (source.supportsFragment) {
            val fragmentInput = TaggerUtils.buildSceneFragmentInput(sceneContext, fallbackQuery, musicEventsMode = musicEventsMode)
            val fragmentResults =
                runCatching {
                    queryEngine
                        .executeQuery(
                            ScrapeSingleSceneQuery(
                                source = sourceInput,
                                input = ScrapeSingleSceneInput(scene_input = Optional.present(fragmentInput)),
                            ),
                        ).data
                        ?.scrapeSingleScene
                        .orEmpty()
                }.onFailure { err ->
                    if (firstError == null) firstError = err
                    Log.w(TAG, "Scene fragment input scrape failed for ${source.name}", err)
                }.getOrNull()
            if (!fragmentResults.isNullOrEmpty()) {
                return fragmentResults
            }
        }

        // 3. Try NAME scrape with extracted code first (adult mode only), then cleaned title/filename
        if (source.supportsName) {
            val codeCandidate =
                sceneContext?.code?.takeIf { it.isNotBlank() }
                    ?: if (musicEventsMode) {
                        null
                    } else {
                        TaggerUtils.extractSceneCode(sceneContext?.title)
                            ?: TaggerUtils.extractSceneCode(fallbackQuery)
                    }
            val cleanCandidate = TaggerUtils.cleanSceneSearchQuery(fallbackQuery)
            val queries = listOfNotNull(codeCandidate, cleanCandidate).distinct()
            for (q in queries) {
                val nameResults =
                    runCatching {
                        queryEngine
                            .executeQuery(
                                ScrapeSingleSceneQuery(
                                    source = sourceInput,
                                    input = ScrapeSingleSceneInput(query = Optional.present(q)),
                                ),
                            ).data
                            ?.scrapeSingleScene
                            .orEmpty()
                    }.onFailure { err ->
                        if (firstError == null) firstError = err
                        Log.w(TAG, "Scene name scrape failed for ${source.name} query=$q", err)
                    }.getOrNull()
                if (!nameResults.isNullOrEmpty()) {
                    return nameResults
                }
            }
        }

        firstError?.let { throw it }
        return emptyList()
    }

    private suspend fun scrapeSceneByUrl(url: String): ScrapeSingleSceneQuery.ScrapeSingleScene? =
        queryEngine
            .executeQuery(ScrapeSceneURLQuery(url = url))
            .data
            ?.scrapeSceneURL
            ?.toSingleScene()

    suspend fun fetchBatchScenes(
        sceneFilter: SceneFilterType?,
        maxCount: Int = 500,
        onProgress: ((fetched: Int, total: Int) -> Unit)? = null,
    ): Pair<Int, List<BatchSceneItem>> {
        val collected = mutableListOf<BatchSceneItem>()
        var page = 1
        val pageSize = 100
        var totalCount = 0
        while (collected.size < maxCount) {
            val response =
                queryEngine.executeQuery(
                    FindBatchScenesQuery(
                        filter =
                            FindFilterType(
                                page = Optional.present(page),
                                per_page = Optional.present(pageSize),
                            ),
                        scene_filter = sceneFilter,
                    ),
                )
            val result = response.data?.findScenes ?: break
            totalCount = result.count
            val batch =
                result.scenes.map { scene ->
                    BatchSceneItem(
                        id = scene.id,
                        title = scene.title,
                        basename = scene.files.firstOrNull()?.basename,
                        screenshot = scene.paths.screenshot,
                        organized = scene.organized,
                    )
                }
            if (batch.isEmpty()) break
            val remaining = maxCount - collected.size
            collected += if (batch.size > remaining) batch.take(remaining) else batch
            onProgress?.invoke(collected.size, totalCount)
            if (collected.size >= totalCount || batch.size < pageSize) break
            page += 1
        }
        return totalCount to collected
    }

    suspend fun scrapeMultiScenes(
        source: TaggerSource,
        sceneIds: List<String>,
        chunkSize: Int = 20,
        onProgress: ((done: Int, total: Int) -> Unit)? = null,
    ): List<List<ScrapeSingleSceneQuery.ScrapeSingleScene>> {
        if (sceneIds.isEmpty()) return emptyList()
        val sourceInput = source.toScraperSourceInput()
        val allResults = mutableListOf<List<ScrapeSingleSceneQuery.ScrapeSingleScene>>()
        var processed = 0
        for (chunk in sceneIds.chunked(chunkSize.coerceAtLeast(1))) {
            val response =
                queryEngine.executeQuery(
                    ScrapeMultiScenesQuery(
                        source = sourceInput,
                        input = ScrapeMultiScenesInput(scene_ids = Optional.present(chunk)),
                    ),
                )
            val chunkResults = response.data?.scrapeMultiScenes.orEmpty()
            for (i in chunk.indices) {
                val matches = chunkResults.getOrNull(i).orEmpty().map { it.toSingleScene() }
                allResults.add(matches)
            }
            processed += chunk.size
            onProgress?.invoke(processed, sceneIds.size)
        }
        return allResults
    }

    suspend fun loadFullScene(sceneId: String): FullSceneData? =
        queryEngine.executeQuery(GetSceneQuery(sceneId)).data?.findScene?.fullSceneData

    suspend fun startMetadataIdentify(
        sources: List<TaggerSource>,
        sceneIds: List<String>?,
        options: BatchIdentifyOptions,
    ): String {
        val identifyOptions =
            IdentifyMetadataOptionsInput(
                setOrganized = Optional.present(options.setOrganized),
                setCoverImage = Optional.present(options.setCoverImage),
                skipMultipleMatches = Optional.present(options.skipMultipleMatches),
                skipSingleNamePerformers = Optional.present(options.skipSingleNamePerformers),
            )
        val input =
            IdentifyMetadataInput(
                sources = sources.map { it.toIdentifySourceInput() },
                options = Optional.present(identifyOptions),
                sceneIDs = Optional.presentIfNotNull(sceneIds?.takeIf { it.isNotEmpty() }),
            )
        return mutationEngine.startMetadataIdentify(input)
    }

    private fun ScrapeMultiScenesQuery.ScrapeMultiScene.toSingleScene(): ScrapeSingleSceneQuery.ScrapeSingleScene =
        ScrapeSingleSceneQuery.ScrapeSingleScene(
            title = title,
            code = code,
            details = details,
            director = director,
            urls = urls,
            date = date,
            image = image,
            remote_site_id = remote_site_id,
            duration = duration,
            studio =
                studio?.let { s ->
                    ScrapeSingleSceneQuery.Studio(
                        stored_id = s.stored_id,
                        name = s.name,
                        urls = s.urls,
                        image = s.image,
                        details = s.details,
                        remote_site_id = s.remote_site_id,
                    )
                },
            tags =
                tags?.map { t ->
                    ScrapeSingleSceneQuery.Tag(
                        stored_id = t.stored_id,
                        name = t.name,
                    )
                },
            performers =
                performers?.map { p ->
                    ScrapeSingleSceneQuery.Performer(
                        stored_id = p.stored_id,
                        name = p.name,
                        disambiguation = p.disambiguation,
                        gender = p.gender,
                        birthdate = p.birthdate,
                        country = p.country,
                        ethnicity = p.ethnicity,
                        eye_color = p.eye_color,
                        hair_color = p.hair_color,
                        height = p.height,
                        weight = p.weight,
                        measurements = p.measurements,
                        fake_tits = p.fake_tits,
                        tattoos = p.tattoos,
                        piercings = p.piercings,
                        career_start = p.career_start,
                        career_end = p.career_end,
                        aliases = p.aliases,
                        urls = p.urls,
                        images = p.images,
                        details = p.details,
                        remote_site_id = p.remote_site_id,
                    )
                },
        )

    suspend fun scrapePerformer(
        source: TaggerSource,
        performer: PerformerData,
        explicitQuery: String? = null,
    ): List<ScrapeSinglePerformerQuery.ScrapeSinglePerformer> {
        val sourceInput = source.toScraperSourceInput()
        if (!explicitQuery.isNullOrBlank()) {
            check(source.isStashBox || source.supportsName) {
                "${source.name} does not support Search by Name"
            }
            return queryEngine
                .executeQuery(
                    ScrapeSinglePerformerQuery(
                        source = sourceInput,
                        input = ScrapeSinglePerformerInput(query = Optional.present(explicitQuery.trim())),
                    ),
                ).data
                ?.scrapeSinglePerformer
                .orEmpty()
        }
        if (source.isStashBox) {
            var firstError: Throwable? = null
            val idResults =
                runCatching {
                    queryEngine
                        .executeQuery(
                            ScrapeSinglePerformerQuery(
                                source = sourceInput,
                                input = ScrapeSinglePerformerInput(performer_id = Optional.present(performer.id)),
                            ),
                        ).data
                        ?.scrapeSinglePerformer
                        .orEmpty()
                }.onFailure { err ->
                    firstError = err
                    Log.w(TAG, "Performer ID scrape failed for ${source.name}", err)
                }.getOrNull()
            if (!idResults.isNullOrEmpty()) {
                return idResults
            }
            if (performer.name.isNotBlank()) {
                return queryEngine
                    .executeQuery(
                        ScrapeSinglePerformerQuery(
                            source = sourceInput,
                            input = ScrapeSinglePerformerInput(query = Optional.present(performer.name.trim())),
                        ),
                    ).data
                    ?.scrapeSinglePerformer
                    .orEmpty()
            }
            firstError?.let { throw it }
            return emptyList()
        }

        // Local/community scrapers reject performer_id with ErrNotImplemented; use NAME or performer_input.
        var firstError: Throwable? = null
        if (source.supportsName && performer.name.isNotBlank()) {
            val nameResults =
                if (source.supportsFragment) {
                    runCatching {
                        queryEngine
                            .executeQuery(
                                ScrapeSinglePerformerQuery(
                                    source = sourceInput,
                                    input = ScrapeSinglePerformerInput(query = Optional.present(performer.name.trim())),
                                ),
                            ).data
                            ?.scrapeSinglePerformer
                            .orEmpty()
                    }.onFailure { err ->
                        firstError = err
                        Log.w(TAG, "Performer name scrape failed for ${source.name}", err)
                    }.getOrNull()
                } else {
                    queryEngine
                        .executeQuery(
                            ScrapeSinglePerformerQuery(
                                source = sourceInput,
                                input = ScrapeSinglePerformerInput(query = Optional.present(performer.name.trim())),
                            ),
                        ).data
                        ?.scrapeSinglePerformer
                        .orEmpty()
                }
            if (!nameResults.isNullOrEmpty()) {
                return nameResults
            }
        }
        if (source.supportsFragment) {
            val existingUrls =
                runCatching {
                    queryEngine.executeQuery(PerformerStashIdsQuery(performer.id)).data?.findPerformer?.urls.orEmpty()
                }.getOrDefault(emptyList())
            return queryEngine
                .executeQuery(
                    ScrapeSinglePerformerQuery(
                        source = sourceInput,
                        input =
                            ScrapeSinglePerformerInput(
                                performer_input =
                                    Optional.present(
                                        TaggerUtils.buildPerformerFragmentInput(performer, existingUrls),
                                    ),
                            ),
                    ),
                ).data
                ?.scrapeSinglePerformer
                .orEmpty()
        }
        firstError?.let { throw it }
        return emptyList()
    }

    suspend fun hydratePerformerMatch(
        source: TaggerSource,
        match: ScrapeSinglePerformerQuery.ScrapeSinglePerformer,
    ): ScrapeSinglePerformerQuery.ScrapeSinglePerformer? =
        runCatching {
            queryEngine
                .executeQuery(
                    ScrapeSinglePerformerQuery(
                        source = source.toScraperSourceInput(),
                        input =
                            ScrapeSinglePerformerInput(
                                performer_input = Optional.present(TaggerUtils.buildPerformerHydrationInput(match)),
                            ),
                    ),
                ).data
                ?.scrapeSinglePerformer
                ?.firstOrNull()
        }.onFailure { err ->
            Log.w(TAG, "Failed hydrating performer match from ${source.name}", err)
        }.getOrNull()

    suspend fun hydrateSceneMatch(
        source: TaggerSource,
        match: ScrapeSingleSceneQuery.ScrapeSingleScene,
    ): ScrapeSingleSceneQuery.ScrapeSingleScene? {
        if (source.supportsFragment) {
            val fragmentHydrated =
                runCatching {
                    queryEngine
                        .executeQuery(
                            ScrapeSingleSceneQuery(
                                source = source.toScraperSourceInput(),
                                input =
                                    ScrapeSingleSceneInput(
                                        scene_input = Optional.present(TaggerUtils.buildSceneHydrationInput(match)),
                                    ),
                            ),
                        ).data
                        ?.scrapeSingleScene
                        ?.firstOrNull()
                }.onFailure { err ->
                    Log.w(TAG, "Failed fragment-hydrating scene match from ${source.name}", err)
                }.getOrNull()
            if (fragmentHydrated != null) {
                return fragmentHydrated
            }
        }
        val firstUrl = match.urls?.firstOrNull { it.isNotBlank() }
        if (source.supportsUrl && firstUrl != null) {
            return runCatching { scrapeSceneByUrl(firstUrl) }
                .onFailure { err ->
                    Log.w(TAG, "Failed URL-hydrating scene match from ${source.name}", err)
                }.getOrNull()
        }
        return null
    }

    private fun ScrapeSceneURLQuery.ScrapeSceneURL.toSingleScene(): ScrapeSingleSceneQuery.ScrapeSingleScene =
        ScrapeSingleSceneQuery.ScrapeSingleScene(
            title = title,
            code = code,
            details = details,
            director = director,
            urls = urls,
            date = date,
            image = image,
            remote_site_id = remote_site_id,
            duration = duration,
            studio =
                studio?.let { s ->
                    ScrapeSingleSceneQuery.Studio(
                        stored_id = s.stored_id,
                        name = s.name,
                        urls = s.urls,
                        image = s.image,
                        details = s.details,
                        remote_site_id = s.remote_site_id,
                    )
                },
            tags =
                tags?.map { t ->
                    ScrapeSingleSceneQuery.Tag(
                        stored_id = t.stored_id,
                        name = t.name,
                    )
                },
            performers =
                performers?.map { p ->
                    ScrapeSingleSceneQuery.Performer(
                        stored_id = p.stored_id,
                        name = p.name,
                        disambiguation = p.disambiguation,
                        gender = p.gender,
                        birthdate = p.birthdate,
                        country = p.country,
                        ethnicity = p.ethnicity,
                        eye_color = p.eye_color,
                        hair_color = p.hair_color,
                        height = p.height,
                        weight = p.weight,
                        measurements = p.measurements,
                        fake_tits = p.fake_tits,
                        tattoos = p.tattoos,
                        piercings = p.piercings,
                        career_start = p.career_start,
                        career_end = p.career_end,
                        aliases = p.aliases,
                        urls = p.urls,
                        images = p.images,
                        details = p.details,
                        remote_site_id = p.remote_site_id,
                    )
                },
        )

    private suspend fun findOrCreateStudio(
        scrapedStudio: ScrapeSingleSceneQuery.Studio,
        stashBoxEndpoint: String?,
        createMissing: Boolean,
    ): String? {
        scrapedStudio.stored_id?.let { return it }
        if (!createMissing) return null
        val name = scrapedStudio.name.trim()
        if (name.isEmpty()) return null

        existingStudioId(name)?.let { return it }

        val stashIds =
            TaggerUtils.mergeStashIds(
                existing = emptyList(),
                endpoint = stashBoxEndpoint,
                remoteSiteId = scrapedStudio.remote_site_id,
            )
        return mutationEngine
            .createStudio(
                StudioCreateInput(
                    name = name,
                    urls = Optional.presentIfNotNull(scrapedStudio.urls?.takeIf { it.isNotEmpty() }),
                    image = Optional.presentIfNotNull(scrapedStudio.image?.takeIf { it.isNotBlank() }),
                    details = Optional.presentIfNotNull(scrapedStudio.details?.takeIf { it.isNotBlank() }),
                    stash_ids = Optional.presentIfNotNull(stashIds.takeIf { it.isNotEmpty() }),
                ),
            )?.id
    }

    private suspend fun findOrCreateTag(
        storedId: String?,
        rawName: String,
        createMissing: Boolean,
    ): String? {
        storedId?.let { return it }
        if (!createMissing) return null
        val name = rawName.trim()
        if (name.isEmpty()) return null

        existingTagId(name)?.let { return it }

        return runCatching {
            mutationEngine.createTag(TagCreateInput(name = name))?.id
        }.onFailure {
            Log.w(TAG, "Failed creating tag '$name'", it)
        }.getOrNull()
    }

    // ---- fuzzy lookups used before creating anything ---------------------------------------------------------
    // The music services retitle a venue/festival/artist every now and then (`Rockin Chair 2016` one year,
    // `Rocking Chair Festival` the next). Matching only exact names created a duplicate studio/tag/performer for
    // every spelling, so the lookups below first try the exact name and then the shared [NameMatch] comparison
    // (the same one the TV title splitter uses). Ambiguous names are never guessed.

    private suspend fun findStudiosByName(
        name: String,
        modifier: CriterionModifier,
    ): List<StudioData> =
        runCatching {
            queryEngine.findStudios(
                findFilter = FindFilterType(per_page = Optional.present(50)),
                studioFilter =
                    StudioFilterType(
                        name = Optional.present(StringCriterionInput(value = name, modifier = modifier)),
                    ),
                useRandom = false,
            )
        }.getOrNull().orEmpty()

    /** Existing studio for [name] — exact first, then the single fuzzy candidate, else `null`. */
    private suspend fun existingStudioId(name: String): String? {
        findStudiosByName(name, CriterionModifier.EQUALS)
            .firstOrNull { it.name.equals(name, ignoreCase = true) }
            ?.let { return it.id }

        val term = NameMatch.searchTerm(name) ?: return null
        val candidates = findStudiosByName(term, CriterionModifier.INCLUDES)
        val best = NameMatch.best(name, candidates.map { it.name }) ?: return null
        return candidates.firstOrNull { it.name == best }?.id
    }

    private suspend fun findTagsByName(
        name: String,
        modifier: CriterionModifier,
    ): List<TagData> =
        runCatching {
            queryEngine.findTags(
                findFilter = FindFilterType(per_page = Optional.present(50)),
                tagFilter =
                    TagFilterType(
                        name = Optional.present(StringCriterionInput(value = name, modifier = modifier)),
                    ),
                useRandom = false,
            )
        }.getOrNull().orEmpty()

    /** Existing tag for [name] — exact first, then the single fuzzy candidate, else `null`. */
    private suspend fun existingTagId(name: String): String? {
        findTagsByName(name, CriterionModifier.EQUALS)
            .firstOrNull { it.name.equals(name, ignoreCase = true) }
            ?.let { return it.id }

        val term = NameMatch.searchTerm(name) ?: return null
        val candidates = findTagsByName(term, CriterionModifier.INCLUDES)
        val best = NameMatch.best(name, candidates.map { it.name }) ?: return null
        return candidates.firstOrNull { it.name == best }?.id
    }

    private suspend fun findPerformersByName(
        name: String,
        modifier: CriterionModifier,
    ): List<PerformerData> =
        runCatching {
            queryEngine.findPerformers(
                findFilter = FindFilterType(per_page = Optional.present(50)),
                performerFilter =
                    PerformerFilterType(
                        name = Optional.present(StringCriterionInput(value = name, modifier = modifier)),
                    ),
                useRandom = false,
            )
        }.getOrNull().orEmpty()

    /**
     * Existing performer for a scraped name/alias — exact names first (so `Big Boss Man` never becomes a second
     * record), then the single fuzzy candidate, else `null` so the caller creates it.
     */
    private suspend fun existingPerformerId(
        name: String,
        aliases: List<String>,
    ): String? {
        val names = (listOf(name) + aliases).map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        for (candidate in names) {
            findPerformersByName(candidate, CriterionModifier.EQUALS)
                .firstOrNull { it.name.equals(candidate, ignoreCase = true) }
                ?.let { return it.id }
        }

        val term = NameMatch.searchTerm(name) ?: return null
        val candidates = findPerformersByName(term, CriterionModifier.INCLUDES)
        val best = NameMatch.best(name, candidates.map { it.name }) ?: return null
        return candidates.firstOrNull { it.name == best }?.id
    }

    private suspend fun createPerformerFromScraped(
        performer: ScrapeSingleSceneQuery.Performer,
        stashBoxEndpoint: String?,
    ): String? {
        val identity =
            TaggerUtils.normalizeScrapedPerformerIdentity(
                rawName = performer.name,
                rawAliases = performer.aliases,
                urls = performer.urls,
            )
        val name = identity.name ?: return null
        val aliases = identity.aliases
        existingPerformerId(name, aliases)?.let { return it }
        val stashIds =
            TaggerUtils.mergeStashIds(
                existing = emptyList(),
                endpoint = stashBoxEndpoint,
                remoteSiteId = performer.remote_site_id,
            )
        return runCatching {
            mutationEngine
                .createPerformer(
                    PerformerCreateInput(
                        name = name,
                        disambiguation = Optional.presentIfNotNull(performer.disambiguation?.takeIf { it.isNotBlank() }),
                        gender = Optional.presentIfNotNull(TaggerUtils.parseGender(performer.gender)),
                        birthdate = Optional.presentIfNotNull(performer.birthdate?.takeIf { it.isNotBlank() }),
                        country = Optional.presentIfNotNull(performer.country?.takeIf { it.isNotBlank() }),
                        ethnicity = Optional.presentIfNotNull(performer.ethnicity?.takeIf { it.isNotBlank() }),
                        eye_color = Optional.presentIfNotNull(performer.eye_color?.takeIf { it.isNotBlank() }),
                        hair_color = Optional.presentIfNotNull(performer.hair_color?.takeIf { it.isNotBlank() }),
                        height_cm = Optional.presentIfNotNull(TaggerUtils.parseIntMetric(performer.height)),
                        weight = Optional.presentIfNotNull(TaggerUtils.parseIntMetric(performer.weight)),
                        measurements = Optional.presentIfNotNull(performer.measurements?.takeIf { it.isNotBlank() }),
                        fake_tits = Optional.presentIfNotNull(performer.fake_tits?.takeIf { it.isNotBlank() }),
                        tattoos = Optional.presentIfNotNull(performer.tattoos?.takeIf { it.isNotBlank() }),
                        piercings = Optional.presentIfNotNull(performer.piercings?.takeIf { it.isNotBlank() }),
                        career_start = Optional.presentIfNotNull(performer.career_start?.takeIf { it.isNotBlank() }),
                        career_end = Optional.presentIfNotNull(performer.career_end?.takeIf { it.isNotBlank() }),
                        alias_list = Optional.presentIfNotNull(aliases.takeIf { it.isNotEmpty() }),
                        urls = Optional.presentIfNotNull(performer.urls?.takeIf { it.isNotEmpty() }),
                        image = Optional.presentIfNotNull(performer.images?.firstOrNull()?.takeIf { it.isNotBlank() }),
                        details = Optional.presentIfNotNull(performer.details?.takeIf { it.isNotBlank() }),
                        stash_ids = Optional.presentIfNotNull(stashIds.takeIf { it.isNotEmpty() }),
                    ),
                )?.id
        }.onFailure {
            Log.w(TAG, "Failed creating performer '$name'", it)
        }.getOrNull()
    }

    suspend fun applyScrapedScene(
        scene: FullSceneData,
        source: TaggerSource,
        scraped: ScrapeSingleSceneQuery.ScrapeSingleScene,
        options: SceneApplyOptions,
    ) {
        val currentMeta =
            runCatching {
                queryEngine.executeQuery(SceneStashIdsQuery(scene.id)).data?.findScene
            }.getOrNull()

        val studioId =
            if (options.applyStudio && scraped.studio != null) {
                findOrCreateStudio(scraped.studio, source.stashBoxEndpoint, options.createMissing)
            } else {
                null
            }

        val performerIds =
            if (options.applyPerformers && !scraped.performers.isNullOrEmpty()) {
                val ids = scene.performers.map { it.id }.toMutableSet()
                for (scrapedPerf in scraped.performers) {
                    val resolvedId =
                        scrapedPerf.stored_id
                            ?: if (options.createMissing) {
                                createPerformerFromScraped(scrapedPerf, source.stashBoxEndpoint)
                            } else {
                                null
                            }
                    if (resolvedId != null) {
                        ids += resolvedId
                    }
                }
                ids.toList()
            } else {
                null
            }

        val tagIds =
            if (options.applyTags && !scraped.tags.isNullOrEmpty()) {
                val ids = scene.tags.map { it.tagData.id }.toMutableSet()
                for (scrapedTag in scraped.tags) {
                    val resolvedId = findOrCreateTag(scrapedTag.stored_id, scrapedTag.name, options.createMissing)
                    if (resolvedId != null) {
                        ids += resolvedId
                    }
                }
                ids.toList()
            } else {
                null
            }

        val mergedUrls =
            if (options.applyUrls && !scraped.urls.isNullOrEmpty()) {
                val existingUrls = currentMeta?.urls ?: scene.urls
                TaggerUtils.mergeUniqueStrings(existingUrls, scraped.urls)
            } else {
                null
            }

        val mergedStashIds =
            if (options.applyStashId && source.stashBoxEndpoint != null && !scraped.remote_site_id.isNullOrBlank()) {
                val existing =
                    currentMeta?.stash_ids?.map { it.endpoint to it.stash_id }.orEmpty()
                TaggerUtils.mergeStashIds(existing, source.stashBoxEndpoint, scraped.remote_site_id)
            } else {
                null
            }

        val input =
            SceneUpdateInput(
                id = scene.id,
                title = Optional.presentIfNotNull(scraped.title?.takeIf { options.applyTitle && it.isNotBlank() }),
                code = Optional.presentIfNotNull(scraped.code?.takeIf { options.applyCode && it.isNotBlank() }),
                details = Optional.presentIfNotNull(scraped.details?.takeIf { options.applyDetails && it.isNotBlank() }),
                director = Optional.presentIfNotNull(scraped.director?.takeIf { options.applyDirector && it.isNotBlank() }),
                date = Optional.presentIfNotNull(scraped.date?.takeIf { options.applyDate && it.isNotBlank() }),
                urls = Optional.presentIfNotNull(mergedUrls?.takeIf { it.isNotEmpty() }),
                studio_id = Optional.presentIfNotNull(studioId),
                performer_ids = Optional.presentIfNotNull(performerIds),
                tag_ids = Optional.presentIfNotNull(tagIds),
                cover_image = Optional.presentIfNotNull(scraped.image?.takeIf { options.applyCover && it.isNotBlank() }),
                stash_ids = Optional.presentIfNotNull(mergedStashIds?.takeIf { it.isNotEmpty() }),
                organized = if (options.markOrganized) Optional.present(true) else Optional.absent(),
            )
        mutationEngine.updateScene(input)
    }

    suspend fun applyScrapedPerformer(
        performer: PerformerData,
        source: TaggerSource,
        scraped: ScrapeSinglePerformerQuery.ScrapeSinglePerformer,
        selectedImageIndex: Int,
        options: PerformerApplyOptions,
    ) {
        val currentMeta =
            runCatching {
                queryEngine.executeQuery(PerformerStashIdsQuery(performer.id)).data?.findPerformer
            }.getOrNull()

        val tagIds =
            if (options.applyTags && !scraped.tags.isNullOrEmpty()) {
                val ids = performer.tags.map { it.slimTagData.id }.toMutableSet()
                for (scrapedTag in scraped.tags) {
                    val resolvedId = findOrCreateTag(scrapedTag.stored_id, scrapedTag.name, options.createMissing)
                    if (resolvedId != null) {
                        ids += resolvedId
                    }
                }
                ids.toList()
            } else {
                null
            }

        val identity =
            TaggerUtils.normalizeScrapedPerformerIdentity(
                rawName = scraped.name,
                rawAliases = scraped.aliases,
                urls = scraped.urls,
                fallbackName = performer.name,
            )
        val targetMainName = identity.name?.takeIf { options.applyName && it.isNotBlank() }
        val effectiveMainName = targetMainName ?: performer.name

        val mergedAliases =
            if (options.applyAliases && identity.aliases.isNotEmpty()) {
                TaggerUtils
                    .mergeUniqueStrings(
                        performer.alias_list,
                        identity.aliases,
                    ).filterNot { it.equals(effectiveMainName, ignoreCase = true) }
            } else {
                null
            }

        val mergedUrls =
            if (options.applyUrls && !scraped.urls.isNullOrEmpty()) {
                val existingUrls = currentMeta?.urls.orEmpty()
                TaggerUtils.mergeUniqueStrings(existingUrls, scraped.urls)
            } else {
                null
            }

        val mergedStashIds =
            if (options.applyStashId && source.stashBoxEndpoint != null && !scraped.remote_site_id.isNullOrBlank()) {
                val existing =
                    currentMeta?.stash_ids?.map { it.endpoint to it.stash_id }.orEmpty()
                TaggerUtils.mergeStashIds(existing, source.stashBoxEndpoint, scraped.remote_site_id)
            } else {
                null
            }

        val selectedImage =
            if (options.applyImage) {
                scraped.images?.getOrNull(selectedImageIndex)?.takeIf { it.isNotBlank() }
                    ?: scraped.images?.firstOrNull()?.takeIf { it.isNotBlank() }
            } else {
                null
            }

        val input =
            PerformerUpdateInput(
                id = performer.id,
                name = Optional.presentIfNotNull(targetMainName),
                disambiguation =
                    Optional.presentIfNotNull(
                        scraped.disambiguation?.takeIf { options.applyDisambiguation && it.isNotBlank() },
                    ),
                urls = Optional.presentIfNotNull(mergedUrls?.takeIf { it.isNotEmpty() }),
                gender =
                    Optional.presentIfNotNull(
                        if (options.applyBio) TaggerUtils.parseGender(scraped.gender) else null,
                    ),
                birthdate = Optional.presentIfNotNull(scraped.birthdate?.takeIf { options.applyBio && it.isNotBlank() }),
                death_date = Optional.presentIfNotNull(scraped.death_date?.takeIf { options.applyBio && it.isNotBlank() }),
                ethnicity = Optional.presentIfNotNull(scraped.ethnicity?.takeIf { options.applyBio && it.isNotBlank() }),
                country = Optional.presentIfNotNull(scraped.country?.takeIf { options.applyBio && it.isNotBlank() }),
                eye_color = Optional.presentIfNotNull(scraped.eye_color?.takeIf { options.applyBio && it.isNotBlank() }),
                hair_color = Optional.presentIfNotNull(scraped.hair_color?.takeIf { options.applyBio && it.isNotBlank() }),
                height_cm =
                    Optional.presentIfNotNull(
                        if (options.applyBio) TaggerUtils.parseIntMetric(scraped.height) else null,
                    ),
                weight =
                    Optional.presentIfNotNull(
                        if (options.applyBio) TaggerUtils.parseIntMetric(scraped.weight) else null,
                    ),
                measurements =
                    Optional.presentIfNotNull(
                        scraped.measurements?.takeIf { options.applyBio && it.isNotBlank() },
                    ),
                fake_tits =
                    Optional.presentIfNotNull(
                        scraped.fake_tits?.takeIf { options.applyBio && it.isNotBlank() },
                    ),
                penis_length =
                    Optional.presentIfNotNull(
                        if (options.applyBio) TaggerUtils.parseFloatMetric(scraped.penis_length) else null,
                    ),
                circumcised =
                    Optional.presentIfNotNull(
                        if (options.applyBio) TaggerUtils.parseCircumcised(scraped.circumcised) else null,
                    ),
                career_start =
                    Optional.presentIfNotNull(
                        scraped.career_start?.takeIf { options.applyBio && it.isNotBlank() },
                    ),
                career_end =
                    Optional.presentIfNotNull(
                        scraped.career_end?.takeIf { options.applyBio && it.isNotBlank() },
                    ),
                tattoos =
                    Optional.presentIfNotNull(
                        scraped.tattoos?.takeIf { options.applyBio && it.isNotBlank() },
                    ),
                piercings =
                    Optional.presentIfNotNull(
                        scraped.piercings?.takeIf { options.applyBio && it.isNotBlank() },
                    ),
                alias_list = Optional.presentIfNotNull(mergedAliases?.takeIf { it.isNotEmpty() }),
                tag_ids = Optional.presentIfNotNull(tagIds),
                image = Optional.presentIfNotNull(selectedImage),
                stash_ids = Optional.presentIfNotNull(mergedStashIds?.takeIf { it.isNotEmpty() }),
                details = Optional.presentIfNotNull(scraped.details?.takeIf { options.applyDetails && it.isNotBlank() }),
            )
        mutationEngine.updatePerformer(input)
    }

    companion object {
        private const val TAG = "TaggerEngine"
    }
}

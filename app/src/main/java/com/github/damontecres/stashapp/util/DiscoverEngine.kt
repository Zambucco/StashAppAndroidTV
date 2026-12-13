package com.github.damontecres.stashapp.util

import android.util.Log
import com.apollographql.apollo.api.Optional
import com.github.damontecres.stashapp.api.DiscoverStashBoxesQuery
import com.github.damontecres.stashapp.api.LocalPerformersWithStashIdsQuery
import com.github.damontecres.stashapp.api.LocalScenesByFingerprintFilterQuery
import com.github.damontecres.stashapp.api.LocalScenesByStashIdsQuery
import com.github.damontecres.stashapp.api.type.CriterionModifier
import com.github.damontecres.stashapp.api.type.PhashDistanceCriterionInput
import com.github.damontecres.stashapp.api.type.SceneFilterType
import com.github.damontecres.stashapp.api.type.StringCriterionInput
import com.github.damontecres.stashapp.api.LocalStudiosWithStashIdsQuery
import com.github.damontecres.stashapp.api.PerformerStashIdsQuery
import com.github.damontecres.stashapp.api.StudioStashIdsQuery
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.net.URI
import java.time.LocalDate
import java.util.concurrent.TimeUnit

data class StashBoxConfig(
    val name: String,
    val endpoint: String,
    val apiKey: String = "",
)

data class PerformerStashLink(
    val boxName: String,
    val endpoint: String,
    val stashId: String,
    val webUrl: String,
)

data class StudioStashLink(
    val boxName: String,
    val endpoint: String,
    val stashId: String,
    val webUrl: String,
)

data class DiscoverStudioOption(
    val stashId: String,
    val name: String,
    val parentName: String? = null,
    val localSceneCount: Int? = null,
    val favorite: Boolean = false,
    val imageUrl: String? = null,
)

data class DiscoverPerformerRef(
    val stashId: String,
    val name: String,
    val imageUrl: String? = null,
)

data class DiscoverLinkedPerformer(
    val localId: String,
    val stashId: String,
    val name: String,
    val imageUrl: String? = null,
    val favorite: Boolean = false,
    val gender: String? = null,
)

data class DiscoverTrendingPerformer(
    val stashId: String,
    val name: String,
    val gender: String? = null,
    val birthDate: String? = null,
    val sceneCount: Int = 0,
    val imageUrl: String? = null,
    val scopedSceneCount: Int? = null,
)

data class DiscoverScene(
    val id: String,
    val title: String,
    val date: String? = null,
    val duration: Int? = null,
    val studio: String? = null,
    val studioId: String? = null,
    val performers: List<String> = emptyList(),
    val performerIds: List<String> = emptyList(),
    val performerRefs: List<DiscoverPerformerRef> = emptyList(),
    val tags: List<String> = emptyList(),
    val details: String? = null,
    val imageUrl: String? = null,
    val imageUrls: List<String> = emptyList(),
    val urls: List<String> = emptyList(),
    val endpoint: String,
    val localSceneId: String? = null,
    /** StashDB file fingerprints, used to find library scenes that don't have a StashDB ID yet. */
    val fingerprints: List<DiscoverFingerprint> = emptyList(),
) {
    fun resolvedPerformerRefs(): List<DiscoverPerformerRef> {
        if (performerRefs.isNotEmpty()) return performerRefs
        if (performers.isEmpty() || performerIds.isEmpty()) return emptyList()
        val seen = mutableSetOf<String>()
        return performers.indices.mapNotNull { idx ->
            val name = performers[idx].trim().takeIf { it.isNotEmpty() } ?: return@mapNotNull null
            val id = performerIds.getOrNull(idx)?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
            if (!seen.add(id)) return@mapNotNull null
            DiscoverPerformerRef(stashId = id, name = name)
        }
    }

    fun resolvedStudioOption(): DiscoverStudioOption? {
        val id = studioId?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val name = studio?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return DiscoverStudioOption(stashId = id, name = name)
    }
}

data class DiscoverScenePage(
    val count: Int,
    val page: Int,
    val scenes: List<DiscoverScene>,
)

enum class DiscoverSort(
    val apiValue: String,
    val label: String,
    val ascending: Boolean = false,
) {
    TRENDING("TRENDING", "Trending"),
    DATE("DATE", "New → Old"),
    DATE_ASC("DATE", "Old → New", ascending = true),
    CREATED_AT("CREATED_AT", "Recently Added"),
    TITLE("TITLE", "Title A–Z", ascending = true),
}

enum class DiscoverLibraryFilter(
    val label: String,
) {
    ALL("All"),
    MISSING("Missing Only"),
    NOT_IN_WHISPARR("Not in Whisparr"),
    OWNED("In Library"),

    /** Locally stored favourite stash-box scenes (see [DiscoverFavouritesStore]); not a filter over remote pages. */
    FAVORITES("Favourites"),

    /** Scenes parked in Whisparr as unmonitored without a file ("download later"); fetched from Whisparr, not paged. */
    QUEUED("Download queue"),
}

enum class DiscoverPerformerScope(
    val label: String,
) {
    ALL("All Performers"),
    MY_PERFORMERS("My Performers"),
    FAVORITES("Favourites"),
}

enum class DiscoverStudioScope(
    val label: String,
) {
    ALL("All Studios"),
    MY_STUDIOS("My Studios"),
    FAVORITES("Fav Studios"),
}

enum class StashBoxPerformerSort(
    val apiValue: String,
    val label: String,
) {
    SCENE_COUNT("SCENE_COUNT", "Most Scenes"),
    SHARED_SCENE_COUNT("SHARED_SCENE_COUNT", "Shared Scenes"),
    POPULARITY("POPULARITY", "Popular"),
    LAST_SCENE("LAST_SCENE", "Recent"),
    NAME("NAME", "Name A–Z"),
    DEBUT("DEBUT", "Debut"),
}

enum class StashBoxStudioSort(
    val apiValue: String,
    val label: String,
) {
    NAME("NAME", "Name A–Z"),
    CREATED_AT("CREATED_AT", "Newest"),
    UPDATED_AT("UPDATED_AT", "Updated"),
}

data class StashBoxPerformerStudioCount(
    val studioId: String,
    val studioName: String,
    val sceneCount: Int,
    val imageUrl: String? = null,
)

data class StashBoxPerformerProfile(
    val stashId: String,
    val name: String,
    val disambiguation: String? = null,
    val aliases: List<String> = emptyList(),
    val gender: String? = null,
    val birthDate: String? = null,
    val age: Int? = null,
    val country: String? = null,
    val ethnicity: String? = null,
    val heightCm: Int? = null,
    val measurements: String? = null,
    val careerStartYear: Int? = null,
    val careerEndYear: Int? = null,
    val sceneCount: Int = 0,
    val imageUrls: List<String> = emptyList(),
    val studios: List<StashBoxPerformerStudioCount> = emptyList(),
)

data class StashBoxStudioProfile(
    val stashId: String,
    val name: String,
    val aliases: List<String> = emptyList(),
    val parentId: String? = null,
    val parentName: String? = null,
    val imageUrl: String? = null,
    val subStudios: List<DiscoverStudioOption> = emptyList(),
    val urls: List<String> = emptyList(),
)

data class StashBoxPerformerPage(
    val count: Int,
    val page: Int,
    val performers: List<DiscoverTrendingPerformer>,
)

data class StashBoxStudioPage(
    val count: Int,
    val page: Int,
    val studios: List<DiscoverStudioOption>,
)

object DiscoverUtils {
    internal val json =
        Json {
            ignoreUnknownKeys = true
            isLenient = true
        }

    private val GRAPHQL_SUFFIX_REGEX = Regex("""/graphql/?$""", RegexOption.IGNORE_CASE)

    fun sortStashBoxes(boxes: List<StashBoxConfig>): List<StashBoxConfig> =
        boxes.sortedWith(
            compareBy<StashBoxConfig> { box ->
                val text = "${box.name} ${box.endpoint}".lowercase()
                when {
                    "stashdb" in text -> 0
                    "porndb" in text || "tpdb" in text -> 1
                    "javstash" in text -> 2
                    else -> 3
                }
            }.thenBy { it.name.lowercase() },
        )

    fun boxPriority(
        name: String,
        endpoint: String,
    ): Int {
        val text = "$name $endpoint".lowercase()
        return when {
            "stashdb" in text -> 0
            "porndb" in text || "tpdb" in text -> 1
            "javstash" in text -> 2
            else -> 3
        }
    }

    fun hostDisplayName(endpoint: String): String =
        runCatching {
            URI(endpoint).host?.removePrefix("www.")?.takeIf { it.isNotBlank() }
        }.getOrNull() ?: endpoint

    fun buildPerformerWebUrl(
        endpoint: String,
        stashId: String,
    ): String {
        val base = endpoint.trim().replace(GRAPHQL_SUFFIX_REGEX, "").trimEnd('/')
        return "$base/performers/${stashId.trim()}"
    }

    fun buildSceneWebUrl(
        endpoint: String,
        stashId: String,
    ): String {
        val base = endpoint.trim().replace(GRAPHQL_SUFFIX_REGEX, "").trimEnd('/')
        return "$base/scenes/${stashId.trim()}"
    }

    fun buildStudioWebUrl(
        endpoint: String,
        stashId: String,
    ): String {
        val base = endpoint.trim().replace(GRAPHQL_SUFFIX_REGEX, "").trimEnd('/')
        return "$base/studios/${stashId.trim()}"
    }

    fun daysAgoIso(
        days: Int,
        today: LocalDate = LocalDate.now(),
    ): String = today.minusDays(days.coerceAtLeast(0).toLong()).toString()

    fun buildSceneQueryInputJson(
        page: Int,
        perPage: Int,
        sort: DiscoverSort,
        searchText: String? = null,
        useTitleSearch: Boolean = false,
        performerStashId: String? = null,
        performerStashIds: List<String>? = null,
        studioStashId: String? = null,
        studioStashIds: List<String>? = null,
        sinceDate: String? = null,
    ): JsonObject {
        val trimmedText = searchText?.trim()?.takeIf { it.isNotEmpty() }
        val trimmedSince = sinceDate?.trim()?.takeIf { it.isNotEmpty() }
        val perfFilterIds =
            when {
                !performerStashId.isNullOrBlank() -> listOf(performerStashId.trim())
                !performerStashIds.isNullOrEmpty() -> performerStashIds.take(400)
                else -> emptyList()
            }
        val studioFilterIds =
            when {
                !studioStashId.isNullOrBlank() -> listOf(studioStashId.trim())
                !studioStashIds.isNullOrEmpty() -> studioStashIds.take(400)
                else -> emptyList()
            }
        return buildJsonObject {
            put("page", page)
            put("per_page", perPage)
            put("sort", sort.apiValue)
            put("direction", if (sort.ascending) "ASC" else "DESC")
            if (trimmedText != null) {
                put(if (useTitleSearch) "title" else "text", trimmedText)
            }
            if (trimmedSince != null) {
                put(
                    "date",
                    buildJsonObject {
                        put("value", trimmedSince)
                        put("modifier", "GREATER_THAN")
                    },
                )
            }
            if (perfFilterIds.isNotEmpty()) {
                put(
                    "performers",
                    buildJsonObject {
                        put(
                            "value",
                            buildJsonArray {
                                perfFilterIds.forEach { add(JsonPrimitive(it)) }
                            },
                        )
                        put("modifier", "INCLUDES")
                    },
                )
            }
            if (studioFilterIds.isNotEmpty()) {
                put(
                    "studios",
                    buildJsonObject {
                        put(
                            "value",
                            buildJsonArray {
                                studioFilterIds.forEach { add(JsonPrimitive(it)) }
                            },
                        )
                        put("modifier", "INCLUDES")
                    },
                )
            }
        }
    }

    fun buildPerformerQueryInputJson(
        page: Int,
        perPage: Int,
        sort: StashBoxPerformerSort,
        searchName: String? = null,
        studioId: String? = null,
        performedWithId: String? = null,
        gender: String? = null,
        useSingleNameField: Boolean = false,
    ): JsonObject =
        buildJsonObject {
            put("page", page.coerceAtLeast(1))
            put("per_page", perPage.coerceIn(5, 100))
            put("sort", sort.apiValue)
            put("direction", if (sort == StashBoxPerformerSort.NAME) "ASC" else "DESC")
            val trimmedName = searchName?.trim()?.takeIf { it.isNotEmpty() }
            if (trimmedName != null) {
                put(if (useSingleNameField) "name" else "names", trimmedName)
            }
            val trimmedStudio = studioId?.trim()?.takeIf { it.isNotEmpty() }
            if (trimmedStudio != null) {
                put("studio_id", trimmedStudio)
            }
            val trimmedPartner = performedWithId?.trim()?.takeIf { it.isNotEmpty() }
            if (trimmedPartner != null) {
                put("performed_with", trimmedPartner)
            }
            val trimmedGender = gender?.trim()?.takeIf { it.isNotEmpty() }
            if (trimmedGender != null) {
                put("gender", trimmedGender.uppercase())
            }
        }

    fun buildStudioQueryInputJson(
        page: Int,
        perPage: Int,
        sort: StashBoxStudioSort,
        searchName: String? = null,
        hasParent: Boolean? = null,
        useSingleNameField: Boolean = false,
    ): JsonObject =
        buildJsonObject {
            put("page", page.coerceAtLeast(1))
            put("per_page", perPage.coerceIn(5, 100))
            put("sort", sort.apiValue)
            put("direction", if (sort == StashBoxStudioSort.NAME) "ASC" else "DESC")
            val trimmedName = searchName?.trim()?.takeIf { it.isNotEmpty() }
            if (trimmedName != null) {
                put(if (useSingleNameField) "name" else "names", trimmedName)
            }
            if (hasParent != null) {
                put("has_parent", hasParent)
            }
        }

    fun parseStudiosResponse(bodyString: String): List<DiscoverStudioOption> =
        parseStudiosPageResponse(bodyString, page = 1).studios

    fun parseStudiosPageResponse(
        bodyString: String,
        page: Int = 1,
    ): StashBoxStudioPage {
        val root = runCatching { json.parseToJsonElement(bodyString) as? JsonObject }.getOrNull()
            ?: return StashBoxStudioPage(count = 0, page = page, studios = emptyList())
        val queryObj =
            root["data"]
                ?.let { it as? JsonObject }
                ?.get("queryStudios") as? JsonObject
                ?: return StashBoxStudioPage(count = 0, page = page, studios = emptyList())

        val count = queryObj["count"]?.jsonPrimitive?.intOrNull ?: 0
        val studiosArr = queryObj["studios"] as? JsonArray ?: JsonArray(emptyList())
        val studios =
            studiosArr.mapNotNull { elem ->
                val obj = elem as? JsonObject ?: return@mapNotNull null
                val id = obj["id"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                val name = obj["name"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                val parentName =
                    (obj["parent"] as? JsonObject)
                        ?.get("name")
                        ?.jsonPrimitive
                        ?.contentOrNull
                        ?.trim()
                        ?.takeIf { it.isNotEmpty() }
                val imageUrl = pickBestCoverUrl(obj["images"] as? JsonArray)
                DiscoverStudioOption(
                    stashId = id,
                    name = name,
                    parentName = parentName,
                    imageUrl = imageUrl,
                )
            }
        return StashBoxStudioPage(count = if (count > 0) count else studios.size, page = page, studios = studios)
    }

    fun defaultPerformerDirectorySort(
        studioId: String?,
        performedWithId: String?,
    ): StashBoxPerformerSort =
        when {
            !performedWithId.isNullOrBlank() -> StashBoxPerformerSort.SHARED_SCENE_COUNT
            !studioId.isNullOrBlank() -> StashBoxPerformerSort.SCENE_COUNT
            else -> StashBoxPerformerSort.POPULARITY
        }

    fun availablePerformerSorts(performedWithId: String?): List<StashBoxPerformerSort> =
        if (!performedWithId.isNullOrBlank()) {
            listOf(
                StashBoxPerformerSort.SHARED_SCENE_COUNT,
                StashBoxPerformerSort.POPULARITY,
                StashBoxPerformerSort.LAST_SCENE,
                StashBoxPerformerSort.SCENE_COUNT,
                StashBoxPerformerSort.NAME,
                StashBoxPerformerSort.DEBUT,
            )
        } else {
            listOf(
                StashBoxPerformerSort.POPULARITY,
                StashBoxPerformerSort.LAST_SCENE,
                StashBoxPerformerSort.SCENE_COUNT,
                StashBoxPerformerSort.NAME,
                StashBoxPerformerSort.DEBUT,
            )
        }

    fun formatPerformerCardBadge(
        sceneCount: Int,
        scopedSceneCount: Int?,
        isStudioScope: Boolean,
        isCoStarScope: Boolean,
    ): String? =
        when {
            isStudioScope && scopedSceneCount != null && scopedSceneCount > 0 -> "$scopedSceneCount in studio"
            isCoStarScope && scopedSceneCount != null && scopedSceneCount > 0 -> "$scopedSceneCount shared"
            sceneCount > 0 -> "$sceneCount scenes"
            else -> null
        }

    fun parsePerformersResponse(bodyString: String): List<DiscoverTrendingPerformer> =
        parsePerformersPageResponse(bodyString, page = 1).performers

    fun parsePerformersPageResponse(
        bodyString: String,
        page: Int = 1,
    ): StashBoxPerformerPage {
        val root = runCatching { json.parseToJsonElement(bodyString) as? JsonObject }.getOrNull()
            ?: return StashBoxPerformerPage(count = 0, page = page, performers = emptyList())
        val queryObj =
            root["data"]
                ?.let { it as? JsonObject }
                ?.get("queryPerformers") as? JsonObject
                ?: return StashBoxPerformerPage(count = 0, page = page, performers = emptyList())

        val count = queryObj["count"]?.jsonPrimitive?.intOrNull ?: 0
        val performersArr = queryObj["performers"] as? JsonArray ?: JsonArray(emptyList())
        val performers =
            performersArr.mapNotNull { elem ->
                val obj = elem as? JsonObject ?: return@mapNotNull null
                val id = obj["id"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                val name = obj["name"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                val gender = obj["gender"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
                val birthDate = obj["birth_date"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
                val sceneCount = obj["scene_count"]?.jsonPrimitive?.intOrNull ?: 0
                val studiosArr = obj["studios"] as? JsonArray
                val studioScopedCount =
                    studiosArr
                        ?.takeIf { it.isNotEmpty() }
                        ?.sumOf { stEl -> (stEl as? JsonObject)?.get("scene_count")?.jsonPrimitive?.intOrNull ?: 0 }
                val sharedScopedCount = (obj["shared"] as? JsonObject)?.get("count")?.jsonPrimitive?.intOrNull
                val scopedSceneCount = studioScopedCount ?: sharedScopedCount
                val imageUrl = pickBestCoverUrl(obj["images"] as? JsonArray)
                DiscoverTrendingPerformer(
                    stashId = id,
                    name = name,
                    gender = gender,
                    birthDate = birthDate,
                    sceneCount = sceneCount,
                    imageUrl = imageUrl,
                    scopedSceneCount = scopedSceneCount,
                )
            }
        return StashBoxPerformerPage(
            count = if (count > 0) count else performers.size,
            page = page,
            performers = performers,
        )
    }

    fun parsePerformerProfileResponse(bodyString: String): StashBoxPerformerProfile? {
        val root = runCatching { json.parseToJsonElement(bodyString) as? JsonObject }.getOrNull() ?: return null
        val obj =
            root["data"]
                ?.let { it as? JsonObject }
                ?.get("findPerformer") as? JsonObject
                ?: return null

        val id = obj["id"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val name = obj["name"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val disambiguation = obj["disambiguation"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
        val aliases =
            (obj["aliases"] as? JsonArray)
                ?.mapNotNull { it.jsonPrimitive.contentOrNull?.trim()?.takeIf { a -> a.isNotEmpty() } }
                .orEmpty()
        val gender = obj["gender"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
        val birthDate = obj["birth_date"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
        val age = obj["age"]?.jsonPrimitive?.intOrNull
        val country = obj["country"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
        val ethnicity = obj["ethnicity"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
        val heightCm = obj["height"]?.jsonPrimitive?.intOrNull
        val band = obj["band_size"]?.jsonPrimitive?.intOrNull
        val cup = obj["cup_size"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
        val waist = obj["waist_size"]?.jsonPrimitive?.intOrNull
        val hip = obj["hip_size"]?.jsonPrimitive?.intOrNull
        val bustPart =
            when {
                band != null && cup != null -> "$band$cup"
                cup != null -> cup
                band != null -> "$band"
                else -> null
            }
        val measurements =
            listOfNotNull(
                bustPart,
                waist?.toString(),
                hip?.toString(),
            ).joinToString("-").takeIf { it.isNotBlank() }
        val careerStartYear = obj["career_start_year"]?.jsonPrimitive?.intOrNull
        val careerEndYear = obj["career_end_year"]?.jsonPrimitive?.intOrNull
        val sceneCount = obj["scene_count"]?.jsonPrimitive?.intOrNull ?: 0

        val imageUrls =
            (obj["images"] as? JsonArray)
                ?.mapNotNull { el ->
                    (el as? JsonObject)
                        ?.get("url")
                        ?.jsonPrimitive
                        ?.contentOrNull
                        ?.trim()
                        ?.takeIf { u -> u.startsWith("http://", ignoreCase = true) || u.startsWith("https://", ignoreCase = true) }
                }?.distinct()
                .orEmpty()

        val studios =
            (obj["studios"] as? JsonArray)
                ?.mapNotNull { el ->
                    val ps = el as? JsonObject ?: return@mapNotNull null
                    val stObj = ps["studio"] as? JsonObject ?: return@mapNotNull null
                    val stId = stObj["id"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                    val stName = stObj["name"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                    val stCount = ps["scene_count"]?.jsonPrimitive?.intOrNull ?: 0
                    val stImg = pickBestCoverUrl(stObj["images"] as? JsonArray)
                    StashBoxPerformerStudioCount(
                        studioId = stId,
                        studioName = stName,
                        sceneCount = stCount,
                        imageUrl = stImg,
                    )
                }?.sortedByDescending { it.sceneCount }
                .orEmpty()

        return StashBoxPerformerProfile(
            stashId = id,
            name = name,
            disambiguation = disambiguation,
            aliases = aliases,
            gender = gender,
            birthDate = birthDate,
            age = age,
            country = country,
            ethnicity = ethnicity,
            heightCm = heightCm,
            measurements = measurements,
            careerStartYear = careerStartYear,
            careerEndYear = careerEndYear,
            sceneCount = sceneCount,
            imageUrls = imageUrls,
            studios = studios,
        )
    }

    fun parseStudioProfileResponse(bodyString: String): StashBoxStudioProfile? {
        val root = runCatching { json.parseToJsonElement(bodyString) as? JsonObject }.getOrNull() ?: return null
        val obj =
            root["data"]
                ?.let { it as? JsonObject }
                ?.get("findStudio") as? JsonObject
                ?: return null

        val id = obj["id"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val name = obj["name"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val aliases =
            (obj["aliases"] as? JsonArray)
                ?.mapNotNull { it.jsonPrimitive.contentOrNull?.trim()?.takeIf { a -> a.isNotEmpty() } }
                .orEmpty()
        val parentObj = obj["parent"] as? JsonObject
        val parentId = parentObj?.get("id")?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
        val parentName = parentObj?.get("name")?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
        val imageUrl = pickBestCoverUrl(obj["images"] as? JsonArray)
        val urls =
            (obj["urls"] as? JsonArray)
                ?.mapNotNull { (it as? JsonObject)?.get("url")?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { u -> u.isNotEmpty() } }
                ?.distinct()
                .orEmpty()
        val subStudiosArr = (obj["sub_studios"] as? JsonObject)?.get("studios") as? JsonArray
        val subStudios =
            subStudiosArr
                ?.mapNotNull { el ->
                    val sub = el as? JsonObject ?: return@mapNotNull null
                    val subId = sub["id"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                    val subName = sub["name"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                    DiscoverStudioOption(
                        stashId = subId,
                        name = subName,
                        parentName = name,
                        imageUrl = pickBestCoverUrl(sub["images"] as? JsonArray),
                    )
                }?.sortedBy { it.name.lowercase() }
                .orEmpty()

        return StashBoxStudioProfile(
            stashId = id,
            name = name,
            aliases = aliases,
            parentId = parentId,
            parentName = parentName,
            imageUrl = imageUrl,
            subStudios = subStudios,
            urls = urls,
        )
    }

    fun shouldAutoLoadMore(
        lastVisibleIndex: Int,
        loadedCount: Int,
        totalCount: Int,
        loadingInitial: Boolean,
        loadingMore: Boolean,
        prefetchThreshold: Int = 6,
        headerItemCount: Int = 0,
    ): Boolean {
        if (loadingInitial || loadingMore || loadedCount <= 0 || loadedCount >= totalCount) {
            return false
        }
        val contentLastVisible = lastVisibleIndex - headerItemCount.coerceAtLeast(0)
        if (contentLastVisible < 0) {
            return false
        }
        return contentLastVisible >= (loadedCount - prefetchThreshold).coerceAtLeast(0)
    }

    fun resolvePostLoadFocusKey(
        wasLoadMoreFocused: Boolean,
        firstAppendedKey: String?,
        lastVisibleFallbackKey: String?,
    ): String? {
        if (!wasLoadMoreFocused) return null
        return firstAppendedKey?.takeIf { it.isNotBlank() }
            ?: lastVisibleFallbackKey?.takeIf { it.isNotBlank() }
    }

    fun parseScenePerformers(perfArr: JsonArray?): Triple<List<String>, List<String>, List<DiscoverPerformerRef>> {
        if (perfArr == null || perfArr.isEmpty()) {
            return Triple(emptyList(), emptyList(), emptyList())
        }
        val performerNames = mutableListOf<String>()
        val perfIds = mutableListOf<String>()
        val perfRefs = mutableListOf<DiscoverPerformerRef>()
        val seenRefIds = mutableSetOf<String>()
        for (p in perfArr) {
            val perfObj = (p as? JsonObject)?.get("performer") as? JsonObject ?: continue
            val name = perfObj["name"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
            val id = perfObj["id"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
            val imageUrl = pickBestCoverUrl(perfObj["images"] as? JsonArray)
            if (name != null) {
                performerNames += name
            }
            if (id != null) {
                perfIds += id
            }
            if (name != null && id != null && seenRefIds.add(id)) {
                perfRefs += DiscoverPerformerRef(stashId = id, name = name, imageUrl = imageUrl)
            }
        }
        return Triple(performerNames, perfIds, perfRefs)
    }

    private fun resolveBoxMetadata(
        box: StashBoxConfig?,
        endpoint: String,
    ): Pair<String, String> {
        val resolvedEndpoint = box?.endpoint?.takeIf { it.isNotBlank() } ?: endpoint.trim()
        val resolvedName = box?.name?.takeIf { it.isNotBlank() } ?: hostDisplayName(resolvedEndpoint)
        return resolvedEndpoint to resolvedName
    }

    fun buildPerformerStashLink(
        box: StashBoxConfig?,
        endpoint: String,
        performer: DiscoverPerformerRef,
    ): PerformerStashLink {
        val (resolvedEndpoint, resolvedName) = resolveBoxMetadata(box, endpoint)
        val trimmedId = performer.stashId.trim()
        return PerformerStashLink(
            boxName = resolvedName,
            endpoint = resolvedEndpoint,
            stashId = trimmedId,
            webUrl = buildPerformerWebUrl(resolvedEndpoint, trimmedId),
        )
    }

    fun buildStudioStashLink(
        box: StashBoxConfig?,
        endpoint: String,
        studio: DiscoverStudioOption,
    ): StudioStashLink {
        val (resolvedEndpoint, resolvedName) = resolveBoxMetadata(box, endpoint)
        val trimmedId = studio.stashId.trim()
        return StudioStashLink(
            boxName = resolvedName,
            endpoint = resolvedEndpoint,
            stashId = trimmedId,
            webUrl = buildStudioWebUrl(resolvedEndpoint, trimmedId),
        )
    }

    fun pickBestCoverUrl(images: JsonArray?): String? {
        if (images == null || images.isEmpty()) return null
        var bestUrl: String? = null
        var bestScore = -1
        for (item in images) {
            val obj = item as? JsonObject ?: continue
            val url = obj["url"]?.jsonPrimitive?.contentOrNull?.trim() ?: continue
            if (!url.startsWith("http://", ignoreCase = true) && !url.startsWith("https://", ignoreCase = true)) {
                continue
            }
            val w = obj["width"]?.jsonPrimitive?.intOrNull ?: 0
            val h = obj["height"]?.jsonPrimitive?.intOrNull ?: 0
            val landscapeBonus = if (w >= h) 100_000 else 0
            val score = landscapeBonus + w.coerceAtMost(1600)
            if (score > bestScore) {
                bestScore = score
                bestUrl = url
            }
        }
        return bestUrl
    }

    fun formatDuration(seconds: Int?): String? {
        if (seconds == null || seconds <= 0) return null
        val h = seconds / 3600
        val m = (seconds % 3600) / 60
        val s = seconds % 60
        return if (h > 0) {
            "%d:%02d:%02d".format(h, m, s)
        } else {
            "%d:%02d".format(m, s)
        }
    }

    fun extractStashUiWhisparrConfig(responseJson: String): WhisparrConfig? {
        val root = runCatching { json.parseToJsonElement(responseJson) as? JsonObject }.getOrNull() ?: return null
        val ssdElement =
            root["data"]
                ?.let { it as? JsonObject }
                ?.get("configuration")
                ?.let { it as? JsonObject }
                ?.get("plugins")
                ?.let { it as? JsonObject }
                ?.get("stashui")
                ?.let { it as? JsonObject }
                ?.get("ssd")
                ?: return null

        val ssdObj =
            when (ssdElement) {
                is JsonObject -> ssdElement
                is JsonPrimitive -> {
                    val raw = ssdElement.contentOrNull?.trim().orEmpty()
                    if (raw.isEmpty()) return null
                    runCatching { json.parseToJsonElement(raw) as? JsonObject }.getOrNull() ?: return null
                }

                else -> return null
            }

        val url = ssdObj["whisparrUrl"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        val apiKey = ssdObj["whisparrApiKey"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        if (url.isEmpty() || apiKey.isEmpty()) return null

        val profilePrim = ssdObj["whisparrProfile"] as? JsonPrimitive
        val profileId = profilePrim?.intOrNull ?: profilePrim?.contentOrNull?.trim()?.toIntOrNull()
        return WhisparrConfig(
            url = url,
            apiKey = apiKey,
            defaultProfileId = profileId,
            fromStashUiPlugin = true,
        )
    }

    fun buildWhisparrAddPayload(
        lookupMovie: JsonObject?,
        scene: DiscoverScene,
        qualityProfileId: Int,
        rootFolderPath: String,
        monitored: Boolean = true,
    ): JsonObject =
        buildJsonObject {
            if (lookupMovie != null) {
                for ((key, value) in lookupMovie) {
                    if (key !in setOf("qualityProfileId", "rootFolderPath", "monitored", "addOptions", "folderName", "path", "id")) {
                        put(key, value)
                    }
                }
            } else {
                put("title", scene.title.ifBlank { scene.id })
                put("stashId", scene.id)
                put("foreignId", scene.id)
                put("titleSlug", scene.id)
                val year = scene.date?.take(4)?.toIntOrNull()
                if (year != null && year in 1900..2100) {
                    put("year", year)
                }
                put("itemType", "scene")
            }
            put("qualityProfileId", qualityProfileId)
            put("rootFolderPath", rootFolderPath)
            // monitored = false parks the scene in Whisparr ("download queue") without grabbing anything.
            put("monitored", monitored)
            put(
                "addOptions",
                buildJsonObject {
                    put("searchForMovie", monitored)
                },
            )
        }
}

class DiscoverEngine(
    private val server: StashServer,
) {
    private val queryEngine = QueryEngine(server)
    private val httpClient =
        StashClient.okHttpClient
            .newBuilder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()

    suspend fun listStashBoxes(): List<StashBoxConfig> {
        val raw =
            queryEngine
                .executeQuery(DiscoverStashBoxesQuery())
                .data
                ?.configuration
                ?.general
                ?.stashBoxes
                .orEmpty()
        val mapped =
            raw
                .filter { it.endpoint.isNotBlank() }
                .map { box ->
                    StashBoxConfig(
                        name = box.name.ifBlank { DiscoverUtils.hostDisplayName(box.endpoint) },
                        endpoint = box.endpoint.trim(),
                        apiKey = box.api_key.trim(),
                    )
                }
        return DiscoverUtils.sortStashBoxes(mapped)
    }

    suspend fun getPerformerStashLinks(performerId: String): List<PerformerStashLink> {
        val boxes = listStashBoxes()
        val boxByEndpoint = boxes.associateBy { it.endpoint.trimEnd('/') }
        val stashIds =
            queryEngine
                .executeQuery(PerformerStashIdsQuery(performerId))
                .data
                ?.findPerformer
                ?.stash_ids
                .orEmpty()

        return stashIds
            .filter { it.endpoint.isNotBlank() && it.stash_id.isNotBlank() }
            .map { sid ->
                val cleanEp = sid.endpoint.trimEnd('/')
                val box = boxByEndpoint[cleanEp] ?: boxByEndpoint.values.firstOrNull { it.endpoint.equals(sid.endpoint, ignoreCase = true) }
                val name = box?.name ?: DiscoverUtils.hostDisplayName(sid.endpoint)
                PerformerStashLink(
                    boxName = name,
                    endpoint = box?.endpoint ?: sid.endpoint,
                    stashId = sid.stash_id,
                    webUrl = DiscoverUtils.buildPerformerWebUrl(sid.endpoint, sid.stash_id),
                )
            }.sortedWith(
                compareBy<PerformerStashLink> {
                    DiscoverUtils.boxPriority(it.boxName, it.endpoint)
                }.thenBy { it.boxName.lowercase() },
            )
    }

    suspend fun getLocalPerformerStashIds(
        endpoint: String,
        favoriteOnly: Boolean,
    ): List<String> =
        getLocalLinkedPerformers(endpoint = endpoint, favoriteOnly = favoriteOnly)
            .map { it.stashId }
            .distinct()

    suspend fun getLocalLinkedPerformers(
        endpoint: String,
        favoriteOnly: Boolean = false,
    ): List<DiscoverLinkedPerformer> {
        val response =
            queryEngine.executeQuery(
                LocalPerformersWithStashIdsQuery(
                    endpoint = endpoint,
                    favoriteOnly = if (favoriteOnly) true else null,
                ),
            )
        val normalizedEndpoint = endpoint.trimEnd('/')
        val seenStashIds = mutableSetOf<String>()
        return response
            .data
            ?.findPerformers
            ?.performers
            .orEmpty()
            .flatMap { perf ->
                perf.stash_ids
                    .filter { it.endpoint.trimEnd('/').equals(normalizedEndpoint, ignoreCase = true) }
                    .mapNotNull { sid ->
                        val stashId = sid.stash_id.trim().takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                        if (!seenStashIds.add(stashId)) return@mapNotNull null
                        DiscoverLinkedPerformer(
                            localId = perf.id,
                            stashId = stashId,
                            name = perf.name,
                            imageUrl = perf.image_path,
                            favorite = perf.favorite,
                            gender = perf.gender?.rawValue,
                        )
                    }
            }
    }

    suspend fun getStudioStashLinks(studioId: String): List<StudioStashLink> {
        val boxes = listStashBoxes()
        val boxByEndpoint = boxes.associateBy { it.endpoint.trimEnd('/') }
        val stashIds =
            queryEngine
                .executeQuery(StudioStashIdsQuery(studioId))
                .data
                ?.findStudio
                ?.stash_ids
                .orEmpty()

        return stashIds
            .filter { it.endpoint.isNotBlank() && it.stash_id.isNotBlank() }
            .map { sid ->
                val cleanEp = sid.endpoint.trimEnd('/')
                val box =
                    boxByEndpoint[cleanEp]
                        ?: boxByEndpoint.values.firstOrNull { it.endpoint.equals(sid.endpoint, ignoreCase = true) }
                val name = box?.name ?: DiscoverUtils.hostDisplayName(sid.endpoint)
                StudioStashLink(
                    boxName = name,
                    endpoint = box?.endpoint ?: sid.endpoint,
                    stashId = sid.stash_id,
                    webUrl = DiscoverUtils.buildStudioWebUrl(sid.endpoint, sid.stash_id),
                )
            }.sortedWith(
                compareBy<StudioStashLink> {
                    DiscoverUtils.boxPriority(it.boxName, it.endpoint)
                }.thenBy { it.boxName.lowercase() },
            )
    }

    suspend fun getLocalStudiosWithStashIds(
        endpoint: String,
        favoriteOnly: Boolean,
    ): List<DiscoverStudioOption> {
        val response =
            queryEngine.executeQuery(
                LocalStudiosWithStashIdsQuery(
                    endpoint = endpoint,
                    favoriteOnly = if (favoriteOnly) true else null,
                ),
            )
        val normalizedEndpoint = endpoint.trimEnd('/')
        val seenStashIds = mutableSetOf<String>()
        return response
            .data
            ?.findStudios
            ?.studios
            .orEmpty()
            .flatMap { studio ->
                studio.stash_ids
                    .filter { it.endpoint.trimEnd('/').equals(normalizedEndpoint, ignoreCase = true) }
                    .mapNotNull { sid ->
                        val stashId = sid.stash_id.trim().takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                        if (!seenStashIds.add(stashId)) return@mapNotNull null
                        DiscoverStudioOption(
                            stashId = stashId,
                            name = studio.name,
                            localSceneCount = studio.scene_count,
                            favorite = studio.favorite,
                            imageUrl = studio.image_path,
                        )
                    }
            }.sortedWith(
                compareByDescending<DiscoverStudioOption> { it.favorite }
                    .thenByDescending { it.localSceneCount ?: 0 }
                    .thenBy { it.name.lowercase() },
            )
    }

    suspend fun searchStashBoxStudios(
        box: StashBoxConfig,
        query: String,
        limit: Int = 30,
    ): List<DiscoverStudioOption> =
        executeStashBoxStudioQuery(
            box = box,
            query = query,
            limit = limit,
            useNamesField = false,
        )

    private suspend fun executeStashBoxStudioQuery(
        box: StashBoxConfig,
        query: String,
        limit: Int,
        useNamesField: Boolean,
    ): List<DiscoverStudioOption> =
        withContext(Dispatchers.IO) {
            val trimmed = query.trim()
            val inputJson =
                buildJsonObject {
                    put("page", 1)
                    put("per_page", limit.coerceIn(5, 50))
                    put("sort", "NAME")
                    put("direction", "ASC")
                    if (trimmed.isNotEmpty()) {
                        put(if (useNamesField) "names" else "name", trimmed)
                    }
                }
            val payload =
                buildJsonObject {
                    put("query", "query(\$i: StudioQueryInput!) { queryStudios(input: \$i) { count studios { id name parent { id name } } } }")
                    put("variables", buildJsonObject { put("i", inputJson) })
                }.toString()

            val bodyString = postStashBoxPayload(box, payload)

            val root =
                runCatching { DiscoverUtils.json.parseToJsonElement(bodyString) as? JsonObject }.getOrNull()
                    ?: throw IOException("${box.name}: Invalid JSON response")

            val errors = root["errors"] as? JsonArray
            if (errors != null && errors.isNotEmpty()) {
                val msg =
                    errors.joinToString("; ") { el ->
                        (el as? JsonObject)?.get("message")?.jsonPrimitive?.contentOrNull ?: el.toString()
                    }
                if (!useNamesField && trimmed.isNotEmpty() && msg.contains("name", ignoreCase = true)) {
                    return@withContext executeStashBoxStudioQuery(
                        box = box,
                        query = query,
                        limit = limit,
                        useNamesField = true,
                    )
                }
                throw IOException("${box.name}: $msg")
            }

            DiscoverUtils.parseStudiosResponse(bodyString)
        }

    suspend fun getLocalOwnedSceneMap(
        endpoint: String,
        stashIds: List<String>,
    ): Map<String, String> {
        val uniqueIds = stashIds.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (uniqueIds.isEmpty()) return emptyMap()
        val targetEp = endpoint.trimEnd('/')
        val owned = mutableMapOf<String, String>()
        for (chunk in uniqueIds.chunked(250)) {
            runCatching {
                val localScenes =
                    queryEngine
                        .executeQuery(
                            LocalScenesByStashIdsQuery(
                                endpoint = endpoint,
                                stashIds = chunk,
                            ),
                        ).data
                        ?.findScenes
                        ?.scenes
                        .orEmpty()
                for (local in localScenes) {
                    for (sid in local.stash_ids) {
                        if (sid.endpoint.trimEnd('/').equals(targetEp, ignoreCase = true) && sid.stash_id.isNotBlank()) {
                            owned[sid.stash_id] = local.id
                        }
                    }
                }
            }.onFailure { err ->
                Log.w(TAG, "Failed checking local scene ownership for $targetEp", err)
            }
        }
        return owned
    }

    /**
     * Like [getLocalOwnedSceneMap], but also finds library scenes that have no StashDB ID yet by matching the
     * StashDB file fingerprints (oshash / md5 exactly, phash by visual similarity) against local files.
     */
    suspend fun getLocalOwnedSceneMapForScenes(
        endpoint: String,
        scenes: List<DiscoverScene>,
    ): Map<String, String> {
        if (scenes.isEmpty()) return emptyMap()
        val owned = getLocalOwnedSceneMap(endpoint, scenes.map { it.id }).toMutableMap()
        val unmatched = scenes.filter { it.id !in owned && it.fingerprints.isNotEmpty() }.distinctBy { it.id }
        if (unmatched.isNotEmpty()) {
            runCatching { owned.putAll(matchLocalByFingerprints(unmatched)) }
                .onFailure { Log.w(TAG, "Fingerprint ownership fallback failed", it) }
        }
        return owned
    }

    private suspend fun matchLocalByFingerprints(scenes: List<DiscoverScene>): Map<String, String> {
        // Keep the OR-chain small: a few fingerprints of each kind per scene is plenty
        val conditions = mutableListOf<SceneFilterType>()
        for (scene in scenes) {
            val byAlgo = scene.fingerprints.groupBy { it.algorithm }
            byAlgo["OSHASH"].orEmpty().take(3).forEach {
                conditions += SceneFilterType(oshash = Optional.present(StringCriterionInput(it.hash, CriterionModifier.EQUALS)))
            }
            byAlgo["MD5"].orEmpty().take(2).forEach {
                conditions += SceneFilterType(checksum = Optional.present(StringCriterionInput(it.hash, CriterionModifier.EQUALS)))
            }
            byAlgo["PHASH"].orEmpty().take(2).forEach {
                conditions +=
                    SceneFilterType(
                        phash_distance =
                            Optional.present(
                                PhashDistanceCriterionInput(
                                    value = it.hash,
                                    modifier = CriterionModifier.EQUALS,
                                    distance = Optional.present(FingerprintMatcher.DEFAULT_MAX_PHASH_DISTANCE),
                                ),
                            ),
                    )
            }
        }
        if (conditions.isEmpty()) return emptyMap()

        val localScenes = mutableMapOf<String, List<FingerprintMatcher.LocalFp>>()
        for (chunk in conditions.chunked(FINGERPRINT_CONDITIONS_PER_QUERY)) {
            val filter = chunk.reduceRight { cond, acc -> cond.copy(OR = Optional.present(acc)) }
            val found =
                queryEngine
                    .executeQuery(LocalScenesByFingerprintFilterQuery(sceneFilter = filter))
                    .data
                    ?.findScenes
                    ?.scenes
                    .orEmpty()
            for (local in found) {
                localScenes[local.id] =
                    local.files.flatMap { file ->
                        file.fingerprints.map { FingerprintMatcher.LocalFp(it.type, it.value) }
                    }
            }
        }
        if (localScenes.isEmpty()) return emptyMap()
        return FingerprintMatcher.match(scenes.associate { it.id to it.fingerprints }, localScenes)
    }

    suspend fun queryScenesRaw(
        box: StashBoxConfig,
        page: Int = 1,
        perPage: Int = 24,
        sort: DiscoverSort = DiscoverSort.TRENDING,
        searchText: String? = null,
        performerStashId: String? = null,
        performerStashIds: List<String>? = null,
        studioStashId: String? = null,
        studioStashIds: List<String>? = null,
        sinceDate: String? = null,
    ): DiscoverScenePage =
        executeStashBoxSceneQuery(
            box = box,
            page = page.coerceAtLeast(1),
            perPage = perPage.coerceIn(5, 100),
            sort = sort,
            searchText = searchText,
            performerStashId = performerStashId,
            performerStashIds = performerStashIds,
            studioStashId = studioStashId,
            studioStashIds = studioStashIds,
            sinceDate = sinceDate,
            useLegacyDate = false,
            useTitleSearch = false,
        )

    suspend fun queryScenes(
        box: StashBoxConfig,
        page: Int = 1,
        perPage: Int = 24,
        sort: DiscoverSort = DiscoverSort.TRENDING,
        searchText: String? = null,
        performerStashId: String? = null,
        performerStashIds: List<String>? = null,
        studioStashId: String? = null,
        studioStashIds: List<String>? = null,
        sinceDate: String? = null,
    ): DiscoverScenePage {
        val rawPage =
            queryScenesRaw(
                box = box,
                page = page,
                perPage = perPage,
                sort = sort,
                searchText = searchText,
                performerStashId = performerStashId,
                performerStashIds = performerStashIds,
                studioStashId = studioStashId,
                studioStashIds = studioStashIds,
                sinceDate = sinceDate,
            )

        if (rawPage.scenes.isEmpty()) {
            return rawPage
        }

        val ownedMap = getLocalOwnedSceneMapForScenes(box.endpoint, rawPage.scenes)
        val mergedScenes =
            rawPage.scenes.map { scene ->
                scene.copy(localSceneId = ownedMap[scene.id])
            }
        return rawPage.copy(scenes = mergedScenes)
    }

    suspend fun queryTrendingPerformers(
        box: StashBoxConfig,
        perPage: Int = 24,
        genders: Set<String> = setOf("FEMALE"),
    ): List<DiscoverTrendingPerformer> =
        withContext(Dispatchers.IO) {
            val fetchCount = (perPage * 3).coerceAtLeast(90).coerceAtMost(100)
            val sortCandidates =
                if (box.endpoint.contains("theporndb.net", ignoreCase = true)) {
                    listOf("SCENE_COUNT", "UPDATED_AT", "NAME")
                } else {
                    listOf("LAST_SCENE", "SCENE_COUNT", "NAME")
                }
            var bodyString = ""
            var lastError: String? = null
            for (sortKey in sortCandidates) {
                val inputJson =
                    buildJsonObject {
                        put("page", 1)
                        put("per_page", fetchCount)
                        put("sort", sortKey)
                        put("direction", if (sortKey == "NAME") "ASC" else "DESC")
                    }
                val payload =
                    buildJsonObject {
                        put(
                            "query",
                            "query(\$i: PerformerQueryInput!) { queryPerformers(input: \$i) { count performers { id name gender birth_date images { url } scene_count } } }",
                        )
                        put("variables", buildJsonObject { put("i", inputJson) })
                    }.toString()

                bodyString = postStashBoxPayload(box, payload)
                val root =
                    runCatching { DiscoverUtils.json.parseToJsonElement(bodyString) as? JsonObject }.getOrNull()
                        ?: throw IOException("${box.name}: Invalid JSON response")
                val errors = root["errors"] as? JsonArray
                if (errors != null && errors.isNotEmpty()) {
                    val msg =
                        errors.joinToString("; ") { el ->
                            (el as? JsonObject)?.get("message")?.jsonPrimitive?.contentOrNull ?: el.toString()
                        }
                    lastError = msg
                    continue
                }
                lastError = null
                break
            }
            if (lastError != null) {
                throw IOException("${box.name}: $lastError")
            }

            val allRows = DiscoverUtils.parsePerformersResponse(bodyString)
            if (genders.isEmpty()) {
                return@withContext allRows.take(perPage)
            }
            val anyGenderPresent = allRows.any { !it.gender.isNullOrBlank() }
            if (!anyGenderPresent) {
                return@withContext allRows.take(perPage)
            }
            val buckets =
                genders.map { g ->
                    allRows.filter { it.gender.equals(g, ignoreCase = true) }
                }
            val interleaved = mutableListOf<DiscoverTrendingPerformer>()
            val seenIds = mutableSetOf<String>()
            val maxLen = buckets.maxOfOrNull { it.size } ?: 0
            for (i in 0 until maxLen) {
                for (bucket in buckets) {
                    val row = bucket.getOrNull(i) ?: continue
                    if (seenIds.add(row.stashId)) {
                        interleaved += row
                        if (interleaved.size >= perPage) break
                    }
                }
                if (interleaved.size >= perPage) break
            }
            interleaved
        }

    suspend fun queryStudiosPage(
        box: StashBoxConfig,
        page: Int = 1,
        perPage: Int = 24,
        sort: StashBoxStudioSort = StashBoxStudioSort.NAME,
        searchName: String? = null,
        hasParent: Boolean? = null,
        useSingleNameField: Boolean = false,
    ): StashBoxStudioPage =
        withContext(Dispatchers.IO) {
            val inputJson =
                DiscoverUtils.buildStudioQueryInputJson(
                    page = page,
                    perPage = perPage,
                    sort = sort,
                    searchName = searchName,
                    hasParent = hasParent,
                    useSingleNameField = useSingleNameField,
                )
            val payload =
                buildJsonObject {
                    put(
                        "query",
                        "query(\$i: StudioQueryInput!) { queryStudios(input: \$i) { count studios { id name parent { id name } images { url width height } } } }",
                    )
                    put("variables", buildJsonObject { put("i", inputJson) })
                }.toString()

            val bodyString = postStashBoxPayload(box, payload)
            val root =
                runCatching { DiscoverUtils.json.parseToJsonElement(bodyString) as? JsonObject }.getOrNull()
                    ?: throw IOException("${box.name}: Invalid JSON response")
            val errors = root["errors"] as? JsonArray
            if (errors != null && errors.isNotEmpty()) {
                val msg =
                    errors.joinToString("; ") { el ->
                        (el as? JsonObject)?.get("message")?.jsonPrimitive?.contentOrNull ?: el.toString()
                    }
                if (!useSingleNameField && !searchName.isNullOrBlank() && msg.contains("names", ignoreCase = true)) {
                    return@withContext queryStudiosPage(
                        box = box,
                        page = page,
                        perPage = perPage,
                        sort = sort,
                        searchName = searchName,
                        hasParent = hasParent,
                        useSingleNameField = true,
                    )
                }
                throw IOException("${box.name}: $msg")
            }
            DiscoverUtils.parseStudiosPageResponse(bodyString, page = page)
        }

    suspend fun queryPerformersPage(
        box: StashBoxConfig,
        page: Int = 1,
        perPage: Int = 24,
        sort: StashBoxPerformerSort = StashBoxPerformerSort.SCENE_COUNT,
        searchName: String? = null,
        studioId: String? = null,
        performedWithId: String? = null,
        gender: String? = null,
        useSingleNameField: Boolean = false,
        includeScopedCount: Boolean = true,
    ): StashBoxPerformerPage =
        withContext(Dispatchers.IO) {
            val inputJson =
                DiscoverUtils.buildPerformerQueryInputJson(
                    page = page,
                    perPage = perPage,
                    sort = sort,
                    searchName = searchName,
                    studioId = studioId,
                    performedWithId = performedWithId,
                    gender = gender,
                    useSingleNameField = useSingleNameField,
                )
            val trimmedStudioId = studioId?.trim()?.takeIf { it.isNotEmpty() }
            val trimmedPartnerId = performedWithId?.trim()?.takeIf { it.isNotEmpty() }
            val (queryString, variablesJson) =
                when {
                    includeScopedCount && trimmedStudioId != null -> {
                        "query(\$i: PerformerQueryInput!, \$studioId: ID) { queryPerformers(input: \$i) { count performers { id name gender birth_date images { url } scene_count studios(studio_id: \$studioId) { scene_count } } } }" to
                            buildJsonObject {
                                put("i", inputJson)
                                put("studioId", trimmedStudioId)
                            }
                    }

                    includeScopedCount && trimmedPartnerId != null -> {
                        val sharedInput =
                            buildJsonObject {
                                put("page", 1)
                                put("per_page", 1)
                                put("sort", "DATE")
                                put("direction", "DESC")
                                put(
                                    "performers",
                                    buildJsonObject {
                                        put("value", buildJsonArray { add(JsonPrimitive(trimmedPartnerId)) })
                                        put("modifier", "INCLUDES")
                                    },
                                )
                            }
                        "query(\$i: PerformerQueryInput!, \$sharedInput: SceneQueryInput!) { queryPerformers(input: \$i) { count performers { id name gender birth_date images { url } scene_count shared: queryScenes(input: \$sharedInput) { count } } } }" to
                            buildJsonObject {
                                put("i", inputJson)
                                put("sharedInput", sharedInput)
                            }
                    }

                    else -> {
                        "query(\$i: PerformerQueryInput!) { queryPerformers(input: \$i) { count performers { id name gender birth_date images { url } scene_count } } }" to
                            buildJsonObject {
                                put("i", inputJson)
                            }
                    }
                }
            val payload =
                buildJsonObject {
                    put("query", queryString)
                    put("variables", variablesJson)
                }.toString()

            val bodyString = postStashBoxPayload(box, payload)
            val root =
                runCatching { DiscoverUtils.json.parseToJsonElement(bodyString) as? JsonObject }.getOrNull()
                    ?: throw IOException("${box.name}: Invalid JSON response")
            val errors = root["errors"] as? JsonArray
            if (errors != null && errors.isNotEmpty()) {
                val msg =
                    errors.joinToString("; ") { el ->
                        (el as? JsonObject)?.get("message")?.jsonPrimitive?.contentOrNull ?: el.toString()
                    }
                if (sort == StashBoxPerformerSort.SHARED_SCENE_COUNT && msg.contains("SHARED_SCENE_COUNT", ignoreCase = true)) {
                    return@withContext queryPerformersPage(
                        box = box,
                        page = page,
                        perPage = perPage,
                        sort = StashBoxPerformerSort.SCENE_COUNT,
                        searchName = searchName,
                        studioId = studioId,
                        performedWithId = performedWithId,
                        gender = gender,
                        useSingleNameField = useSingleNameField,
                        includeScopedCount = includeScopedCount,
                    )
                }
                if (sort == StashBoxPerformerSort.POPULARITY && msg.contains("POPULARITY", ignoreCase = true)) {
                    return@withContext queryPerformersPage(
                        box = box,
                        page = page,
                        perPage = perPage,
                        sort = StashBoxPerformerSort.LAST_SCENE,
                        searchName = searchName,
                        studioId = studioId,
                        performedWithId = performedWithId,
                        gender = gender,
                        useSingleNameField = useSingleNameField,
                        includeScopedCount = includeScopedCount,
                    )
                }
                if (!useSingleNameField && !searchName.isNullOrBlank() && msg.contains("names", ignoreCase = true)) {
                    return@withContext queryPerformersPage(
                        box = box,
                        page = page,
                        perPage = perPage,
                        sort = sort,
                        searchName = searchName,
                        studioId = studioId,
                        performedWithId = performedWithId,
                        gender = gender,
                        useSingleNameField = true,
                        includeScopedCount = includeScopedCount,
                    )
                }
                if (includeScopedCount &&
                    (
                        msg.contains("studios", ignoreCase = true) ||
                            msg.contains("queryScenes", ignoreCase = true) ||
                            msg.contains("SceneQueryInput", ignoreCase = true) ||
                            msg.contains("studio_id", ignoreCase = true)
                    )
                ) {
                    return@withContext queryPerformersPage(
                        box = box,
                        page = page,
                        perPage = perPage,
                        sort = sort,
                        searchName = searchName,
                        studioId = studioId,
                        performedWithId = performedWithId,
                        gender = gender,
                        useSingleNameField = useSingleNameField,
                        includeScopedCount = false,
                    )
                }
                throw IOException("${box.name}: $msg")
            }
            DiscoverUtils.parsePerformersPageResponse(bodyString, page = page)
        }

    suspend fun getPerformerProfile(
        box: StashBoxConfig,
        performerStashId: String,
    ): StashBoxPerformerProfile? =
        withContext(Dispatchers.IO) {
            val payload =
                buildJsonObject {
                    put(
                        "query",
                        "query(\$id: ID!) { findPerformer(id: \$id) { id name disambiguation aliases gender birth_date age country ethnicity height cup_size band_size waist_size hip_size career_start_year career_end_year scene_count images { url } studios { scene_count studio { id name images { url width height } } } } }",
                    )
                    put("variables", buildJsonObject { put("id", performerStashId.trim()) })
                }.toString()
            val bodyString = postStashBoxPayload(box, payload)
            val root =
                runCatching { DiscoverUtils.json.parseToJsonElement(bodyString) as? JsonObject }.getOrNull()
                    ?: throw IOException("${box.name}: Invalid JSON response")
            val errors = root["errors"] as? JsonArray
            if (errors != null && errors.isNotEmpty()) {
                val msg =
                    errors.joinToString("; ") { el ->
                        (el as? JsonObject)?.get("message")?.jsonPrimitive?.contentOrNull ?: el.toString()
                    }
                throw IOException("${box.name}: $msg")
            }
            DiscoverUtils.parsePerformerProfileResponse(bodyString)
        }

    suspend fun getStudioProfile(
        box: StashBoxConfig,
        studioStashId: String,
    ): StashBoxStudioProfile? =
        withContext(Dispatchers.IO) {
            val payload =
                buildJsonObject {
                    put(
                        "query",
                        "query(\$id: ID!) { findStudio(id: \$id) { id name aliases urls { url } parent { id name } images { url width height } sub_studios { studios { id name images { url width height } } } } }",
                    )
                    put("variables", buildJsonObject { put("id", studioStashId.trim()) })
                }.toString()
            val bodyString = postStashBoxPayload(box, payload)
            val root =
                runCatching { DiscoverUtils.json.parseToJsonElement(bodyString) as? JsonObject }.getOrNull()
                    ?: throw IOException("${box.name}: Invalid JSON response")
            val errors = root["errors"] as? JsonArray
            if (errors != null && errors.isNotEmpty()) {
                val msg =
                    errors.joinToString("; ") { el ->
                        (el as? JsonObject)?.get("message")?.jsonPrimitive?.contentOrNull ?: el.toString()
                    }
                throw IOException("${box.name}: $msg")
            }
            DiscoverUtils.parseStudioProfileResponse(bodyString)
        }

    private fun postStashBoxPayload(
        box: StashBoxConfig,
        payload: String,
    ): String {
        fun executeWithAuth(useBearer: Boolean): Pair<Int, String> {
            val reqBuilder =
                Request
                    .Builder()
                    .url(box.endpoint)
                    .post(payload.toRequestBody(JSON_MEDIA_TYPE))
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json")
                    .header("User-Agent", "StashAppAndroidTV")
            if (box.apiKey.isNotBlank()) {
                if (useBearer) {
                    reqBuilder.header("Authorization", "Bearer ${box.apiKey}")
                } else {
                    reqBuilder.header("ApiKey", box.apiKey)
                }
            }
            return httpClient.newCall(reqBuilder.build()).execute().use { resp ->
                resp.code to resp.body?.string().orEmpty()
            }
        }

        val (code, text) = executeWithAuth(useBearer = false)
        if ((code == 401 || code == 403) &&
            box.apiKey.isNotBlank() &&
            box.endpoint.contains("theporndb.net", ignoreCase = true)
        ) {
            val (retryCode, retryText) = executeWithAuth(useBearer = true)
            if (retryCode !in 200..299 && retryText.isBlank()) {
                throw IOException("${box.name}: HTTP $retryCode")
            }
            return retryText
        }
        if (code !in 200..299 && text.isBlank()) {
            throw IOException("${box.name}: HTTP $code")
        }
        return text
    }

    private suspend fun executeStashBoxSceneQuery(
        box: StashBoxConfig,
        page: Int,
        perPage: Int,
        sort: DiscoverSort,
        searchText: String?,
        performerStashId: String?,
        performerStashIds: List<String>?,
        studioStashId: String?,
        studioStashIds: List<String>?,
        sinceDate: String?,
        useLegacyDate: Boolean,
        useTitleSearch: Boolean,
    ): DiscoverScenePage =
        withContext(Dispatchers.IO) {
            val dateField = if (useLegacyDate) "date" else "release_date"
            val selection =
                "id title $dateField duration details urls { url } studio { id name } " +
                    "performers { performer { id name images { url } } } tags { name } images { url width height } " +
                    "fingerprints { hash algorithm }"

            val trimmedText = searchText?.trim()?.takeIf { it.isNotEmpty() }
            val trimmedSince = sinceDate?.trim()?.takeIf { it.isNotEmpty() }
            val inputJson =
                DiscoverUtils.buildSceneQueryInputJson(
                    page = page,
                    perPage = perPage,
                    sort = sort,
                    searchText = trimmedText,
                    useTitleSearch = useTitleSearch,
                    performerStashId = performerStashId,
                    performerStashIds = performerStashIds,
                    studioStashId = studioStashId,
                    studioStashIds = studioStashIds,
                    sinceDate = trimmedSince,
                )

            val payload =
                buildJsonObject {
                    put("query", "query(\$i: SceneQueryInput!) { queryScenes(input: \$i) { count scenes { $selection } } }")
                    put("variables", buildJsonObject { put("i", inputJson) })
                }.toString()

            val bodyString = postStashBoxPayload(box, payload)

            val root =
                runCatching { DiscoverUtils.json.parseToJsonElement(bodyString) as? JsonObject }.getOrNull()
                    ?: throw IOException("${box.name}: Invalid JSON response")

            val errors = root["errors"] as? JsonArray
            if (errors != null && errors.isNotEmpty()) {
                val msg =
                    errors.joinToString("; ") { el ->
                        (el as? JsonObject)?.get("message")?.jsonPrimitive?.contentOrNull ?: el.toString()
                    }
                if (!useLegacyDate && msg.contains("release_date", ignoreCase = true)) {
                    return@withContext executeStashBoxSceneQuery(
                        box = box,
                        page = page,
                        perPage = perPage,
                        sort = sort,
                        searchText = searchText,
                        performerStashId = performerStashId,
                        performerStashIds = performerStashIds,
                        studioStashId = studioStashId,
                        studioStashIds = studioStashIds,
                        sinceDate = sinceDate,
                        useLegacyDate = true,
                        useTitleSearch = useTitleSearch,
                    )
                }
                if (!useTitleSearch && trimmedText != null && msg.contains("text", ignoreCase = true)) {
                    return@withContext executeStashBoxSceneQuery(
                        box = box,
                        page = page,
                        perPage = perPage,
                        sort = sort,
                        searchText = searchText,
                        performerStashId = performerStashId,
                        performerStashIds = performerStashIds,
                        studioStashId = studioStashId,
                        studioStashIds = studioStashIds,
                        sinceDate = sinceDate,
                        useLegacyDate = useLegacyDate,
                        useTitleSearch = true,
                    )
                }
                if (trimmedSince != null && msg.contains("date", ignoreCase = true)) {
                    val unfiltered =
                        executeStashBoxSceneQuery(
                            box = box,
                            page = page,
                            perPage = perPage,
                            sort = sort,
                            searchText = searchText,
                            performerStashId = performerStashId,
                            performerStashIds = performerStashIds,
                            studioStashId = studioStashId,
                            studioStashIds = studioStashIds,
                            sinceDate = null,
                            useLegacyDate = useLegacyDate,
                            useTitleSearch = useTitleSearch,
                        )
                    val filteredScenes =
                        unfiltered.scenes.filter { s ->
                            val d = s.date?.trim()
                            d != null && d >= trimmedSince
                        }
                    return@withContext unfiltered.copy(scenes = filteredScenes)
                }
                throw IOException("${box.name}: $msg")
            }

            val queryScenesObj =
                root["data"]?.jsonObject?.get("queryScenes") as? JsonObject
                    ?: return@withContext DiscoverScenePage(count = 0, page = page, scenes = emptyList())

            val count = queryScenesObj["count"]?.jsonPrimitive?.intOrNull ?: 0
            val scenesArr = queryScenesObj["scenes"] as? JsonArray ?: JsonArray(emptyList())

            val parsedScenes =
                scenesArr.mapNotNull { elem ->
                    val obj = elem as? JsonObject ?: return@mapNotNull null
                    val id = obj["id"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                    val title = obj["title"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                    val date =
                        obj["release_date"]?.jsonPrimitive?.contentOrNull?.trim()
                            ?: obj["date"]?.jsonPrimitive?.contentOrNull?.trim()
                    val duration = obj["duration"]?.jsonPrimitive?.intOrNull
                    val details = obj["details"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
                    val studioObj = obj["studio"] as? JsonObject
                    val studioId =
                        studioObj
                            ?.get("id")
                            ?.jsonPrimitive
                            ?.contentOrNull
                            ?.trim()
                            ?.takeIf { it.isNotEmpty() }
                    val studioName =
                        studioObj
                            ?.get("name")
                            ?.jsonPrimitive
                            ?.contentOrNull
                            ?.trim()
                            ?.takeIf { it.isNotEmpty() }

                    val (performerNames, perfIds, perfRefs) =
                        DiscoverUtils.parseScenePerformers(obj["performers"] as? JsonArray)

                    val tagsArr = obj["tags"] as? JsonArray
                    val tagNames =
                        tagsArr
                            ?.mapNotNull { t ->
                                (t as? JsonObject)?.get("name")?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
                            }.orEmpty()

                    val imagesArr = obj["images"] as? JsonArray
                    val imageUrl = DiscoverUtils.pickBestCoverUrl(imagesArr)
                    val imageUrls =
                        imagesArr
                            ?.mapNotNull { img ->
                                (img as? JsonObject)?.get("url")?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
                            }?.distinct().orEmpty()
                    val urls =
                        (obj["urls"] as? JsonArray)
                            ?.mapNotNull { u ->
                                (u as? JsonObject)?.get("url")?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
                            }?.distinct().orEmpty()
                    val fingerprints =
                        (obj["fingerprints"] as? JsonArray)
                            ?.mapNotNull { f ->
                                val fo = f as? JsonObject ?: return@mapNotNull null
                                val hash = fo["hash"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
                                val algo = fo["algorithm"]?.jsonPrimitive?.contentOrNull?.trim()?.uppercase()
                                if (hash == null || algo == null) return@mapNotNull null
                                DiscoverFingerprint(algo, hash, fo["submissions"]?.jsonPrimitive?.intOrNull ?: 0)
                            }.orEmpty()

                    DiscoverScene(
                        id = id,
                        title = title,
                        date = date,
                        duration = duration,
                        studio = studioName,
                        studioId = studioId,
                        performers = performerNames,
                        performerIds = perfIds,
                        performerRefs = perfRefs,
                        tags = tagNames,
                        details = details,
                        imageUrl = imageUrl,
                        imageUrls = imageUrls,
                        urls = urls,
                        endpoint = box.endpoint,
                        fingerprints = fingerprints,
                    )
                }

            DiscoverScenePage(count = count, page = page, scenes = parsedScenes)
        }

    companion object {
        private const val TAG = "DiscoverEngine"
        private const val FINGERPRINT_CONDITIONS_PER_QUERY = 40
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }
}

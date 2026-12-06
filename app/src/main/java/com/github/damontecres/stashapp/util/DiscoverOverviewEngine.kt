package com.github.damontecres.stashapp.util

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.concurrent.ConcurrentHashMap

enum class DiscoverTab(
    val label: String,
) {
    OVERVIEW("Overview"),
    FOLLOWING("Following"),
    LATEST("Latest"),
    TRENDING("Trending"),
    PERFORMERS("Performers"),
    STUDIOS("Studios"),
    STASHDB("StashDB"),
    SEARCH("Search"),
}

val PRIMARY_DISCOVER_TABS: List<DiscoverTab> =
    listOf(
        DiscoverTab.OVERVIEW,
        DiscoverTab.SEARCH,
        DiscoverTab.PERFORMERS,
        DiscoverTab.STUDIOS,
    )

fun normalizeDiscoverTab(tab: DiscoverTab): DiscoverTab =
    when (tab) {
        DiscoverTab.FOLLOWING,
        DiscoverTab.LATEST,
        DiscoverTab.TRENDING,
        -> DiscoverTab.OVERVIEW

        DiscoverTab.STASHDB -> DiscoverTab.SEARCH
        DiscoverTab.OVERVIEW,
        DiscoverTab.SEARCH,
        DiscoverTab.PERFORMERS,
        DiscoverTab.STUDIOS,
        -> tab
    }

fun discoverPrimaryTabLabel(tab: DiscoverTab): String =
    when (normalizeDiscoverTab(tab)) {
        DiscoverTab.OVERVIEW -> "For you"
        DiscoverTab.SEARCH -> "Scenes"
        DiscoverTab.PERFORMERS -> "Artists"
        DiscoverTab.STUDIOS -> "Studios"
        else -> tab.label
    }

enum class DiscoverForYouSubTab(
    val label: String,
) {
    OVERVIEW("Overview"),
    FOLLOWING("Following"),
    LATEST("Latest"),
    UPCOMING("Upcoming"),
    TRENDING("Trending"),
}

enum class DiscoverArtistsMode(
    val label: String,
) {
    DIRECTORY("StashDB directory"),
    LOCAL("My performers"),
    CO_STARS("Co-starred"),
    TRENDING("Trending"),
}

enum class DiscoverStudiosMode(
    val label: String,
) {
    DIRECTORY("StashDB directory"),
    FAVORITES("Favorite releases"),
}

enum class DiscoverLatestSubTab(
    val label: String,
) {
    LATEST("Latest"),
    UPCOMING("Upcoming"),
}

enum class DiscoverPerformerSubTab(
    val label: String,
) {
    LOCAL("Local"),
    CO_STARS("Co-starred"),
    TRENDING("Trending"),
}

enum class DiscoverGenderFilter(
    val label: String,
    val apiValues: Set<String>,
) {
    FEMALE("Female", setOf("FEMALE")),
    MALE("Male", setOf("MALE")),
    OTHER("Other", setOf("TRANSGENDER_MALE", "TRANSGENDER_FEMALE", "INTERSEX", "NON_BINARY")),
    ALL("All", emptySet()),
    ;

    /** True when [gender] (a Stash / StashDB gender enum name) passes this filter. Unknown gender only passes ALL. */
    fun matches(gender: String?): Boolean =
        apiValues.isEmpty() || (gender != null && gender.uppercase() in apiValues)
}

data class DiscoverOverviewPrefs(
    val lookbackDays: Int = 30,
    val capPerActor: Int = 2,
    val capPerStudio: Int = 2,
    val genderFilter: DiscoverGenderFilter = DiscoverGenderFilter.FEMALE,
    val lastTab: DiscoverTab = DiscoverTab.OVERVIEW,
    val preferredBoxEndpoint: String = "",
)

object DiscoverOverviewPrefsStore {
    private const val PREF_NAME = "discover_overview_prefs"
    private const val KEY_LOOKBACK_DAYS = "lookback_days"
    private const val KEY_CAP_PER_ACTOR = "cap_per_actor"
    private const val KEY_CAP_PER_STUDIO = "cap_per_studio"
    private const val KEY_GENDER = "gender_filter"
    private const val KEY_LAST_TAB = "last_tab"
    private const val KEY_BOX_ENDPOINT = "box_endpoint"

    fun load(context: Context): DiscoverOverviewPrefs {
        val sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val lookback = sp.getInt(KEY_LOOKBACK_DAYS, 30).coerceAtLeast(1)
        val capActor = sp.getInt(KEY_CAP_PER_ACTOR, 2).coerceAtLeast(0)
        val capStudio = sp.getInt(KEY_CAP_PER_STUDIO, 2).coerceAtLeast(0)
        val gender =
            sp.getString(KEY_GENDER, null)?.let { name ->
                DiscoverGenderFilter.entries.firstOrNull { it.name == name }
            } ?: DiscoverGenderFilter.FEMALE
        val tab =
            sp.getString(KEY_LAST_TAB, null)?.let { name ->
                DiscoverTab.entries.firstOrNull { it.name == name }
            } ?: DiscoverTab.OVERVIEW
        val endpoint = sp.getString(KEY_BOX_ENDPOINT, null).orEmpty()
        return DiscoverOverviewPrefs(
            lookbackDays = lookback,
            capPerActor = capActor,
            capPerStudio = capStudio,
            genderFilter = gender,
            lastTab = tab,
            preferredBoxEndpoint = endpoint,
        )
    }

    fun save(
        context: Context,
        prefs: DiscoverOverviewPrefs,
    ) {
        val sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        sp.edit {
            putInt(KEY_LOOKBACK_DAYS, prefs.lookbackDays)
            putInt(KEY_CAP_PER_ACTOR, prefs.capPerActor)
            putInt(KEY_CAP_PER_STUDIO, prefs.capPerStudio)
            putString(KEY_GENDER, prefs.genderFilter.name)
            putString(KEY_LAST_TAB, prefs.lastTab.name)
            putString(KEY_BOX_ENDPOINT, prefs.preferredBoxEndpoint)
        }
    }
}

data class ActorReleaseGroup(
    val performer: DiscoverLinkedPerformer,
    val scenes: List<DiscoverScene>,
    val newestDate: String,
)

data class CoStarPerformer(
    val stashId: String,
    val name: String,
    val imageUrl: String?,
    val sceneCount: Int,
    val scenes: List<DiscoverScene>,
    val coWithNames: List<String>,
) {
    val subtitle: String
        get() {
            val first = coWithNames.firstOrNull() ?: return "Co-star"
            val extra = coWithNames.size - 1
            return if (extra > 0) "with $first +$extra" else "with $first"
        }
}

data class PerformerReleasesResult(
    val allLatest: List<DiscoverScene>,
    val cappedLatest: List<DiscoverScene>,
    val allUpcoming: List<DiscoverScene>,
    val cappedUpcoming: List<DiscoverScene>,
    val actorsWithNew: List<ActorReleaseGroup>,
    val linkedCount: Int,
    val linkedStashIds: Set<String> = emptySet(),
)

data class StudioReleasesResult(
    val allScenes: List<DiscoverScene>,
    val cappedScenes: List<DiscoverScene>,
    val studioGroups: List<Pair<DiscoverStudioOption, List<DiscoverScene>>>,
    val favoriteStudioCount: Int,
)

data class DiscoverOverviewSnapshot(
    val endpoint: String,
    val boxName: String,
    val lookbackDays: Int,
    val fetchedAtMs: Long,
    val performerReleases: PerformerReleasesResult? = null,
    val trendingScenes: List<DiscoverScene>? = null,
    val studioReleases: StudioReleasesResult? = null,
    val trendingPerformers: List<DiscoverTrendingPerformer>? = null,
    val coStars: List<CoStarPerformer> = emptyList(),
)

object DiscoverOverviewPipeline {
    fun processPerformerReleases(
        rawScenes: List<DiscoverScene>,
        linkedPerformers: List<DiscoverLinkedPerformer>,
        ownedSceneIds: Set<String>,
        todayIso: String = LocalDate.now().toString(),
        capPerActor: Int = 2,
    ): PerformerReleasesResult {
        val linkedByStashId = linkedPerformers.associateBy { it.stashId.lowercase() }
        val dedupedUnowned = mutableListOf<DiscoverScene>()
        val seenSceneIds = mutableSetOf<String>()
        for (scene in rawScenes) {
            if (!seenSceneIds.add(scene.id)) continue
            if (scene.id in ownedSceneIds || scene.localSceneId != null) continue
            dedupedUnowned += scene
        }

        val upcoming = mutableListOf<DiscoverScene>()
        val latest = mutableListOf<DiscoverScene>()
        val scenesByActor = mutableMapOf<String, MutableList<DiscoverScene>>()

        for (scene in dedupedUnowned) {
            val relDate = scene.date?.trim().orEmpty()
            val isFuture = relDate.isNotEmpty() && relDate > todayIso
            if (isFuture) {
                upcoming += scene
            } else {
                latest += scene
            }

            val scenePerfIds =
                (scene.performerIds + scene.performerRefs.map { it.stashId })
                    .map { it.trim().lowercase() }
                    .filter { it.isNotEmpty() }
                    .distinct()
            for (pid in scenePerfIds) {
                val lp = linkedByStashId[pid] ?: continue
                scenesByActor.getOrPut(lp.localId) { mutableListOf() } += scene
            }
        }

        latest.sortByDescending { it.date.orEmpty() }
        upcoming.sortBy { it.date.orEmpty() }

        val linkedStashIds = linkedByStashId.keys
        val cappedLatest = capByActor(latest, linkedStashIds, capPerActor)
        val cappedUpcoming = capByActor(upcoming, linkedStashIds, capPerActor)

        val linkedByLocalId = linkedPerformers.associateBy { it.localId }
        val actorsWithNew =
            scenesByActor.entries
                .mapNotNull { (localId, actorScenes) ->
                    val perf = linkedByLocalId[localId] ?: return@mapNotNull null
                    val sorted = actorScenes.sortedByDescending { it.date.orEmpty() }
                    val newest = sorted.maxOfOrNull { it.date.orEmpty() }.orEmpty()
                    ActorReleaseGroup(
                        performer = perf,
                        scenes = sorted,
                        newestDate = newest,
                    )
                }.sortedWith(
                    compareByDescending<ActorReleaseGroup> { it.scenes.size }
                        .thenByDescending { it.newestDate }
                        .thenBy { it.performer.name.lowercase() },
                )

        return PerformerReleasesResult(
            allLatest = latest,
            cappedLatest = cappedLatest,
            allUpcoming = upcoming,
            cappedUpcoming = cappedUpcoming,
            actorsWithNew = actorsWithNew,
            linkedCount = linkedPerformers.size,
            linkedStashIds = linkedStashIds,
        )
    }

    /**
     * Soft cap matching PC Stash's discover.js: keeps a scene if at least one linked
     * performer appearing in it still has fewer than [capPerActor] scenes in the output.
     * A [capPerActor] <= 0 disables capping.
     */
    fun capByActor(
        scenes: List<DiscoverScene>,
        linkedStashIds: Set<String>,
        capPerActor: Int,
    ): List<DiscoverScene> {
        if (capPerActor <= 0) return scenes
        val counts = mutableMapOf<String, Int>()
        return scenes.filter { scene ->
            val matchedIds =
                (scene.performerIds + scene.performerRefs.map { it.stashId })
                    .map { it.trim().lowercase() }
                    .filter { it.isNotEmpty() && it in linkedStashIds }
                    .distinct()
            if (matchedIds.isEmpty()) return@filter true
            val keep = matchedIds.any { (counts[it] ?: 0) < capPerActor }
            if (keep) {
                for (id in matchedIds) {
                    counts[id] = (counts[id] ?: 0) + 1
                }
            }
            keep
        }
    }

    fun buildCoStars(
        actorsWithNew: List<ActorReleaseGroup>,
        linkedStashIds: Set<String>,
        perSourceCap: Int = 0,
        maxCount: Int = 96,
        query: String = "",
    ): List<CoStarPerformer> {
        val normalizedLinked = linkedStashIds.map { it.trim().lowercase() }.toSet()
        val seenPair = mutableSetOf<String>()
        val seenWith = mutableSetOf<String>()

        data class Accum(
            var name: String,
            var imageUrl: String?,
            val scenes: MutableList<DiscoverScene> = mutableListOf(),
            var totalCount: Int = 0,
            val withCounts: MutableMap<String, Int> = mutableMapOf(),
        )

        val accums = mutableMapOf<String, Accum>()
        for (group in actorsWithNew) {
            val sourceName = group.performer.name
            val sourceKey = group.performer.stashId.lowercase()
            for (scene in group.scenes) {
                for (perf in scene.resolvedPerformerRefs()) {
                    val pidNorm = perf.stashId.trim().lowercase()
                    if (pidNorm.isEmpty() || pidNorm in normalizedLinked) continue

                    val acc =
                        accums.getOrPut(pidNorm) {
                            Accum(name = perf.name, imageUrl = perf.imageUrl)
                        }
                    if (acc.imageUrl.isNullOrBlank() && !perf.imageUrl.isNullOrBlank()) {
                        acc.imageUrl = perf.imageUrl
                    }
                    val pairKey = "$pidNorm|${scene.id}"
                    if (seenPair.add(pairKey)) {
                        acc.totalCount += 1
                        if (acc.scenes.size < 12) {
                            acc.scenes += scene
                        }
                    }
                    val withKey = "$pairKey|$sourceKey"
                    if (seenWith.add(withKey) && sourceName.isNotBlank()) {
                        acc.withCounts[sourceName] = (acc.withCounts[sourceName] ?: 0) + 1
                    }
                }
            }
        }

        val sortedAll =
            accums.entries
                .map { (pidNorm, acc) ->
                    val coWithNames =
                        acc.withCounts.entries
                            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key.lowercase() })
                            .map { it.key }
                    CoStarPerformer(
                        stashId = acc.scenes.firstOrNull()?.resolvedPerformerRefs()?.firstOrNull {
                            it.stashId.equals(pidNorm, ignoreCase = true)
                        }?.stashId ?: pidNorm,
                        name = acc.name,
                        imageUrl = acc.imageUrl,
                        sceneCount = acc.totalCount,
                        scenes = acc.scenes.sortedByDescending { it.date.orEmpty() },
                        coWithNames = coWithNames,
                    )
                }.sortedWith(
                    compareByDescending<CoStarPerformer> { it.sceneCount }
                        .thenBy { it.name.lowercase() },
                )

        val trimmedQuery = query.trim()
        val queryFiltered =
            if (trimmedQuery.isNotEmpty()) {
                sortedAll.filter { it.name.contains(trimmedQuery, ignoreCase = true) }
            } else {
                sortedAll
            }

        val sourceCapped =
            if (perSourceCap > 0) {
                val usedBySource = mutableMapOf<String, Int>()
                queryFiltered.filter { cs ->
                    val primarySource = cs.coWithNames.firstOrNull()?.lowercase() ?: return@filter true
                    val used = usedBySource[primarySource] ?: 0
                    if (used >= perSourceCap) {
                        false
                    } else {
                        usedBySource[primarySource] = used + 1
                        true
                    }
                }
            } else {
                queryFiltered
            }

        return if (maxCount > 0) sourceCapped.take(maxCount) else sourceCapped
    }

    fun processStudioReleases(
        rawScenes: List<DiscoverScene>,
        favoriteStudios: List<DiscoverStudioOption>,
        ownedSceneIds: Set<String>,
        capPerStudio: Int = 2,
    ): StudioReleasesResult {
        val studioById = favoriteStudios.associateBy { it.stashId.lowercase() }
        val dedupedUnowned = mutableListOf<DiscoverScene>()
        val seenIds = mutableSetOf<String>()
        for (scene in rawScenes) {
            if (!seenIds.add(scene.id)) continue
            if (scene.id in ownedSceneIds || scene.localSceneId != null) continue
            dedupedUnowned += scene
        }
        dedupedUnowned.sortByDescending { it.date.orEmpty() }

        val groupedMap = mutableMapOf<String, MutableList<DiscoverScene>>()
        for (scene in dedupedUnowned) {
            val sid = scene.studioId?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: continue
            groupedMap.getOrPut(sid) { mutableListOf() } += scene
        }

        val studioGroups =
            groupedMap.entries
                .map { (sid, list) ->
                    val opt =
                        studioById[sid]
                            ?: DiscoverStudioOption(
                                stashId = list.first().studioId ?: sid,
                                name = list.first().studio ?: sid,
                                favorite = true,
                            )
                    opt to list.sortedByDescending { it.date.orEmpty() }
                }.sortedWith(
                    compareByDescending<Pair<DiscoverStudioOption, List<DiscoverScene>>> { it.second.size }
                        .thenByDescending { it.second.firstOrNull()?.date.orEmpty() }
                        .thenBy { it.first.name.lowercase() },
                )

        val cappedScenes =
            if (capPerStudio <= 0) {
                dedupedUnowned
            } else {
                val studioCounts = mutableMapOf<String, Int>()
                dedupedUnowned.filter { scene ->
                    val key = scene.studioId?.trim()?.lowercase() ?: return@filter true
                    val count = studioCounts[key] ?: 0
                    if (count < capPerStudio) {
                        studioCounts[key] = count + 1
                        true
                    } else {
                        false
                    }
                }
            }

        return StudioReleasesResult(
            allScenes = dedupedUnowned,
            cappedScenes = cappedScenes,
            studioGroups = studioGroups,
            favoriteStudioCount = favoriteStudios.size,
        )
    }

    fun upcomingBadgeLabel(
        releaseDate: String?,
        todayIso: String = LocalDate.now().toString(),
    ): String? {
        val clean = releaseDate?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        if (clean <= todayIso) return null
        val diff =
            runCatching {
                ChronoUnit.DAYS.between(LocalDate.parse(todayIso), LocalDate.parse(clean.take(10)))
            }.getOrNull()
        return when {
            diff == 1L -> "Tomorrow"
            diff != null && diff in 2L..90L -> "In ${diff}d"
            else -> "Upcoming"
        }
    }
}

object DiscoverOverviewCache {
    private const val TTL_MS = 15 * 60 * 1000L

    private val entries = ConcurrentHashMap<String, DiscoverOverviewSnapshot>()

    fun cacheKey(
        serverUrl: String,
        endpoint: String,
        lookbackDays: Int,
        genderFilter: DiscoverGenderFilter,
    ): String = "${serverUrl.trimEnd('/')}|${endpoint.trimEnd('/')}|$lookbackDays|${genderFilter.name}"

    fun get(key: String): DiscoverOverviewSnapshot? {
        val snap = entries[key] ?: return null
        if (System.currentTimeMillis() - snap.fetchedAtMs > TTL_MS) {
            entries.remove(key)
            return null
        }
        return snap
    }

    fun put(
        key: String,
        snapshot: DiscoverOverviewSnapshot,
    ) {
        entries[key] = snapshot
    }

    fun invalidate(endpoint: String? = null) {
        if (endpoint == null) {
            entries.clear()
            return
        }
        val cleanEp = endpoint.trimEnd('/')
        entries.keys.filter { "|$cleanEp|" in it }.forEach { entries.remove(it) }
    }

    fun markSceneOwned(
        endpoint: String,
        sceneId: String,
        localSceneId: String,
    ) {
        val cleanEp = endpoint.trimEnd('/')
        entries.forEach { (k, snap) ->
            if (!snap.endpoint.trimEnd('/').equals(cleanEp, ignoreCase = true)) return@forEach
            val updatedPerf =
                snap.performerReleases?.let { pr ->
                    pr.copy(
                        allLatest = pr.allLatest.filterNot { it.id == sceneId },
                        cappedLatest = pr.cappedLatest.filterNot { it.id == sceneId },
                        allUpcoming = pr.allUpcoming.filterNot { it.id == sceneId },
                        cappedUpcoming = pr.cappedUpcoming.filterNot { it.id == sceneId },
                        actorsWithNew =
                            pr.actorsWithNew
                                .mapNotNull { grp ->
                                    val filtered = grp.scenes.filterNot { it.id == sceneId }
                                    if (filtered.isEmpty()) null else grp.copy(scenes = filtered)
                                },
                    )
                }
            val updatedTrending =
                snap.trendingScenes?.map { s ->
                    if (s.id == sceneId) s.copy(localSceneId = localSceneId) else s
                }
            val updatedStudios =
                snap.studioReleases?.let { sr ->
                    sr.copy(
                        allScenes = sr.allScenes.filterNot { it.id == sceneId },
                        cappedScenes = sr.cappedScenes.filterNot { it.id == sceneId },
                        studioGroups =
                            sr.studioGroups.mapNotNull { (opt, list) ->
                                val filtered = list.filterNot { it.id == sceneId }
                                if (filtered.isEmpty()) null else opt to filtered
                            },
                    )
                }
            entries[k] =
                snap.copy(
                    performerReleases = updatedPerf,
                    trendingScenes = updatedTrending,
                    studioReleases = updatedStudios,
                )
        }
    }
}

class DiscoverOverviewLoader(
    private val engine: DiscoverEngine,
) {
    suspend fun loadPerformerReleases(
        box: StashBoxConfig,
        prefs: DiscoverOverviewPrefs,
    ): PerformerReleasesResult =
        coroutineScope {
            val linked = engine.getLocalLinkedPerformers(endpoint = box.endpoint, favoriteOnly = false)
            if (linked.isEmpty()) {
                return@coroutineScope PerformerReleasesResult(
                    allLatest = emptyList(),
                    cappedLatest = emptyList(),
                    allUpcoming = emptyList(),
                    cappedUpcoming = emptyList(),
                    actorsWithNew = emptyList(),
                    linkedCount = 0,
                )
            }
            val sinceDate = DiscoverUtils.daysAgoIso(prefs.lookbackDays)
            val batches = linked.map { it.stashId }.distinct().chunked(100)
            val semaphore = Semaphore(3)
            val fetchedBatches =
                batches
                    .map { batch ->
                        async {
                            semaphore.withPermit {
                                val batchScenes = mutableListOf<DiscoverScene>()
                                for (page in 1..3) {
                                    val res =
                                        engine.queryScenesRaw(
                                            box = box,
                                            page = page,
                                            perPage = 100,
                                            sort = DiscoverSort.DATE,
                                            performerStashIds = batch,
                                            sinceDate = sinceDate,
                                        )
                                    batchScenes += res.scenes
                                    if (res.scenes.isEmpty() || batchScenes.size >= res.count) {
                                        break
                                    }
                                }
                                batchScenes
                            }
                        }
                    }.awaitAll()

            val allRaw = fetchedBatches.flatten()
            val ownedMap = engine.getLocalOwnedSceneMapForScenes(box.endpoint, allRaw)
            DiscoverOverviewPipeline.processPerformerReleases(
                rawScenes = allRaw,
                linkedPerformers = linked,
                ownedSceneIds = ownedMap.keys,
                capPerActor = prefs.capPerActor,
            )
        }

    suspend fun loadTrendingScenes(box: StashBoxConfig): List<DiscoverScene> =
        engine
            .queryScenes(
                box = box,
                page = 1,
                perPage = 30,
                sort = DiscoverSort.TRENDING,
            ).scenes

    suspend fun loadStudioReleases(
        box: StashBoxConfig,
        prefs: DiscoverOverviewPrefs,
    ): StudioReleasesResult {
        val favStudios = engine.getLocalStudiosWithStashIds(endpoint = box.endpoint, favoriteOnly = true)
        if (favStudios.isEmpty()) {
            return StudioReleasesResult(
                allScenes = emptyList(),
                cappedScenes = emptyList(),
                studioGroups = emptyList(),
                favoriteStudioCount = 0,
            )
        }
        val sinceDate = DiscoverUtils.daysAgoIso(prefs.lookbackDays)
        val studioIds = favStudios.map { it.stashId }.distinct().take(400)
        val rawScenes = mutableListOf<DiscoverScene>()
        for (page in 1..3) {
            val res =
                engine.queryScenesRaw(
                    box = box,
                    page = page,
                    perPage = 100,
                    sort = DiscoverSort.DATE,
                    studioStashIds = studioIds,
                    sinceDate = sinceDate,
                )
            rawScenes += res.scenes
            if (res.scenes.isEmpty() || rawScenes.size >= res.count) {
                break
            }
        }
        val ownedMap = engine.getLocalOwnedSceneMapForScenes(box.endpoint, rawScenes)
        return DiscoverOverviewPipeline.processStudioReleases(
            rawScenes = rawScenes,
            favoriteStudios = favStudios,
            ownedSceneIds = ownedMap.keys,
            capPerStudio = prefs.capPerStudio,
        )
    }

    suspend fun loadTrendingPerformers(
        box: StashBoxConfig,
        prefs: DiscoverOverviewPrefs,
    ): List<DiscoverTrendingPerformer> =
        engine.queryTrendingPerformers(
            box = box,
            perPage = 24,
            genders = prefs.genderFilter.apiValues,
        )
}

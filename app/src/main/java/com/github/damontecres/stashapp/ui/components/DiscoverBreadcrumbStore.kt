package com.github.damontecres.stashapp.ui.components

import com.github.damontecres.stashapp.util.DiscoverArtistsMode
import com.github.damontecres.stashapp.util.DiscoverForYouSubTab
import com.github.damontecres.stashapp.util.DiscoverLibraryFilter
import com.github.damontecres.stashapp.util.DiscoverPerformerRef
import com.github.damontecres.stashapp.util.DiscoverPerformerScope
import com.github.damontecres.stashapp.util.DiscoverScene
import com.github.damontecres.stashapp.util.DiscoverSort
import com.github.damontecres.stashapp.util.DiscoverStudioOption
import com.github.damontecres.stashapp.util.DiscoverStudioScope
import com.github.damontecres.stashapp.util.DiscoverStudiosMode
import com.github.damontecres.stashapp.util.DiscoverTab
import com.github.damontecres.stashapp.util.DiscoverTrendingPerformer
import com.github.damontecres.stashapp.util.StashBoxConfig
import com.github.damontecres.stashapp.util.StashBoxPerformerProfile
import com.github.damontecres.stashapp.util.StashBoxPerformerStudioCount
import com.github.damontecres.stashapp.util.StashBoxStudioProfile
import java.util.Collections
import java.util.concurrent.atomic.AtomicLong

internal data class StashBoxCatalogBreadcrumb(
    val entryId: String,
    val target: StashBoxCatalogTarget,
)

internal data class DiscoverSceneBrowserSnapshot(
    val paramsSignature: String,
    val selectedBoxIndex: Int,
    val sort: DiscoverSort,
    val libraryFilter: DiscoverLibraryFilter,
    val performerScope: DiscoverPerformerScope,
    val studioScope: DiscoverStudioScope,
    val lookbackDays: Int?,
    val selectedStudio: DiscoverStudioOption?,
    val searchQuery: String,
    val scenes: List<DiscoverScene>,
    val currentPage: Int,
    val totalCount: Int,
    val firstVisibleItemIndex: Int,
    val firstVisibleItemScrollOffset: Int,
    val focusedSceneId: String?,
)

internal data class DiscoverDirectorySnapshot<T>(
    val paramsSignature: String,
    val items: List<T>,
    val currentPage: Int,
    val totalCount: Int,
    val searchQuery: String,
    val sortName: String,
    val scopeName: String,
    val genderName: String? = null,
    val firstVisibleItemIndex: Int,
    val firstVisibleItemScrollOffset: Int,
    val focusedItemId: String?,
)

internal data class StudioProfileSnapshot(
    val profile: StashBoxStudioProfile?,
    val studioTabName: String,
    val selectedArtist: DiscoverPerformerRef?,
)

internal data class PerformerProfileSnapshot(
    val profile: StashBoxPerformerProfile?,
    val imageIndex: Int,
    val perfTabName: String,
    val selectedStudioFilter: StashBoxPerformerStudioCount?,
    val studiosGridIndex: Int,
    val studiosGridOffset: Int,
    val focusedStudioId: String?,
)

internal data class DiscoverHubSession(
    val boxes: List<StashBoxConfig> = emptyList(),
    val activeTab: DiscoverTab? = null,
    val forYouSubTab: DiscoverForYouSubTab? = null,
    val artistsMode: DiscoverArtistsMode? = null,
    val studiosMode: DiscoverStudiosMode? = null,
    val selectedBoxIndex: Int? = null,
    val activeCatalogStack: List<StashBoxCatalogBreadcrumb> = emptyList(),
)

/**
 * Bounded in-memory breadcrumb and scroll/focus snapshot store for Discover / StashDB navigation.
 */
internal object DiscoverBreadcrumbStore {
    private const val MAX_SNAPSHOTS = 24
    private val entrySequence = AtomicLong(0L)

    private fun <V> boundedMap(): MutableMap<String, V> =
        Collections.synchronizedMap(
            object : LinkedHashMap<String, V>(32, 0.75f, true) {
                override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, V>?): Boolean =
                    size > MAX_SNAPSHOTS
            },
        )

    private val browserSnapshots = boundedMap<DiscoverSceneBrowserSnapshot>()
    private val studioDirectorySnapshots = boundedMap<DiscoverDirectorySnapshot<DiscoverStudioOption>>()
    private val performerDirectorySnapshots = boundedMap<DiscoverDirectorySnapshot<DiscoverTrendingPerformer>>()
    private val studioProfileSnapshots = boundedMap<StudioProfileSnapshot>()
    private val performerProfileSnapshots = boundedMap<PerformerProfileSnapshot>()
    private val hubSessions = Collections.synchronizedMap(mutableMapOf<String, DiscoverHubSession>())

    fun nextEntryId(): String = "crumb_${entrySequence.incrementAndGet()}"

    fun pushBreadcrumb(
        stack: List<StashBoxCatalogBreadcrumb>,
        target: StashBoxCatalogTarget,
    ): List<StashBoxCatalogBreadcrumb> = stack + StashBoxCatalogBreadcrumb(nextEntryId(), target)

    fun popBreadcrumb(
        stack: List<StashBoxCatalogBreadcrumb>,
    ): Pair<List<StashBoxCatalogBreadcrumb>, StashBoxCatalogBreadcrumb?> {
        if (stack.isEmpty()) return emptyList<StashBoxCatalogBreadcrumb>() to null
        return stack.dropLast(1) to stack.last()
    }

    fun popToBreadcrumbIndex(
        stack: List<StashBoxCatalogBreadcrumb>,
        index: Int,
    ): Pair<List<StashBoxCatalogBreadcrumb>, List<StashBoxCatalogBreadcrumb>> {
        if (stack.isEmpty()) return emptyList<StashBoxCatalogBreadcrumb>() to emptyList()
        val clamped = index.coerceIn(0, stack.lastIndex)
        return stack.take(clamped + 1) to stack.drop(clamped + 1)
    }

    fun buildBrowserParamsSignature(
        boxEndpoint: String?,
        performerId: String?,
        studioId: String?,
        sort: DiscoverSort,
        libraryFilter: DiscoverLibraryFilter,
        performerScope: DiscoverPerformerScope,
        studioScope: DiscoverStudioScope,
        lookbackDays: Int?,
        selectedStudioId: String?,
        searchQuery: String,
    ): String =
        listOf(
            boxEndpoint.orEmpty().trimEnd('/'),
            performerId.orEmpty(),
            studioId.orEmpty(),
            sort.name,
            libraryFilter.name,
            performerScope.name,
            studioScope.name,
            lookbackDays?.toString().orEmpty(),
            selectedStudioId.orEmpty(),
            searchQuery,
        ).joinToString("|")

    fun buildDirectoryParamsSignature(
        boxEndpoint: String?,
        studioId: String? = null,
        performedWithId: String? = null,
        sortName: String,
        scopeName: String,
        genderName: String? = null,
        searchQuery: String,
    ): String =
        listOf(
            boxEndpoint.orEmpty().trimEnd('/'),
            studioId.orEmpty(),
            performedWithId.orEmpty(),
            sortName,
            scopeName,
            genderName.orEmpty(),
            searchQuery,
        ).joinToString("|")

    fun getBrowserSnapshot(stateKey: String): DiscoverSceneBrowserSnapshot? = browserSnapshots[stateKey]

    fun saveBrowserSnapshot(
        stateKey: String,
        snapshot: DiscoverSceneBrowserSnapshot,
    ) {
        browserSnapshots[stateKey] = snapshot
    }

    fun getStudioDirectorySnapshot(stateKey: String): DiscoverDirectorySnapshot<DiscoverStudioOption>? =
        studioDirectorySnapshots[stateKey]

    fun saveStudioDirectorySnapshot(
        stateKey: String,
        snapshot: DiscoverDirectorySnapshot<DiscoverStudioOption>,
    ) {
        studioDirectorySnapshots[stateKey] = snapshot
    }

    fun getPerformerDirectorySnapshot(stateKey: String): DiscoverDirectorySnapshot<DiscoverTrendingPerformer>? =
        performerDirectorySnapshots[stateKey]

    fun savePerformerDirectorySnapshot(
        stateKey: String,
        snapshot: DiscoverDirectorySnapshot<DiscoverTrendingPerformer>,
    ) {
        performerDirectorySnapshots[stateKey] = snapshot
    }

    fun getStudioProfileSnapshot(stateKey: String): StudioProfileSnapshot? = studioProfileSnapshots[stateKey]

    fun saveStudioProfileSnapshot(
        stateKey: String,
        snapshot: StudioProfileSnapshot,
    ) {
        studioProfileSnapshots[stateKey] = snapshot
    }

    fun getPerformerProfileSnapshot(stateKey: String): PerformerProfileSnapshot? = performerProfileSnapshots[stateKey]

    fun savePerformerProfileSnapshot(
        stateKey: String,
        snapshot: PerformerProfileSnapshot,
    ) {
        performerProfileSnapshots[stateKey] = snapshot
    }

    fun getHubSession(serverUrl: String): DiscoverHubSession? = hubSessions[serverUrl.trimEnd('/')]

    fun updateHubSession(
        serverUrl: String,
        transform: (DiscoverHubSession) -> DiscoverHubSession,
    ) {
        val key = serverUrl.trimEnd('/')
        synchronized(hubSessions) {
            val current = hubSessions[key] ?: DiscoverHubSession()
            hubSessions[key] = transform(current)
        }
    }

    fun removeEntry(entryId: String) {
        val prefix = "catalog:$entryId:"
        listOf(
            browserSnapshots,
            studioDirectorySnapshots,
            performerDirectorySnapshots,
            studioProfileSnapshots,
            performerProfileSnapshots,
        ).forEach { map ->
            synchronized(map) {
                map.keys.removeAll { it.startsWith(prefix) }
            }
        }
    }

    fun clearAll() {
        browserSnapshots.clear()
        studioDirectorySnapshots.clear()
        performerDirectorySnapshots.clear()
        studioProfileSnapshots.clear()
        performerProfileSnapshots.clear()
        hubSessions.clear()
    }
}

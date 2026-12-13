package com.github.damontecres.stashapp.ui.components

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.surfaceColorAtElevation
import coil3.compose.AsyncImage
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.ui.compat.Button
import com.github.damontecres.stashapp.ui.compat.FilterChipButton
import com.github.damontecres.stashapp.ui.compat.PrimaryActionButton
import com.github.damontecres.stashapp.ui.components.filter.InputTextAction
import com.github.damontecres.stashapp.ui.components.filter.InputTextDialog
import com.github.damontecres.stashapp.ui.pages.DialogParams

import com.github.damontecres.stashapp.ui.theme.LocalAppDesignTokens
import com.github.damontecres.stashapp.ui.theme.TABULAR_NUMS
import com.github.damontecres.stashapp.ui.tryRequestFocus
import com.github.damontecres.stashapp.util.ActorReleaseGroup
import com.github.damontecres.stashapp.util.DiscoverArtistsMode
import com.github.damontecres.stashapp.util.DiscoverEngine
import com.github.damontecres.stashapp.util.DiscoverForYouSubTab
import com.github.damontecres.stashapp.util.DiscoverGenderFilter
import com.github.damontecres.stashapp.util.DiscoverLatestSubTab
import com.github.damontecres.stashapp.util.DiscoverFavouritesStore
import com.github.damontecres.stashapp.util.DiscoverLibraryFilter
import com.github.damontecres.stashapp.util.DiscoverOverviewCache
import com.github.damontecres.stashapp.util.DiscoverOverviewLoader
import com.github.damontecres.stashapp.util.DiscoverOverviewPipeline
import com.github.damontecres.stashapp.util.DiscoverOverviewPrefsStore
import com.github.damontecres.stashapp.util.DiscoverPerformerRef
import com.github.damontecres.stashapp.util.DiscoverPerformerSubTab
import com.github.damontecres.stashapp.util.DiscoverScene
import com.github.damontecres.stashapp.util.DiscoverStudioOption
import com.github.damontecres.stashapp.util.DiscoverStudiosMode
import com.github.damontecres.stashapp.util.DiscoverTab
import com.github.damontecres.stashapp.util.DiscoverUtils
import com.github.damontecres.stashapp.util.PRIMARY_DISCOVER_TABS
import com.github.damontecres.stashapp.util.PerformerReleasesResult
import com.github.damontecres.stashapp.util.PerformerStashLink
import com.github.damontecres.stashapp.util.StashBoxConfig
import com.github.damontecres.stashapp.util.StashServer
import com.github.damontecres.stashapp.util.StudioReleasesResult
import com.github.damontecres.stashapp.util.StudioStashLink
import com.github.damontecres.stashapp.util.WhisparrClient
import com.github.damontecres.stashapp.util.WhisparrConfig
import com.github.damontecres.stashapp.util.WhisparrPreferences
import com.github.damontecres.stashapp.util.WhisparrSceneStatus
import com.github.damontecres.stashapp.util.WhisparrStatusCache
import com.github.damontecres.stashapp.util.discoverPrimaryTabLabel
import com.github.damontecres.stashapp.util.normalizeDiscoverTab
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import java.time.LocalDate

private enum class LatestSortOrder(
    val label: String,
) {
    DATE_DESC("Date ↓"),
    DATE_ASC("Date ↑"),
    TITLE_ASC("Title A–Z"),
}

@Composable
fun DiscoverHub(
    server: StashServer,
    boxes: List<StashBoxConfig>,
    onOpenLocalScene: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val engine = remember(server) { DiscoverEngine(server) }
    val loader = remember(engine) { DiscoverOverviewLoader(engine) }
    val whisparrClient =
        remember(engine) { WhisparrClient { endpoint, scenes -> engine.getLocalOwnedSceneMapForScenes(endpoint, scenes) } }
    val restoredSession = remember(server.url) { DiscoverBreadcrumbStore.getHubSession(server.url) }

    var prefs by remember(server) { mutableStateOf(DiscoverOverviewPrefsStore.load(context)) }
    var activeTab by remember(server) {
        mutableStateOf(normalizeDiscoverTab(restoredSession?.activeTab ?: prefs.lastTab))
    }
    var forYouSubTab by remember(server) {
        mutableStateOf(
            restoredSession?.forYouSubTab
                ?: when (prefs.lastTab) {
                    DiscoverTab.FOLLOWING -> DiscoverForYouSubTab.FOLLOWING
                    DiscoverTab.LATEST -> DiscoverForYouSubTab.LATEST
                    DiscoverTab.TRENDING -> DiscoverForYouSubTab.TRENDING
                    else -> DiscoverForYouSubTab.OVERVIEW
                },
        )
    }
    var latestSubTab by remember { mutableStateOf(DiscoverLatestSubTab.LATEST) }
    var performerSubTab by remember { mutableStateOf(DiscoverPerformerSubTab.LOCAL) }
    var artistsMode by remember(server) {
        mutableStateOf(restoredSession?.artistsMode ?: DiscoverArtistsMode.DIRECTORY)
    }
    var studiosMode by remember(server) {
        mutableStateOf(restoredSession?.studiosMode ?: DiscoverStudiosMode.DIRECTORY)
    }
    var showBoxPicker by remember { mutableStateOf(false) }

    var selectedBoxIndex by remember(boxes, server.url) {
        val preferred = prefs.preferredBoxEndpoint.trimEnd('/')
        val idx =
            restoredSession?.selectedBoxIndex?.takeIf { it in boxes.indices }
                ?: if (preferred.isNotBlank()) {
                    boxes.indexOfFirst { it.endpoint.trimEnd('/').equals(preferred, ignoreCase = true) }
                } else {
                    -1
                }
        mutableIntStateOf(if (idx >= 0) idx else 0)
    }
    val activeBox = boxes.getOrNull(selectedBoxIndex) ?: boxes.firstOrNull()

    var performerReleases by remember { mutableStateOf<PerformerReleasesResult?>(null) }
    var trendingScenes by remember { mutableStateOf<List<DiscoverScene>?>(null) }
    var studioReleases by remember { mutableStateOf<StudioReleasesResult?>(null) }
    var trendingPerformers by remember { mutableStateOf<List<com.github.damontecres.stashapp.util.DiscoverTrendingPerformer>?>(null) }

    var loadingPerf by remember { mutableStateOf(false) }
    var loadingTrendScenes by remember { mutableStateOf(false) }
    var loadingStudios by remember { mutableStateOf(false) }
    var loadingTrendPerf by remember { mutableStateOf(false) }

    var errorPerf by remember { mutableStateOf<String?>(null) }
    var errorTrendScenes by remember { mutableStateOf<String?>(null) }
    var errorStudios by remember { mutableStateOf<String?>(null) }
    var errorTrendPerf by remember { mutableStateOf<String?>(null) }

    var loadGeneration by remember { mutableIntStateOf(0) }
    var reloadNonce by remember { mutableIntStateOf(0) }

    var selectMode by remember { mutableStateOf(false) }
    var selectedScenes by remember { mutableStateOf<Map<String, DiscoverScene>>(emptyMap()) }
    var sentSceneIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    var whisparrConfig by remember { mutableStateOf<WhisparrConfig?>(null) }
    val whisparrStatusVersion by WhisparrStatusCache.version.collectAsState()
    val whisparrStatusMap =
        remember(whisparrConfig, whisparrStatusVersion) {
            WhisparrStatusCache.peek(whisparrConfig)
        }
    var activeSceneDetail by remember { mutableStateOf<DiscoverScene?>(null) }
    var activeCatalogStack by remember(server.url) {
        mutableStateOf(restoredSession?.activeCatalogStack.orEmpty())
    }
    var showBatchConfirm by remember { mutableStateOf(false) }
    var showDiscoverSettings by remember { mutableStateOf(false) }
    var showWhisparrSettings by remember { mutableStateOf(false) }
    // Sub-menu for "Re-download" (delete file & re-download / search again) opened from the scene dialog.
    var sourceMenu by remember { mutableStateOf<DialogParams?>(null) }

    val initialTabFocus = remember { FocusRequester() }

    val syncHubSession =
        rememberUpdatedState {
            DiscoverBreadcrumbStore.updateHubSession(server.url) { session ->
                session.copy(
                    boxes = boxes,
                    activeTab = activeTab,
                    forYouSubTab = forYouSubTab,
                    artistsMode = artistsMode,
                    studiosMode = studiosMode,
                    selectedBoxIndex = selectedBoxIndex,
                    activeCatalogStack = activeCatalogStack,
                )
            }
        }
    DisposableEffect(server.url) {
        onDispose { syncHubSession.value() }
    }

    LaunchedEffect(activeTab, forYouSubTab, artistsMode, studiosMode, selectedBoxIndex, activeCatalogStack) {
        syncHubSession.value()
    }

    LaunchedEffect(server) {
        whisparrConfig = WhisparrPreferences.resolveConfig(context, server)
        val hasSavedGridFocus =
            activeBox != null &&
                (
                    DiscoverBreadcrumbStore.getBrowserSnapshot("hub:${server.url}:scenes:${activeBox.endpoint}")?.focusedSceneId != null ||
                        DiscoverBreadcrumbStore.getPerformerDirectorySnapshot("hub:${server.url}:artists:${activeBox.endpoint}")?.focusedItemId != null ||
                        DiscoverBreadcrumbStore.getStudioDirectorySnapshot("hub:${server.url}:studios:${activeBox.endpoint}")?.focusedItemId != null
                )
        if (restoredSession?.activeCatalogStack.isNullOrEmpty() && !hasSavedGridFocus) {
            initialTabFocus.tryRequestFocus()
        }
    }

    LaunchedEffect(whisparrConfig, reloadNonce) {
        val cfg = whisparrConfig ?: return@LaunchedEffect
        WhisparrStatusCache.getOrFetch(cfg, whisparrClient, forceRefresh = reloadNonce > 0)
    }

    val todayIso = remember { LocalDate.now().toString() }

    val coStarsAll =
        remember(performerReleases) {
            val res = performerReleases ?: return@remember emptyList()
            DiscoverOverviewPipeline.buildCoStars(
                actorsWithNew = res.actorsWithNew,
                linkedStashIds = res.linkedStashIds,
                perSourceCap = 0,
                maxCount = 96,
            )
        }
    val coStarsOverview =
        remember(performerReleases) {
            val res = performerReleases ?: return@remember emptyList()
            DiscoverOverviewPipeline.buildCoStars(
                actorsWithNew = res.actorsWithNew,
                linkedStashIds = res.linkedStashIds,
                perSourceCap = 2,
                maxCount = 24,
            )
        }

    fun saveOverviewPrefs(updated: com.github.damontecres.stashapp.util.DiscoverOverviewPrefs) {
        prefs = updated
        DiscoverOverviewPrefsStore.save(context, updated)
    }

    fun selectTab(tab: DiscoverTab) {
        val normalized = normalizeDiscoverTab(tab)
        if (activeTab != normalized) {
            selectMode = false
            selectedScenes = emptyMap()
            activeTab = normalized
            saveOverviewPrefs(prefs.copy(lastTab = normalized))
        }
    }

    fun openPerformerCatalog(
        name: String,
        stashId: String,
        endpoint: String,
    ) {
        val box =
            boxes.firstOrNull {
                it.endpoint.trimEnd('/').equals(endpoint.trimEnd('/'), ignoreCase = true)
            } ?: activeBox
        val link =
            DiscoverUtils.buildPerformerStashLink(
                box = box,
                endpoint = endpoint,
                performer = DiscoverPerformerRef(stashId = stashId, name = name),
            )
        activeCatalogStack =
            DiscoverBreadcrumbStore.pushBreadcrumb(
                emptyList(),
                StashBoxCatalogTarget.Performer(name, listOf(link)),
            )
    }

    fun openStudioCatalog(
        studio: DiscoverStudioOption,
        endpoint: String,
    ) {
        val box =
            boxes.firstOrNull {
                it.endpoint.trimEnd('/').equals(endpoint.trimEnd('/'), ignoreCase = true)
            } ?: activeBox
        val link = DiscoverUtils.buildStudioStashLink(box = box, endpoint = endpoint, studio = studio)
        activeCatalogStack =
            DiscoverBreadcrumbStore.pushBreadcrumb(
                emptyList(),
                StashBoxCatalogTarget.Studio(studio.name, listOf(link)),
            )
    }

    /** Select every visible scene that can be sent (not in library, not already in Whisparr / sent). */
    fun selectAllEligible(visible: List<DiscoverScene>) {
        val eligible =
            visible.filter { s ->
                s.localSceneId == null &&
                    !WhisparrStatusCache.statusFor(whisparrStatusMap, s.id).isInWhisparr &&
                    s.id !in sentSceneIds
            }
        selectMode = true
        selectedScenes = selectedScenes + eligible.associateBy { it.id }
        Toast
            .makeText(context, context.getString(R.string.discover_selected_all_toast, eligible.size), Toast.LENGTH_SHORT)
            .show()
    }

    fun handleSceneClick(scene: DiscoverScene) {
        if (selectMode) {
            val wStatus = WhisparrStatusCache.statusFor(whisparrStatusMap, scene.id)
            if (scene.localSceneId != null) {
                Toast.makeText(context, R.string.discover_in_library, Toast.LENGTH_SHORT).show()
            } else if (wStatus.isInWhisparr || scene.id in sentSceneIds) {
                Toast.makeText(context, R.string.discover_already_in_whisparr, Toast.LENGTH_SHORT).show()
            } else {
                selectedScenes =
                    if (scene.id in selectedScenes) {
                        selectedScenes - scene.id
                    } else {
                        selectedScenes + (scene.id to scene)
                    }
            }
        } else if (scene.localSceneId != null) {
            onOpenLocalScene(scene.localSceneId)
        } else {
            activeSceneDetail = scene
        }
    }

    LaunchedEffect(activeBox?.endpoint, prefs.lookbackDays, prefs.capPerActor, prefs.capPerStudio, prefs.genderFilter, reloadNonce) {
        val box = activeBox ?: return@LaunchedEffect
        val key =
            DiscoverOverviewCache.cacheKey(
                serverUrl = server.url,
                endpoint = box.endpoint,
                lookbackDays = prefs.lookbackDays,
                genderFilter = prefs.genderFilter,
            )
        val cached = DiscoverOverviewCache.get(key)
        if (cached != null && cached.performerReleases != null && cached.trendingScenes != null && cached.studioReleases != null) {
            performerReleases = cached.performerReleases
            trendingScenes = cached.trendingScenes
            studioReleases = cached.studioReleases
            trendingPerformers = cached.trendingPerformers
            loadingPerf = false
            loadingTrendScenes = false
            loadingStudios = false
            loadingTrendPerf = false
            errorPerf = null
            errorTrendScenes = null
            errorStudios = null
            errorTrendPerf = null
            // The cache can be up to 15 minutes old; re-check Stash so deleted scenes don't still show "In Stash"
            val cachedTrend = cached.trendingScenes
            if (cachedTrend.isNotEmpty()) {
                val owned =
                    runCatching {
                        engine.getLocalOwnedSceneMapForScenes(box.endpoint, cachedTrend)
                    }.getOrNull()
                if (owned != null) {
                    trendingScenes = cachedTrend.map { it.copy(localSceneId = owned[it.id]) }
                }
            }
            return@LaunchedEffect
        }

        val gen = ++loadGeneration
        performerReleases = null
        trendingScenes = null
        studioReleases = null
        trendingPerformers = null
        loadingPerf = true
        loadingTrendScenes = true
        loadingStudios = true
        loadingTrendPerf = true
        errorPerf = null
        errorTrendScenes = null
        errorStudios = null
        errorTrendPerf = null

        val perfJob =
            async {
                runCatching { loader.loadPerformerReleases(box, prefs) }
                    .onSuccess { res ->
                        if (gen == loadGeneration) {
                            performerReleases = res
                            loadingPerf = false
                        }
                    }.onFailure { err ->
                        if (gen == loadGeneration) {
                            errorPerf = err.localizedMessage ?: "Failed loading performer releases"
                            loadingPerf = false
                        }
                    }
            }
        val trendJob =
            async {
                runCatching { loader.loadTrendingScenes(box) }
                    .onSuccess { res ->
                        if (gen == loadGeneration) {
                            trendingScenes = res
                            loadingTrendScenes = false
                        }
                    }.onFailure { err ->
                        if (gen == loadGeneration) {
                            errorTrendScenes = err.localizedMessage ?: "Failed loading trending scenes"
                            loadingTrendScenes = false
                        }
                    }
            }
        val studioJob =
            async {
                runCatching { loader.loadStudioReleases(box, prefs) }
                    .onSuccess { res ->
                        if (gen == loadGeneration) {
                            studioReleases = res
                            loadingStudios = false
                        }
                    }.onFailure { err ->
                        if (gen == loadGeneration) {
                            errorStudios = err.localizedMessage ?: "Failed loading studio releases"
                            loadingStudios = false
                        }
                    }
            }
        val trendPerfJob =
            async {
                runCatching { loader.loadTrendingPerformers(box, prefs) }
                    .onSuccess { res ->
                        if (gen == loadGeneration) {
                            trendingPerformers = res
                            loadingTrendPerf = false
                        }
                    }.onFailure { err ->
                        if (gen == loadGeneration) {
                            errorTrendPerf = err.localizedMessage ?: "Failed loading trending performers"
                            loadingTrendPerf = false
                        }
                    }
            }

        perfJob.await()
        trendJob.await()
        studioJob.await()
        trendPerfJob.await()

        if (gen == loadGeneration && performerReleases != null) {
            val pr = performerReleases!!
            val coStars =
                DiscoverOverviewPipeline.buildCoStars(
                    actorsWithNew = pr.actorsWithNew,
                    linkedStashIds = pr.linkedStashIds,
                    perSourceCap = 0,
                    maxCount = 96,
                )
            DiscoverOverviewCache.put(
                key,
                com.github.damontecres.stashapp.util.DiscoverOverviewSnapshot(
                    endpoint = box.endpoint,
                    boxName = box.name,
                    lookbackDays = prefs.lookbackDays,
                    fetchedAtMs = System.currentTimeMillis(),
                    performerReleases = pr,
                    trendingScenes = trendingScenes,
                    studioReleases = studioReleases,
                    trendingPerformers = trendingPerformers,
                    coStars = coStars,
                ),
            )
        }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier,
    ) {
        // Unified flat header: 4 primary tabs + single box switcher + meta + Settings + Refresh
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                contentPadding = PaddingValues(vertical = 2.dp),
                modifier = Modifier.weight(1f),
            ) {
                itemsIndexed(PRIMARY_DISCOVER_TABS, key = { _, tab -> "tab:${tab.name}" }) { index, tab ->
                    FilterChipButton(
                        label = discoverPrimaryTabLabel(tab),
                        selected = activeTab == tab,
                        onClick = { selectTab(tab) },
                        modifier = if (index == 0) Modifier.focusRequester(initialTabFocus) else Modifier,
                    )
                }
            }

            if (boxes.size > 1 && activeBox != null) {
                FilterChipButton(
                    label = "${activeBox.name} ▾",
                    selected = false,
                    onClick = { showBoxPicker = true },
                )
            }

            performerReleases?.let { pr ->
                val newTotal = pr.allLatest.size + pr.allUpcoming.size
                Text(
                    text = "$newTotal new · ${pr.linkedCount} perf · ${prefs.lookbackDays}d",
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = TABULAR_NUMS),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }

            Button(
                onClick = { showDiscoverSettings = true },
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = stringResource(R.string.discover_settings_title),
                    modifier = Modifier.size(16.dp),
                )
            }

            if (activeTab == DiscoverTab.OVERVIEW ||
                (activeTab == DiscoverTab.PERFORMERS && artistsMode != DiscoverArtistsMode.DIRECTORY) ||
                (activeTab == DiscoverTab.STUDIOS && studiosMode != DiscoverStudiosMode.DIRECTORY)
            ) {
                Button(
                    onClick = {
                        activeBox?.let { DiscoverOverviewCache.invalidate(it.endpoint) }
                        reloadNonce++
                    },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = stringResource(R.string.refresh),
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }

        // Body content per selected primary tab
        Box(
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxWidth(),
        ) {
            val box = activeBox
            if (box == null) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Text(
                        text = stringResource(R.string.discover_no_boxes),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                when (activeTab) {
                    DiscoverTab.OVERVIEW -> {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                contentPadding = PaddingValues(vertical = 2.dp),
                            ) {
                                itemsIndexed(DiscoverForYouSubTab.entries, key = { _, sub -> "fy:${sub.name}" }) { _, sub ->
                                    FilterChipButton(
                                        label = sub.label,
                                        selected = forYouSubTab == sub,
                                        onClick = { forYouSubTab = sub },
                                    )
                                }
                            }
                            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                when (forYouSubTab) {
                                    DiscoverForYouSubTab.OVERVIEW -> {
                                        OverviewTabContent(
                                            box = box,
                                            lookbackDays = prefs.lookbackDays,
                                            todayIso = todayIso,
                                            performerReleases = performerReleases,
                                            trendingScenes = trendingScenes,
                                            studioReleases = studioReleases,
                                            trendingPerformers = trendingPerformers,
                                            coStarsOverview = coStarsOverview,
                                            loadingPerf = loadingPerf,
                                            loadingTrendScenes = loadingTrendScenes,
                                            loadingStudios = loadingStudios,
                                            loadingTrendPerf = loadingTrendPerf,
                                            errorPerf = errorPerf,
                                            errorTrendScenes = errorTrendScenes,
                                            errorStudios = errorStudios,
                                            errorTrendPerf = errorTrendPerf,
                                            sentSceneIds = sentSceneIds,
                                            whisparrStatusMap = whisparrStatusMap,
                                            onSceneClick = ::handleSceneClick,
                                            onPerformerClick = { name, stashId -> openPerformerCatalog(name, stashId, box.endpoint) },
                                            onSeeAllActors = {
                                                artistsMode = DiscoverArtistsMode.LOCAL
                                                performerSubTab = DiscoverPerformerSubTab.LOCAL
                                                selectTab(DiscoverTab.PERFORMERS)
                                            },
                                            onSeeAllLatest = { forYouSubTab = DiscoverForYouSubTab.LATEST },
                                            onSeeAllTrending = { forYouSubTab = DiscoverForYouSubTab.TRENDING },
                                            onSeeAllUpcoming = { forYouSubTab = DiscoverForYouSubTab.UPCOMING },
                                            onSeeAllStudios = {
                                                studiosMode = DiscoverStudiosMode.FAVORITES
                                                selectTab(DiscoverTab.STUDIOS)
                                            },
                                            onSeeAllPerformers = {
                                                artistsMode = DiscoverArtistsMode.CO_STARS
                                                performerSubTab = DiscoverPerformerSubTab.CO_STARS
                                                selectTab(DiscoverTab.PERFORMERS)
                                            },
                                            onRetry = {
                                                DiscoverOverviewCache.invalidate(box.endpoint)
                                                reloadNonce++
                                            },
                                        )
                                    }

                                    DiscoverForYouSubTab.FOLLOWING -> {
                                        FollowingTabContent(
                                            box = box,
                                            todayIso = todayIso,
                                            performerReleases = performerReleases,
                                            loading = loadingPerf,
                                            errorMessage = errorPerf,
                                            sentSceneIds = sentSceneIds,
                                            whisparrStatusMap = whisparrStatusMap,
                                            onSceneClick = ::handleSceneClick,
                                            onOpenPerformer = { name, stashId -> openPerformerCatalog(name, stashId, box.endpoint) },
                                            onRetry = {
                                                DiscoverOverviewCache.invalidate(box.endpoint)
                                                reloadNonce++
                                            },
                                        )
                                    }

                                    DiscoverForYouSubTab.LATEST,
                                    DiscoverForYouSubTab.UPCOMING,
                                    -> {
                                        val effectiveLatestSubTab =
                                            if (forYouSubTab == DiscoverForYouSubTab.UPCOMING) {
                                                DiscoverLatestSubTab.UPCOMING
                                            } else {
                                                DiscoverLatestSubTab.LATEST
                                            }
                                        LatestTabContent(
                                            todayIso = todayIso,
                                            subTab = effectiveLatestSubTab,
                                            onSubTabChange = { newSub ->
                                                latestSubTab = newSub
                                                forYouSubTab =
                                                    if (newSub == DiscoverLatestSubTab.UPCOMING) {
                                                        DiscoverForYouSubTab.UPCOMING
                                                    } else {
                                                        DiscoverForYouSubTab.LATEST
                                                    }
                                            },
                                            performerReleases = performerReleases,
                                            loading = loadingPerf,
                                            errorMessage = errorPerf,
                                            selectMode = selectMode,
                                            selectedScenes = selectedScenes,
                                            sentSceneIds = sentSceneIds,
                                            whisparrStatusMap = whisparrStatusMap,
                                            whisparrConfig = whisparrConfig,
                                            onToggleSelectMode = {
                                                selectMode = !selectMode
                                                if (!selectMode) selectedScenes = emptyMap()
                                            },
                                            onSendSelected = {
                                                if (whisparrConfig == null) showWhisparrSettings = true else showBatchConfirm = true
                                            },
                                            onClearSelected = { selectedScenes = emptyMap() },
                                            onSelectAll = ::selectAllEligible,
                                            onSceneClick = ::handleSceneClick,
                                            onRetry = {
                                                DiscoverOverviewCache.invalidate(box.endpoint)
                                                reloadNonce++
                                            },
                                        )
                                    }

                                    DiscoverForYouSubTab.TRENDING -> {
                                        TrendingTabContent(
                                            trendingScenes = trendingScenes,
                                            loading = loadingTrendScenes,
                                            errorMessage = errorTrendScenes,
                                            selectMode = selectMode,
                                            selectedScenes = selectedScenes,
                                            sentSceneIds = sentSceneIds,
                                            whisparrStatusMap = whisparrStatusMap,
                                            whisparrConfigured = whisparrConfig != null,
                                            onToggleSelectMode = {
                                                selectMode = !selectMode
                                                if (!selectMode) selectedScenes = emptyMap()
                                            },
                                            onSendSelected = {
                                                if (whisparrConfig == null) showWhisparrSettings = true else showBatchConfirm = true
                                            },
                                            onClearSelected = { selectedScenes = emptyMap() },
                                            onSelectAll = ::selectAllEligible,
                                            onSceneClick = ::handleSceneClick,
                                            onRetry = {
                                                DiscoverOverviewCache.invalidate(box.endpoint)
                                                reloadNonce++
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    DiscoverTab.PERFORMERS -> {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                contentPadding = PaddingValues(vertical = 2.dp),
                            ) {
                                itemsIndexed(DiscoverArtistsMode.entries, key = { _, m -> "artmode:${m.name}" }) { _, mode ->
                                    FilterChipButton(
                                        label = mode.label,
                                        selected = artistsMode == mode,
                                        onClick = {
                                            artistsMode = mode
                                            performerSubTab =
                                                when (mode) {
                                                    DiscoverArtistsMode.LOCAL -> DiscoverPerformerSubTab.LOCAL
                                                    DiscoverArtistsMode.CO_STARS -> DiscoverPerformerSubTab.CO_STARS
                                                    DiscoverArtistsMode.TRENDING -> DiscoverPerformerSubTab.TRENDING
                                                    DiscoverArtistsMode.DIRECTORY -> performerSubTab
                                                }
                                        },
                                    )
                                }
                            }
                            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                if (artistsMode == DiscoverArtistsMode.DIRECTORY) {
                                    StashBoxPerformerDirectoryGrid(
                                        server = server,
                                        box = box,
                                        studioId = null,
                                        performedWithId = null,
                                        stateKey = "hub:${server.url}:artists:${box.endpoint}",
                                        searchButtonLabel = stringResource(R.string.discover_search_artists),
                                        emptyMessage = stringResource(R.string.discover_no_artists_found),
                                        onOpenPerformer = { perf -> openPerformerCatalog(perf.name, perf.stashId, box.endpoint) },
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                } else {
                                    PerformersTabContent(
                                        box = box,
                                        subTab = performerSubTab,
                                        onSubTabChange = { performerSubTab = it },
                                        performerReleases = performerReleases,
                                        coStarsAll = coStarsAll,
                                        trendingPerformers = trendingPerformers,
                                        loadingPerf = loadingPerf,
                                        loadingTrendPerf = loadingTrendPerf,
                                        errorPerf = errorPerf,
                                        errorTrendPerf = errorTrendPerf,
                                        onOpenPerformer = { name, stashId -> openPerformerCatalog(name, stashId, box.endpoint) },
                                        onRetry = {
                                            DiscoverOverviewCache.invalidate(box.endpoint)
                                            reloadNonce++
                                        },
                                        showSubTabs = false,
                                        genderFilter = prefs.genderFilter,
                                        onGenderFilterChange = { g ->
                                            if (g != prefs.genderFilter) {
                                                // Cache key includes gender, so this triggers a (cached when possible) reload
                                                // of trending; local "My performers" filters instantly client-side.
                                                saveOverviewPrefs(prefs.copy(genderFilter = g))
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }

                    DiscoverTab.STUDIOS -> {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                contentPadding = PaddingValues(vertical = 2.dp),
                            ) {
                                itemsIndexed(DiscoverStudiosMode.entries, key = { _, m -> "stmode:${m.name}" }) { _, mode ->
                                    FilterChipButton(
                                        label = mode.label,
                                        selected = studiosMode == mode,
                                        onClick = { studiosMode = mode },
                                    )
                                }
                            }
                            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                if (studiosMode == DiscoverStudiosMode.DIRECTORY) {
                                    StashDbStudiosDirectory(
                                        server = server,
                                        box = box,
                                        stateKey = "hub:${server.url}:studios:${box.endpoint}",
                                        onOpenStudio = { opt -> openStudioCatalog(opt, box.endpoint) },
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                } else {
                                    StudiosTabContent(
                                        box = box,
                                        studioReleases = studioReleases,
                                        loading = loadingStudios,
                                        errorMessage = errorStudios,
                                        selectMode = selectMode,
                                        selectedScenes = selectedScenes,
                                        sentSceneIds = sentSceneIds,
                                        whisparrStatusMap = whisparrStatusMap,
                                        onToggleSelectMode = {
                                            selectMode = !selectMode
                                            if (!selectMode) selectedScenes = emptyMap()
                                        },
                                        onSendSelected = {
                                            if (whisparrConfig == null) showWhisparrSettings = true else showBatchConfirm = true
                                        },
                                        onClearSelected = { selectedScenes = emptyMap() },
                                        onSelectAll = ::selectAllEligible,
                                        onSceneClick = ::handleSceneClick,
                                        onOpenStudio = { opt -> openStudioCatalog(opt, box.endpoint) },
                                        onRetry = {
                                            DiscoverOverviewCache.invalidate(box.endpoint)
                                            reloadNonce++
                                        },
                                    )
                                }
                            }
                        }
                    }

                    DiscoverTab.FOLLOWING,
                    DiscoverTab.LATEST,
                    DiscoverTab.TRENDING,
                    DiscoverTab.STASHDB,
                    DiscoverTab.SEARCH,
                    -> {
                        key(box.endpoint) {
                            StashBoxSceneBrowser(
                                server = server,
                                boxes = boxes,
                                initialBoxEndpoint = box.endpoint,
                                stateKey = "hub:${server.url}:scenes:${box.endpoint}",
                                showBoxSwitcher = false,
                                onOpenLocalScene = { localId ->
                                    syncHubSession.value()
                                    onOpenLocalScene(localId)
                                },
                                onOpenPerformer = { perf, ep ->
                                    openPerformerCatalog(perf.name, perf.stashId, ep)
                                },
                                onOpenStudio = { st, ep ->
                                    openStudioCatalog(st, ep)
                                },
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                }
            }
        }
    }

    if (showBoxPicker && boxes.size > 1) {
        DialogPopup(
            showDialog = true,
            title = "Select source",
            dialogItems =
                boxes.mapIndexed { idx, box ->
                    DialogItem(
                        headlineContent = { Text(box.name) },
                        trailingContent =
                            if (idx == selectedBoxIndex) {
                                { Icon(Icons.Default.Check, contentDescription = null) }
                            } else {
                                null
                            },
                        onClick = {
                            if (idx != selectedBoxIndex) {
                                selectedBoxIndex = idx
                                selectedScenes = emptyMap()
                                saveOverviewPrefs(prefs.copy(preferredBoxEndpoint = box.endpoint))
                            }
                        },
                    )
                },
            onDismissRequest = { showBoxPicker = false },
            waitToLoad = false,
        )
    }

    activeSceneDetail?.let { detailScene ->
        val boxName =
            boxes.firstOrNull {
                it.endpoint.trimEnd('/').equals(detailScene.endpoint.trimEnd('/'), ignoreCase = true)
            }?.name ?: activeBox?.name ?: DiscoverUtils.hostDisplayName(detailScene.endpoint)
        DiscoverSceneDetailDialog(
            scene = detailScene,
            boxName = boxName,
            whisparrConfig = whisparrConfig,
            whisparrClient = whisparrClient,
            initialWhisparrStatus = WhisparrStatusCache.statusFor(whisparrStatusMap, detailScene.id),
            isSelected = detailScene.id in selectedScenes,
            isSent = detailScene.id in sentSceneIds,
            onOpenLocalScene = { localId ->
                activeSceneDetail = null
                onOpenLocalScene(localId)
            },
            onOpenPerformer = { perf ->
                activeSceneDetail = null
                openPerformerCatalog(perf.name, perf.stashId, detailScene.endpoint)
            },
            onOpenStudio = { studio ->
                activeSceneDetail = null
                openStudioCatalog(studio, detailScene.endpoint)
            },
            onToggleSelect = {
                selectedScenes =
                    if (detailScene.id in selectedScenes) {
                        selectedScenes - detailScene.id
                    } else {
                        selectedScenes + (detailScene.id to detailScene)
                    }
            },
            onSent = {
                sentSceneIds = sentSceneIds + detailScene.id
                selectedScenes = selectedScenes - detailScene.id
            },
            onOpenWhisparrSettings = {
                activeSceneDetail = null
                showWhisparrSettings = true
            },
            onRedownloadLocalScene = { localId, sceneTitle ->
                // Re-use the shared re-download menu; close this dialog first so only one dialog
                // window holds D-pad focus at a time.
                activeSceneDetail = null
                triggerRedownloadSceneFromWhisparr(
                    context = context,
                    server = server,
                    scope = scope,
                    sceneId = localId,
                    sceneTitle = sceneTitle,
                    showDialog = { sourceMenu = it },
                )
            },
            onDismissRequest = { activeSceneDetail = null },
        )
    }

    if (activeCatalogStack.isNotEmpty()) {
        StashBoxCatalogDialog(
            server = server,
            initialTarget = activeCatalogStack.first().target,
            initialStack = activeCatalogStack,
            preloadedBoxes = boxes,
            onStackChanged = { updatedStack ->
                activeCatalogStack = updatedStack
            },
            onOpenLocalScene = { localId ->
                syncHubSession.value()
                onOpenLocalScene(localId)
            },
            onDismissRequest = { activeCatalogStack = emptyList() },
        )
    }

    if (showBatchConfirm && whisparrConfig != null) {
        WhisparrBatchConfirmDialog(
            config = whisparrConfig!!,
            client = whisparrClient,
            scenes = selectedScenes.values.toList(),
            onComplete = { succeededIds ->
                WhisparrStatusCache.markStatuses(whisparrConfig, succeededIds, WhisparrSceneStatus.MONITORED)
                sentSceneIds = sentSceneIds + succeededIds
                selectedScenes = selectedScenes - succeededIds
                showBatchConfirm = false
            },
            onDismissRequest = { showBatchConfirm = false },
            onQueued = { queuedIds ->
                selectedScenes = selectedScenes - queuedIds
                showBatchConfirm = false
            },
        )
    }

    if (showWhisparrSettings) {
        WhisparrSettingsDialog(
            server = server,
            initialConfig = whisparrConfig,
            client = whisparrClient,
            onConfigUpdated = { updated -> whisparrConfig = updated },
            onDismissRequest = { showWhisparrSettings = false },
        )
    }

    sourceMenu?.let { params ->
        DialogPopup(
            showDialog = true,
            title = params.title,
            dialogItems = params.items,
            onDismissRequest = { sourceMenu = null },
            dismissOnClick = true,
            waitToLoad = true,
        )
    }

    if (showDiscoverSettings) {
        DiscoverSettingsDialog(
            prefs = prefs,
            onApply = { updated ->
                val needReload =
                    updated.lookbackDays != prefs.lookbackDays ||
                        updated.capPerActor != prefs.capPerActor ||
                        updated.genderFilter != prefs.genderFilter
                saveOverviewPrefs(updated)
                showDiscoverSettings = false
                if (needReload) {
                    activeBox?.let { DiscoverOverviewCache.invalidate(it.endpoint) }
                    reloadNonce++
                }
            },
            onOpenWhisparrSettings = {
                showDiscoverSettings = false
                showWhisparrSettings = true
            },
            onDismissRequest = { showDiscoverSettings = false },
        )
    }
}

@Composable
private fun OverviewTabContent(
    box: StashBoxConfig,
    lookbackDays: Int,
    todayIso: String,
    performerReleases: PerformerReleasesResult?,
    trendingScenes: List<DiscoverScene>?,
    studioReleases: StudioReleasesResult?,
    trendingPerformers: List<com.github.damontecres.stashapp.util.DiscoverTrendingPerformer>?,
    coStarsOverview: List<com.github.damontecres.stashapp.util.CoStarPerformer>,
    loadingPerf: Boolean,
    loadingTrendScenes: Boolean,
    loadingStudios: Boolean,
    loadingTrendPerf: Boolean,
    errorPerf: String?,
    errorTrendScenes: String?,
    errorStudios: String?,
    errorTrendPerf: String?,
    sentSceneIds: Set<String>,
    whisparrStatusMap: Map<String, WhisparrSceneStatus>,
    onSceneClick: (DiscoverScene) -> Unit,
    onPerformerClick: (String, String) -> Unit,
    onSeeAllActors: () -> Unit,
    onSeeAllLatest: () -> Unit,
    onSeeAllTrending: () -> Unit,
    onSeeAllUpcoming: () -> Unit,
    onSeeAllStudios: () -> Unit,
    onSeeAllPerformers: () -> Unit,
    onRetry: () -> Unit,
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    BackHandler(enabled = listState.firstVisibleItemIndex > 0) {
        scope.launch {
            listState.animateScrollToItem(0)
        }
    }
    LazyColumn(
        state = listState,
        verticalArrangement = Arrangement.spacedBy(18.dp),
        contentPadding = PaddingValues(bottom = 24.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        // 1. Performers with releases
        item(key = "sec_actors") {
            val groups = performerReleases?.actorsWithNew.orEmpty()
            val totalApp = groups.sumOf { it.scenes.size }
            DiscoverCarouselSection(
                title = stringResource(R.string.discover_sec_actors),
                subtitle =
                    if (performerReleases != null) {
                        "${groups.size} performers · $totalApp releases · ${lookbackDays}d"
                    } else {
                        null
                    },
                seeAllLabel = stringResource(R.string.discover_see_all),
                onSeeAll = onSeeAllActors,
                loading = loadingPerf && performerReleases == null,
                error = errorPerf,
                emptyMessage =
                    if (performerReleases != null && performerReleases.linkedCount == 0) {
                        "No local performers are linked to ${box.name} IDs yet"
                    } else {
                        "No new releases in the last $lookbackDays days"
                    },
                isEmpty = groups.isEmpty(),
                onRetry = onRetry,
            ) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(vertical = 2.dp),
                ) {
                    items(
                        items = groups.take(18),
                        key = { "ov_actor:${it.performer.stashId}" },
                    ) { grp ->
                        DiscoverPerformerCard(
                            name = grp.performer.name,
                            imageUrl = grp.performer.imageUrl,
                            badgeText = "${grp.scenes.size} new",
                            subtitle = grp.newestDate.ifBlank { null },
                            favorite = grp.performer.favorite,
                            onClick = { onPerformerClick(grp.performer.name, grp.performer.stashId) },
                            modifier = Modifier.width(142.dp),
                        )
                    }
                }
            }
        }

        // 2. Latest
        item(key = "sec_latest") {
            val latest = performerReleases?.cappedLatest.orEmpty()
            val totalUnowned = performerReleases?.allLatest?.size ?: 0
            DiscoverCarouselSection(
                title = stringResource(R.string.discover_sec_latest),
                subtitle = if (performerReleases != null) "$totalUnowned unowned" else null,
                seeAllLabel = stringResource(R.string.discover_see_all),
                onSeeAll = onSeeAllLatest,
                loading = loadingPerf && performerReleases == null,
                error = errorPerf,
                emptyMessage = "No unowned new releases in the last $lookbackDays days",
                isEmpty = latest.isEmpty(),
                onRetry = onRetry,
            ) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(vertical = 2.dp),
                ) {
                    items(
                        items = latest.take(18),
                        key = { "ov_latest:${it.id}" },
                    ) { scene ->
                        DiscoverSceneCard(
                            scene = scene,
                            selected = false,
                            sent = scene.id in sentSceneIds,
                            whisparrStatus = WhisparrStatusCache.statusFor(whisparrStatusMap, scene.id),
                            onClick = { onSceneClick(scene) },
                            modifier = Modifier.width(260.dp),
                        )
                    }
                }
            }
        }

        // 3. Trending
        item(key = "sec_trending") {
            val list = trendingScenes.orEmpty()
            DiscoverCarouselSection(
                title = stringResource(R.string.discover_sec_trending),
                subtitle = "${box.name} site-wide ranking",
                seeAllLabel = stringResource(R.string.discover_see_all),
                onSeeAll = onSeeAllTrending,
                loading = loadingTrendScenes && trendingScenes == null,
                error = errorTrendScenes,
                emptyMessage = "No trending scenes returned by ${box.name}",
                isEmpty = list.isEmpty(),
                onRetry = onRetry,
            ) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(vertical = 2.dp),
                ) {
                    items(
                        items = list.take(18),
                        key = { "ov_trend:${it.id}" },
                    ) { scene ->
                        DiscoverSceneCard(
                            scene = scene,
                            selected = false,
                            sent = scene.id in sentSceneIds,
                            whisparrStatus = WhisparrStatusCache.statusFor(whisparrStatusMap, scene.id),
                            onClick = { onSceneClick(scene) },
                            modifier = Modifier.width(260.dp),
                        )
                    }
                }
            }
        }

        // 4. Upcoming
        item(key = "sec_upcoming") {
            val upcoming = performerReleases?.cappedUpcoming.orEmpty()
            val totalUpcoming = performerReleases?.allUpcoming?.size ?: 0
            DiscoverCarouselSection(
                title = stringResource(R.string.discover_sec_upcoming),
                subtitle = if (performerReleases != null) "$totalUpcoming scenes" else null,
                seeAllLabel = stringResource(R.string.discover_see_all),
                onSeeAll = onSeeAllUpcoming,
                loading = loadingPerf && performerReleases == null,
                error = errorPerf,
                emptyMessage = "No upcoming releases scheduled",
                isEmpty = upcoming.isEmpty(),
                onRetry = onRetry,
            ) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(vertical = 2.dp),
                ) {
                    items(
                        items = upcoming.take(18),
                        key = { "ov_up:${it.id}" },
                    ) { scene ->
                        DiscoverSceneCard(
                            scene = scene,
                            selected = false,
                            sent = scene.id in sentSceneIds,
                            customBadge = DiscoverOverviewPipeline.upcomingBadgeLabel(scene.date, todayIso),
                            whisparrStatus = WhisparrStatusCache.statusFor(whisparrStatusMap, scene.id),
                            onClick = { onSceneClick(scene) },
                            modifier = Modifier.width(260.dp),
                        )
                    }
                }
            }
        }

        // 5. Studio releases
        item(key = "sec_studios") {
            val list = studioReleases?.cappedScenes.orEmpty()
            val favCount = studioReleases?.favoriteStudioCount ?: 0
            DiscoverCarouselSection(
                title = stringResource(R.string.discover_sec_studios),
                subtitle = if (studioReleases != null) "$favCount favorite studios" else null,
                seeAllLabel = stringResource(R.string.discover_see_all),
                onSeeAll = onSeeAllStudios,
                loading = loadingStudios && studioReleases == null,
                error = errorStudios,
                emptyMessage =
                    if (studioReleases != null && favCount == 0) {
                        "No favorite studios yet — favorite studios in Stash to see releases here"
                    } else {
                        "No new unowned releases from your favorite studios"
                    },
                isEmpty = list.isEmpty(),
                onRetry = onRetry,
            ) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(vertical = 2.dp),
                ) {
                    items(
                        items = list.take(18),
                        key = { "ov_studio:${it.id}" },
                    ) { scene ->
                        DiscoverSceneCard(
                            scene = scene,
                            selected = false,
                            sent = scene.id in sentSceneIds,
                            whisparrStatus = WhisparrStatusCache.statusFor(whisparrStatusMap, scene.id),
                            onClick = { onSceneClick(scene) },
                            modifier = Modifier.width(260.dp),
                        )
                    }
                }
            }
        }

        // 6. Discover performers (Co-stars + Trending performers)
        item(key = "sec_discover_perf") {
            val linkedIds = performerReleases?.linkedStashIds.orEmpty()
            val trendPerfs =
                remember(trendingPerformers, linkedIds) {
                    trendingPerformers.orEmpty().filter { it.stashId.lowercase() !in linkedIds }
                }
            val hasAny = coStarsOverview.isNotEmpty() || trendPerfs.isNotEmpty()
            DiscoverCarouselSection(
                title = stringResource(R.string.discover_sec_performers),
                subtitle = "Not in library",
                seeAllLabel = stringResource(R.string.discover_see_all),
                onSeeAll = onSeeAllPerformers,
                loading = (loadingPerf && performerReleases == null) || (loadingTrendPerf && trendingPerformers == null),
                error = if (!hasAny) (errorTrendPerf ?: errorPerf) else null,
                emptyMessage = "No co-starred or trending performers found",
                isEmpty = !hasAny,
                onRetry = onRetry,
            ) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(vertical = 2.dp),
                ) {
                    items(
                        items = coStarsOverview.take(12),
                        key = { "ov_costar:${it.stashId}" },
                    ) { cs ->
                        DiscoverPerformerCard(
                            name = cs.name,
                            imageUrl = cs.imageUrl,
                            badgeText = "Co-star",
                            badgeColor = Color(0xFF6D28D9),
                            subtitle = cs.subtitle,
                            onClick = { onPerformerClick(cs.name, cs.stashId) },
                            modifier = Modifier.width(142.dp),
                        )
                    }
                    items(
                        items = trendPerfs.take(12),
                        key = { "ov_tperf:${it.stashId}" },
                    ) { tp ->
                        DiscoverPerformerCard(
                            name = tp.name,
                            imageUrl = tp.imageUrl,
                            badgeText = "Trending",
                            badgeColor = Color(0xFF0F766E),
                            subtitle = if (tp.sceneCount > 0) "${tp.sceneCount} scenes" else null,
                            onClick = { onPerformerClick(tp.name, tp.stashId) },
                            modifier = Modifier.width(142.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DiscoverCarouselSection(
    title: String,
    subtitle: String?,
    seeAllLabel: String,
    onSeeAll: () -> Unit,
    loading: Boolean,
    error: String?,
    emptyMessage: String,
    isEmpty: Boolean,
    onRetry: () -> Unit,
    content: @Composable () -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onBackground,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            } else {
                Spacer(Modifier.weight(1f))
            }
            Button(
                onClick = onSeeAll,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text(
                    text = seeAllLabel,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }

        when {
            loading -> {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(vertical = 12.dp),
                ) {
                    CircularProgress(modifier = Modifier.size(20.dp), fillMaxSize = false)
                    Text(
                        text = stringResource(R.string.discover_loading_section),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            error != null -> {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(vertical = 8.dp),
                ) {
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = onRetry,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Text(stringResource(R.string.refresh), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            isEmpty -> {
                Text(
                    text = emptyMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 6.dp),
                )
            }

            else -> {
                content()
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun DiscoverPerformerCard(
    name: String,
    imageUrl: String?,
    badgeText: String?,
    subtitle: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    favorite: Boolean = false,
    badgeColor: Color? = null,
) {
    val tokens = LocalAppDesignTokens.current
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val cardShape = RoundedCornerShape(tokens.cardCornerRadius)
    val borderStroke =
        if (focused) {
            BorderStroke(tokens.focusBorderWidth, tokens.focusBorder)
        } else {
            BorderStroke(1.dp, tokens.subtleBorder)
        }
    val containerColor =
        if (focused) {
            MaterialTheme.colorScheme.surfaceColorAtElevation(4.dp)
        } else {
            tokens.cardContainer
        }

    Column(
        modifier =
            modifier
                .clip(cardShape)
                .background(containerColor, cardShape)
                .border(borderStroke, cardShape)
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick,
                    onLongClick = onLongClick,
                ),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(3f / 4f)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            if (!imageUrl.isNullOrBlank()) {
                AsyncImage(
                    model = imageUrl,
                    contentDescription = name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.size(42.dp),
                )
            }

            if (favorite) {
                Box(
                    modifier =
                        Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                            .background(Color.Black.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
                            .padding(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Favorite,
                        contentDescription = null,
                        tint = Color(0xFFEF4444),
                        modifier = Modifier.size(13.dp),
                    )
                }
            }

            if (!badgeText.isNullOrBlank()) {
                Box(
                    modifier =
                        Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .background(badgeColor ?: tokens.accent, RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (badgeColor != null) Color.White else MaterialTheme.colorScheme.onPrimary,
                    )
                }
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.padding(8.dp),
        ) {
            Text(
                text = name,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun FollowingTabContent(
    box: StashBoxConfig,
    todayIso: String,
    performerReleases: PerformerReleasesResult?,
    loading: Boolean,
    errorMessage: String?,
    sentSceneIds: Set<String>,
    whisparrStatusMap: Map<String, WhisparrSceneStatus>,
    onSceneClick: (DiscoverScene) -> Unit,
    onOpenPerformer: (String, String) -> Unit,
    onRetry: () -> Unit,
) {
    var favoritesOnly by remember { mutableStateOf(true) }
    val allGroups = performerReleases?.actorsWithNew.orEmpty()
    val shownGroups =
        remember(allGroups, favoritesOnly) {
            if (favoritesOnly) allGroups.filter { it.performer.favorite } else allGroups
        }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val favCount = allGroups.count { it.performer.favorite }
            FilterChipButton(
                label = "${stringResource(R.string.discover_follow_favorites)} ($favCount)",
                selected = favoritesOnly,
                onClick = { favoritesOnly = true },
            )
            FilterChipButton(
                label = "${stringResource(R.string.discover_follow_all)} (${allGroups.size})",
                selected = !favoritesOnly,
                onClick = { favoritesOnly = false },
            )
        }

        when {
            loading && performerReleases == null -> {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).fillMaxWidth()) {
                    CircularProgress()
                }
            }

            errorMessage != null && performerReleases == null -> {
                DiscoverErrorState(message = errorMessage, onRetry = onRetry, modifier = Modifier.weight(1f).fillMaxWidth())
            }

            shownGroups.isEmpty() -> {
                val emptyText =
                    if (favoritesOnly && allGroups.isNotEmpty()) {
                        "No favorite performers have new releases in this window — switch to All"
                    } else {
                        "No unowned releases for followed performers in ${box.name}"
                    }
                Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).fillMaxWidth()) {
                    Text(
                        text = emptyText,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            else -> {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                ) {
                    items(
                        items = shownGroups,
                        key = { "follow:${it.performer.stashId}" },
                    ) { group ->
                        FollowingPerformerSection(
                            group = group,
                            todayIso = todayIso,
                            sentSceneIds = sentSceneIds,
                            whisparrStatusMap = whisparrStatusMap,
                            onSceneClick = onSceneClick,
                            onOpenPerformer = { onOpenPerformer(group.performer.name, group.performer.stashId) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FollowingPerformerSection(
    group: ActorReleaseGroup,
    todayIso: String,
    sentSceneIds: Set<String>,
    whisparrStatusMap: Map<String, WhisparrSceneStatus>,
    onSceneClick: (DiscoverScene) -> Unit,
    onOpenPerformer: () -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier =
                    Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                if (!group.performer.imageUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = group.performer.imageUrl,
                        contentDescription = group.performer.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Text(
                text = group.performer.name,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (group.performer.favorite) {
                Icon(
                    imageVector = Icons.Default.Favorite,
                    contentDescription = null,
                    tint = Color(0xFFEF4444),
                    modifier = Modifier.size(16.dp),
                )
            }
            Text(
                text = "${group.scenes.size} new",
                style = MaterialTheme.typography.labelMedium,
                color = LocalAppDesignTokens.current.accent,
            )
            Spacer(Modifier.weight(1f))
            Button(
                onClick = onOpenPerformer,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text("Open catalog →", style = MaterialTheme.typography.labelMedium)
            }
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 2.dp),
        ) {
            items(
                items = group.scenes,
                key = { "follow:${group.performer.stashId}:${it.id}" },
            ) { scene ->
                DiscoverSceneCard(
                    scene = scene,
                    selected = false,
                    sent = scene.id in sentSceneIds,
                    customBadge = DiscoverOverviewPipeline.upcomingBadgeLabel(scene.date, todayIso),
                    whisparrStatus = WhisparrStatusCache.statusFor(whisparrStatusMap, scene.id),
                    onClick = { onSceneClick(scene) },
                    modifier = Modifier.width(250.dp),
                )
            }
        }
    }
}

@Composable
private fun LatestTabContent(
    todayIso: String,
    subTab: DiscoverLatestSubTab,
    onSubTabChange: (DiscoverLatestSubTab) -> Unit,
    performerReleases: PerformerReleasesResult?,
    loading: Boolean,
    errorMessage: String?,
    selectMode: Boolean,
    selectedScenes: Map<String, DiscoverScene>,
    sentSceneIds: Set<String>,
    whisparrStatusMap: Map<String, WhisparrSceneStatus>,
    whisparrConfig: WhisparrConfig?,
    onToggleSelectMode: () -> Unit,
    onSendSelected: () -> Unit,
    onClearSelected: () -> Unit,
    onSelectAll: (List<DiscoverScene>) -> Unit = {},
    onSceneClick: (DiscoverScene) -> Unit,
    onRetry: () -> Unit,
) {
    var sortOrder by remember { mutableStateOf(LatestSortOrder.DATE_DESC) }
    var searchText by remember { mutableStateOf("") }
    var showSearchDialog by remember { mutableStateOf(false) }

    val baseList =
        when (subTab) {
            DiscoverLatestSubTab.LATEST -> performerReleases?.allLatest.orEmpty()
            DiscoverLatestSubTab.UPCOMING -> performerReleases?.allUpcoming.orEmpty()
        }

    val filteredSorted =
        remember(baseList, sortOrder, searchText) {
            val q = searchText.trim()
            val filtered =
                if (q.isEmpty()) {
                    baseList
                } else {
                    baseList.filter { s ->
                        s.title.contains(q, ignoreCase = true) ||
                            (s.studio?.contains(q, ignoreCase = true) == true) ||
                            s.performers.any { it.contains(q, ignoreCase = true) }
                    }
                }
            when (sortOrder) {
                LatestSortOrder.DATE_DESC -> filtered.sortedByDescending { it.date.orEmpty() }
                LatestSortOrder.DATE_ASC -> filtered.sortedBy { it.date.orEmpty() }
                LatestSortOrder.TITLE_ASC -> filtered.sortedBy { it.title.lowercase() }
            }
        }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            contentPadding = PaddingValues(vertical = 2.dp),
        ) {
            item(key = "sub_latest") {
                FilterChipButton(
                    label = "${DiscoverLatestSubTab.LATEST.label} (${performerReleases?.allLatest?.size ?: 0})",
                    selected = subTab == DiscoverLatestSubTab.LATEST,
                    onClick = { onSubTabChange(DiscoverLatestSubTab.LATEST) },
                )
            }
            item(key = "sub_upcoming") {
                FilterChipButton(
                    label = "${DiscoverLatestSubTab.UPCOMING.label} (${performerReleases?.allUpcoming?.size ?: 0})",
                    selected = subTab == DiscoverLatestSubTab.UPCOMING,
                    onClick = { onSubTabChange(DiscoverLatestSubTab.UPCOMING) },
                )
            }
            item(key = "div1") { Spacer(Modifier.width(6.dp)) }
            itemsIndexed(LatestSortOrder.entries, key = { _, s -> "lsort:${s.name}" }) { _, s ->
                FilterChipButton(
                    label = s.label,
                    selected = sortOrder == s,
                    onClick = { sortOrder = s },
                )
            }
            item(key = "filter_btn") {
                Button(
                    onClick = { showSearchDialog = true },
                    contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                ) {
                    Icon(imageVector = Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (searchText.isNotBlank()) "\"$searchText\"" else stringResource(R.string.discover_filter_text))
                }
            }
            if (searchText.isNotBlank()) {
                item(key = "clear_filter") {
                    Button(
                        onClick = { searchText = "" },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    ) {
                        Icon(imageVector = Icons.Default.Clear, contentDescription = stringResource(R.string.stashapp_actions_clear), modifier = Modifier.size(16.dp))
                    }
                }
            }
            selectionBarItems(
                selectMode = selectMode,
                selectedCount = selectedScenes.size,
                onToggleSelectMode = onToggleSelectMode,
                onSendSelected = onSendSelected,
                onClearSelected = onClearSelected,
                onSelectAll = { onSelectAll(filteredSorted) },
            )
        }

        DiscoverSceneGridBody(
            scenes = filteredSorted,
            loading = loading && performerReleases == null,
            errorMessage = if (performerReleases == null) errorMessage else null,
            emptyMessage = if (subTab == DiscoverLatestSubTab.UPCOMING) "No upcoming releases" else "No unowned latest releases",
            selectedScenes = selectedScenes,
            sentSceneIds = sentSceneIds,
            whisparrStatusMap = whisparrStatusMap,
            badgeProvider = { scene ->
                if (subTab == DiscoverLatestSubTab.UPCOMING) {
                    DiscoverOverviewPipeline.upcomingBadgeLabel(scene.date, todayIso)
                } else {
                    null
                }
            },
            keyPrefix = "latest_${subTab.name}",
            onSceneClick = onSceneClick,
            onRetry = onRetry,
            modifier = Modifier.weight(1f).fillMaxWidth(),
        )
    }

    if (showSearchDialog) {
        InputTextDialog(
            onDismissRequest = { showSearchDialog = false },
            action =
                InputTextAction(
                    title = stringResource(R.string.discover_search_hint),
                    value = searchText,
                    keyboardType = KeyboardType.Text,
                    onSubmit = { searchText = it.trim() },
                ),
        )
    }
}

@Composable
private fun TrendingTabContent(
    trendingScenes: List<DiscoverScene>?,
    loading: Boolean,
    errorMessage: String?,
    selectMode: Boolean,
    selectedScenes: Map<String, DiscoverScene>,
    sentSceneIds: Set<String>,
    whisparrStatusMap: Map<String, WhisparrSceneStatus>,
    whisparrConfigured: Boolean,
    onToggleSelectMode: () -> Unit,
    onSendSelected: () -> Unit,
    onClearSelected: () -> Unit,
    onSelectAll: (List<DiscoverScene>) -> Unit = {},
    onSceneClick: (DiscoverScene) -> Unit,
    onRetry: () -> Unit,
) {
    var libraryFilter by remember { mutableStateOf(DiscoverLibraryFilter.ALL) }
    val all = trendingScenes.orEmpty()
    val shown =
        remember(all, libraryFilter, whisparrStatusMap, sentSceneIds) {
            when (libraryFilter) {
                DiscoverLibraryFilter.ALL -> all
                DiscoverLibraryFilter.MISSING -> all.filter { it.localSceneId == null }
                DiscoverLibraryFilter.NOT_IN_WHISPARR ->
                    all.filter {
                        it.localSceneId == null &&
                            !WhisparrStatusCache.statusFor(whisparrStatusMap, it.id).isInWhisparr &&
                            it.id !in sentSceneIds
                    }
                DiscoverLibraryFilter.OWNED -> all.filter { it.localSceneId != null }
                // Not offered on this tab (favourites live in the StashDB browser), kept for exhaustiveness.
                DiscoverLibraryFilter.FAVORITES -> all.filter { DiscoverFavouritesStore.isFavourite(it) }
                DiscoverLibraryFilter.QUEUED ->
                    all.filter { WhisparrStatusCache.statusFor(whisparrStatusMap, it.id) == WhisparrSceneStatus.UNMONITORED }
            }
        }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            contentPadding = PaddingValues(vertical = 2.dp),
        ) {
            val visibleFilters =
                DiscoverLibraryFilter.entries.filter {
                    (it != DiscoverLibraryFilter.NOT_IN_WHISPARR || whisparrConfigured) &&
                        it != DiscoverLibraryFilter.FAVORITES &&
                        it != DiscoverLibraryFilter.QUEUED
                }
            itemsIndexed(visibleFilters, key = { _, f -> "tlib:${f.name}" }) { _, f ->
                FilterChipButton(
                    label = f.label,
                    selected = libraryFilter == f,
                    onClick = { libraryFilter = f },
                )
            }
            selectionBarItems(
                selectMode = selectMode,
                selectedCount = selectedScenes.size,
                onToggleSelectMode = onToggleSelectMode,
                onSendSelected = onSendSelected,
                onClearSelected = onClearSelected,
                onSelectAll = { onSelectAll(shown) },
            )
        }

        DiscoverSceneGridBody(
            scenes = shown,
            loading = loading && trendingScenes == null,
            errorMessage = if (trendingScenes == null) errorMessage else null,
            emptyMessage = stringResource(R.string.discover_no_scenes),
            selectedScenes = selectedScenes,
            sentSceneIds = sentSceneIds,
            whisparrStatusMap = whisparrStatusMap,
            keyPrefix = "trending",
            onSceneClick = onSceneClick,
            onRetry = onRetry,
            modifier = Modifier.weight(1f).fillMaxWidth(),
        )
    }
}

@Composable
private fun PerformersTabContent(
    box: StashBoxConfig,
    subTab: DiscoverPerformerSubTab,
    onSubTabChange: (DiscoverPerformerSubTab) -> Unit,
    performerReleases: PerformerReleasesResult?,
    coStarsAll: List<com.github.damontecres.stashapp.util.CoStarPerformer>,
    trendingPerformers: List<com.github.damontecres.stashapp.util.DiscoverTrendingPerformer>?,
    loadingPerf: Boolean,
    loadingTrendPerf: Boolean,
    errorPerf: String?,
    errorTrendPerf: String?,
    onOpenPerformer: (String, String) -> Unit,
    onRetry: () -> Unit,
    showSubTabs: Boolean = true,
    genderFilter: DiscoverGenderFilter = DiscoverGenderFilter.ALL,
    onGenderFilterChange: ((DiscoverGenderFilter) -> Unit)? = null,
) {
    var searchText by remember { mutableStateOf("") }
    var showSearchDialog by remember { mutableStateOf(false) }

    val localGroups =
        remember(performerReleases, searchText, genderFilter) {
            val q = searchText.trim()
            val all = performerReleases?.actorsWithNew.orEmpty().filter { genderFilter.matches(it.performer.gender) }
            if (q.isEmpty()) all else all.filter { it.performer.name.contains(q, ignoreCase = true) }
        }
    val coStarList =
        remember(coStarsAll, searchText) {
            val q = searchText.trim()
            if (q.isEmpty()) coStarsAll else coStarsAll.filter { it.name.contains(q, ignoreCase = true) }
        }
    val trendList =
        remember(trendingPerformers, searchText) {
            val q = searchText.trim()
            val all = trendingPerformers.orEmpty()
            if (q.isEmpty()) all else all.filter { it.name.contains(q, ignoreCase = true) }
        }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            contentPadding = PaddingValues(vertical = 2.dp),
        ) {
            if (showSubTabs) {
                item(key = "psub_local") {
                    FilterChipButton(
                        label = "${DiscoverPerformerSubTab.LOCAL.label} (${performerReleases?.actorsWithNew?.size ?: 0})",
                        selected = subTab == DiscoverPerformerSubTab.LOCAL,
                        onClick = { onSubTabChange(DiscoverPerformerSubTab.LOCAL) },
                    )
                }
                item(key = "psub_costar") {
                    FilterChipButton(
                        label = "${DiscoverPerformerSubTab.CO_STARS.label} (${coStarsAll.size})",
                        selected = subTab == DiscoverPerformerSubTab.CO_STARS,
                        onClick = { onSubTabChange(DiscoverPerformerSubTab.CO_STARS) },
                    )
                }
                item(key = "psub_trend") {
                    FilterChipButton(
                        label = "${DiscoverPerformerSubTab.TRENDING.label} (${trendingPerformers?.size ?: 0})",
                        selected = subTab == DiscoverPerformerSubTab.TRENDING,
                        onClick = { onSubTabChange(DiscoverPerformerSubTab.TRENDING) },
                    )
                }
            }
            item(key = "pfilter_btn") {
                Button(
                    onClick = { showSearchDialog = true },
                    contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                ) {
                    Icon(imageVector = Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (searchText.isNotBlank()) "\"$searchText\"" else stringResource(R.string.discover_filter_text))
                }
            }
            if (onGenderFilterChange != null && subTab != DiscoverPerformerSubTab.CO_STARS) {
                item(key = "pgender_div") { Spacer(Modifier.width(6.dp)) }
                itemsIndexed(DiscoverGenderFilter.entries, key = { _, g -> "pgender:${g.name}" }) { _, g ->
                    FilterChipButton(
                        label = g.label,
                        selected = genderFilter == g,
                        onClick = { onGenderFilterChange(g) },
                    )
                }
            }
            if (searchText.isNotBlank()) {
                item(key = "pclear_filter") {
                    Button(
                        onClick = { searchText = "" },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    ) {
                        Icon(imageVector = Icons.Default.Clear, contentDescription = stringResource(R.string.stashapp_actions_clear), modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        val isLoading =
            when (subTab) {
                DiscoverPerformerSubTab.LOCAL, DiscoverPerformerSubTab.CO_STARS -> loadingPerf && performerReleases == null
                DiscoverPerformerSubTab.TRENDING -> loadingTrendPerf && trendingPerformers == null
            }
        val err =
            when (subTab) {
                DiscoverPerformerSubTab.LOCAL, DiscoverPerformerSubTab.CO_STARS -> if (performerReleases == null) errorPerf else null
                DiscoverPerformerSubTab.TRENDING -> if (trendingPerformers == null) errorTrendPerf else null
            }

        when {
            isLoading -> {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).fillMaxWidth()) {
                    CircularProgress()
                }
            }

            err != null -> {
                DiscoverErrorState(message = err, onRetry = onRetry, modifier = Modifier.weight(1f).fillMaxWidth())
            }

            else -> {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 150.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                ) {
                    when (subTab) {
                        DiscoverPerformerSubTab.LOCAL -> {
                            items(
                                items = localGroups,
                                key = { "plocal:${it.performer.stashId}" },
                            ) { grp ->
                                DiscoverPerformerCard(
                                    name = grp.performer.name,
                                    imageUrl = grp.performer.imageUrl,
                                    badgeText = "${grp.scenes.size} new",
                                    subtitle = grp.newestDate.ifBlank { null },
                                    favorite = grp.performer.favorite,
                                    onClick = { onOpenPerformer(grp.performer.name, grp.performer.stashId) },
                                )
                            }
                        }

                        DiscoverPerformerSubTab.CO_STARS -> {
                            items(
                                items = coStarList,
                                key = { "pcostar:${it.stashId}" },
                            ) { cs ->
                                DiscoverPerformerCard(
                                    name = cs.name,
                                    imageUrl = cs.imageUrl,
                                    badgeText = "${cs.sceneCount} co",
                                    badgeColor = Color(0xFF6D28D9),
                                    subtitle = cs.subtitle,
                                    onClick = { onOpenPerformer(cs.name, cs.stashId) },
                                )
                            }
                        }

                        DiscoverPerformerSubTab.TRENDING -> {
                            items(
                                items = trendList,
                                key = { "ptrend:${it.stashId}" },
                            ) { tp ->
                                DiscoverPerformerCard(
                                    name = tp.name,
                                    imageUrl = tp.imageUrl,
                                    badgeText = "Trending",
                                    badgeColor = Color(0xFF0F766E),
                                    subtitle = if (tp.sceneCount > 0) "${tp.sceneCount} scenes" else tp.birthDate,
                                    onClick = { onOpenPerformer(tp.name, tp.stashId) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSearchDialog) {
        InputTextDialog(
            onDismissRequest = { showSearchDialog = false },
            action =
                InputTextAction(
                    title = "Filter performers",
                    value = searchText,
                    keyboardType = KeyboardType.Text,
                    onSubmit = { searchText = it.trim() },
                ),
        )
    }
}

@Composable
private fun StudiosTabContent(
    box: StashBoxConfig,
    studioReleases: StudioReleasesResult?,
    loading: Boolean,
    errorMessage: String?,
    selectMode: Boolean,
    selectedScenes: Map<String, DiscoverScene>,
    sentSceneIds: Set<String>,
    whisparrStatusMap: Map<String, WhisparrSceneStatus>,
    onToggleSelectMode: () -> Unit,
    onSendSelected: () -> Unit,
    onClearSelected: () -> Unit,
    onSelectAll: (List<DiscoverScene>) -> Unit = {},
    onSceneClick: (DiscoverScene) -> Unit,
    onOpenStudio: (DiscoverStudioOption) -> Unit,
    onRetry: () -> Unit,
) {
    val groups = studioReleases?.studioGroups.orEmpty()
    var selectedStudioId by remember(studioReleases) { mutableStateOf<String?>(null) }
    val selectedGroup = groups.firstOrNull { it.first.stashId == selectedStudioId }
    val shownScenes = selectedGroup?.second ?: studioReleases?.allScenes.orEmpty()

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            contentPadding = PaddingValues(vertical = 2.dp),
        ) {
            item(key = "st_all") {
                FilterChipButton(
                    label = "All (${studioReleases?.allScenes?.size ?: 0})",
                    selected = selectedStudioId == null,
                    onClick = { selectedStudioId = null },
                )
            }
            itemsIndexed(groups, key = { _, (opt, _) -> "st:${opt.stashId}" }) { _, (opt, list) ->
                FilterChipButton(
                    label = "${opt.name} (${list.size})",
                    selected = selectedStudioId == opt.stashId,
                    onClick = { selectedStudioId = opt.stashId },
                )
            }
            if (selectedGroup != null) {
                item(key = "st_open_box") {
                    Button(
                        onClick = { onOpenStudio(selectedGroup.first) },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text(stringResource(R.string.discover_browse_studio, box.name))
                    }
                }
            }
            selectionBarItems(
                selectMode = selectMode,
                selectedCount = selectedScenes.size,
                onToggleSelectMode = onToggleSelectMode,
                onSendSelected = onSendSelected,
                onClearSelected = onClearSelected,
                onSelectAll = { onSelectAll(shownScenes) },
            )
        }

        val emptyText =
            if (studioReleases != null && studioReleases.favoriteStudioCount == 0) {
                "No favorite studios yet — favorite studios in Stash to track releases here"
            } else {
                "No new unowned releases from your favorite studios"
            }

        DiscoverSceneGridBody(
            scenes = shownScenes,
            loading = loading && studioReleases == null,
            errorMessage = if (studioReleases == null) errorMessage else null,
            emptyMessage = emptyText,
            selectedScenes = selectedScenes,
            sentSceneIds = sentSceneIds,
            whisparrStatusMap = whisparrStatusMap,
            keyPrefix = "studios",
            onSceneClick = onSceneClick,
            onRetry = onRetry,
            modifier = Modifier.weight(1f).fillMaxWidth(),
        )
    }
}

private fun LazyListScope.selectionBarItems(
    selectMode: Boolean,
    selectedCount: Int,
    onToggleSelectMode: () -> Unit,
    onSendSelected: () -> Unit,
    onClearSelected: () -> Unit,
    onSelectAll: (() -> Unit)? = null,
) {
    item(key = "sel_div") { Spacer(Modifier.width(6.dp)) }
    item(key = "sel_toggle") {
        FilterChipButton(
            label =
                if (selectMode) {
                    stringResource(R.string.discover_select_done)
                } else {
                    stringResource(R.string.discover_select_mode)
                },
            selected = selectMode,
            onClick = onToggleSelectMode,
        )
    }
    if (onSelectAll != null) {
        item(key = "sel_all") {
            FilterChipButton(
                label = stringResource(R.string.discover_select_all),
                selected = false,
                onClick = onSelectAll,
            )
        }
    }
    if (selectedCount > 0) {
        item(key = "sel_send") {
            PrimaryActionButton(onClick = onSendSelected) {
                Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.discover_send_selected, selectedCount))
            }
        }
        item(key = "sel_clear") {
            Button(
                onClick = onClearSelected,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            ) {
                Text("Clear ($selectedCount)")
            }
        }
    }
}

@Composable
private fun DiscoverSceneGridBody(
    scenes: List<DiscoverScene>,
    loading: Boolean,
    errorMessage: String?,
    emptyMessage: String,
    selectedScenes: Map<String, DiscoverScene>,
    sentSceneIds: Set<String>,
    whisparrStatusMap: Map<String, WhisparrSceneStatus>,
    keyPrefix: String,
    onSceneClick: (DiscoverScene) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    badgeProvider: (DiscoverScene) -> String? = { null },
) {
    Box(modifier = modifier) {
        when {
            loading -> {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    CircularProgress()
                }
            }

            errorMessage != null -> {
                DiscoverErrorState(message = errorMessage, onRetry = onRetry, modifier = Modifier.fillMaxSize())
            }

            scenes.isEmpty() -> {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().padding(24.dp)) {
                    Text(
                        text = emptyMessage,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            else -> {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 230.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(
                        items = scenes,
                        key = { "$keyPrefix:${it.endpoint}:${it.id}" },
                    ) { scene ->
                        DiscoverSceneCard(
                            scene = scene,
                            selected = scene.id in selectedScenes,
                            sent = scene.id in sentSceneIds,
                            customBadge = badgeProvider(scene),
                            whisparrStatus = WhisparrStatusCache.statusFor(whisparrStatusMap, scene.id),
                            onClick = { onSceneClick(scene) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DiscoverErrorState(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.padding(24.dp),
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.error,
        )
        Button(onClick = onRetry) {
            Text(stringResource(R.string.refresh))
        }
    }
}

@Composable
private fun DiscoverSettingsDialog(
    prefs: com.github.damontecres.stashapp.util.DiscoverOverviewPrefs,
    onApply: (com.github.damontecres.stashapp.util.DiscoverOverviewPrefs) -> Unit,
    onOpenWhisparrSettings: () -> Unit,
    onDismissRequest: () -> Unit,
) {
    var lookbackDays by remember { mutableIntStateOf(prefs.lookbackDays) }
    var capPerActor by remember { mutableIntStateOf(prefs.capPerActor) }
    var genderFilter by remember { mutableStateOf(prefs.genderFilter) }
    val saveFocus = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        saveFocus.tryRequestFocus()
    }

    BasicDialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        elevation = 8.dp,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier =
                Modifier
                    .fillMaxWidth(0.68f)
                    .fillMaxHeight(0.76f)
                    .padding(22.dp),
        ) {
            Text(
                text = stringResource(R.string.discover_settings_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) {
                item {
                    Text(
                        text = stringResource(R.string.discover_lookback_label),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 4.dp),
                    ) {
                        val windows = listOf(7, 14, 30, 60, 90, 180)
                        itemsIndexed(windows, key = { _, d -> "lb:$d" }) { _, days ->
                            FilterChipButton(
                                label = "${days}d",
                                selected = lookbackDays == days,
                                onClick = { lookbackDays = days },
                            )
                        }
                    }
                }

                item {
                    Text(
                        text = stringResource(R.string.discover_cap_actor_label),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 4.dp),
                    ) {
                        val caps = listOf(1 to "1", 2 to "2", 3 to "3", 0 to "Unlimited")
                        itemsIndexed(caps, key = { _, (v, _) -> "cap:$v" }) { _, (capVal, capLabel) ->
                            FilterChipButton(
                                label = capLabel,
                                selected = capPerActor == capVal,
                                onClick = { capPerActor = capVal },
                            )
                        }
                    }
                }

                item {
                    Text(
                        text = stringResource(R.string.discover_gender_label),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 4.dp),
                    ) {
                        itemsIndexed(DiscoverGenderFilter.entries, key = { _, g -> "gen:${g.name}" }) { _, g ->
                            FilterChipButton(
                                label = g.label,
                                selected = genderFilter == g,
                                onClick = { genderFilter = g },
                            )
                        }
                    }
                }

                item {
                    Button(onClick = onOpenWhisparrSettings) {
                        Icon(imageVector = Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.discover_whisparr_settings))
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Button(onClick = onDismissRequest) {
                    Text(stringResource(R.string.stashapp_actions_cancel))
                }
                PrimaryActionButton(
                    onClick = {
                        onApply(
                            prefs.copy(
                                lookbackDays = lookbackDays,
                                capPerActor = capPerActor,
                                genderFilter = genderFilter,
                            ),
                        )
                    },
                    modifier = Modifier.focusRequester(saveFocus),
                ) {
                    Text(stringResource(R.string.stashapp_actions_save))
                }
            }
        }
    }
}

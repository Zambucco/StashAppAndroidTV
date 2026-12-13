package com.github.damontecres.stashapp.ui.components

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Download

import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.PlayArrow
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
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.compose.PlayerSurface
import androidx.media3.ui.compose.SURFACE_TYPE_TEXTURE_VIEW
import androidx.media3.ui.compose.modifiers.resizeWithContentScale
import androidx.media3.ui.compose.state.rememberPresentationState
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.surfaceColorAtElevation
import coil3.compose.AsyncImage
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.StashExoPlayer
import com.github.damontecres.stashapp.ui.LocalGlobalContext
import com.github.damontecres.stashapp.ui.LocalPlayerContext
import com.github.damontecres.stashapp.ui.compat.Button
import com.github.damontecres.stashapp.ui.compat.FilterChipButton
import com.github.damontecres.stashapp.ui.compat.PrimaryActionButton
import com.github.damontecres.stashapp.ui.components.filter.InputTextAction
import com.github.damontecres.stashapp.ui.components.filter.InputTextDialog
import com.github.damontecres.stashapp.ui.pages.DialogParams
import com.github.damontecres.stashapp.ui.theme.LocalAppDesignTokens
import com.github.damontecres.stashapp.ui.theme.TABULAR_NUMS
import com.github.damontecres.stashapp.ui.tryRequestFocus
import com.github.damontecres.stashapp.util.DiscoverEngine
import com.github.damontecres.stashapp.util.DiscoverFavouritesStore
import com.github.damontecres.stashapp.util.DiscoverLibraryFilter
import com.github.damontecres.stashapp.util.DiscoverPerformerRef
import com.github.damontecres.stashapp.util.DiscoverPerformerScope
import com.github.damontecres.stashapp.util.DiscoverPreviewResolver
import com.github.damontecres.stashapp.util.DiscoverScene
import com.github.damontecres.stashapp.util.DiscoverSort
import com.github.damontecres.stashapp.util.DiscoverStudioOption
import com.github.damontecres.stashapp.util.DiscoverStudioScope
import com.github.damontecres.stashapp.util.DiscoverUtils
import com.github.damontecres.stashapp.util.PerformerStashLink
import com.github.damontecres.stashapp.util.ResolvedScenePreview
import com.github.damontecres.stashapp.util.refreshSceneFromStashBox
import com.github.damontecres.stashapp.util.StashBoxConfig
import com.github.damontecres.stashapp.util.StashServer
import com.github.damontecres.stashapp.util.StudioStashLink
import com.github.damontecres.stashapp.util.WhisparrClient
import com.github.damontecres.stashapp.util.WhisparrConfig
import com.github.damontecres.stashapp.util.WhisparrPreferences
import com.github.damontecres.stashapp.util.WhisparrProfile
import com.github.damontecres.stashapp.util.WhisparrRootFolder
import com.github.damontecres.stashapp.util.WhisparrSceneStatus
import com.github.damontecres.stashapp.util.WhisparrStatusCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield

internal sealed interface StashBoxCatalogTarget {
    val title: String
    val subtitle: String

    data class Performer(
        val name: String,
        val links: List<PerformerStashLink>,
    ) : StashBoxCatalogTarget {
        override val title: String get() = name
        override val subtitle: String get() = links.firstOrNull()?.webUrl.orEmpty()
    }

    data class Studio(
        val name: String,
        val links: List<StudioStashLink>,
    ) : StashBoxCatalogTarget {
        override val title: String get() = name
        override val subtitle: String get() = links.firstOrNull()?.webUrl.orEmpty()
    }
}

@Composable
fun PerformerStashBoxDialog(
    server: StashServer,
    performerName: String,
    performerLinks: List<PerformerStashLink>,
    onOpenLocalScene: (String) -> Unit,
    onDismissRequest: () -> Unit,
    preloadedBoxes: List<StashBoxConfig>? = null,
    initialLibraryFilter: DiscoverLibraryFilter = DiscoverLibraryFilter.ALL,
) {
    StashBoxCatalogDialog(
        server = server,
        initialTarget = StashBoxCatalogTarget.Performer(performerName, performerLinks),
        onOpenLocalScene = onOpenLocalScene,
        onDismissRequest = onDismissRequest,
        preloadedBoxes = preloadedBoxes,
        initialLibraryFilter = initialLibraryFilter,
    )
}

@Composable
fun StudioStashBoxDialog(
    server: StashServer,
    studioName: String,
    studioLinks: List<StudioStashLink>,
    onOpenLocalScene: (String) -> Unit,
    onDismissRequest: () -> Unit,
    preloadedBoxes: List<StashBoxConfig>? = null,
) {
    StashBoxCatalogDialog(
        server = server,
        initialTarget = StashBoxCatalogTarget.Studio(studioName, studioLinks),
        onOpenLocalScene = onOpenLocalScene,
        onDismissRequest = onDismissRequest,
        preloadedBoxes = preloadedBoxes,
    )
}

@Composable
internal fun StashBoxCatalogDialog(
    server: StashServer,
    initialTarget: StashBoxCatalogTarget,
    onOpenLocalScene: (String) -> Unit,
    onDismissRequest: () -> Unit,
    preloadedBoxes: List<StashBoxConfig>? = null,
    initialStack: List<StashBoxCatalogBreadcrumb>? = null,
    onStackChanged: ((List<StashBoxCatalogBreadcrumb>) -> Unit)? = null,
    initialLibraryFilter: DiscoverLibraryFilter = DiscoverLibraryFilter.ALL,
) {
    val engine = remember(server) { DiscoverEngine(server) }
    var catalogStack by remember(initialTarget) {
        mutableStateOf(
            initialStack?.takeIf { it.isNotEmpty() }
                ?: DiscoverBreadcrumbStore.pushBreadcrumb(emptyList(), initialTarget),
        )
    }
    val currentEntry = catalogStack.last()
    val currentTarget = currentEntry.target
    var boxes by remember(preloadedBoxes) { mutableStateOf(preloadedBoxes.orEmpty()) }
    var loading by remember(preloadedBoxes) { mutableStateOf(preloadedBoxes.isNullOrEmpty()) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun updateStack(next: List<StashBoxCatalogBreadcrumb>) {
        catalogStack = next
        onStackChanged?.invoke(next)
    }

    fun closeAll() {
        catalogStack.forEach { DiscoverBreadcrumbStore.removeEntry(it.entryId) }
        onStackChanged?.invoke(emptyList())
        onDismissRequest()
    }

    fun popOneLevel() {
        if (catalogStack.size > 1) {
            val (remaining, popped) = DiscoverBreadcrumbStore.popBreadcrumb(catalogStack)
            popped?.let { DiscoverBreadcrumbStore.removeEntry(it.entryId) }
            updateStack(remaining)
        } else {
            closeAll()
        }
    }

    LaunchedEffect(catalogStack) {
        onStackChanged?.invoke(catalogStack)
    }

    LaunchedEffect(server, preloadedBoxes) {
        if (!preloadedBoxes.isNullOrEmpty()) {
            boxes = preloadedBoxes
            loading = false
            errorMessage = null
            return@LaunchedEffect
        }
        loading = true
        errorMessage = null
        runCatching { engine.listStashBoxes() }
            .onSuccess { list ->
                boxes = list
                loading = false
            }.onFailure { err ->
                errorMessage = err.localizedMessage ?: "Failed loading Stash-Box config"
                loading = false
            }
    }

    BasicDialog(
        onDismissRequest = { popOneLevel() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
        elevation = 8.dp,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier =
                Modifier
                    .fillMaxWidth(0.95f)
                    .fillMaxHeight(0.94f)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    val catalogTypeLabel =
                        when (currentTarget) {
                            is StashBoxCatalogTarget.Performer -> stringResource(R.string.performer_stashdb_catalog)
                            is StashBoxCatalogTarget.Studio -> stringResource(R.string.studio_stashdb_catalog)
                        }
                    Text(
                        text = "${currentTarget.title} — $catalogTypeLabel",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = currentTarget.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (catalogStack.size > 1) {
                    Button(onClick = { popOneLevel() }) {
                        Text(stringResource(R.string.discover_back))
                    }
                }
                Button(onClick = { closeAll() }) {
                    Text(stringResource(if (catalogStack.size > 1) R.string.discover_close_all else R.string.close))
                }
            }

            if (catalogStack.size > 1) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    itemsIndexed(catalogStack, key = { _, crumb -> "bc:${crumb.entryId}" }) { idx, crumb ->
                        if (idx > 0) {
                            Text(
                                text = "›",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        FilterChipButton(
                            label = crumb.target.title,
                            selected = idx == catalogStack.lastIndex,
                            onClick = {
                                if (idx < catalogStack.lastIndex) {
                                    val (remaining, dropped) =
                                        DiscoverBreadcrumbStore.popToBreadcrumbIndex(catalogStack, idx)
                                    dropped.forEach { DiscoverBreadcrumbStore.removeEntry(it.entryId) }
                                    updateStack(remaining)
                                }
                            },
                        )
                    }
                }
            }

            when {
                loading -> {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    ) {
                        CircularProgress()
                    }
                }

                errorMessage != null -> {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    ) {
                        Text(
                            text = errorMessage!!,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }

                boxes.isEmpty() -> {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    ) {
                        Text(
                            text = stringResource(R.string.discover_no_boxes),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                else -> {
                    val pushPerformer: (DiscoverPerformerRef, String) -> Unit = { perf, endpoint ->
                        val matchingBox =
                            boxes.firstOrNull {
                                it.endpoint.trimEnd('/').equals(endpoint.trimEnd('/'), ignoreCase = true)
                            } ?: boxes.firstOrNull()
                        val link = DiscoverUtils.buildPerformerStashLink(matchingBox, endpoint, perf)
                        updateStack(
                            DiscoverBreadcrumbStore.pushBreadcrumb(
                                catalogStack,
                                StashBoxCatalogTarget.Performer(perf.name, listOf(link)),
                            ),
                        )
                    }
                    val pushStudio: (DiscoverStudioOption, String) -> Unit = { studio, endpoint ->
                        val matchingBox =
                            boxes.firstOrNull {
                                it.endpoint.trimEnd('/').equals(endpoint.trimEnd('/'), ignoreCase = true)
                            } ?: boxes.firstOrNull()
                        val link = DiscoverUtils.buildStudioStashLink(matchingBox, endpoint, studio)
                        updateStack(
                            DiscoverBreadcrumbStore.pushBreadcrumb(
                                catalogStack,
                                StashBoxCatalogTarget.Studio(studio.name, listOf(link)),
                            ),
                        )
                    }
                    key(currentEntry.entryId) {
                        when (currentTarget) {
                            is StashBoxCatalogTarget.Performer -> {
                                StashBoxPerformerProfileView(
                                    server = server,
                                    boxes = boxes,
                                    performerName = currentTarget.name,
                                    performerLinks = currentTarget.links,
                                    entryId = currentEntry.entryId,
                                    onOpenLocalScene = onOpenLocalScene,
                                    onOpenPerformer = pushPerformer,
                                    onOpenStudio = pushStudio,
                                    modifier = Modifier.weight(1f).fillMaxWidth(),
                                    // Only the performer the dialog was opened for starts pre-filtered
                                    initialLibraryFilter =
                                        if (catalogStack.size == 1) initialLibraryFilter else DiscoverLibraryFilter.ALL,
                                )
                            }

                            is StashBoxCatalogTarget.Studio -> {
                                StashBoxStudioProfileView(
                                    server = server,
                                    boxes = boxes,
                                    studioName = currentTarget.name,
                                    studioLinks = currentTarget.links,
                                    entryId = currentEntry.entryId,
                                    onOpenLocalScene = onOpenLocalScene,
                                    onOpenPerformer = pushPerformer,
                                    onOpenStudio = pushStudio,
                                    modifier = Modifier.weight(1f).fillMaxWidth(),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StashBoxSceneBrowser(
    server: StashServer,
    boxes: List<StashBoxConfig>,
    modifier: Modifier = Modifier,
    performerLinks: List<PerformerStashLink> = emptyList(),
    studioLinks: List<StudioStashLink> = emptyList(),
    filterPerformerStashId: String? = null,
    filterStudioStashId: String? = null,
    initialBoxEndpoint: String? = null,
    stateKey: String? = null,
    initialLibraryFilter: DiscoverLibraryFilter = DiscoverLibraryFilter.ALL,
    headerItems: (LazyGridScope.() -> Unit)? = null,
    headerItemCount: Int = 0,
    showBoxSwitcher: Boolean = true,
    onOpenLocalScene: (String) -> Unit,
    onOpenPerformer: ((DiscoverPerformerRef, String) -> Unit)? = null,
    onOpenStudio: ((DiscoverStudioOption, String) -> Unit)? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val engine = remember(server) { DiscoverEngine(server) }
    val whisparrClient =
        remember(engine) { WhisparrClient { endpoint, scenes -> engine.getLocalOwnedSceneMapForScenes(endpoint, scenes) } }
    val isPerformerCatalog = performerLinks.isNotEmpty()
    val isStudioCatalog = studioLinks.isNotEmpty()
    val isCatalogMode = isPerformerCatalog || isStudioCatalog
    val restoredSnapshot = remember(stateKey) { stateKey?.let { DiscoverBreadcrumbStore.getBrowserSnapshot(it) } }

    val boxChoices =
        remember(boxes, performerLinks, studioLinks) {
            when {
                isPerformerCatalog -> {
                    performerLinks.map { link ->
                        val ep = link.endpoint.trimEnd('/')
                        boxes.firstOrNull { it.endpoint.trimEnd('/').equals(ep, ignoreCase = true) }
                            ?: StashBoxConfig(name = link.boxName, endpoint = link.endpoint)
                    }
                }

                isStudioCatalog -> {
                    studioLinks.map { link ->
                        val ep = link.endpoint.trimEnd('/')
                        boxes.firstOrNull { it.endpoint.trimEnd('/').equals(ep, ignoreCase = true) }
                            ?: StashBoxConfig(name = link.boxName, endpoint = link.endpoint)
                    }
                }

                else -> boxes
            }
        }

    var selectedBoxIndex by remember(boxChoices, initialBoxEndpoint, stateKey) {
        mutableIntStateOf(
            restoredSnapshot?.selectedBoxIndex?.takeIf { it in boxChoices.indices }
                ?: initialBoxEndpoint
                    ?.let { ep ->
                        boxChoices.indexOfFirst { it.endpoint.trimEnd('/').equals(ep.trimEnd('/'), ignoreCase = true) }
                    }?.takeIf { it >= 0 }
                ?: 0,
        )
    }
    var sort by remember(stateKey) {
        mutableStateOf(restoredSnapshot?.sort ?: if (isCatalogMode) DiscoverSort.DATE else DiscoverSort.TRENDING)
    }
    var libraryFilter by remember(stateKey) { mutableStateOf(restoredSnapshot?.libraryFilter ?: initialLibraryFilter) }
    var performerScope by remember(stateKey) { mutableStateOf(restoredSnapshot?.performerScope ?: DiscoverPerformerScope.ALL) }
    var studioScope by remember(stateKey) { mutableStateOf(restoredSnapshot?.studioScope ?: DiscoverStudioScope.ALL) }
    var lookbackDays by remember(stateKey) { mutableStateOf(restoredSnapshot?.lookbackDays) }
    var selectedStudio by remember(stateKey) { mutableStateOf(restoredSnapshot?.selectedStudio) }
    var showStudioPicker by remember { mutableStateOf(false) }
    var searchQuery by remember(stateKey) { mutableStateOf(restoredSnapshot?.searchQuery ?: "") }

    var scenes by remember(stateKey) { mutableStateOf(restoredSnapshot?.scenes ?: emptyList()) }
    var currentPage by remember(stateKey) { mutableIntStateOf(restoredSnapshot?.currentPage ?: 0) }
    var totalCount by remember(stateKey) { mutableIntStateOf(restoredSnapshot?.totalCount ?: 0) }
    var loadingInitial by remember { mutableStateOf(false) }
    var loadingMore by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var loadGeneration by remember { mutableIntStateOf(0) }
    var emptyScopeNote by remember { mutableStateOf<String?>(null) }

    var selectMode by remember { mutableStateOf(false) }
    var selectedScenes by remember { mutableStateOf<Map<String, DiscoverScene>>(emptyMap()) }
    var sentSceneIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    // Lower-cased stash id -> Whisparr movie id for the currently loaded download queue.
    var queuedMovieIds by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var selectAllPending by remember { mutableStateOf(false) }
    var selectAllAttemptSize by remember { mutableIntStateOf(-1) }

    var whisparrConfig by remember { mutableStateOf<WhisparrConfig?>(null) }
    val whisparrStatusVersion by WhisparrStatusCache.version.collectAsState()
    val whisparrStatusMap =
        remember(whisparrConfig, whisparrStatusVersion) {
            WhisparrStatusCache.peek(whisparrConfig)
        }
    var showSearchDialog by remember { mutableStateOf(false) }
    var showSortDialog by remember { mutableStateOf(false) }
    var showLibraryDialog by remember { mutableStateOf(false) }
    var showFiltersDialog by remember { mutableStateOf(false) }
    var activeSceneDetail by remember { mutableStateOf<DiscoverScene?>(null) }
    var activeCatalogTarget by remember { mutableStateOf<StashBoxCatalogTarget?>(null) }
    var showBatchConfirm by remember { mutableStateOf(false) }
    var showWhisparrSettings by remember { mutableStateOf(false) }
    var longPressMenu by remember { mutableStateOf<DialogParams?>(null) }
    val navigationManager = LocalGlobalContext.current.navigationManager

    val performerIdsCache = remember(server) { mutableMapOf<Pair<String, DiscoverPerformerScope>, List<String>>() }
    val studiosCache = remember(server) { mutableMapOf<Pair<String, DiscoverStudioScope>, List<DiscoverStudioOption>>() }
    val firstControlFocus = remember { FocusRequester() }
    val gridState =
        rememberLazyGridState(
            initialFirstVisibleItemIndex = restoredSnapshot?.firstVisibleItemIndex ?: 0,
            initialFirstVisibleItemScrollOffset = restoredSnapshot?.firstVisibleItemScrollOffset ?: 0,
        )
    var loadMoreFocused by remember { mutableStateOf(false) }
    var lastFocusedSceneId by remember(stateKey) { mutableStateOf(restoredSnapshot?.focusedSceneId) }
    var pendingFocusKey by remember(stateKey) { mutableStateOf(restoredSnapshot?.focusedSceneId) }
    var restoredSignature by remember(stateKey) { mutableStateOf(restoredSnapshot?.paramsSignature) }
    val pendingFocusRequester = remember { FocusRequester() }

    LaunchedEffect(server) {
        whisparrConfig = WhisparrPreferences.resolveConfig(context, server)
    }

    LaunchedEffect(whisparrConfig) {
        val cfg = whisparrConfig ?: return@LaunchedEffect
        WhisparrStatusCache.getOrFetch(cfg, whisparrClient)
    }

    val activeBox = boxChoices.getOrNull(selectedBoxIndex)
    val activePerformerLink =
        if (isPerformerCatalog) {
            performerLinks.getOrNull(selectedBoxIndex)
        } else {
            null
        }
    val activeStudioLink =
        if (isStudioCatalog) {
            studioLinks.getOrNull(selectedBoxIndex)
        } else {
            null
        }

    fun startFreshLoad() {
        val box = boxChoices.getOrNull(selectedBoxIndex) ?: return
        loadGeneration += 1
        val gen = loadGeneration
        loadingInitial = true
        loadingMore = false
        loadMoreFocused = false
        pendingFocusKey = null
        errorMessage = null
        emptyScopeNote = null
        scenes = emptyList()
        currentPage = 0
        totalCount = 0

        scope.launch {
            runCatching {
                if (libraryFilter == DiscoverLibraryFilter.FAVORITES) {
                    // Favourites are stored locally on the device, so show them directly instead of paging the
                    // remote endpoint looking for matches. Ownership is re-resolved so "In Library" badges stay current.
                    val effectivePerformerId = activePerformerLink?.stashId ?: filterPerformerStashId
                    val effectiveStudioId = activeStudioLink?.stashId ?: filterStudioStashId ?: selectedStudio?.stashId
                    val query = searchQuery.trim()
                    val favs =
                        DiscoverFavouritesStore
                            .forEndpoint(DiscoverFavouritesStore.favourites.value, box.endpoint)
                            .filter { s -> effectivePerformerId == null || effectivePerformerId in s.performerIds }
                            .filter { s -> effectiveStudioId == null || s.studioId == effectiveStudioId }
                            .filter { s ->
                                query.isEmpty() ||
                                    s.title.contains(query, ignoreCase = true) ||
                                    s.studio?.contains(query, ignoreCase = true) == true ||
                                    s.performers.any { it.contains(query, ignoreCase = true) } ||
                                    s.tags.any { it.contains(query, ignoreCase = true) }
                            }
                    val owned = engine.getLocalOwnedSceneMapForScenes(box.endpoint, favs)
                    val merged = favs.map { it.copy(localSceneId = owned[it.id]) }
                    return@runCatching Triple(
                        merged,
                        merged.size,
                        if (merged.isEmpty()) "No favourite ${box.name} scenes yet — long-press a scene and choose \"Add to Favourites\"." else null,
                    )
                }

                if (libraryFilter == DiscoverLibraryFilter.QUEUED) {
                    // The download queue lives in Whisparr (unmonitored, no file) so it is shared with the PC.
                    val cfg =
                        whisparrConfig
                            ?: return@runCatching Triple(emptyList<DiscoverScene>(), 0, "Whisparr isn't configured.")
                    val queued = whisparrClient.fetchQueuedScenes(cfg, box.endpoint)
                    queuedMovieIds = queued.associate { it.scene.id.lowercase() to it.movieId }
                    WhisparrStatusCache.markStatusesForce(cfg, queued.map { it.scene.id }, WhisparrSceneStatus.UNMONITORED)
                    val query = searchQuery.trim()
                    val shown =
                        queued.map { it.scene }.filter { s ->
                            query.isEmpty() ||
                                s.title.contains(query, ignoreCase = true) ||
                                s.studio?.contains(query, ignoreCase = true) == true
                        }
                    val owned = engine.getLocalOwnedSceneMapForScenes(box.endpoint, shown)
                    val merged = shown.map { it.copy(localSceneId = owned[it.id]) }
                    return@runCatching Triple(
                        merged,
                        merged.size,
                        if (merged.isEmpty()) "The download queue is empty — long-press a scene and choose \"Add to download queue\"." else null,
                    )
                }

                val scopePerfIds =
                    if (!isCatalogMode && performerScope != DiscoverPerformerScope.ALL) {
                        val cacheKey = box.endpoint to performerScope
                        performerIdsCache[cacheKey]
                            ?: engine
                                .getLocalPerformerStashIds(
                                    endpoint = box.endpoint,
                                    favoriteOnly = performerScope == DiscoverPerformerScope.FAVORITES,
                                ).also { performerIdsCache[cacheKey] = it }
                    } else {
                        null
                    }

                if (scopePerfIds != null && scopePerfIds.isEmpty()) {
                    return@runCatching Triple(emptyList<DiscoverScene>(), 0, "No performers with ${box.name} IDs match this filter.")
                }

                val scopeStudioIds =
                    if (!isCatalogMode && selectedStudio == null && studioScope != DiscoverStudioScope.ALL) {
                        val cacheKey = box.endpoint to studioScope
                        val studioList =
                            studiosCache[cacheKey]
                                ?: engine
                                    .getLocalStudiosWithStashIds(
                                        endpoint = box.endpoint,
                                        favoriteOnly = studioScope == DiscoverStudioScope.FAVORITES,
                                    ).also { studiosCache[cacheKey] = it }
                        studioList.map { it.stashId }
                    } else {
                        null
                    }

                if (scopeStudioIds != null && scopeStudioIds.isEmpty()) {
                    return@runCatching Triple(emptyList<DiscoverScene>(), 0, "No studios with ${box.name} IDs match this filter.")
                }

                val collected = mutableListOf<DiscoverScene>()
                val seenIds = mutableSetOf<String>()
                var lastPage = 0
                var total = 0
                var attempt = 0
                val maxAutoPages = if (libraryFilter == DiscoverLibraryFilter.ALL) 1 else 3

                while (attempt < maxAutoPages) {
                    val nextPage = lastPage + 1
                    val effectivePerformerId = activePerformerLink?.stashId ?: filterPerformerStashId
                    val effectiveStudioId = activeStudioLink?.stashId ?: filterStudioStashId ?: selectedStudio?.stashId
                    val pageResult =
                        engine.queryScenes(
                            box = box,
                            page = nextPage,
                            perPage = 24,
                            sort = sort,
                            searchText = searchQuery.takeIf { it.isNotBlank() },
                            performerStashId = effectivePerformerId,
                            performerStashIds = if (effectivePerformerId == null) scopePerfIds else null,
                            studioStashId = effectiveStudioId,
                            studioStashIds = if (effectiveStudioId == null) scopeStudioIds else null,
                            sinceDate = lookbackDays?.let { DiscoverUtils.daysAgoIso(it) },
                        )
                    lastPage = pageResult.page
                    total = pageResult.count
                    for (s in pageResult.scenes) {
                        if (seenIds.add(s.id)) {
                            collected += s
                        }
                    }
                    attempt++
                    val filteredCount =
                        when (libraryFilter) {
                            DiscoverLibraryFilter.ALL -> collected.size
                            DiscoverLibraryFilter.MISSING -> collected.count { it.localSceneId == null }
                            DiscoverLibraryFilter.NOT_IN_WHISPARR ->
                                collected.count {
                                    it.localSceneId == null &&
                                        !WhisparrStatusCache.statusFor(whisparrStatusMap, it.id).isInWhisparr &&
                                        it.id !in sentSceneIds
                                }
                            DiscoverLibraryFilter.OWNED -> collected.count { it.localSceneId != null }
                            // Handled by the early local-favourites return above; never pages remotely.
                            DiscoverLibraryFilter.FAVORITES -> collected.size
                            DiscoverLibraryFilter.QUEUED -> collected.size
                        }
                    if (pageResult.scenes.isEmpty() || collected.size >= total || filteredCount >= 8) {
                        break
                    }
                }
                Triple(collected.toList(), total, null) to lastPage
            }.onSuccess { outer ->
                if (gen != loadGeneration) return@onSuccess
                when (outer) {
                    is Pair<*, *> -> {
                        @Suppress("UNCHECKED_CAST")
                        val data = outer.first as Triple<List<DiscoverScene>, Int, String?>
                        val lastP = outer.second as Int
                        scenes = data.first
                        totalCount = data.second
                        emptyScopeNote = data.third
                        currentPage = lastP
                        loadingInitial = false
                    }

                    is Triple<*, *, *> -> {
                        @Suppress("UNCHECKED_CAST")
                        val data = outer as Triple<List<DiscoverScene>, Int, String?>
                        scenes = data.first
                        totalCount = data.second
                        emptyScopeNote = data.third
                        currentPage = 0
                        loadingInitial = false
                    }
                }
            }.onFailure { err ->
                if (gen != loadGeneration) return@onFailure
                errorMessage = err.localizedMessage ?: "Failed loading scenes from ${box.name}"
                loadingInitial = false
            }
        }
    }

    fun loadNextPage() {
        val box = boxChoices.getOrNull(selectedBoxIndex) ?: return
        if (loadingInitial || loadingMore || scenes.size >= totalCount) return
        if (libraryFilter == DiscoverLibraryFilter.FAVORITES) return
        if (libraryFilter == DiscoverLibraryFilter.QUEUED) return
        val gen = loadGeneration
        val nextPage = currentPage + 1
        loadingMore = true

        scope.launch {
            runCatching {
                val scopePerfIds =
                    if (!isCatalogMode && performerScope != DiscoverPerformerScope.ALL) {
                        performerIdsCache[box.endpoint to performerScope]
                    } else {
                        null
                    }
                val scopeStudioIds =
                    if (!isCatalogMode && selectedStudio == null && studioScope != DiscoverStudioScope.ALL) {
                        studiosCache[box.endpoint to studioScope]?.map { it.stashId }
                    } else {
                        null
                    }
                val effectivePerformerId = activePerformerLink?.stashId ?: filterPerformerStashId
                val effectiveStudioId = activeStudioLink?.stashId ?: filterStudioStashId ?: selectedStudio?.stashId
                engine.queryScenes(
                    box = box,
                    page = nextPage,
                    perPage = 24,
                    sort = sort,
                    searchText = searchQuery.takeIf { it.isNotBlank() },
                    performerStashId = effectivePerformerId,
                    performerStashIds = if (effectivePerformerId == null) scopePerfIds else null,
                    studioStashId = effectiveStudioId,
                    studioStashIds = if (effectiveStudioId == null) scopeStudioIds else null,
                    sinceDate = lookbackDays?.let { DiscoverUtils.daysAgoIso(it) },
                )
            }.onSuccess { res ->
                if (gen != loadGeneration) return@onSuccess
                val existingIds = scenes.map { it.id }.toSet()
                val appended = res.scenes.filterNot { it.id in existingIds }
                val firstNewVisible =
                    appended.firstOrNull { scene ->
                        when (libraryFilter) {
                            DiscoverLibraryFilter.ALL -> true
                            DiscoverLibraryFilter.MISSING -> scene.localSceneId == null
                            DiscoverLibraryFilter.NOT_IN_WHISPARR ->
                                scene.localSceneId == null &&
                                    !WhisparrStatusCache.statusFor(whisparrStatusMap, scene.id).isInWhisparr &&
                                    scene.id !in sentSceneIds
                            DiscoverLibraryFilter.OWNED -> scene.localSceneId != null
                            DiscoverLibraryFilter.FAVORITES -> DiscoverFavouritesStore.isFavourite(scene)
                            DiscoverLibraryFilter.QUEUED ->
                                WhisparrStatusCache.statusFor(whisparrStatusMap, scene.id) == WhisparrSceneStatus.UNMONITORED
                        }
                    } ?: appended.firstOrNull()
                val previousLastId =
                    when (libraryFilter) {
                        DiscoverLibraryFilter.ALL -> scenes.lastOrNull()?.id
                        DiscoverLibraryFilter.MISSING -> scenes.lastOrNull { it.localSceneId == null }?.id
                        DiscoverLibraryFilter.NOT_IN_WHISPARR ->
                            scenes.lastOrNull {
                                it.localSceneId == null &&
                                    !WhisparrStatusCache.statusFor(whisparrStatusMap, it.id).isInWhisparr &&
                                    it.id !in sentSceneIds
                            }?.id
                        DiscoverLibraryFilter.OWNED -> scenes.lastOrNull { it.localSceneId != null }?.id
                        DiscoverLibraryFilter.FAVORITES -> scenes.lastOrNull { DiscoverFavouritesStore.isFavourite(it) }?.id
                        DiscoverLibraryFilter.QUEUED -> scenes.lastOrNull()?.id
                    }
                scenes = scenes + appended
                currentPage = res.page
                totalCount = res.count
                loadingMore = false
                pendingFocusKey =
                    DiscoverUtils.resolvePostLoadFocusKey(
                        wasLoadMoreFocused = loadMoreFocused,
                        firstAppendedKey = firstNewVisible?.id,
                        lastVisibleFallbackKey = previousLastId,
                    )
            }.onFailure { err ->
                if (gen != loadGeneration) return@onFailure
                loadingMore = false
                Toast
                    .makeText(
                        context,
                        err.localizedMessage ?: "Failed loading more scenes",
                        Toast.LENGTH_SHORT,
                    ).show()
            }
        }
    }

    val currentParamsSignature =
        DiscoverBreadcrumbStore.buildBrowserParamsSignature(
            boxEndpoint = activeBox?.endpoint,
            performerId = activePerformerLink?.stashId ?: filterPerformerStashId,
            studioId = activeStudioLink?.stashId ?: filterStudioStashId,
            sort = sort,
            libraryFilter = libraryFilter,
            performerScope = performerScope,
            studioScope = studioScope,
            lookbackDays = lookbackDays,
            selectedStudioId = selectedStudio?.stashId,
            searchQuery = searchQuery,
        )

    fun saveBrowserSnapshot() {
        val key = stateKey ?: return
        DiscoverBreadcrumbStore.saveBrowserSnapshot(
            key,
            DiscoverSceneBrowserSnapshot(
                paramsSignature = currentParamsSignature,
                selectedBoxIndex = selectedBoxIndex,
                sort = sort,
                libraryFilter = libraryFilter,
                performerScope = performerScope,
                studioScope = studioScope,
                lookbackDays = lookbackDays,
                selectedStudio = selectedStudio,
                searchQuery = searchQuery,
                scenes = scenes,
                currentPage = currentPage,
                totalCount = totalCount,
                firstVisibleItemIndex = gridState.firstVisibleItemIndex,
                firstVisibleItemScrollOffset = gridState.firstVisibleItemScrollOffset,
                focusedSceneId = lastFocusedSceneId,
            ),
        )
    }
    val latestSaveSnapshot = rememberUpdatedState(::saveBrowserSnapshot)
    DisposableEffect(stateKey) {
        onDispose { latestSaveSnapshot.value() }
    }

    LaunchedEffect(
        boxChoices,
        selectedBoxIndex,
        activePerformerLink?.stashId,
        activeStudioLink?.stashId,
        filterPerformerStashId,
        filterStudioStashId,
        sort,
        libraryFilter,
        performerScope,
        studioScope,
        lookbackDays,
        selectedStudio,
        searchQuery,
    ) {
        if (boxChoices.isNotEmpty()) {
            if (restoredSignature != null && restoredSignature == currentParamsSignature && scenes.isNotEmpty()) {
                restoredSignature = null
                pendingFocusKey = lastFocusedSceneId
            } else {
                restoredSignature = null
                startFreshLoad()
            }
        }
    }

    LaunchedEffect(boxChoices.size) {
        if (boxChoices.isNotEmpty() && lastFocusedSceneId == null && pendingFocusKey == null) {
            firstControlFocus.tryRequestFocus()
        }
    }

    // The Whisparr config resolves asynchronously; reload the download queue once it is available.
    LaunchedEffect(whisparrConfig) {
        if (whisparrConfig != null && libraryFilter == DiscoverLibraryFilter.QUEUED && boxChoices.isNotEmpty()) {
            startFreshLoad()
        }
    }

    var wasOverlayOpen by remember { mutableStateOf(false) }
    var restoreAfterOverlay by remember { mutableStateOf(false) }
    var lastFocusedSceneIndex by remember { mutableIntStateOf(0) }
    LaunchedEffect(activeSceneDetail, activeCatalogTarget) {
        if (activeSceneDetail != null || activeCatalogTarget != null) {
            wasOverlayOpen = true
        } else if (wasOverlayOpen) {
            wasOverlayOpen = false
            restoreAfterOverlay = true
            lastFocusedSceneId?.let { pendingFocusKey = it }
        }
    }

    val favouriteScenesMap by DiscoverFavouritesStore.favourites.collectAsState()
    val filteredScenes =
        remember(scenes, libraryFilter, whisparrStatusMap, whisparrStatusVersion, sentSceneIds, favouriteScenesMap) {
            when (libraryFilter) {
                DiscoverLibraryFilter.ALL -> scenes
                DiscoverLibraryFilter.MISSING -> scenes.filter { it.localSceneId == null }
                DiscoverLibraryFilter.NOT_IN_WHISPARR ->
                    scenes.filter {
                        it.localSceneId == null &&
                            !WhisparrStatusCache.statusFor(whisparrStatusMap, it.id).isInWhisparr &&
                            it.id !in sentSceneIds
                    }
                DiscoverLibraryFilter.OWNED -> scenes.filter { it.localSceneId != null }
                // scenes already holds the local favourites; drop any un-favourited since loading.
                DiscoverLibraryFilter.FAVORITES ->
                    scenes.filter { DiscoverFavouritesStore.key(it.endpoint, it.id) in favouriteScenesMap }
                // Drop scenes that have since been started (monitored) or removed; UNKNOWN keeps them while loading.
                DiscoverLibraryFilter.QUEUED ->
                    scenes.filter {
                        val st = WhisparrStatusCache.statusFor(whisparrStatusMap, it.id)
                        st == WhisparrSceneStatus.UNMONITORED || st == WhisparrSceneStatus.UNKNOWN
                    }
            }
        }

    // "Select All": page through the remaining results (capped) and then select every sendable scene.
    LaunchedEffect(selectAllPending, scenes.size, totalCount, loadingMore, loadingInitial, errorMessage) {
        if (!selectAllPending || loadingInitial || loadingMore) return@LaunchedEffect
        val maxScenes = 600
        if (errorMessage == null && scenes.size < totalCount && scenes.size < maxScenes && scenes.size != selectAllAttemptSize) {
            // Remember the size we requested more from; if a load fails and adds nothing we stop instead of looping.
            selectAllAttemptSize = scenes.size
            loadNextPage()
            return@LaunchedEffect
        }
        val eligible =
            if (libraryFilter == DiscoverLibraryFilter.QUEUED) {
                filteredScenes.filter { s ->
                    s.localSceneId == null &&
                        WhisparrStatusCache.statusFor(whisparrStatusMap, s.id) == WhisparrSceneStatus.UNMONITORED
                }
            } else {
                filteredScenes.filter { s ->
                    s.localSceneId == null &&
                        !WhisparrStatusCache.statusFor(whisparrStatusMap, s.id).isInWhisparr &&
                        s.id !in sentSceneIds
                }
            }
        selectedScenes = selectedScenes + eligible.associateBy { it.id }
        selectAllPending = false
        Toast
            .makeText(context, context.getString(R.string.discover_selected_all_toast, eligible.size), Toast.LENGTH_SHORT)
            .show()
    }

    val statusText =
        buildString {
            if (activeBox != null) {
                append(activeBox.name)
                selectedStudio?.let { append(" • Studio: ${it.name}") }
                if (totalCount > 0) {
                    append(": $totalCount scenes")
                }
                if (scenes.isNotEmpty()) {
                    val ownedCount = scenes.count { it.localSceneId != null }
                    append(" • ${filteredScenes.size} shown ($ownedCount in library)")
                }
            }
            if (selectMode) {
                append(" • Click missing scenes to select (${selectedScenes.size} chosen)")
            }
        }
    val activeFilterCount =
        remember(selectedStudio, performerScope, studioScope, lookbackDays, searchQuery, isCatalogMode) {
            if (isCatalogMode) {
                0
            } else {
                var cnt = 0
                if (selectedStudio != null) cnt++
                if (performerScope != DiscoverPerformerScope.ALL) cnt++
                if (studioScope != DiscoverStudioScope.ALL && selectedStudio == null) cnt++
                if (lookbackDays != null) cnt++
                if (searchQuery.isNotBlank()) cnt++
                cnt
            }
        }
    val totalHeaderItems = headerItemCount + 1 + if (statusText.isNotBlank()) 1 else 0

    LaunchedEffect(
        gridState,
        filteredScenes.size,
        scenes.size,
        totalCount,
        loadingInitial,
        loadingMore,
        totalHeaderItems,
    ) {
        snapshotFlow { gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1 }
            .collect { lastVisibleIdx ->
                val hasMore = scenes.size < totalCount
                val nearEnd =
                    DiscoverUtils.shouldAutoLoadMore(
                        lastVisibleIndex = lastVisibleIdx,
                        loadedCount = filteredScenes.size,
                        totalCount = if (hasMore) (filteredScenes.size + (totalCount - scenes.size)) else filteredScenes.size,
                        loadingInitial = loadingInitial,
                        loadingMore = loadingMore,
                        headerItemCount = totalHeaderItems,
                    )
                if (hasMore && nearEnd) {
                    loadNextPage()
                }
            }
    }

    LaunchedEffect(pendingFocusKey, filteredScenes.size) {
        val target = pendingFocusKey ?: return@LaunchedEffect
        val targetIdx = filteredScenes.indexOfFirst { it.id == target }
        if (targetIdx < 0 && restoreAfterOverlay) {
            // The scene we came back from is no longer shown (e.g. just sent to Whisparr while filtering
            // "Not in Whisparr"). Fall back to its neighbour so focus never ends up nowhere.
            restoreAfterOverlay = false
            if (filteredScenes.isNotEmpty()) {
                pendingFocusKey = filteredScenes[lastFocusedSceneIndex.coerceIn(0, filteredScenes.lastIndex)].id
            } else {
                pendingFocusKey = null
                firstControlFocus.tryRequestFocus()
            }
            return@LaunchedEffect
        }
        if (targetIdx >= 0) {
            restoreAfterOverlay = false
            val gridItemIndex = totalHeaderItems + targetIdx
            val isVisible = gridState.layoutInfo.visibleItemsInfo.any { it.index == gridItemIndex }
            if (!isVisible) {
                gridState.scrollToItem(gridItemIndex)
            }
            repeat(4) {
                withFrameNanos { }
                if (pendingFocusRequester.tryRequestFocus()) {
                    pendingFocusKey = null
                    return@LaunchedEffect
                }
            }
            pendingFocusKey = null
        }
    }

    val jumpToTop: () -> Unit = {
        val firstSceneId = filteredScenes.firstOrNull()?.id
        lastFocusedSceneId = firstSceneId
        pendingFocusKey = null
        scope.launch {
            gridState.scrollToItem(0)
            if (firstSceneId != null) {
                pendingFocusKey = firstSceneId
            } else {
                repeat(4) {
                    withFrameNanos { }
                    if (firstControlFocus.tryRequestFocus()) return@launch
                }
            }
        }
    }

    BackHandler(enabled = gridState.firstVisibleItemIndex > 0) {
        scope.launch {
            gridState.scrollToItem(0)
            repeat(4) {
                withFrameNanos { }
                if (firstControlFocus.tryRequestFocus()) return@launch
            }
        }
    }

    LazyVerticalGrid(
        state = gridState,
        columns = GridCells.Adaptive(minSize = 230.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 16.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        headerItems?.invoke(this)

        // Unified compact single control row
        item(key = "browser_controls_bar", span = { GridItemSpan(maxLineSpan) }) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                contentPadding = PaddingValues(vertical = 2.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                item(key = "sort_dropdown_btn") {
                    FilterChipButton(
                        label = "Sort: ${sort.label} ▾",
                        selected = true,
                        onClick = { showSortDialog = true },
                        modifier = Modifier.focusRequester(firstControlFocus),
                    )
                }

                item(key = "library_dropdown_btn") {
                    FilterChipButton(
                        label = "Library: ${libraryFilter.label} ▾",
                        selected = libraryFilter != DiscoverLibraryFilter.ALL,
                        onClick = { showLibraryDialog = true },
                    )
                }

                item(key = "filters_dialog_btn") {
                    val filterLabel =
                        if (activeFilterCount > 0) {
                            "${stringResource(R.string.discover_filters)} ($activeFilterCount) ▾"
                        } else {
                            "${stringResource(R.string.discover_filters)}…"
                        }
                    FilterChipButton(
                        label = filterLabel,
                        selected = activeFilterCount > 0,
                        onClick = { showFiltersDialog = true },
                    )
                }

                run {
                    // Search is available everywhere, including inside an artist / studio catalog
                    // (e.g. "anal", "doggy" within one performer's scenes).
                    item(key = "search_btn") {
                        Button(
                            onClick = { showSearchDialog = true },
                            contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text =
                                    if (searchQuery.isNotBlank()) {
                                        "\"$searchQuery\""
                                    } else {
                                        stringResource(R.string.stashapp_actions_search)
                                    },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (searchQuery.isNotBlank()) {
                        item(key = "clear_search_btn") {
                            Button(
                                onClick = { searchQuery = "" },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = stringResource(R.string.stashapp_actions_clear),
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }

                item(key = "select_mode_chip") {
                    FilterChipButton(
                        label =
                            if (selectMode) {
                                stringResource(R.string.discover_select_done)
                            } else {
                                stringResource(R.string.discover_select_mode)
                            },
                        selected = selectMode,
                        onClick = {
                            selectMode = !selectMode
                            if (!selectMode && selectedScenes.isEmpty()) {
                                selectedScenes = emptyMap()
                            }
                        },
                    )
                }

                item(key = "select_all_chip") {
                    FilterChipButton(
                        label =
                            if (selectAllPending) {
                                stringResource(R.string.discover_select_all_loading)
                            } else {
                                stringResource(R.string.discover_select_all)
                            },
                        selected = selectAllPending,
                        onClick = {
                            if (!selectAllPending) {
                                selectMode = true
                                selectAllAttemptSize = -1
                                selectAllPending = true
                            }
                        },
                    )
                }

                if (libraryFilter == DiscoverLibraryFilter.QUEUED && whisparrConfig != null && filteredScenes.isNotEmpty()) {
                    item(key = "queue_download_all_btn") {
                        PrimaryActionButton(
                            onClick = {
                                val cfg = whisparrConfig ?: return@PrimaryActionButton
                                launchStartDownloads(
                                    scope = scope,
                                    context = context,
                                    client = whisparrClient,
                                    config = cfg,
                                    stashIds = filteredScenes.filter { it.localSceneId == null }.map { it.id },
                                    knownMovieIds = queuedMovieIds,
                                ) { started -> selectedScenes = selectedScenes.filterKeys { it.lowercase() !in started } }
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Download all (${filteredScenes.size})")
                        }
                    }
                }

                if (selectedScenes.isNotEmpty() && libraryFilter == DiscoverLibraryFilter.QUEUED && whisparrConfig != null) {
                    item(key = "queue_download_selected_btn") {
                        PrimaryActionButton(
                            onClick = {
                                val cfg = whisparrConfig ?: return@PrimaryActionButton
                                launchStartDownloads(
                                    scope = scope,
                                    context = context,
                                    client = whisparrClient,
                                    config = cfg,
                                    stashIds = selectedScenes.keys,
                                    knownMovieIds = queuedMovieIds,
                                ) { started -> selectedScenes = selectedScenes.filterKeys { it.lowercase() !in started } }
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Download selected (${selectedScenes.size})")
                        }
                    }
                    item(key = "queue_remove_selected_btn") {
                        Button(
                            onClick = {
                                val cfg = whisparrConfig ?: return@Button
                                launchRemoveFromQueue(
                                    scope = scope,
                                    context = context,
                                    client = whisparrClient,
                                    config = cfg,
                                    stashIds = selectedScenes.keys,
                                    knownMovieIds = queuedMovieIds,
                                ) { removed -> selectedScenes = selectedScenes.filterKeys { it.lowercase() !in removed } }
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        ) {
                            Text("Remove from queue (${selectedScenes.size})")
                        }
                    }
                    item(key = "clear_sel_btn") {
                        Button(
                            onClick = { selectedScenes = emptyMap() },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        ) {
                            Text("Clear (${selectedScenes.size})")
                        }
                    }
                } else if (selectedScenes.isNotEmpty()) {
                    item(key = "send_selected_btn") {
                        PrimaryActionButton(
                            onClick = {
                                if (whisparrConfig == null) {
                                    Toast
                                        .makeText(
                                            context,
                                            R.string.discover_whisparr_not_configured,
                                            Toast.LENGTH_LONG,
                                        ).show()
                                    showWhisparrSettings = true
                                } else {
                                    showBatchConfirm = true
                                }
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.discover_send_selected, selectedScenes.size))
                        }
                    }
                    item(key = "clear_sel_btn") {
                        Button(
                            onClick = { selectedScenes = emptyMap() },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        ) {
                            Text("Clear (${selectedScenes.size})")
                        }
                    }
                }
            }
        }

        // Status subtitle row
        if (statusText.isNotBlank()) {
            item(key = "browser_status", span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = TABULAR_NUMS),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Content area
        when {
            loadingInitial -> {
                item(key = "browser_loading", span = { GridItemSpan(maxLineSpan) }) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxWidth().height(180.dp),
                    ) {
                        CircularProgress()
                    }
                }
            }

            errorMessage != null -> {
                item(key = "browser_error", span = { GridItemSpan(maxLineSpan) }) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                    ) {
                        Text(
                            text = errorMessage!!,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.error,
                        )
                        Button(onClick = { startFreshLoad() }) {
                            Text(stringResource(R.string.refresh))
                        }
                    }
                }
            }

            filteredScenes.isEmpty() -> {
                item(key = "browser_empty", span = { GridItemSpan(maxLineSpan) }) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                    ) {
                        Text(
                            text = emptyScopeNote ?: stringResource(R.string.discover_no_scenes),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (scenes.size < totalCount) {
                            Button(
                                onClick = { loadNextPage() },
                                enabled = !loadingMore,
                            ) {
                                Text(stringResource(R.string.discover_load_more))
                            }
                        }
                    }
                }
            }

            else -> {
                gridItemsIndexed(
                    items = filteredScenes,
                    key = { _, it -> "${it.endpoint}:${it.id}" },
                ) { sceneIndex0, scene ->
                    val isSelected = scene.id in selectedScenes
                    val isSent = scene.id in sentSceneIds
                    val wStatus = WhisparrStatusCache.statusFor(whisparrStatusMap, scene.id)
                    val cardModifier =
                        Modifier
                            .onFocusChanged {
                                if (it.isFocused) {
                                    lastFocusedSceneId = scene.id
                                    lastFocusedSceneIndex = sceneIndex0
                                }
                            }.let { base ->
                                if (scene.id == pendingFocusKey) {
                                    base.focusRequester(pendingFocusRequester)
                                } else {
                                    base
                                }
                            }
                    val openSceneAction: () -> Unit = {
                        val queuedSelectable =
                            libraryFilter == DiscoverLibraryFilter.QUEUED &&
                                scene.localSceneId == null &&
                                wStatus == WhisparrSceneStatus.UNMONITORED
                        if (selectMode && queuedSelectable) {
                            selectedScenes =
                                if (isSelected) selectedScenes - scene.id else selectedScenes + (scene.id to scene)
                        } else if (selectMode) {
                            if (scene.localSceneId != null) {
                                Toast
                                    .makeText(
                                        context,
                                        R.string.discover_in_library,
                                        Toast.LENGTH_SHORT,
                                    ).show()
                            } else if (wStatus.isInWhisparr || isSent) {
                                Toast
                                    .makeText(
                                        context,
                                        R.string.discover_already_in_whisparr,
                                        Toast.LENGTH_SHORT,
                                    ).show()
                            } else {
                                selectedScenes =
                                    if (isSelected) {
                                        selectedScenes - scene.id
                                    } else {
                                        selectedScenes + (scene.id to scene)
                                    }
                            }
                        } else if (scene.localSceneId != null) {
                            lastFocusedSceneId = scene.id
                            saveBrowserSnapshot()
                            onOpenLocalScene(scene.localSceneId)
                        } else {
                            lastFocusedSceneId = scene.id
                            saveBrowserSnapshot()
                            activeSceneDetail = scene
                        }
                    }
                    DiscoverSceneCard(
                        scene = scene,
                        selected = isSelected,
                        sent = isSent,
                        whisparrStatus = wStatus,
                        modifier = cardModifier,
                        onClick = openSceneAction,
                        onLongClick = {
                            lastFocusedSceneId = scene.id
                            val sceneIndex = filteredScenes.indexOfFirst { it.id == scene.id }
                            val canScrollTop =
                                gridState.firstVisibleItemIndex > 0 ||
                                    gridState.firstVisibleItemScrollOffset > 0 ||
                                    sceneIndex > 0
                            longPressMenu =
                                DialogParams(
                                    fromLongClick = true,
                                    title = scene.title,
                                    items =
                                        buildList {
                                            val localId = scene.localSceneId
                                            if (localId != null && !selectMode) {
                                                add(
                                                    DialogItem(
                                                        text = context.getString(R.string.discover_open_in_library),
                                                        icon = Icons.Default.PlayArrow,
                                                        onClick = {
                                                            lastFocusedSceneId = scene.id
                                                            saveBrowserSnapshot()
                                                            onOpenLocalScene(localId)
                                                        },
                                                    ).copy(column = DialogActionColumn.LEFT),
                                                )
                                                add(
                                                    DialogItem(
                                                        text = context.getString(R.string.discover_stashdb_details),
                                                        icon = Icons.Default.Info,
                                                        onClick = {
                                                            lastFocusedSceneId = scene.id
                                                            saveBrowserSnapshot()
                                                            activeSceneDetail = scene
                                                        },
                                                    ).copy(column = DialogActionColumn.LEFT),
                                                )
                                            } else {
                                                add(
                                                    DialogItem(
                                                        text = context.getString(R.string.go_to),
                                                        icon = Icons.Default.Info,
                                                        onClick = openSceneAction,
                                                    ).copy(column = DialogActionColumn.LEFT),
                                                )
                                            }
                                            add(
                                                discoverFavouriteDialogItem(context, scene)
                                                    .copy(column = DialogActionColumn.LEFT),
                                            )
                                            val cfg = whisparrConfig
                                            if (cfg != null && scene.localSceneId == null) {
                                                when {
                                                    wStatus == WhisparrSceneStatus.UNMONITORED -> {
                                                        add(
                                                            DialogItem(
                                                                text = "Download now",
                                                                icon = Icons.Default.PlayArrow,
                                                                onClick = {
                                                                    launchStartDownloads(
                                                                        scope, context, whisparrClient, cfg,
                                                                        listOf(scene.id), queuedMovieIds,
                                                                    )
                                                                },
                                                            ).copy(column = DialogActionColumn.LEFT),
                                                        )
                                                        add(
                                                            DialogItem(
                                                                text = "Remove from download queue",
                                                                icon = Icons.Default.Clear,
                                                                onClick = {
                                                                    launchRemoveFromQueue(
                                                                        scope, context, whisparrClient, cfg,
                                                                        listOf(scene.id), queuedMovieIds,
                                                                    )
                                                                },
                                                            ).copy(column = DialogActionColumn.LEFT),
                                                        )
                                                    }

                                                    !wStatus.isInWhisparr && !isSent -> {
                                                        add(
                                                            DialogItem(
                                                                text = "Add to download queue",
                                                                icon = Icons.Default.Add,
                                                                onClick = {
                                                                    launchQueueScene(scope, context, whisparrClient, cfg, scene)
                                                                },
                                                            ).copy(column = DialogActionColumn.LEFT),
                                                        )
                                                    }
                                                }
                                            }
                                            addAll(
                                                buildNavigationLongPressItems(
                                                    context = context,
                                                    onScrollToTop = if (canScrollTop) jumpToTop else null,
                                                    onBackHome = { navigationManager.goToMain() },
                                                ),
                                            )
                                        },
                                )
                        },
                    )
                }

                if (scenes.size < totalCount) {
                    item(
                        key = "load_more_footer",
                        span = { GridItemSpan(maxLineSpan) },
                    ) {
                        DiscoverLoadMoreFooterButton(
                            loadedCount = scenes.size,
                            totalCount = totalCount,
                            loadingMore = loadingMore,
                            onFocusChanged = { loadMoreFocused = it },
                            onClick = { loadNextPage() },
                        )
                    }
                }
            }
        }
    }

    longPressMenu?.let { params ->
        DialogPopup(
            showDialog = true,
            title = params.title,
            dialogItems = params.items,
            onDismissRequest = { longPressMenu = null },
            dismissOnClick = true,
            waitToLoad = true,
        )
    }

    if (showSortDialog) {
        DialogPopup(
            showDialog = true,
            title = stringResource(R.string.sort_by),
            dialogItems =
                DiscoverSort.entries.map { sortItem ->
                    DialogItem(
                        headlineContent = { Text(sortItem.label) },
                        trailingContent =
                            if (sort == sortItem) {
                                { Icon(Icons.Default.Check, contentDescription = null) }
                            } else {
                                null
                            },
                        onClick = { sort = sortItem },
                    )
                },
            onDismissRequest = { showSortDialog = false },
            waitToLoad = false,
        )
    }

    if (showLibraryDialog) {
        val visibleLibraryFilters =
            DiscoverLibraryFilter.entries.filter {
                (it != DiscoverLibraryFilter.NOT_IN_WHISPARR && it != DiscoverLibraryFilter.QUEUED) || whisparrConfig != null
            }
        DialogPopup(
            showDialog = true,
            title = "Library availability",
            dialogItems =
                visibleLibraryFilters.map { filterItem ->
                    DialogItem(
                        headlineContent = { Text(filterItem.label) },
                        trailingContent =
                            if (libraryFilter == filterItem) {
                                { Icon(Icons.Default.Check, contentDescription = null) }
                            } else {
                                null
                            },
                        onClick = { libraryFilter = filterItem },
                    )
                },
            onDismissRequest = { showLibraryDialog = false },
            waitToLoad = false,
        )
    }

    if (showFiltersDialog) {
        BasicDialog(
            onDismissRequest = { showFiltersDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            elevation = 8.dp,
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier =
                    Modifier
                        .fillMaxWidth(0.75f)
                        .padding(20.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(R.string.discover_filters),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Button(onClick = { showFiltersDialog = false }) {
                        Text(stringResource(R.string.close))
                    }
                }

                if (showBoxSwitcher && boxChoices.size > 1) {
                    Text(
                        text = "Source",
                        style = MaterialTheme.typography.labelLarge,
                        color = LocalAppDesignTokens.current.accent,
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        itemsIndexed(boxChoices, key = { _, b -> "dlgbox:${b.endpoint}" }) { idx, box ->
                            FilterChipButton(
                                label = box.name,
                                selected = idx == selectedBoxIndex,
                                onClick = {
                                    selectedBoxIndex = idx
                                    selectedScenes = emptyMap()
                                    selectedStudio = null
                                },
                            )
                        }
                    }
                }

                if (!isCatalogMode) {
                    Text(
                        text = stringResource(R.string.discover_studio_filter),
                        style = MaterialTheme.typography.labelLarge,
                        color = LocalAppDesignTokens.current.accent,
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item(key = "dlg_studio_pick") {
                            FilterChipButton(
                                label =
                                    selectedStudio?.name
                                        ?: stringResource(R.string.discover_studio_filter),
                                selected = selectedStudio != null,
                                onClick = {
                                    showFiltersDialog = false
                                    showStudioPicker = true
                                },
                            )
                        }
                        if (selectedStudio != null) {
                            item(key = "dlg_studio_clear") {
                                Button(onClick = { selectedStudio = null }) {
                                    Text(stringResource(R.string.stashapp_actions_clear))
                                }
                            }
                        }
                    }

                    Text(
                        text = "Performer scope",
                        style = MaterialTheme.typography.labelLarge,
                        color = LocalAppDesignTokens.current.accent,
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        itemsIndexed(DiscoverPerformerScope.entries, key = { _, p -> "dlgperf:${p.name}" }) { _, scopeItem ->
                            FilterChipButton(
                                label = scopeItem.label,
                                selected = performerScope == scopeItem,
                                onClick = { performerScope = scopeItem },
                            )
                        }
                    }

                    Text(
                        text = "Studio scope",
                        style = MaterialTheme.typography.labelLarge,
                        color = LocalAppDesignTokens.current.accent,
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        itemsIndexed(DiscoverStudioScope.entries, key = { _, st -> "dlgst:${st.name}" }) { _, scopeItem ->
                            FilterChipButton(
                                label = scopeItem.label,
                                selected = selectedStudio == null && studioScope == scopeItem,
                                onClick = {
                                    selectedStudio = null
                                    studioScope = scopeItem
                                },
                            )
                        }
                    }

                    Text(
                        text = "Release window",
                        style = MaterialTheme.typography.labelLarge,
                        color = LocalAppDesignTokens.current.accent,
                    )
                    val dayOptions = listOf(null to "Any time", 7 to "7d", 30 to "30d", 90 to "90d")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        itemsIndexed(dayOptions, key = { _, (d, _) -> "dlgdays:${d ?: "all"}" }) { _, (daysVal, daysLabel) ->
                            FilterChipButton(
                                label = daysLabel,
                                selected = lookbackDays == daysVal,
                                onClick = { lookbackDays = daysVal },
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            showFiltersDialog = false
                            showWhisparrSettings = true
                        },
                        contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.discover_whisparr_settings))
                    }
                    Button(
                        onClick = {
                            whisparrConfig?.let { cfg ->
                                scope.launch { WhisparrStatusCache.getOrFetch(cfg, whisparrClient, forceRefresh = true) }
                            }
                            showFiltersDialog = false
                            startFreshLoad()
                        },
                        contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.refresh))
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
                    title = stringResource(R.string.discover_search_hint),
                    value = searchQuery,
                    keyboardType = KeyboardType.Text,
                    onSubmit = { q ->
                        searchQuery = q.trim()
                    },
                ),
        )
    }

    activeSceneDetail?.let { detailScene ->
        val detailBoxName = activeBox?.name ?: DiscoverUtils.hostDisplayName(detailScene.endpoint)
        DiscoverSceneDetailDialog(
            scene = detailScene,
            boxName = detailBoxName,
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
                if (onOpenPerformer != null) {
                    onOpenPerformer(perf, detailScene.endpoint)
                } else {
                    val matchingBox =
                        boxes.firstOrNull {
                            it.endpoint.trimEnd('/').equals(detailScene.endpoint.trimEnd('/'), ignoreCase = true)
                        } ?: activeBox
                    val link = DiscoverUtils.buildPerformerStashLink(matchingBox, detailScene.endpoint, perf)
                    activeCatalogTarget = StashBoxCatalogTarget.Performer(perf.name, listOf(link))
                }
            },
            onOpenStudio = { studio ->
                activeSceneDetail = null
                if (onOpenStudio != null) {
                    onOpenStudio(studio, detailScene.endpoint)
                } else {
                    val matchingBox =
                        boxes.firstOrNull {
                            it.endpoint.trimEnd('/').equals(detailScene.endpoint.trimEnd('/'), ignoreCase = true)
                        } ?: activeBox
                    val link = DiscoverUtils.buildStudioStashLink(matchingBox, detailScene.endpoint, studio)
                    activeCatalogTarget = StashBoxCatalogTarget.Studio(studio.name, listOf(link))
                }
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
                // Hand off to the shared re-download menu after closing this dialog: one dialog
                // window at a time keeps D-pad focus/Back behaviour predictable on TV.
                activeSceneDetail = null
                triggerRedownloadSceneFromWhisparr(
                    context = context,
                    server = server,
                    scope = scope,
                    sceneId = localId,
                    sceneTitle = sceneTitle,
                    showDialog = { longPressMenu = it },
                )
            },
            onDismissRequest = { activeSceneDetail = null },
        )
    }

    activeCatalogTarget?.let { target ->
        StashBoxCatalogDialog(
            server = server,
            initialTarget = target,
            preloadedBoxes = boxes,
            onOpenLocalScene = { localId ->
                activeCatalogTarget = null
                onOpenLocalScene(localId)
            },
            onDismissRequest = { activeCatalogTarget = null },
        )
    }

    if (showStudioPicker && activeBox != null) {
        DiscoverStudioPickerDialog(
            box = activeBox,
            engine = engine,
            currentStudio = selectedStudio,
            onSelectStudio = { option ->
                selectedStudio = option
                if (option != null) {
                    studioScope = DiscoverStudioScope.ALL
                }
            },
            onDismissRequest = { showStudioPicker = false },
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
            onConfigUpdated = { updated ->
                whisparrConfig = updated
            },
            onDismissRequest = { showWhisparrSettings = false },
        )
    }
}

@Composable
internal fun DiscoverLoadMoreFooterButton(
    loadedCount: Int,
    totalCount: Int,
    loadingMore: Boolean,
    onFocusChanged: (Boolean) -> Unit,
    onClick: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
    ) {
        Button(
            onClick = { if (!loadingMore) onClick() },
            modifier = Modifier.onFocusChanged { onFocusChanged(it.isFocused) },
        ) {
            if (loadingMore) {
                CircularProgress(
                    modifier = Modifier.size(16.dp),
                    fillMaxSize = false,
                )
                Spacer(Modifier.width(8.dp))
                Text("Loading more… ($loadedCount/$totalCount)")
            } else {
                Text("${stringResource(R.string.discover_load_more)} ($loadedCount/$totalCount)")
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun DiscoverVideoPreviewLayer(
    preview: ResolvedScenePreview,
    muted: Boolean,
    onPlaybackError: () -> Unit,
    onFirstFrameReady: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val globalCtx = LocalGlobalContext.current
    val playerContext = LocalPlayerContext.current
    val player =
        remember(preview.isLocalStash, globalCtx.server) {
            if (preview.isLocalStash) {
                playerContext.player(context, globalCtx.server)
            } else {
                StashExoPlayer.getInstanceForExternalPreview(context)
            }
        }
    val latestOnError by rememberUpdatedState(onPlaybackError)
    val latestOnReady by rememberUpdatedState(onFirstFrameReady)

    LaunchedEffect(player, muted) {
        player.volume = if (muted) 0f else 1f
    }

    LaunchedEffect(player, preview.videoUrl, preview.mimeType) {
        val builder = MediaItem.Builder().setUri(preview.videoUrl.toUri())
        if (!preview.mimeType.isNullOrBlank()) {
            builder.setMimeType(preview.mimeType)
        }
        player.repeatMode = Player.REPEAT_MODE_ONE
        player.setMediaItem(builder.build(), C.TIME_UNSET)
        player.playWhenReady = true
        player.prepare()
    }

    DisposableEffect(player, preview.videoUrl) {
        val listener =
            object : Player.Listener {
                override fun onPlayerError(error: PlaybackException) {
                    latestOnError()
                }
            }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.stop()
            player.clearMediaItems()
        }
    }

    LifecycleStartEffect(Unit) {
        onStopOrDispose {
            player.stop()
        }
    }

    val presentationState = rememberPresentationState(player)
    LaunchedEffect(presentationState.coverSurface) {
        latestOnReady(!presentationState.coverSurface)
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.fillMaxSize().clipToBounds(),
    ) {
        PlayerSurface(
            player = player,
            surfaceType = SURFACE_TYPE_TEXTURE_VIEW,
            modifier =
                Modifier.resizeWithContentScale(
                    ContentScale.Crop,
                    presentationState.videoSizeDp,
                ),
        )
    }
}

/** Long-press menu entry that toggles a Discover (stash-box) scene in the device-local favourites. */
internal fun discoverFavouriteDialogItem(
    context: android.content.Context,
    scene: DiscoverScene,
): DialogItem {
    val isFav = DiscoverFavouritesStore.isFavourite(scene)
    return DialogItem(
        text = context.getString(if (isFav) R.string.remove_favourite else R.string.add_favourite),
        icon = if (isFav) Icons.Default.FavoriteBorder else Icons.Default.Favorite,
        onClick = { toggleDiscoverFavourite(context, scene) },
    )
}

internal fun toggleDiscoverFavourite(
    context: android.content.Context,
    scene: DiscoverScene,
) {
    val nowFav = DiscoverFavouritesStore.toggle(scene)
    Toast
        .makeText(
            context,
            if (nowFav) R.string.added_to_favourites else R.string.removed_from_favourites,
            Toast.LENGTH_SHORT,
        ).show()
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun DiscoverSceneCard(
    scene: DiscoverScene,
    selected: Boolean,
    sent: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    customBadge: String? = null,
    whisparrStatus: WhisparrSceneStatus = WhisparrSceneStatus.UNKNOWN,
) {
    val tokens = LocalAppDesignTokens.current
    val globalCtx = LocalGlobalContext.current
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val cardShape = RoundedCornerShape(tokens.cardCornerRadius)
    val playVideoPreviews = globalCtx.preferences.interfacePreferences.playVideoPreviews
    val previewDelayMs = globalCtx.preferences.interfacePreferences.cardPreviewDelayMs

    var activePreview by remember(scene.id) { mutableStateOf<ResolvedScenePreview?>(null) }
    var previewError by remember(scene.id) { mutableStateOf(false) }
    var previewReady by remember(scene.id) { mutableStateOf(false) }

    LaunchedEffect(focused, scene.id, playVideoPreviews, previewError) {
        if (!focused || !playVideoPreviews || previewError) {
            activePreview = null
            previewReady = false
            return@LaunchedEffect
        }
        if (scene.localSceneId.isNullOrBlank() && scene.urls.isEmpty()) {
            return@LaunchedEffect
        }
        delay(previewDelayMs.coerceAtLeast(450L))
        activePreview = DiscoverPreviewResolver.resolvePreview(globalCtx.server, scene)
    }

    val borderStroke =
        when {
            focused -> BorderStroke(tokens.focusBorderWidth, tokens.focusBorder)
            selected -> BorderStroke(2.dp, tokens.accent)
            else -> BorderStroke(1.dp, tokens.subtleBorder)
        }
    val containerColor =
        when {
            selected -> tokens.accentMuted
            focused -> MaterialTheme.colorScheme.surfaceColorAtElevation(4.dp)
            else -> tokens.cardContainer
        }

    Column(
        modifier =
            modifier
                .fillMaxWidth()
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
            modifier =
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            val preview = activePreview
            val showVideo = focused && playVideoPreviews && preview != null && !previewError
            if (showVideo) {
                DiscoverVideoPreviewLayer(
                    preview = preview!!,
                    muted = true,
                    onPlaybackError = {
                        previewError = true
                        previewReady = false
                        activePreview = null
                    },
                    onFirstFrameReady = { ready -> previewReady = ready },
                )
            }
            if ((!showVideo || !previewReady) && !scene.imageUrl.isNullOrBlank()) {
                AsyncImage(
                    model = scene.imageUrl,
                    contentDescription = scene.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            if (showVideo && previewReady) {
                Box(
                    modifier =
                        Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                            .background(Color.Black.copy(alpha = 0.72f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = "PREVIEW",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = tokens.accent,
                    )
                }
            }

            // Two independent statuses: is it in the Stash library, and what is Whisparr doing with it.
            data class CardBadge(
                val text: String,
                val bg: Color,
                val fg: Color,
            )
            val inStash = !scene.localSceneId.isNullOrBlank()
            val badges =
                buildList {
                    add(
                        if (inStash) {
                            CardBadge(stringResource(R.string.discover_in_library), Color(0xFF15803D), Color.White)
                        } else {
                            CardBadge(stringResource(R.string.discover_missing), Color.Black.copy(alpha = 0.72f), Color.White)
                        },
                    )
                    val secondary =
                        when {
                            selected -> {
                                CardBadge("Selected ✓", tokens.accent, MaterialTheme.colorScheme.onPrimary)
                            }

                            whisparrStatus == WhisparrSceneStatus.HAS_FILE -> {
                                CardBadge(stringResource(R.string.discover_in_whisparr_file), Color(0xFF0F766E), Color.White)
                            }

                            whisparrStatus == WhisparrSceneStatus.MONITORED -> {
                                CardBadge(stringResource(R.string.discover_in_whisparr), Color(0xFF1D4ED8), Color.White)
                            }

                            whisparrStatus == WhisparrSceneStatus.UNMONITORED -> {
                                // Unmonitored + no file = parked in the Whisparr "download queue" for later.
                                CardBadge("Whisparr: Queued", Color(0xFF6D28D9), Color.White)
                            }

                            sent -> {
                                CardBadge("Sent to Whisparr ✓", Color(0xFF1F6E43), Color.White)
                            }

                            !customBadge.isNullOrBlank() -> {
                                CardBadge(customBadge, Color(0xFFB45309), Color.White)
                            }

                            else -> {
                                null
                            }
                        }
                    if (secondary != null) add(secondary)
                }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier =
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp),
            ) {
                badges.forEach { badge ->
                    Box(
                        modifier =
                            Modifier
                                .background(badge.bg, RoundedCornerShape(6.dp))
                                .padding(horizontal = 7.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = badge.text,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = badge.fg,
                        )
                    }
                }
            }
            if (focused && inStash && !selected) {
                // Make it obvious that OK jumps straight to the scene in the Stash library
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier =
                        Modifier
                            .align(Alignment.BottomStart)
                            .padding(6.dp)
                            .background(Color(0xFF15803D), RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.discover_open_in_library),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                    )
                }
            }

            val favouritesMap by DiscoverFavouritesStore.favourites.collectAsState()
            val isFavourite = remember(favouritesMap, scene.endpoint, scene.id) {
                DiscoverFavouritesStore.key(scene.endpoint, scene.id) in favouritesMap
            }
            if (isFavourite) {
                Box(
                    modifier =
                        Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp)
                            .background(Color.Black.copy(alpha = 0.72f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 5.dp, vertical = 3.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Favorite,
                        contentDescription = stringResource(R.string.remove_favourite),
                        tint = Color(0xFFE11D48),
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier.padding(10.dp),
        ) {
            Text(
                text = scene.title.ifBlank { scene.id },
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val meta =
                listOfNotNull(
                    scene.studio?.takeIf { it.isNotBlank() },
                    scene.date?.takeIf { it.isNotBlank() },
                    DiscoverUtils.formatDuration(scene.duration),
                ).joinToString(" • ")
            if (meta.isNotBlank()) {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (scene.performers.isNotEmpty()) {
                val perfLine =
                    scene.performers.take(3).joinToString(", ") +
                        if (scene.performers.size > 3) " +${scene.performers.size - 3}" else ""
                Text(
                    text = perfLine,
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DiscoverSceneDetailDialog(
    scene: DiscoverScene,
    boxName: String = "StashDB",
    whisparrConfig: WhisparrConfig?,
    whisparrClient: WhisparrClient,
    isSelected: Boolean,
    isSent: Boolean,
    onOpenLocalScene: (String) -> Unit,
    onOpenPerformer: ((DiscoverPerformerRef) -> Unit)? = null,
    onOpenStudio: ((DiscoverStudioOption) -> Unit)? = null,
    onToggleSelect: () -> Unit,
    onSent: () -> Unit,
    onOpenWhisparrSettings: () -> Unit,
    onDismissRequest: () -> Unit,
    initialWhisparrStatus: WhisparrSceneStatus = WhisparrSceneStatus.UNKNOWN,
    onRedownloadLocalScene: ((sceneId: String, sceneTitle: String) -> Unit)? = null,
) {
    val context = LocalContext.current
    val globalCtx = LocalGlobalContext.current
    val scope = rememberCoroutineScope()
    val primaryFocus = remember { FocusRequester() }
    val closeFocus = remember { FocusRequester() }

    var whisparrStatus by remember(scene.id, whisparrConfig, initialWhisparrStatus) {
        mutableStateOf(initialWhisparrStatus)
    }
    var sending by remember { mutableStateOf(false) }
    // Set when "Send to Whisparr" finds the scene is actually already in the Stash library
    var foundInStashId by remember(scene.id) { mutableStateOf<String?>(null) }
    var resolvedPreview by remember(scene.id) { mutableStateOf<ResolvedScenePreview?>(null) }
    var previewError by remember(scene.id) { mutableStateOf(false) }
    var previewReady by remember(scene.id) { mutableStateOf(false) }
    var previewMuted by remember(scene.id) { mutableStateOf(true) }

    LaunchedEffect(scene.id) {
        if (!scene.localSceneId.isNullOrBlank() || scene.urls.isNotEmpty()) {
            resolvedPreview = DiscoverPreviewResolver.resolvePreview(globalCtx.server, scene)
        }
    }

    LaunchedEffect(scene.id, whisparrConfig, initialWhisparrStatus) {
        if (whisparrConfig != null && scene.localSceneId == null && initialWhisparrStatus == WhisparrSceneStatus.UNKNOWN) {
            val fetched = whisparrClient.getSceneStatus(whisparrConfig, scene.id)
            whisparrStatus = fetched
            if (fetched != WhisparrSceneStatus.UNKNOWN) {
                WhisparrStatusCache.markStatus(whisparrConfig, scene.id, fetched)
            }
        }
    }

    LaunchedEffect(Unit) {
        primaryFocus.tryRequestFocus()
    }

    // Always show the whole cover: start at the very top, and snap back there whenever focus moves into the
    // header (otherwise the list only scrolls far enough to reveal the focused chip, cutting the cover off).
    val detailListState = rememberLazyListState()
    LaunchedEffect(scene.id) {
        withFrameNanos { }
        detailListState.scrollToItem(0)
    }

    BasicDialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        elevation = 8.dp,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier =
                Modifier
                    .fillMaxWidth(0.76f)
                    .fillMaxHeight(0.80f)
                    .padding(20.dp),
        ) {
            LazyColumn(
                state = detailListState,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) {
                item {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.Top,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .onFocusChanged {
                                    if (it.hasFocus) {
                                        scope.launch { detailListState.animateScrollToItem(0) }
                                    }
                                },
                    ) {
                        val activeDialogPreview = resolvedPreview?.takeIf { !previewError }
                        if (activeDialogPreview != null || !scene.imageUrl.isNullOrBlank()) {
                            Box(
                                modifier =
                                    Modifier
                                        .width(300.dp)
                                        .aspectRatio(16f / 9f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant),
                            ) {
                                if (activeDialogPreview != null) {
                                    DiscoverVideoPreviewLayer(
                                        preview = activeDialogPreview,
                                        muted = previewMuted,
                                        onPlaybackError = {
                                            previewError = true
                                            previewReady = false
                                        },
                                        onFirstFrameReady = { ready -> previewReady = ready },
                                    )
                                }
                                if ((activeDialogPreview == null || !previewReady) && !scene.imageUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = scene.imageUrl,
                                        contentDescription = scene.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                            }
                        }
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = scene.title.ifBlank { scene.id },
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            val meta =
                                listOfNotNull(
                                    scene.studio?.takeIf { it.isNotBlank() },
                                    scene.date?.takeIf { it.isNotBlank() },
                                    DiscoverUtils.formatDuration(scene.duration),
                                ).joinToString(" • ")
                            if (meta.isNotBlank()) {
                                Text(
                                    text = meta,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (activeDialogPreview != null) {
                                FilterChipButton(
                                    label = if (previewMuted) "Unmute preview" else "Mute preview",
                                    selected = !previewMuted,
                                    onClick = { previewMuted = !previewMuted },
                                )
                            }
                            if (whisparrConfig != null && scene.localSceneId == null) {
                                val statusLabel =
                                    when {
                                        isSent -> "Sent to Whisparr"
                                        whisparrStatus == WhisparrSceneStatus.HAS_FILE -> "Not in Stash  •  Whisparr: Downloaded (waiting for Stash scan)"
                                        whisparrStatus == WhisparrSceneStatus.MONITORED -> "Not in Stash  •  Whisparr: Wanted (not downloaded yet)"
                                        whisparrStatus == WhisparrSceneStatus.UNMONITORED -> "Not in Stash  •  Whisparr: Queued"
                                        whisparrStatus == WhisparrSceneStatus.NOT_IN_WHISPARR -> "Not in Stash  •  Not in Whisparr yet"
                                        else -> "Checking Whisparr…"
                                    }
                                Text(
                                    text = "Whisparr: $statusLabel",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = LocalAppDesignTokens.current.accent,
                                )
                            }
                        }
                    }
                }

                item(key = "studio_section") {
                    val studioOption = remember(scene) { scene.resolvedStudioOption() }
                    if (studioOption != null) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = stringResource(R.string.discover_studio_open_in_box, boxName),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Button(
                                onClick = { onOpenStudio?.invoke(studioOption) },
                                enabled = !sending && onOpenStudio != null,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Place,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = studioOption.name,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                item(key = "performers_section") {
                    val perfRefs = remember(scene) { scene.resolvedPerformerRefs() }
                    if (perfRefs.isNotEmpty()) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = stringResource(R.string.discover_performers_open_in_box, boxName),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                perfRefs.forEach { perf ->
                                    Button(
                                        onClick = { onOpenPerformer?.invoke(perf) },
                                        enabled = !sending && onOpenPerformer != null,
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Person,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = perf.name,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    } else if (scene.performers.isNotEmpty()) {
                        Text(
                            text = "Performers: ${scene.performers.joinToString(", ")}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                if (scene.tags.isNotEmpty()) {
                    item {
                        val preview = scene.tags.take(16).joinToString(", ")
                        val suffix = if (scene.tags.size > 16) " +${scene.tags.size - 16} more" else ""
                        Text(
                            text = "Tags (${scene.tags.size}): $preview$suffix",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (!scene.details.isNullOrBlank()) {
                    item {
                        Text(
                            text = scene.details,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                val openableLocalId = scene.localSceneId ?: foundInStashId
                if (openableLocalId != null) {
                    PrimaryActionButton(
                        onClick = { onOpenLocalScene(openableLocalId) },
                        modifier = Modifier.focusRequester(primaryFocus),
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.discover_open_in_library))
                    }
                    var refreshing by remember(openableLocalId) { mutableStateOf(false) }
                    // Scene is already in Stash: offer to fetch a fresh copy instead of a plain download.
                    // Adult-library only (Whisparr/StashDB tooling must not appear in Music & Events mode).
                    if (onRedownloadLocalScene != null && whisparrConfig != null && !globalCtx.server.serverPreferences.musicEventsMode) {
                        Button(
                            onClick = { onRedownloadLocalScene(openableLocalId, scene.title) },
                            enabled = !refreshing && !sending,
                            contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                        ) {
                            Icon(
                                imageVector = Icons.Default.Download,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.discover_redownload))
                        }
                    }
                    Button(
                        onClick = {
                            closeFocus.tryRequestFocus()
                            refreshing = true
                            scope.launch {
                                val result =
                                    withContext(Dispatchers.IO) {
                                        refreshSceneFromStashBox(
                                            server = globalCtx.server,
                                            sceneId = openableLocalId,
                                            preferredEndpoint = scene.endpoint,
                                            musicEventsMode = globalCtx.server.serverPreferences.musicEventsMode,
                                        )
                                    }
                                refreshing = false
                                Toast.makeText(context, result.message, Toast.LENGTH_LONG).show()

                                repeat(4) {
                                    withFrameNanos { }
                                    if (primaryFocus.tryRequestFocus()) return@launch
                                }
                            }
                        },
                        enabled = !refreshing && !sending,
                        contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text =
                                if (refreshing) {
                                    stringResource(R.string.refreshing)
                                } else {
                                    stringResource(R.string.discover_refresh_from_box, boxName)
                                },
                        )
                    }
                } else {
                    val alreadyInWhisparr =
                        isSent || whisparrStatus.isInWhisparr
                    // Whisparr never grabs a second copy while it still has a file, so only wanted/queued
                    // scenes can be searched again from here (replacing a file lives in the long-press
                    // re-download menu, which knows the local scene id).
                    val canRedownload =
                        alreadyInWhisparr && whisparrStatus != WhisparrSceneStatus.HAS_FILE
                    PrimaryActionButton(
                        onClick = {
                            if (whisparrConfig == null) {
                                onOpenWhisparrSettings()
                            } else if (canRedownload) {
                                closeFocus.tryRequestFocus()
                                sending = true
                                launchStartDownloads(scope, context, whisparrClient, whisparrConfig, listOf(scene.id)) { started ->
                                    sending = false
                                    if (started.isNotEmpty()) {
                                        whisparrStatus = WhisparrSceneStatus.MONITORED
                                    }
                                    scope.launch {
                                        repeat(4) {
                                            withFrameNanos { }
                                            if (primaryFocus.tryRequestFocus()) return@launch
                                        }
                                    }
                                }
                            } else {
                                // The send button disables itself while sending / once sent, which would drop focus
                                // out of the dialog; park focus on Close so OK/Back only closes this popup.
                                closeFocus.tryRequestFocus()
                                sending = true
                                scope.launch {
                                    val result = whisparrClient.sendScene(whisparrConfig, scene)
                                    sending = false
                                    Toast.makeText(context, result.message, Toast.LENGTH_LONG).show()
                                    if (result.inStashSceneId != null) {
                                        // Swap the send button for "Open in Stash" and focus it
                                        foundInStashId = result.inStashSceneId
                                        repeat(4) {
                                            withFrameNanos { }
                                            if (primaryFocus.tryRequestFocus()) return@launch
                                        }
                                        return@launch
                                    }
                                    if (result.success) {
                                        whisparrStatus = WhisparrSceneStatus.MONITORED
                                        onSent()
                                    }
                                    repeat(4) {
                                        withFrameNanos { }
                                        if (closeFocus.tryRequestFocus()) return@launch
                                    }
                                }
                            }
                        },
                        enabled = !sending && (!alreadyInWhisparr || canRedownload),
                        modifier = Modifier.focusRequester(primaryFocus),
                    ) {
                        Icon(
                            imageVector =
                                when {
                                    canRedownload -> Icons.Default.Download
                                    alreadyInWhisparr -> Icons.Default.Check
                                    else -> Icons.Default.Add
                                },
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text =
                                when {
                                    canRedownload && sending -> stringResource(R.string.discover_redownloading)
                                    canRedownload -> stringResource(R.string.discover_redownload)
                                    sending -> stringResource(R.string.discover_sending_to_whisparr)
                                    alreadyInWhisparr -> stringResource(R.string.discover_already_in_whisparr)
                                    else -> stringResource(R.string.discover_send_to_whisparr)
                                },
                        )
                    }

                    FilterChipButton(
                        label = if (isSelected) "Selected for Batch" else "Select for Batch",
                        selected = isSelected,
                        onClick = onToggleSelect,
                        enabled = !sending,
                    )

                    if (whisparrConfig != null) {
                        if (whisparrStatus == WhisparrSceneStatus.UNMONITORED) {
                            // Starting the download is the primary "Re-download" action now, so this
                            // branch only offers removing the scene from the Whisparr queue.
                            Button(
                                onClick = {
                                    closeFocus.tryRequestFocus()
                                    sending = true
                                    launchRemoveFromQueue(scope, context, whisparrClient, whisparrConfig, listOf(scene.id)) { removed ->
                                        sending = false
                                        if (removed.isNotEmpty()) whisparrStatus = WhisparrSceneStatus.NOT_IN_WHISPARR
                                    }
                                },
                                enabled = !sending,
                            ) {
                                Text("Remove from queue")
                            }
                        } else if (!alreadyInWhisparr) {
                            Button(
                                onClick = {
                                    closeFocus.tryRequestFocus()
                                    sending = true
                                    launchQueueScene(scope, context, whisparrClient, whisparrConfig, scene) { ok ->
                                        sending = false
                                        if (ok) whisparrStatus = WhisparrSceneStatus.UNMONITORED
                                    }
                                },
                                enabled = !sending,
                                contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Add to download queue")
                            }
                        }
                    }
                }

                val dialogFavourites by DiscoverFavouritesStore.favourites.collectAsState()
                val sceneIsFavourite = DiscoverFavouritesStore.key(scene.endpoint, scene.id) in dialogFavourites
                Button(
                    onClick = { toggleDiscoverFavourite(context, scene) },
                    contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                ) {
                    Icon(
                        imageVector = if (sceneIsFavourite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(if (sceneIsFavourite) R.string.remove_favourite else R.string.add_favourite))
                }

                Button(
                    onClick = { if (!sending) onDismissRequest() },
                    modifier = Modifier.focusRequester(closeFocus),
                ) {
                    Text(stringResource(R.string.close))
                }
            }
        }
    }
}

@Composable
private fun DiscoverStudioPickerDialog(
    box: StashBoxConfig,
    engine: DiscoverEngine,
    currentStudio: DiscoverStudioOption?,
    onSelectStudio: (DiscoverStudioOption?) -> Unit,
    onDismissRequest: () -> Unit,
) {
    var favoriteOnly by remember { mutableStateOf(false) }
    var searchTerm by remember { mutableStateOf("") }
    var showSearchInput by remember { mutableStateOf(false) }
    var studios by remember { mutableStateOf<List<DiscoverStudioOption>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val primaryFocus = remember { FocusRequester() }

    LaunchedEffect(box.endpoint, favoriteOnly, searchTerm) {
        loading = true
        errorMessage = null
        runCatching {
            if (searchTerm.isNotBlank()) {
                engine.searchStashBoxStudios(box = box, query = searchTerm)
            } else {
                engine.getLocalStudiosWithStashIds(endpoint = box.endpoint, favoriteOnly = favoriteOnly)
            }
        }.onSuccess { list ->
            studios = list
            loading = false
        }.onFailure { err ->
            errorMessage = err.localizedMessage ?: "Failed loading studios"
            loading = false
        }
    }

    LaunchedEffect(Unit) {
        primaryFocus.tryRequestFocus()
    }

    BasicDialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        elevation = 8.dp,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier =
                Modifier
                    .fillMaxWidth(0.72f)
                    .fillMaxHeight(0.82f)
                    .padding(18.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "${stringResource(R.string.discover_studio_filter)} — ${box.name}",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = { showSearchInput = true },
                    contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                    modifier = Modifier.focusRequester(primaryFocus),
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.discover_search_studios))
                }
                if (currentStudio != null) {
                    Button(
                        onClick = {
                            onSelectStudio(null)
                            onDismissRequest()
                        },
                    ) {
                        Text(stringResource(R.string.stashapp_actions_clear))
                    }
                }
                Button(onClick = onDismissRequest) {
                    Text(stringResource(R.string.close))
                }
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (searchTerm.isNotBlank()) {
                    item {
                        FilterChipButton(
                            label = "Search: \"$searchTerm\" (Clear)",
                            selected = true,
                            onClick = { searchTerm = "" },
                        )
                    }
                } else {
                    item {
                        FilterChipButton(
                            label = "My Studios",
                            selected = !favoriteOnly,
                            onClick = { favoriteOnly = false },
                        )
                    }
                    item {
                        FilterChipButton(
                            label = "Fav Studios",
                            selected = favoriteOnly,
                            onClick = { favoriteOnly = true },
                        )
                    }
                }
            }

            when {
                loading -> {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    ) {
                        CircularProgress()
                    }
                }

                errorMessage != null -> {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    ) {
                        Text(
                            text = errorMessage!!,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }

                studios.isEmpty() -> {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    ) {
                        Text(
                            text = "No matching studios found.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    ) {
                        items(
                            items = studios,
                            key = { "${it.stashId}:${it.name}" },
                        ) { option ->
                            val isChosen = currentStudio?.stashId == option.stashId
                            Button(
                                onClick = {
                                    onSelectStudio(option)
                                    onDismissRequest()
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (option.favorite) "★ ${option.name}" else option.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = if (isChosen) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        val sub =
                                            buildList {
                                                option.parentName?.let { add("Network: $it") }
                                                option.localSceneCount?.let { add("$it scenes in library") }
                                            }.joinToString(" • ")
                                        if (sub.isNotBlank()) {
                                            Text(
                                                text = sub,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    if (isChosen) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSearchInput) {
        InputTextDialog(
            onDismissRequest = { showSearchInput = false },
            action =
                InputTextAction(
                    title = stringResource(R.string.discover_search_studios),
                    value = searchTerm,
                    keyboardType = KeyboardType.Text,
                    onSubmit = { q ->
                        searchTerm = q.trim()
                    },
                ),
        )
    }
}

@Composable
internal fun WhisparrBatchConfirmDialog(
    config: WhisparrConfig,
    client: WhisparrClient,
    scenes: List<DiscoverScene>,
    onComplete: (Set<String>) -> Unit,
    onDismissRequest: () -> Unit,
    onQueued: ((Set<String>) -> Unit)? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sendFocus = remember { FocusRequester() }

    var profiles by remember { mutableStateOf<List<WhisparrProfile>>(emptyList()) }
    var rootFolders by remember { mutableStateOf<List<WhisparrRootFolder>>(emptyList()) }
    var selectedProfileId by remember { mutableStateOf(config.defaultProfileId) }
    var selectedRootFolder by remember { mutableStateOf(config.defaultRootFolder) }
    var loadingMeta by remember { mutableStateOf(true) }
    var sending by remember { mutableStateOf(false) }
    var progressText by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(config) {
        loadingMeta = true
        val loadedProfiles = runCatching { client.getQualityProfiles(config) }.getOrDefault(emptyList())
        val loadedFolders = runCatching { client.getRootFolders(config) }.getOrDefault(emptyList())
        profiles = loadedProfiles
        rootFolders = loadedFolders
        if (selectedProfileId == null) {
            selectedProfileId =
                loadedProfiles.firstOrNull { it.name.equals("Any", ignoreCase = true) }?.id
                    ?: loadedProfiles.firstOrNull()?.id
        }
        if (selectedRootFolder == null) {
            selectedRootFolder = loadedFolders.firstOrNull()?.path
        }
        loadingMeta = false
        sendFocus.tryRequestFocus()
    }

    BasicDialog(
        onDismissRequest = { if (!sending) onDismissRequest() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
        elevation = 8.dp,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier =
                Modifier
                    .fillMaxWidth(0.68f)
                    .fillMaxHeight(0.75f)
                    .padding(20.dp),
        ) {
            Text(
                text = "Send ${scenes.size} Scene${if (scenes.size == 1) "" else "s"} to Whisparr",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) {
                itemsIndexed(scenes.take(10)) { idx, s ->
                    val sub = listOfNotNull(s.studio, s.date).joinToString(" • ")
                    Text(
                        text = "${idx + 1}. ${s.title.ifBlank { s.id }}" + if (sub.isNotBlank()) " ($sub)" else "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (scenes.size > 10) {
                    item {
                        Text(
                            text = "+${scenes.size - 10} more scenes",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (profiles.isNotEmpty()) {
                    item {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Quality Profile",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(vertical = 4.dp),
                        ) {
                            itemsIndexed(profiles) { _, profile ->
                                FilterChipButton(
                                    label = profile.name,
                                    selected = selectedProfileId == profile.id,
                                    onClick = { selectedProfileId = profile.id },
                                    enabled = !sending,
                                )
                            }
                        }
                    }
                }

                if (rootFolders.isNotEmpty()) {
                    item {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Root Folder",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(vertical = 4.dp),
                        ) {
                            itemsIndexed(rootFolders) { _, folder ->
                                FilterChipButton(
                                    label = folder.path,
                                    selected = selectedRootFolder == folder.path,
                                    onClick = { selectedRootFolder = folder.path },
                                    enabled = !sending,
                                )
                            }
                        }
                    }
                }
            }

            if (loadingMeta) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgress(modifier = Modifier.size(18.dp), fillMaxSize = false)
                    Text(
                        text = "Loading Whisparr profiles…",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            progressText?.let { msg ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgress(modifier = Modifier.size(18.dp), fillMaxSize = false)
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodyMedium,
                        color = LocalAppDesignTokens.current.accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
                modifier = Modifier.fillMaxWidth(),
            ) {
                PrimaryActionButton(
                    onClick = {
                        sending = true
                        scope.launch {
                            val results =
                                client.sendScenesBatch(
                                    config = config,
                                    scenes = scenes,
                                    profileIdOverride = selectedProfileId,
                                    rootFolderOverride = selectedRootFolder,
                                ) { done, total, current ->
                                    if (done < total) {
                                        progressText = "Sending ${done + 1} of $total: $current"
                                    }
                                }
                            sending = false
                            val added = results.count { it.success && !it.alreadyExists }
                            val already = results.count { it.alreadyExists }
                            val inStash = results.count { it.inStashSceneId != null }
                            val failed = results.count { !it.success && it.inStashSceneId == null }
                            val firstError = results.firstOrNull { !it.success && it.inStashSceneId == null }?.message
                            val summary =
                                buildString {
                                    append("Sent $added")
                                    if (inStash > 0) append(", $inStash already in Stash (skipped)")
                                    if (already > 0) append(", $already already in Whisparr")
                                    if (failed > 0) {
                                        append(", $failed failed")
                                        if (!firstError.isNullOrBlank()) append(" ($firstError)")
                                    }
                                }
                            Toast.makeText(context, summary, Toast.LENGTH_LONG).show()
                            val succeededIds = results.filter { it.success }.map { it.sceneId }.toSet()
                            onComplete(succeededIds)
                        }
                    },
                    enabled = !sending && scenes.isNotEmpty(),
                    modifier = Modifier.focusRequester(sendFocus),
                ) {
                    Text(if (sending) stringResource(R.string.discover_sending_to_whisparr) else "Send All (${scenes.size})")
                }
                if (onQueued != null) {
                    // Park everything in Whisparr unmonitored (no search) to download at a later date.
                    Button(
                        onClick = {
                            sending = true
                            scope.launch {
                                val results =
                                    client.sendScenesBatch(
                                        config = config,
                                        scenes = scenes,
                                        profileIdOverride = selectedProfileId,
                                        rootFolderOverride = selectedRootFolder,
                                        queueOnly = true,
                                    ) { done, total, current ->
                                        if (done < total) {
                                            progressText = "Queueing ${done + 1} of $total: $current"
                                        }
                                    }
                                sending = false
                                val added = results.count { it.success && !it.alreadyExists }
                                val already = results.count { it.alreadyExists }
                                val inStash = results.count { it.inStashSceneId != null }
                                val failed = results.count { !it.success && it.inStashSceneId == null }
                                val firstError = results.firstOrNull { !it.success && it.inStashSceneId == null }?.message
                                val summary =
                                    buildString {
                                        append("Queued $added for later")
                                        if (inStash > 0) append(", $inStash already in Stash (skipped)")
                                        if (already > 0) append(", $already already in Whisparr")
                                        if (failed > 0) {
                                            append(", $failed failed")
                                            if (!firstError.isNullOrBlank()) append(" ($firstError)")
                                        }
                                    }
                                Toast.makeText(context, summary, Toast.LENGTH_LONG).show()
                                onQueued(results.filter { it.success }.map { it.sceneId }.toSet())
                            }
                        },
                        enabled = !sending && scenes.isNotEmpty(),
                    ) {
                        Text("Queue All for Later (${scenes.size})")
                    }
                }
                Button(
                    onClick = onDismissRequest,
                    enabled = !sending,
                ) {
                    Text(stringResource(R.string.stashapp_actions_cancel))
                }
            }
        }
    }
}

@Composable
internal fun WhisparrSettingsDialog(
    server: StashServer,
    initialConfig: WhisparrConfig?,
    client: WhisparrClient,
    onConfigUpdated: (WhisparrConfig?) -> Unit,
    onDismissRequest: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var url by remember { mutableStateOf(initialConfig?.url.orEmpty()) }
    var apiKey by remember { mutableStateOf(initialConfig?.apiKey.orEmpty()) }
    var selectedProfileId by remember { mutableStateOf(initialConfig?.defaultProfileId) }
    var selectedRootFolder by remember { mutableStateOf(initialConfig?.defaultRootFolder) }
    var profiles by remember { mutableStateOf<List<WhisparrProfile>>(emptyList()) }
    var rootFolders by remember { mutableStateOf<List<WhisparrRootFolder>>(emptyList()) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var testing by remember { mutableStateOf(false) }

    var editingUrl by remember { mutableStateOf(false) }
    var editingApiKey by remember { mutableStateOf(false) }

    fun testAndLoad() {
        val cleanedUrl = client.normalizeBaseUrl(url)
        val cleanedKey = apiKey.trim()
        if (cleanedUrl.isEmpty() || cleanedKey.isEmpty()) {
            statusMessage = "Enter both Whisparr URL and API key first."
            return
        }
        val probeCfg =
            WhisparrConfig(
                url = cleanedUrl,
                apiKey = cleanedKey,
                defaultProfileId = selectedProfileId,
                defaultRootFolder = selectedRootFolder,
            )
        testing = true
        statusMessage = null
        scope.launch {
            runCatching {
                val versionText = client.testConnection(probeCfg)
                val p = client.getQualityProfiles(probeCfg)
                val f = client.getRootFolders(probeCfg)
                Triple(versionText, p, f)
            }.onSuccess { (versionText, p, f) ->
                url = cleanedUrl
                apiKey = cleanedKey
                profiles = p
                rootFolders = f
                if (selectedProfileId == null) {
                    selectedProfileId =
                        p.firstOrNull { it.name.equals("Any", ignoreCase = true) }?.id
                            ?: p.firstOrNull()?.id
                }
                if (selectedRootFolder == null) {
                    selectedRootFolder = f.firstOrNull()?.path
                }
                statusMessage = "Connected: $versionText (${p.size} profiles, ${f.size} folders)"
                testing = false
            }.onFailure { err ->
                statusMessage = err.localizedMessage ?: "Connection failed"
                testing = false
            }
        }
    }

    LaunchedEffect(Unit) {
        if (url.isNotBlank() && apiKey.isNotBlank()) {
            testAndLoad()
        }
    }

    BasicDialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        elevation = 8.dp,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier =
                Modifier
                    .fillMaxWidth(0.70f)
                    .fillMaxHeight(0.78f)
                    .padding(20.dp),
        ) {
            Text(
                text = "Whisparr v3 Settings",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            val sourceNote =
                when {
                    WhisparrPreferences.loadLocalConfig(context) != null -> "Source: Saved on this TV"
                    initialConfig?.fromStashUiPlugin == true -> "Source: Synced from Stash UI plugin (Discover → Settings)"
                    else -> stringResource(R.string.discover_whisparr_not_configured)
                }
            Text(
                text = sourceNote,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) {
                item {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(onClick = { editingUrl = true }) {
                            Text("URL: ${url.ifBlank { "Set URL (e.g. http://192.168.1.172:6970)" }}")
                        }
                        Button(onClick = { editingApiKey = true }) {
                            val masked =
                                if (apiKey.length > 6) {
                                    "${apiKey.take(4)}…${apiKey.takeLast(4)}"
                                } else {
                                    apiKey.ifBlank { "Set API Key" }
                                }
                            Text("API Key: $masked")
                        }
                    }
                }

                statusMessage?.let { msg ->
                    item {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodyMedium,
                            color =
                                if (msg.startsWith("Connected")) {
                                    LocalAppDesignTokens.current.accent
                                } else {
                                    MaterialTheme.colorScheme.error
                                },
                        )
                    }
                }

                if (profiles.isNotEmpty()) {
                    item {
                        Text(
                            text = "Default Quality Profile",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(vertical = 4.dp),
                        ) {
                            itemsIndexed(profiles) { _, p ->
                                FilterChipButton(
                                    label = p.name,
                                    selected = selectedProfileId == p.id,
                                    onClick = { selectedProfileId = p.id },
                                )
                            }
                        }
                    }
                }

                if (rootFolders.isNotEmpty()) {
                    item {
                        Text(
                            text = "Default Root Folder",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(vertical = 4.dp),
                        ) {
                            itemsIndexed(rootFolders) { _, f ->
                                FilterChipButton(
                                    label = f.path,
                                    selected = selectedRootFolder == f.path,
                                    onClick = { selectedRootFolder = f.path },
                                )
                            }
                        }
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Button(
                    onClick = { testAndLoad() },
                    enabled = !testing,
                ) {
                    Text(if (testing) "Testing…" else "Test & Load")
                }
                Button(
                    onClick = {
                        WhisparrPreferences.clearLocalConfig(context)
                        scope.launch {
                            val resolved = WhisparrPreferences.resolveConfig(context, server)
                            url = resolved?.url.orEmpty()
                            apiKey = resolved?.apiKey.orEmpty()
                            selectedProfileId = resolved?.defaultProfileId
                            selectedRootFolder = resolved?.defaultRootFolder
                            onConfigUpdated(resolved)
                            Toast.makeText(context, "Cleared TV Whisparr settings", Toast.LENGTH_SHORT).show()
                        }
                    },
                    enabled = !testing,
                ) {
                    Text("Clear")
                }
                PrimaryActionButton(
                    onClick = {
                        val cleanedUrl = client.normalizeBaseUrl(url)
                        val cleanedKey = apiKey.trim()
                        if (cleanedUrl.isBlank() || cleanedKey.isBlank()) {
                            Toast.makeText(context, R.string.discover_whisparr_not_configured, Toast.LENGTH_SHORT).show()
                        } else {
                            WhisparrPreferences.saveLocalConfig(
                                context = context,
                                url = cleanedUrl,
                                apiKey = cleanedKey,
                                profileId = selectedProfileId,
                                rootFolder = selectedRootFolder,
                            )
                            onConfigUpdated(
                                WhisparrConfig(
                                    url = cleanedUrl,
                                    apiKey = cleanedKey,
                                    defaultProfileId = selectedProfileId,
                                    defaultRootFolder = selectedRootFolder,
                                    fromStashUiPlugin = false,
                                ),
                            )
                            Toast.makeText(context, "Whisparr settings saved", Toast.LENGTH_SHORT).show()
                            onDismissRequest()
                        }
                    },
                    enabled = !testing,
                ) {
                    Text("Save")
                }
                Button(onClick = onDismissRequest) {
                    Text(stringResource(R.string.close))
                }
            }
        }
    }

    if (editingUrl) {
        InputTextDialog(
            onDismissRequest = { editingUrl = false },
            action =
                InputTextAction(
                    title = "Whisparr URL",
                    value = url.ifBlank { "http://192.168.1.172:6970" },
                    keyboardType = KeyboardType.Uri,
                    onSubmit = { url = it.trim() },
                ),
        )
    }

    if (editingApiKey) {
        InputTextDialog(
            onDismissRequest = { editingApiKey = false },
            action =
                InputTextAction(
                    title = "Whisparr API Key",
                    value = apiKey,
                    keyboardType = KeyboardType.Text,
                    onSubmit = { apiKey = it.trim() },
                ),
        )
    }
}

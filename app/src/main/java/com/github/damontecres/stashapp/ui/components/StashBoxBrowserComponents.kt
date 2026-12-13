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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.surfaceColorAtElevation
import coil3.compose.AsyncImage
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.ui.LocalGlobalContext
import com.github.damontecres.stashapp.ui.compat.Button
import com.github.damontecres.stashapp.ui.compat.FilterChipButton
import com.github.damontecres.stashapp.ui.compat.PrimaryActionButton
import com.github.damontecres.stashapp.ui.components.filter.InputTextAction
import com.github.damontecres.stashapp.ui.components.filter.InputTextDialog
import com.github.damontecres.stashapp.ui.pages.DialogParams
import com.github.damontecres.stashapp.ui.theme.LocalAppDesignTokens
import com.github.damontecres.stashapp.ui.tryRequestFocus
import com.github.damontecres.stashapp.util.DiscoverEngine
import com.github.damontecres.stashapp.util.DiscoverLibraryFilter
import com.github.damontecres.stashapp.util.DiscoverPerformerRef
import com.github.damontecres.stashapp.util.DiscoverStudioOption
import com.github.damontecres.stashapp.util.DiscoverTrendingPerformer
import com.github.damontecres.stashapp.util.DiscoverUtils
import com.github.damontecres.stashapp.util.PerformerStashLink
import com.github.damontecres.stashapp.util.StashBoxConfig
import com.github.damontecres.stashapp.util.StashBoxPerformerProfile
import com.github.damontecres.stashapp.util.StashBoxPerformerSort
import com.github.damontecres.stashapp.util.StashBoxPerformerStudioCount
import com.github.damontecres.stashapp.util.StashBoxStudioProfile
import com.github.damontecres.stashapp.util.StashBoxStudioSort
import com.github.damontecres.stashapp.util.StashServer
import com.github.damontecres.stashapp.util.StudioStashLink
import kotlinx.coroutines.launch
import kotlinx.coroutines.yield

private enum class StashDbDirectoryTab(
    val label: String,
) {
    STUDIOS("Studios"),
    ARTISTS("Artists"),
    SCENES("Scenes"),
}

private enum class StashDbStudioDirectoryScope(
    val label: String,
) {
    ALL("All StashDB"),
    NETWORKS("Networks Only"),
    MY_LIBRARY("My Library"),
    FAVORITES("Favourites"),
}

private enum class StashDbGenderChoice(
    val apiValue: String?,
    val label: String,
) {
    ALL(null, "All"),
    FEMALE("FEMALE", "Female"),
    MALE("MALE", "Male"),
}

private enum class StudioProfileTab(
    val label: String,
) {
    SCENES("Scenes"),
    ARTISTS("Artists"),
}

private enum class PerformerProfileTab(
    val label: String,
) {
    SCENES("Scenes"),
    STUDIOS("Studios"),
    CO_STARS("Co-stars"),
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun DiscoverStudioCard(
    studio: DiscoverStudioOption,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    badgeText: String? = null,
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
            contentAlignment = Alignment.Center,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(Color(0xFF10131A)),
        ) {
            if (!studio.imageUrl.isNullOrBlank()) {
                AsyncImage(
                    model = studio.imageUrl,
                    contentDescription = studio.name,
                    contentScale = ContentScale.Fit,
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                )
            } else {
                val initials =
                    studio.name
                        .split(" ")
                        .filter { it.isNotBlank() }
                        .take(2)
                        .joinToString("") { it.first().uppercaseChar().toString() }
                        .ifBlank { "?" }
                Text(
                    text = initials,
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = tokens.accent.copy(alpha = 0.85f),
                )
            }

            if (studio.favorite) {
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

            val resolvedBadge =
                badgeText ?: studio.localSceneCount?.takeIf { it > 0 }?.let { "$it local" }
            if (!resolvedBadge.isNullOrBlank()) {
                Box(
                    modifier =
                        Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .background(tokens.accent, RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = resolvedBadge,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                }
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.padding(10.dp),
        ) {
            Text(
                text = studio.name,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!studio.parentName.isNullOrBlank()) {
                Text(
                    text = "Network: ${studio.parentName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
internal fun StashDbDirectoryView(
    server: StashServer,
    boxes: List<StashBoxConfig>,
    activeBox: StashBoxConfig,
    onOpenLocalScene: (String) -> Unit,
    onOpenPerformer: (DiscoverPerformerRef, String) -> Unit,
    onOpenStudio: (DiscoverStudioOption, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var subTab by remember { mutableStateOf(StashDbDirectoryTab.STUDIOS) }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            StashDbDirectoryTab.entries.forEach { tab ->
                FilterChipButton(
                    label = tab.label,
                    selected = subTab == tab,
                    onClick = { subTab = tab },
                )
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = stringResource(R.string.discover_stashdb_tip),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (subTab) {
                StashDbDirectoryTab.STUDIOS -> {
                    StashDbStudiosDirectory(
                        server = server,
                        box = activeBox,
                        onOpenStudio = { opt -> onOpenStudio(opt, activeBox.endpoint) },
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                StashDbDirectoryTab.ARTISTS -> {
                    StashBoxPerformerDirectoryGrid(
                        server = server,
                        box = activeBox,
                        studioId = null,
                        performedWithId = null,
                        searchButtonLabel = stringResource(R.string.discover_search_artists),
                        emptyMessage = stringResource(R.string.discover_no_artists_found),
                        onOpenPerformer = { perf -> onOpenPerformer(perf, activeBox.endpoint) },
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                StashDbDirectoryTab.SCENES -> {
                    StashBoxSceneBrowser(
                        server = server,
                        boxes = boxes,
                        initialBoxEndpoint = activeBox.endpoint,
                        onOpenLocalScene = onOpenLocalScene,
                        onOpenPerformer = onOpenPerformer,
                        onOpenStudio = onOpenStudio,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }
}

@Composable
internal fun StashDbStudiosDirectory(
    server: StashServer,
    box: StashBoxConfig,
    onOpenStudio: (DiscoverStudioOption) -> Unit,
    modifier: Modifier = Modifier,
    stateKey: String? = null,
) {
    val context = LocalContext.current
    val navigationManager = LocalGlobalContext.current.navigationManager
    var longPressMenu by remember { mutableStateOf<DialogParams?>(null) }
    val scope = rememberCoroutineScope()
    val engine = remember(server) { DiscoverEngine(server) }
    val restored = remember(stateKey) { stateKey?.let { DiscoverBreadcrumbStore.getStudioDirectorySnapshot(it) } }

    var studioScope by remember(stateKey) {
        mutableStateOf(
            restored?.scopeName?.let { n -> StashDbStudioDirectoryScope.entries.firstOrNull { it.name == n } }
                ?: StashDbStudioDirectoryScope.ALL,
        )
    }
    var sort by remember(stateKey) {
        mutableStateOf(
            restored?.sortName?.let { n -> StashBoxStudioSort.entries.firstOrNull { it.name == n } }
                ?: StashBoxStudioSort.NAME,
        )
    }
    var searchQuery by remember(stateKey) { mutableStateOf(restored?.searchQuery ?: "") }
    var showSearchDialog by remember { mutableStateOf(false) }

    var studios by remember(stateKey) { mutableStateOf(restored?.items ?: emptyList()) }
    var page by remember(stateKey) { mutableIntStateOf(restored?.currentPage ?: 0) }
    var totalCount by remember(stateKey) { mutableIntStateOf(restored?.totalCount ?: 0) }
    var loadingInitial by remember { mutableStateOf(false) }
    var loadingMore by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var generation by remember { mutableIntStateOf(0) }
    val gridState =
        rememberLazyGridState(
            initialFirstVisibleItemIndex = restored?.firstVisibleItemIndex ?: 0,
            initialFirstVisibleItemScrollOffset = restored?.firstVisibleItemScrollOffset ?: 0,
        )
    var loadMoreFocused by remember { mutableStateOf(false) }
    var lastFocusedStudioId by remember(stateKey) { mutableStateOf(restored?.focusedItemId) }
    var pendingFocusKey by remember(stateKey) { mutableStateOf(restored?.focusedItemId) }
    var restoredSignature by remember(stateKey) { mutableStateOf(restored?.paramsSignature) }
    val pendingFocusRequester = remember { FocusRequester() }
    val topControlFocus = remember { FocusRequester() }

    val currentSignature =
        DiscoverBreadcrumbStore.buildDirectoryParamsSignature(
            boxEndpoint = box.endpoint,
            sortName = sort.name,
            scopeName = studioScope.name,
            searchQuery = searchQuery,
        )

    fun saveSnapshot() {
        val key = stateKey ?: return
        DiscoverBreadcrumbStore.saveStudioDirectorySnapshot(
            key,
            DiscoverDirectorySnapshot(
                paramsSignature = currentSignature,
                items = studios,
                currentPage = page,
                totalCount = totalCount,
                searchQuery = searchQuery,
                sortName = sort.name,
                scopeName = studioScope.name,
                firstVisibleItemIndex = gridState.firstVisibleItemIndex,
                firstVisibleItemScrollOffset = gridState.firstVisibleItemScrollOffset,
                focusedItemId = lastFocusedStudioId,
            ),
        )
    }
    val latestSave = rememberUpdatedState(::saveSnapshot)
    DisposableEffect(stateKey) {
        onDispose { latestSave.value() }
    }

    BackHandler(enabled = gridState.firstVisibleItemIndex > 0) {
        scope.launch {
            gridState.scrollToItem(0)
            repeat(4) {
                withFrameNanos { }
                if (topControlFocus.tryRequestFocus()) return@launch
            }
        }
    }

    val jumpToTop: () -> Unit = {
        val firstStudioId = studios.firstOrNull()?.stashId
        lastFocusedStudioId = firstStudioId
        pendingFocusKey = null
        scope.launch {
            gridState.scrollToItem(0)
            if (firstStudioId != null) {
                pendingFocusKey = firstStudioId
            } else {
                repeat(4) {
                    withFrameNanos { }
                    if (topControlFocus.tryRequestFocus()) return@launch
                }
            }
        }
    }

    fun loadFirstPage() {
        val gen = ++generation
        loadingInitial = true
        loadingMore = false
        loadMoreFocused = false
        pendingFocusKey = null
        errorMessage = null
        studios = emptyList()
        page = 0
        totalCount = 0

        scope.launch {
            runCatching {
                when (studioScope) {
                    StashDbStudioDirectoryScope.MY_LIBRARY,
                    StashDbStudioDirectoryScope.FAVORITES,
                    -> {
                        val local =
                            engine.getLocalStudiosWithStashIds(
                                endpoint = box.endpoint,
                                favoriteOnly = studioScope == StashDbStudioDirectoryScope.FAVORITES,
                            )
                        val q = searchQuery.trim()
                        val filtered =
                            if (q.isEmpty()) local else local.filter { it.name.contains(q, ignoreCase = true) }
                        Triple(filtered, filtered.size, 1)
                    }

                    StashDbStudioDirectoryScope.ALL,
                    StashDbStudioDirectoryScope.NETWORKS,
                    -> {
                        val res =
                            engine.queryStudiosPage(
                                box = box,
                                page = 1,
                                perPage = 30,
                                sort = sort,
                                searchName = searchQuery.takeIf { it.isNotBlank() },
                                hasParent = if (studioScope == StashDbStudioDirectoryScope.NETWORKS) false else null,
                            )
                        Triple(res.studios, res.count, res.page)
                    }
                }
            }.onSuccess { (list, count, loadedPage) ->
                if (gen != generation) return@onSuccess
                studios = list
                totalCount = count
                page = loadedPage
                loadingInitial = false
            }.onFailure { err ->
                if (gen != generation) return@onFailure
                errorMessage = err.localizedMessage ?: "Failed loading studios from ${box.name}"
                loadingInitial = false
            }
        }
    }

    fun loadNextPage() {
        if (studioScope == StashDbStudioDirectoryScope.MY_LIBRARY || studioScope == StashDbStudioDirectoryScope.FAVORITES) {
            return
        }
        if (loadingInitial || loadingMore || studios.size >= totalCount) return
        val gen = generation
        val nextPage = page + 1
        loadingMore = true

        scope.launch {
            runCatching {
                engine.queryStudiosPage(
                    box = box,
                    page = nextPage,
                    perPage = 30,
                    sort = sort,
                    searchName = searchQuery.takeIf { it.isNotBlank() },
                    hasParent = if (studioScope == StashDbStudioDirectoryScope.NETWORKS) false else null,
                )
            }.onSuccess { res ->
                if (gen != generation) return@onSuccess
                val existingIds = studios.map { it.stashId }.toSet()
                val appended = res.studios.filterNot { it.stashId in existingIds }
                val previousLastId = studios.lastOrNull()?.stashId
                studios = studios + appended
                page = res.page
                totalCount = res.count
                loadingMore = false
                pendingFocusKey =
                    DiscoverUtils.resolvePostLoadFocusKey(
                        wasLoadMoreFocused = loadMoreFocused,
                        firstAppendedKey = appended.firstOrNull()?.stashId,
                        lastVisibleFallbackKey = previousLastId,
                    )
            }.onFailure { err ->
                if (gen != generation) return@onFailure
                loadingMore = false
                Toast.makeText(context, err.localizedMessage ?: "Failed loading more studios", Toast.LENGTH_SHORT).show()
            }
        }
    }

    LaunchedEffect(box.endpoint, studioScope, sort, searchQuery) {
        if (restoredSignature != null && restoredSignature == currentSignature && studios.isNotEmpty()) {
            restoredSignature = null
            pendingFocusKey = lastFocusedStudioId
        } else {
            restoredSignature = null
            loadFirstPage()
        }
    }

    LaunchedEffect(gridState, studios.size, totalCount, studioScope, loadingInitial, loadingMore) {
        if (studioScope != StashDbStudioDirectoryScope.ALL && studioScope != StashDbStudioDirectoryScope.NETWORKS) {
            return@LaunchedEffect
        }
        snapshotFlow { gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1 }
            .collect { lastIdx ->
                if (DiscoverUtils.shouldAutoLoadMore(lastIdx, studios.size, totalCount, loadingInitial, loadingMore)) {
                    loadNextPage()
                }
            }
    }

    LaunchedEffect(pendingFocusKey, studios.size) {
        val target = pendingFocusKey ?: return@LaunchedEffect
        val idx = studios.indexOfFirst { it.stashId == target }
        if (idx >= 0) {
            if (gridState.layoutInfo.visibleItemsInfo.none { it.index == idx }) {
                gridState.scrollToItem(idx)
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

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier,
    ) {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            contentPadding = PaddingValues(vertical = 2.dp),
        ) {
            item(key = "st_search") {
                Button(
                    onClick = { showSearchDialog = true },
                    contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                    modifier = Modifier.focusRequester(topControlFocus),
                ) {
                    Icon(imageVector = Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (searchQuery.isNotBlank()) "\"$searchQuery\"" else stringResource(R.string.discover_search_studios))
                }
            }
            if (searchQuery.isNotBlank()) {
                item(key = "st_clear") {
                    Button(
                        onClick = { searchQuery = "" },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    ) {
                        Icon(imageVector = Icons.Default.Clear, contentDescription = stringResource(R.string.stashapp_actions_clear), modifier = Modifier.size(16.dp))
                    }
                }
            }
            itemsIndexed(StashDbStudioDirectoryScope.entries, key = { _, s -> "sc:${s.name}" }) { _, s ->
                FilterChipButton(
                    label = s.label,
                    selected = studioScope == s,
                    onClick = { studioScope = s },
                )
            }
            if (studioScope == StashDbStudioDirectoryScope.ALL || studioScope == StashDbStudioDirectoryScope.NETWORKS) {
                item(key = "st_div") { Spacer(Modifier.width(6.dp)) }
                itemsIndexed(StashBoxStudioSort.entries, key = { _, so -> "so:${so.name}" }) { _, so ->
                    FilterChipButton(
                        label = so.label,
                        selected = sort == so,
                        onClick = { sort = so },
                    )
                }
            }
            item(key = "st_refresh") {
                Button(
                    onClick = { loadFirstPage() },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                ) {
                    Icon(imageVector = Icons.Default.Refresh, contentDescription = stringResource(R.string.refresh), modifier = Modifier.size(16.dp))
                }
            }
        }

        if (totalCount > 0) {
            Text(
                text = "${box.name}: $totalCount studios (${studios.size} loaded)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when {
                loadingInitial -> {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        CircularProgress()
                    }
                }

                errorMessage != null -> {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxSize().padding(24.dp),
                    ) {
                        Text(errorMessage!!, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.error)
                        Button(onClick = { loadFirstPage() }) {
                            Text(stringResource(R.string.refresh))
                        }
                    }
                }

                studios.isEmpty() -> {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().padding(24.dp)) {
                        Text(
                            text = stringResource(R.string.discover_no_studios_found),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                else -> {
                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Adaptive(minSize = 210.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(
                            items = studios,
                            key = { "dir_studio:${it.stashId}" },
                        ) { studioOpt ->
                            val studioModifier =
                                Modifier
                                    .onFocusChanged {
                                        if (it.isFocused) {
                                            lastFocusedStudioId = studioOpt.stashId
                                        }
                                    }.let { base ->
                                        if (studioOpt.stashId == pendingFocusKey) {
                                            base.focusRequester(pendingFocusRequester)
                                        } else {
                                            base
                                        }
                                    }
                            val openStudioAction: () -> Unit = {
                                lastFocusedStudioId = studioOpt.stashId
                                saveSnapshot()
                                onOpenStudio(studioOpt)
                            }
                            DiscoverStudioCard(
                                studio = studioOpt,
                                modifier = studioModifier,
                                onClick = openStudioAction,
                                onLongClick = {
                                    lastFocusedStudioId = studioOpt.stashId
                                    val studioIdx = studios.indexOfFirst { it.stashId == studioOpt.stashId }
                                    val canScrollTop =
                                        gridState.firstVisibleItemIndex > 0 ||
                                            gridState.firstVisibleItemScrollOffset > 0 ||
                                            studioIdx > 0
                                    longPressMenu =
                                        DialogParams(
                                            fromLongClick = true,
                                            title = studioOpt.name,
                                            items =
                                                buildList {
                                                    add(
                                                        DialogItem(
                                                            text = context.getString(R.string.go_to),
                                                            icon = Icons.Default.Info,
                                                            onClick = openStudioAction,
                                                        ).copy(column = DialogActionColumn.LEFT),
                                                    )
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

                        if ((studioScope == StashDbStudioDirectoryScope.ALL || studioScope == StashDbStudioDirectoryScope.NETWORKS) &&
                            studios.size < totalCount
                        ) {
                            item(
                                key = "load_more_footer",
                                span = { GridItemSpan(maxLineSpan) },
                            ) {
                                DiscoverLoadMoreFooterButton(
                                    loadedCount = studios.size,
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

    if (showSearchDialog) {
        InputTextDialog(
            onDismissRequest = { showSearchDialog = false },
            action =
                InputTextAction(
                    title = stringResource(R.string.discover_search_studios),
                    value = searchQuery,
                    keyboardType = KeyboardType.Text,
                    onSubmit = { searchQuery = it.trim() },
                ),
        )
    }
}

@Composable
internal fun StashBoxPerformerDirectoryGrid(
    server: StashServer,
    box: StashBoxConfig,
    studioId: String?,
    performedWithId: String?,
    searchButtonLabel: String,
    emptyMessage: String,
    onOpenPerformer: (DiscoverPerformerRef) -> Unit,
    modifier: Modifier = Modifier,
    stateKey: String? = null,
    headerItems: (LazyGridScope.() -> Unit)? = null,
    headerItemCount: Int = 0,
) {
    val context = LocalContext.current
    val navigationManager = LocalGlobalContext.current.navigationManager
    var longPressMenu by remember { mutableStateOf<DialogParams?>(null) }
    val scope = rememberCoroutineScope()
    val engine = remember(server) { DiscoverEngine(server) }
    val restored = remember(stateKey) { stateKey?.let { DiscoverBreadcrumbStore.getPerformerDirectorySnapshot(it) } }

    val sortOptions = remember(performedWithId) { DiscoverUtils.availablePerformerSorts(performedWithId) }
    var sort by remember(studioId, performedWithId, stateKey) {
        mutableStateOf(
            restored?.sortName?.let { n -> sortOptions.firstOrNull { it.name == n } }
                ?: DiscoverUtils.defaultPerformerDirectorySort(studioId, performedWithId),
        )
    }
    var genderChoice by remember(stateKey) {
        mutableStateOf(
            restored?.genderName?.let { n -> StashDbGenderChoice.entries.firstOrNull { it.name == n } }
                ?: StashDbGenderChoice.ALL,
        )
    }
    var searchQuery by remember(stateKey) { mutableStateOf(restored?.searchQuery ?: "") }
    var showSearchDialog by remember { mutableStateOf(false) }

    var performers by remember(stateKey) { mutableStateOf(restored?.items ?: emptyList()) }
    var page by remember(stateKey) { mutableIntStateOf(restored?.currentPage ?: 0) }
    var totalCount by remember(stateKey) { mutableIntStateOf(restored?.totalCount ?: 0) }
    var loadingInitial by remember { mutableStateOf(false) }
    var loadingMore by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var generation by remember { mutableIntStateOf(0) }
    val gridState =
        rememberLazyGridState(
            initialFirstVisibleItemIndex = restored?.firstVisibleItemIndex ?: 0,
            initialFirstVisibleItemScrollOffset = restored?.firstVisibleItemScrollOffset ?: 0,
        )
    var loadMoreFocused by remember { mutableStateOf(false) }
    var lastFocusedPerformerId by remember(stateKey) { mutableStateOf(restored?.focusedItemId) }
    var pendingFocusKey by remember(stateKey) { mutableStateOf(restored?.focusedItemId) }
    var restoredSignature by remember(stateKey) { mutableStateOf(restored?.paramsSignature) }
    val pendingFocusRequester = remember { FocusRequester() }
    val topControlFocus = remember { FocusRequester() }

    val currentSignature =
        DiscoverBreadcrumbStore.buildDirectoryParamsSignature(
            boxEndpoint = box.endpoint,
            studioId = studioId,
            performedWithId = performedWithId,
            sortName = sort.name,
            scopeName = "DIRECTORY",
            genderName = genderChoice.name,
            searchQuery = searchQuery,
        )

    fun saveSnapshot() {
        val key = stateKey ?: return
        DiscoverBreadcrumbStore.savePerformerDirectorySnapshot(
            key,
            DiscoverDirectorySnapshot(
                paramsSignature = currentSignature,
                items = performers,
                currentPage = page,
                totalCount = totalCount,
                searchQuery = searchQuery,
                sortName = sort.name,
                scopeName = "DIRECTORY",
                genderName = genderChoice.name,
                firstVisibleItemIndex = gridState.firstVisibleItemIndex,
                firstVisibleItemScrollOffset = gridState.firstVisibleItemScrollOffset,
                focusedItemId = lastFocusedPerformerId,
            ),
        )
    }
    val latestSave = rememberUpdatedState(::saveSnapshot)
    DisposableEffect(stateKey) {
        onDispose { latestSave.value() }
    }

    BackHandler(enabled = gridState.firstVisibleItemIndex > 0) {
        scope.launch {
            gridState.scrollToItem(0)
            repeat(4) {
                withFrameNanos { }
                if (topControlFocus.tryRequestFocus()) return@launch
            }
        }
    }

    val jumpToTop: () -> Unit = {
        val firstPerformerId = performers.firstOrNull()?.stashId
        lastFocusedPerformerId = firstPerformerId
        pendingFocusKey = null
        scope.launch {
            gridState.scrollToItem(0)
            if (firstPerformerId != null) {
                pendingFocusKey = firstPerformerId
            } else {
                repeat(4) {
                    withFrameNanos { }
                    if (topControlFocus.tryRequestFocus()) return@launch
                }
            }
        }
    }

    fun loadFirstPage() {
        val gen = ++generation
        loadingInitial = true
        loadingMore = false
        loadMoreFocused = false
        pendingFocusKey = null
        errorMessage = null
        performers = emptyList()
        page = 0
        totalCount = 0

        scope.launch {
            runCatching {
                engine.queryPerformersPage(
                    box = box,
                    page = 1,
                    perPage = 30,
                    sort = sort,
                    searchName = searchQuery.takeIf { it.isNotBlank() },
                    studioId = studioId,
                    performedWithId = performedWithId,
                    gender = genderChoice.apiValue,
                )
            }.onSuccess { res ->
                if (gen != generation) return@onSuccess
                performers = res.performers
                totalCount = res.count
                page = res.page
                loadingInitial = false
            }.onFailure { err ->
                if (gen != generation) return@onFailure
                errorMessage = err.localizedMessage ?: "Failed loading artists from ${box.name}"
                loadingInitial = false
            }
        }
    }

    fun loadNextPage() {
        if (loadingInitial || loadingMore || performers.size >= totalCount) return
        val gen = generation
        val nextPage = page + 1
        loadingMore = true

        scope.launch {
            runCatching {
                engine.queryPerformersPage(
                    box = box,
                    page = nextPage,
                    perPage = 30,
                    sort = sort,
                    searchName = searchQuery.takeIf { it.isNotBlank() },
                    studioId = studioId,
                    performedWithId = performedWithId,
                    gender = genderChoice.apiValue,
                )
            }.onSuccess { res ->
                if (gen != generation) return@onSuccess
                val existingIds = performers.map { it.stashId }.toSet()
                val appended = res.performers.filterNot { it.stashId in existingIds }
                val previousLastId = performers.lastOrNull()?.stashId
                performers = performers + appended
                page = res.page
                totalCount = res.count
                loadingMore = false
                pendingFocusKey =
                    DiscoverUtils.resolvePostLoadFocusKey(
                        wasLoadMoreFocused = loadMoreFocused,
                        firstAppendedKey = appended.firstOrNull()?.stashId,
                        lastVisibleFallbackKey = previousLastId,
                    )
            }.onFailure { err ->
                if (gen != generation) return@onFailure
                loadingMore = false
                Toast.makeText(context, err.localizedMessage ?: "Failed loading more artists", Toast.LENGTH_SHORT).show()
            }
        }
    }

    LaunchedEffect(box.endpoint, studioId, performedWithId, sort, genderChoice, searchQuery) {
        if (restoredSignature != null && restoredSignature == currentSignature && performers.isNotEmpty()) {
            restoredSignature = null
            pendingFocusKey = lastFocusedPerformerId
        } else {
            restoredSignature = null
            loadFirstPage()
        }
    }

    val totalHeaderItems = headerItemCount + 1 + if (totalCount > 0) 1 else 0

    LaunchedEffect(gridState, performers.size, totalCount, loadingInitial, loadingMore, totalHeaderItems) {
        snapshotFlow { gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1 }
            .collect { lastIdx ->
                if (DiscoverUtils.shouldAutoLoadMore(
                        lastVisibleIndex = lastIdx,
                        loadedCount = performers.size,
                        totalCount = totalCount,
                        loadingInitial = loadingInitial,
                        loadingMore = loadingMore,
                        headerItemCount = totalHeaderItems,
                    )
                ) {
                    loadNextPage()
                }
            }
    }

    LaunchedEffect(pendingFocusKey, performers.size) {
        val target = pendingFocusKey ?: return@LaunchedEffect
        val idx = performers.indexOfFirst { it.stashId == target }
        if (idx >= 0) {
            val gridIdx = totalHeaderItems + idx
            if (gridState.layoutInfo.visibleItemsInfo.none { it.index == gridIdx }) {
                gridState.scrollToItem(gridIdx)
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

    LazyVerticalGrid(
        state = gridState,
        columns = GridCells.Adaptive(minSize = 150.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 16.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        headerItems?.invoke(this)

        item(key = "perf_dir_controls", span = { GridItemSpan(maxLineSpan) }) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                contentPadding = PaddingValues(vertical = 2.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                item(key = "perf_search") {
                    Button(
                        onClick = { showSearchDialog = true },
                        contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                        modifier = Modifier.focusRequester(topControlFocus),
                    ) {
                        Icon(imageVector = Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (searchQuery.isNotBlank()) "\"$searchQuery\"" else searchButtonLabel)
                    }
                }
                if (searchQuery.isNotBlank()) {
                    item(key = "perf_clear") {
                        Button(
                            onClick = { searchQuery = "" },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        ) {
                            Icon(imageVector = Icons.Default.Clear, contentDescription = stringResource(R.string.stashapp_actions_clear), modifier = Modifier.size(16.dp))
                        }
                    }
                }
                itemsIndexed(sortOptions, key = { _, s -> "psort:${s.name}" }) { _, s ->
                    FilterChipButton(
                        label = s.label,
                        selected = sort == s,
                        onClick = { sort = s },
                    )
                }
                item(key = "perf_div") { Spacer(Modifier.width(6.dp)) }
                itemsIndexed(StashDbGenderChoice.entries, key = { _, g -> "pgend:${g.name}" }) { _, g ->
                    FilterChipButton(
                        label = g.label,
                        selected = genderChoice == g,
                        onClick = { genderChoice = g },
                    )
                }
                item(key = "perf_refresh") {
                    Button(
                        onClick = { loadFirstPage() },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    ) {
                        Icon(imageVector = Icons.Default.Refresh, contentDescription = stringResource(R.string.refresh), modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        if (totalCount > 0) {
            item(key = "perf_dir_count", span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    text = "$totalCount artists (${performers.size} loaded)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        when {
            loadingInitial -> {
                item(key = "perf_dir_loading", span = { GridItemSpan(maxLineSpan) }) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().height(180.dp)) {
                        CircularProgress()
                    }
                }
            }

            errorMessage != null -> {
                item(key = "perf_dir_error", span = { GridItemSpan(maxLineSpan) }) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                    ) {
                        Text(errorMessage!!, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.error)
                        Button(onClick = { loadFirstPage() }) {
                            Text(stringResource(R.string.refresh))
                        }
                    }
                }
            }

            performers.isEmpty() -> {
                item(key = "perf_dir_empty", span = { GridItemSpan(maxLineSpan) }) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().padding(24.dp)) {
                        Text(
                            text = emptyMessage,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            else -> {
                items(
                    items = performers,
                    key = { "dir_perf:${it.stashId}" },
                ) { tp ->
                    val subParts =
                        listOfNotNull(
                            tp.gender?.lowercase()?.replaceFirstChar { it.uppercaseChar() },
                            tp.birthDate,
                        ).joinToString(" · ")
                    val perfCardModifier =
                        Modifier
                            .onFocusChanged {
                                if (it.isFocused) {
                                    lastFocusedPerformerId = tp.stashId
                                }
                            }.let { base ->
                                if (tp.stashId == pendingFocusKey) {
                                    base.focusRequester(pendingFocusRequester)
                                } else {
                                    base
                                }
                            }
                    val openPerformerAction: () -> Unit = {
                        lastFocusedPerformerId = tp.stashId
                        saveSnapshot()
                        onOpenPerformer(
                            DiscoverPerformerRef(
                                stashId = tp.stashId,
                                name = tp.name,
                                imageUrl = tp.imageUrl,
                            ),
                        )
                    }
                    DiscoverPerformerCard(
                        name = tp.name,
                        imageUrl = tp.imageUrl,
                        badgeText =
                            DiscoverUtils.formatPerformerCardBadge(
                                sceneCount = tp.sceneCount,
                                scopedSceneCount = tp.scopedSceneCount,
                                isStudioScope = !studioId.isNullOrBlank(),
                                isCoStarScope = !performedWithId.isNullOrBlank(),
                            ),
                        subtitle = subParts.ifBlank { null },
                        modifier = perfCardModifier,
                        onClick = openPerformerAction,
                        onLongClick = {
                            lastFocusedPerformerId = tp.stashId
                            val perfIdx = performers.indexOfFirst { it.stashId == tp.stashId }
                            val canScrollTop =
                                gridState.firstVisibleItemIndex > 0 ||
                                    gridState.firstVisibleItemScrollOffset > 0 ||
                                    perfIdx > 0
                            longPressMenu =
                                DialogParams(
                                    fromLongClick = true,
                                    title = tp.name,
                                    items =
                                        buildList {
                                            add(
                                                DialogItem(
                                                    text = context.getString(R.string.go_to),
                                                    icon = Icons.Default.Info,
                                                    onClick = openPerformerAction,
                                                ).copy(column = DialogActionColumn.LEFT),
                                            )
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

                if (performers.size < totalCount) {
                    item(
                        key = "load_more_footer",
                        span = { GridItemSpan(maxLineSpan) },
                    ) {
                        DiscoverLoadMoreFooterButton(
                            loadedCount = performers.size,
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

    if (showSearchDialog) {
        InputTextDialog(
            onDismissRequest = { showSearchDialog = false },
            action =
                InputTextAction(
                    title = searchButtonLabel,
                    value = searchQuery,
                    keyboardType = KeyboardType.Text,
                    onSubmit = { searchQuery = it.trim() },
                ),
        )
    }
}

@Composable
internal fun StashBoxStudioProfileView(
    server: StashServer,
    boxes: List<StashBoxConfig>,
    studioName: String,
    studioLinks: List<StudioStashLink>,
    onOpenLocalScene: (String) -> Unit,
    onOpenPerformer: (DiscoverPerformerRef, String) -> Unit,
    onOpenStudio: (DiscoverStudioOption, String) -> Unit,
    modifier: Modifier = Modifier,
    entryId: String = "studio:${studioLinks.firstOrNull()?.stashId.orEmpty()}",
) {
    val engine = remember(server) { DiscoverEngine(server) }
    val primaryLink = studioLinks.firstOrNull() ?: return
    val matchingBox =
        remember(boxes, primaryLink) {
            val clean = primaryLink.endpoint.trimEnd('/')
            boxes.firstOrNull { it.endpoint.trimEnd('/').equals(clean, ignoreCase = true) }
                ?: StashBoxConfig(name = primaryLink.boxName, endpoint = primaryLink.endpoint)
        }
    val profileKey = "catalog:$entryId:studio_profile"
    val restoredProfile = remember(profileKey) { DiscoverBreadcrumbStore.getStudioProfileSnapshot(profileKey) }

    var profile by remember(entryId, primaryLink.stashId) { mutableStateOf(restoredProfile?.profile) }
    var studioTab by remember(entryId, primaryLink.stashId) {
        mutableStateOf(
            restoredProfile?.studioTabName?.let { n -> StudioProfileTab.entries.firstOrNull { it.name == n } }
                ?: StudioProfileTab.SCENES,
        )
    }
    var selectedArtist by remember(entryId, primaryLink.stashId) { mutableStateOf(restoredProfile?.selectedArtist) }

    val saveProfileState =
        rememberUpdatedState {
            DiscoverBreadcrumbStore.saveStudioProfileSnapshot(
                profileKey,
                StudioProfileSnapshot(
                    profile = profile,
                    studioTabName = studioTab.name,
                    selectedArtist = selectedArtist,
                ),
            )
        }
    DisposableEffect(profileKey) {
        onDispose { saveProfileState.value() }
    }

    LaunchedEffect(matchingBox.endpoint, primaryLink.stashId, entryId) {
        if (profile == null) {
            profile = runCatching { engine.getStudioProfile(matchingBox, primaryLink.stashId) }.getOrNull()
        }
    }

    fun LazyGridScope.studioHeader() {
        // StashDB Studio Hero Banner
        item(key = "studio_hero", span = { GridItemSpan(maxLineSpan) }) {
            val p = profile
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .background(
                            MaterialTheme.colorScheme.surfaceColorAtElevation(2.dp),
                            RoundedCornerShape(10.dp),
                        ).padding(10.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier =
                        Modifier
                            .width(108.dp)
                            .height(60.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF10131A)),
                ) {
                    if (!p?.imageUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = p!!.imageUrl,
                            contentDescription = studioName,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize().padding(8.dp),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Place,
                            contentDescription = null,
                            tint = LocalAppDesignTokens.current.accent,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = p?.name ?: studioName,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (p != null && p.aliases.isNotEmpty()) {
                        Text(
                            text = "Aliases: ${p.aliases.take(4).joinToString(", ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (p != null && p.subStudios.isNotEmpty()) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            contentPadding = PaddingValues(top = 2.dp),
                        ) {
                            item(key = "sub_lbl") {
                                Text(
                                    text = "Sub-studios:",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 6.dp),
                                )
                            }
                            itemsIndexed(p.subStudios, key = { _, sub -> "sub:${sub.stashId}" }) { _, sub ->
                                FilterChipButton(
                                    label = sub.name,
                                    selected = false,
                                    onClick = { onOpenStudio(sub, primaryLink.endpoint) },
                                )
                            }
                        }
                    }
                }

                if (p?.parentId != null && p.parentName != null) {
                    Button(
                        onClick = {
                            onOpenStudio(
                                DiscoverStudioOption(stashId = p.parentId, name = p.parentName),
                                primaryLink.endpoint,
                            )
                        },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Text("Network: ${p.parentName}")
                    }
                }
            }
        }

        // Studio mode tabs + optional active Artist filter bar
        item(key = "studio_tabs", span = { GridItemSpan(maxLineSpan) }) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                StudioProfileTab.entries.forEach { tab ->
                    val label =
                        when (tab) {
                            StudioProfileTab.SCENES -> stringResource(R.string.discover_tab_scenes)
                            StudioProfileTab.ARTISTS -> stringResource(R.string.discover_artists_in_studio)
                        }
                    FilterChipButton(
                        label = label,
                        selected = studioTab == tab,
                        onClick = { studioTab = tab },
                    )
                }

                selectedArtist?.let { artist ->
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Artist: ${artist.name}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = LocalAppDesignTokens.current.accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    PrimaryActionButton(
                        onClick = { onOpenPerformer(artist, primaryLink.endpoint) },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text(stringResource(R.string.discover_all_artist_scenes, artist.name))
                    }
                    Button(
                        onClick = { selectedArtist = null },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Text(stringResource(R.string.discover_clear_artist))
                    }
                }
            }
        }
    }

    when (studioTab) {
        StudioProfileTab.SCENES -> {
            StashBoxSceneBrowser(
                server = server,
                boxes = boxes,
                studioLinks = studioLinks,
                filterPerformerStashId = selectedArtist?.stashId,
                stateKey = "catalog:$entryId:scenes",
                headerItems = { studioHeader() },
                headerItemCount = 2,
                onOpenLocalScene = { localId ->
                    saveProfileState.value()
                    onOpenLocalScene(localId)
                },
                onOpenPerformer = { perf, ep ->
                    saveProfileState.value()
                    onOpenPerformer(perf, ep)
                },
                onOpenStudio = { st, ep ->
                    saveProfileState.value()
                    onOpenStudio(st, ep)
                },
                modifier = modifier.fillMaxSize(),
            )
        }

        StudioProfileTab.ARTISTS -> {
            StashBoxPerformerDirectoryGrid(
                server = server,
                box = matchingBox,
                studioId = primaryLink.stashId,
                performedWithId = null,
                stateKey = "catalog:$entryId:artists",
                searchButtonLabel = stringResource(R.string.discover_search_artists_studio),
                emptyMessage = stringResource(R.string.discover_no_artists_found),
                headerItems = { studioHeader() },
                headerItemCount = 2,
                onOpenPerformer = { artist ->
                    selectedArtist = artist
                    studioTab = StudioProfileTab.SCENES
                    saveProfileState.value()
                },
                modifier = modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
internal fun StashBoxPerformerProfileView(
    server: StashServer,
    boxes: List<StashBoxConfig>,
    performerName: String,
    performerLinks: List<PerformerStashLink>,
    onOpenLocalScene: (String) -> Unit,
    onOpenPerformer: (DiscoverPerformerRef, String) -> Unit,
    onOpenStudio: (DiscoverStudioOption, String) -> Unit,
    modifier: Modifier = Modifier,
    entryId: String = "perf:${performerLinks.firstOrNull()?.stashId.orEmpty()}",
    initialLibraryFilter: DiscoverLibraryFilter = DiscoverLibraryFilter.ALL,
) {
    val engine = remember(server) { DiscoverEngine(server) }
    val primaryLink = performerLinks.firstOrNull() ?: return
    val matchingBox =
        remember(boxes, primaryLink) {
            val clean = primaryLink.endpoint.trimEnd('/')
            boxes.firstOrNull { it.endpoint.trimEnd('/').equals(clean, ignoreCase = true) }
                ?: StashBoxConfig(name = primaryLink.boxName, endpoint = primaryLink.endpoint)
        }
    val profileKey = "catalog:$entryId:perf_profile"
    val restoredProfile = remember(profileKey) { DiscoverBreadcrumbStore.getPerformerProfileSnapshot(profileKey) }

    var profile by remember(entryId, primaryLink.stashId) { mutableStateOf(restoredProfile?.profile) }
    var imageIndex by remember(entryId, primaryLink.stashId) { mutableIntStateOf(restoredProfile?.imageIndex ?: 0) }
    var perfTab by remember(entryId, primaryLink.stashId) {
        mutableStateOf(
            restoredProfile?.perfTabName?.let { n -> PerformerProfileTab.entries.firstOrNull { it.name == n } }
                ?: PerformerProfileTab.SCENES,
        )
    }
    var selectedStudioFilter by remember(entryId, primaryLink.stashId) {
        mutableStateOf(restoredProfile?.selectedStudioFilter)
    }
    val studiosGridState =
        rememberLazyGridState(
            initialFirstVisibleItemIndex = restoredProfile?.studiosGridIndex ?: 0,
            initialFirstVisibleItemScrollOffset = restoredProfile?.studiosGridOffset ?: 0,
        )
    var lastFocusedStudioId by remember(entryId, primaryLink.stashId) {
        mutableStateOf(restoredProfile?.focusedStudioId)
    }

    val saveProfileState =
        rememberUpdatedState {
            DiscoverBreadcrumbStore.savePerformerProfileSnapshot(
                profileKey,
                PerformerProfileSnapshot(
                    profile = profile,
                    imageIndex = imageIndex,
                    perfTabName = perfTab.name,
                    selectedStudioFilter = selectedStudioFilter,
                    studiosGridIndex = studiosGridState.firstVisibleItemIndex,
                    studiosGridOffset = studiosGridState.firstVisibleItemScrollOffset,
                    focusedStudioId = lastFocusedStudioId,
                ),
            )
        }
    DisposableEffect(profileKey) {
        onDispose { saveProfileState.value() }
    }

    LaunchedEffect(matchingBox.endpoint, primaryLink.stashId, entryId) {
        if (profile == null) {
            profile = runCatching { engine.getPerformerProfile(matchingBox, primaryLink.stashId) }.getOrNull()
        }
    }

    val p = profile

    fun LazyGridScope.profileHeader() {
        // StashDB Artist Hero Banner
        item(key = "perf_hero", span = { GridItemSpan(maxLineSpan) }) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .background(
                            MaterialTheme.colorScheme.surfaceColorAtElevation(2.dp),
                            RoundedCornerShape(10.dp),
                        ).padding(10.dp),
            ) {
                val urls = p?.imageUrls.orEmpty()
                val shownUrl = urls.getOrNull(imageIndex % urls.size.coerceAtLeast(1))
                val imgInteraction = remember { MutableInteractionSource() }
                val imgFocused by imgInteraction.collectIsFocusedAsState()
                Box(
                    contentAlignment = Alignment.Center,
                    modifier =
                        Modifier
                            .width(72.dp)
                            .height(96.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .border(
                                width = if (imgFocused) 2.dp else 1.dp,
                                color =
                                    if (imgFocused) {
                                        LocalAppDesignTokens.current.focusBorder
                                    } else {
                                        LocalAppDesignTokens.current.subtleBorder
                                    },
                                shape = RoundedCornerShape(8.dp),
                            ).clickable(
                                interactionSource = imgInteraction,
                                indication = null,
                                enabled = urls.size > 1,
                            ) {
                                imageIndex = (imageIndex + 1) % urls.size
                            },
                ) {
                    if (!shownUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = shownUrl,
                            contentDescription = performerName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            modifier = Modifier.size(36.dp),
                        )
                    }
                    if (urls.size > 1) {
                        Box(
                            modifier =
                                Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(4.dp)
                                    .background(Color.Black.copy(alpha = 0.72f), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 5.dp, vertical = 1.dp),
                        ) {
                            Text(
                                text = "${(imageIndex % urls.size) + 1}/${urls.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                            )
                        }
                    }
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = p?.name ?: performerName,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (!p?.disambiguation.isNullOrBlank()) {
                            Text(
                                text = "(${p!!.disambiguation})",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }

                    if (p != null && p.aliases.isNotEmpty()) {
                        Text(
                            text = "AKA: ${p.aliases.take(4).joinToString(", ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    if (p != null) {
                        val careerText =
                            when {
                                p.careerStartYear != null && p.careerEndYear != null ->
                                    "${p.careerStartYear}–${p.careerEndYear}"
                                p.careerStartYear != null -> "${p.careerStartYear}–present"
                                else -> null
                            }
                        val bioStats =
                            listOfNotNull(
                                p.age?.let { "Age $it" },
                                p.birthDate?.let { "Born $it" },
                                p.country,
                                p.ethnicity?.lowercase()?.replaceFirstChar { it.uppercaseChar() },
                                p.heightCm?.let { "${it}cm" },
                                p.measurements,
                                careerText?.let { "Career $it" },
                                if (p.sceneCount > 0) "${p.sceneCount} scenes" else null,
                            ).joinToString(" · ")
                        if (bioStats.isNotBlank()) {
                            Text(
                                text = bioStats,
                                style = MaterialTheme.typography.bodySmall,
                                color = LocalAppDesignTokens.current.accent,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        // Artist Mode Tabs
        item(key = "perf_tabs", span = { GridItemSpan(maxLineSpan) }) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                PerformerProfileTab.entries.forEach { tab ->
                    val label =
                        when (tab) {
                            PerformerProfileTab.SCENES -> stringResource(R.string.discover_tab_scenes)
                            PerformerProfileTab.STUDIOS -> {
                                val cnt = p?.studios?.size ?: 0
                                if (cnt > 0) "${stringResource(R.string.discover_tab_studios)} ($cnt)" else stringResource(R.string.discover_tab_studios)
                            }

                            PerformerProfileTab.CO_STARS -> stringResource(R.string.discover_tab_costars)
                        }
                    FilterChipButton(
                        label = label,
                        selected = perfTab == tab,
                        onClick = { perfTab = tab },
                    )
                }
            }
        }
    }

    when (perfTab) {
        PerformerProfileTab.SCENES -> {
            val artistStudios = p?.studios.orEmpty()
            StashBoxSceneBrowser(
                server = server,
                boxes = boxes,
                performerLinks = performerLinks,
                filterStudioStashId = selectedStudioFilter?.studioId,
                headerItems = {
                    profileHeader()
                    if (artistStudios.size > 1) {
                        item(key = "perf_studios_filter", span = { GridItemSpan(maxLineSpan) }) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                contentPadding = PaddingValues(vertical = 2.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                item(key = "all_st") {
                                    FilterChipButton(
                                        label = "All studios",
                                        selected = selectedStudioFilter == null,
                                        onClick = { selectedStudioFilter = null },
                                    )
                                }
                                itemsIndexed(artistStudios.take(25), key = { _, st -> "pst:${st.studioId}" }) { _, st ->
                                    FilterChipButton(
                                        label = "${st.studioName} (${st.sceneCount})",
                                        selected = selectedStudioFilter?.studioId == st.studioId,
                                        onClick = {
                                            selectedStudioFilter =
                                                if (selectedStudioFilter?.studioId == st.studioId) null else st
                                        },
                                    )
                                }
                                selectedStudioFilter?.let { chosen ->
                                    item(key = "open_chosen_studio") {
                                        Button(
                                            onClick = {
                                                onOpenStudio(
                                                    DiscoverStudioOption(
                                                        stashId = chosen.studioId,
                                                        name = chosen.studioName,
                                                        imageUrl = chosen.imageUrl,
                                                    ),
                                                    primaryLink.endpoint,
                                                )
                                            },
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        ) {
                                            Text("Open ${chosen.studioName} →")
                                        }
                                    }
                                }
                            }
                        }
                    }
                },
                headerItemCount = 2 + if (artistStudios.size > 1) 1 else 0,
                // A distinct key when opened pre-filtered so that a restored ALL snapshot does not override it
                stateKey =
                    if (initialLibraryFilter == DiscoverLibraryFilter.ALL) {
                        "catalog:$entryId:scenes"
                    } else {
                        "catalog:$entryId:scenes:${initialLibraryFilter.name}"
                    },
                initialLibraryFilter = initialLibraryFilter,
                onOpenLocalScene = { localId ->
                    saveProfileState.value()
                    onOpenLocalScene(localId)
                },
                onOpenPerformer = { perf, ep ->
                    saveProfileState.value()
                    onOpenPerformer(perf, ep)
                },
                onOpenStudio = { st, ep ->
                    saveProfileState.value()
                    onOpenStudio(st, ep)
                },
                modifier = modifier.fillMaxSize(),
            )
        }

        PerformerProfileTab.STUDIOS -> {
            val artistStudios = p?.studios.orEmpty()
            val studiosScope = rememberCoroutineScope()
            var pendingStudioFocusKey by remember(entryId) { mutableStateOf(lastFocusedStudioId) }
            val pendingStudioFocusRequester = remember { FocusRequester() }
            LaunchedEffect(pendingStudioFocusKey, artistStudios.size) {
                val target = pendingStudioFocusKey ?: return@LaunchedEffect
                val idx = artistStudios.indexOfFirst { it.studioId == target }
                if (idx >= 0) {
                    val gridIdx = 2 + idx
                    if (studiosGridState.layoutInfo.visibleItemsInfo.none { it.index == gridIdx }) {
                        studiosGridState.scrollToItem(gridIdx)
                    }
                    yield()
                    pendingStudioFocusRequester.tryRequestFocus()
                    pendingStudioFocusKey = null
                }
            }
            BackHandler(enabled = studiosGridState.firstVisibleItemIndex > 0) {
                studiosScope.launch {
                    studiosGridState.scrollToItem(0)
                }
            }
            LazyVerticalGrid(
                state = studiosGridState,
                columns = GridCells.Adaptive(minSize = 210.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
                modifier = modifier.fillMaxSize(),
            ) {
                profileHeader()
                if (artistStudios.isEmpty()) {
                    item(key = "perf_studios_empty", span = { GridItemSpan(maxLineSpan) }) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().padding(24.dp)) {
                            Text(
                                text = stringResource(R.string.discover_no_studios_found),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                } else {
                    items(
                        items = artistStudios,
                        key = { "p_studio:${it.studioId}" },
                    ) { st ->
                        val opt =
                            DiscoverStudioOption(
                                stashId = st.studioId,
                                name = st.studioName,
                                imageUrl = st.imageUrl,
                            )
                        DiscoverStudioCard(
                            studio = opt,
                            badgeText = "${st.sceneCount} scenes",
                            modifier =
                                Modifier
                                    .onFocusChanged { if (it.isFocused) lastFocusedStudioId = st.studioId }
                                    .let { base ->
                                        if (st.studioId == pendingStudioFocusKey) {
                                            base.focusRequester(pendingStudioFocusRequester)
                                        } else {
                                            base
                                        }
                                    },
                            onClick = {
                                lastFocusedStudioId = st.studioId
                                saveProfileState.value()
                                onOpenStudio(opt, primaryLink.endpoint)
                            },
                        )
                    }
                }
            }
        }

        PerformerProfileTab.CO_STARS -> {
            StashBoxPerformerDirectoryGrid(
                server = server,
                box = matchingBox,
                studioId = null,
                performedWithId = primaryLink.stashId,
                stateKey = "catalog:$entryId:costars",
                searchButtonLabel = stringResource(R.string.discover_search_artists),
                emptyMessage = stringResource(R.string.discover_no_artists_found),
                headerItems = { profileHeader() },
                headerItemCount = 2,
                onOpenPerformer = { costar ->
                    saveProfileState.value()
                    onOpenPerformer(costar, primaryLink.endpoint)
                },
                modifier = modifier.fillMaxSize(),
            )
        }
    }
}

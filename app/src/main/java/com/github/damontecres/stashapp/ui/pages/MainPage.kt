package com.github.damontecres.stashapp.ui.pages

import android.content.Context
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Menu
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.transitionFactory
import coil3.size.Size
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.api.StatisticsQuery
import com.github.damontecres.stashapp.api.fragment.GalleryData
import com.github.damontecres.stashapp.api.fragment.GroupData
import com.github.damontecres.stashapp.api.fragment.ImageData
import com.github.damontecres.stashapp.api.fragment.MarkerData
import com.github.damontecres.stashapp.api.fragment.PerformerData
import com.github.damontecres.stashapp.api.fragment.SlimSceneData
import com.github.damontecres.stashapp.api.fragment.StashData
import com.github.damontecres.stashapp.api.fragment.StudioData
import com.github.damontecres.stashapp.api.fragment.TagData
import com.github.damontecres.stashapp.data.DataType
import com.github.damontecres.stashapp.navigation.Destination
import com.github.damontecres.stashapp.navigation.FilterAndPosition
import com.github.damontecres.stashapp.proto.StashPreferences
import com.github.damontecres.stashapp.proto.UpdatePreferences
import com.github.damontecres.stashapp.ui.ComposeUiConfig
import com.github.damontecres.stashapp.ui.LocalGlobalContext
import com.github.damontecres.stashapp.ui.LocalMusicEventsMode
import com.github.damontecres.stashapp.ui.cards.StashCard
import com.github.damontecres.stashapp.ui.cards.ClearAllCard
import com.github.damontecres.stashapp.ui.cards.ContinueWatchingEmptyCard
import com.github.damontecres.stashapp.ui.cards.ViewAllCard
import com.github.damontecres.stashapp.ui.components.DialogItem
import com.github.damontecres.stashapp.ui.components.DialogPopup
import com.github.damontecres.stashapp.ui.components.HomeLayoutPickerDialog
import com.github.damontecres.stashapp.ui.components.normalizeServerFrontPageRows
import com.github.damontecres.stashapp.util.HomeLayoutCodec
import com.github.damontecres.stashapp.util.HomeLayoutIds
import com.github.damontecres.stashapp.util.HomeLayoutPresets
import com.github.damontecres.stashapp.util.HomeLayoutStore
import com.github.damontecres.stashapp.util.MutationEngine
import com.github.damontecres.stashapp.util.SavedHomeLayout
import com.github.damontecres.stashapp.ui.compat.Button
import com.github.damontecres.stashapp.ui.components.CircularProgress
import com.github.damontecres.stashapp.ui.components.ItemOnClicker
import com.github.damontecres.stashapp.ui.components.LongClicker
import com.github.damontecres.stashapp.ui.components.RegisterScrollToTop
import com.github.damontecres.stashapp.ui.components.RowColumn
import com.github.damontecres.stashapp.ui.components.TitleValueText
import com.github.damontecres.stashapp.ui.components.main.MainPageHeader
import com.github.damontecres.stashapp.ui.components.prefs.showContinueWatchingRowOrDefault
import com.github.damontecres.stashapp.ui.components.prefs.stashUiDefaultHomeOrDefault
import com.github.damontecres.stashapp.ui.components.shouldScrollGridToTopOnBack
import com.github.damontecres.stashapp.ui.isPlayKeyUp
import com.github.damontecres.stashapp.ui.theme.SafeArea
import com.github.damontecres.stashapp.ui.tryRequestFocus
import com.github.damontecres.stashapp.ui.util.CrossFadeFactory
import com.github.damontecres.stashapp.ui.util.getPlayDestinationForItem
import com.github.damontecres.stashapp.ui.util.ifElse
import com.github.damontecres.stashapp.util.ContinueWatching
import com.github.damontecres.stashapp.util.FilterParser
import com.github.damontecres.stashapp.util.FrontPageParser
import com.github.damontecres.stashapp.util.LoggingCoroutineExceptionHandler
import com.github.damontecres.stashapp.util.QueryEngine
import com.github.damontecres.stashapp.util.Release
import com.github.damontecres.stashapp.util.StashCoroutineExceptionHandler
import com.github.damontecres.stashapp.util.StashServer
import com.github.damontecres.stashapp.util.UpdateChecker
import com.github.damontecres.stashapp.util.getCaseInsensitive
import com.github.damontecres.stashapp.util.isNotNullOrBlank
import com.github.damontecres.stashapp.util.launchDefault
import com.github.damontecres.stashapp.util.launchIO
import com.github.damontecres.stashapp.util.preferences
import com.github.damontecres.stashapp.util.resolveHomeCardColumns
import com.github.damontecres.stashapp.views.formatBytes
import com.github.damontecres.stashapp.views.formatNumber
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

private const val TAG = "MainPage"

/**
 * How long focus has to rest on a card before its image is fetched as the home backdrop
 */
private const val BACKDROP_SETTLE_MILLIS = 180L

object MainPageStartupUtils {
    /**
     * Incremented whenever the home screen rows (frontPageContent) are changed from within the app,
     * so the home page knows to reload its rows.
     */
    var frontPageVersion by mutableIntStateOf(0)

    fun shouldStartInit(
        force: Boolean,
        sameServer: Boolean,
        hasRows: Boolean,
        isJobActive: Boolean,
    ): Boolean = force || !sameServer || (!hasRows && !isJobActive)

    fun defaultFrontPageContent(): List<Map<String, Any>> =
        listOf(
            mapOf(
                "__typename" to "CustomFilter",
                "message" to
                    mapOf(
                        "id" to "recently_added_objects",
                        "values" to mapOf("objects" to "Scenes"),
                    ),
                "sortBy" to "created_at",
                "direction" to "DESC",
                "mode" to "SCENES",
            ),
            mapOf(
                "__typename" to "CustomFilter",
                "message" to
                    mapOf(
                        "id" to "recently_released_objects",
                        "values" to mapOf("objects" to "Scenes"),
                    ),
                "sortBy" to "date",
                "direction" to "DESC",
                "mode" to "SCENES",
            ),
        )

    fun randomForYouFrontPageItem(): Map<String, Any> =
        mapOf(
            "__typename" to "CustomFilter",
            "message" to
                mapOf(
                    "id" to "random_for_you",
                    "values" to mapOf("objects" to "Scenes"),
                ),
            "sortBy" to "random",
            "direction" to "ASC",
            "mode" to "SCENES",
        )

    fun resolveFrontPageContent(
        configuredRows: List<Map<String, *>>?,
        stashUiDefaultHome: Boolean,
    ): List<Map<String, *>> =
        resolveFrontPageContent(
            configuredRows = configuredRows,
            activeLayoutId = if (stashUiDefaultHome) HomeLayoutIds.STASH_UI else HomeLayoutIds.SERVER,
            savedLayouts = emptyList(),
        )

    fun resolveFrontPageContent(
        configuredRows: List<Map<String, *>>?,
        activeLayoutId: String,
        savedLayouts: List<SavedHomeLayout>,
    ): List<Map<String, *>> =
        HomeLayoutCodec.resolveLayoutRows(
            activeLayoutId = activeLayoutId,
            savedLayouts = savedLayouts,
            serverRows = configuredRows,
            defaultServerRows = defaultFrontPageContent(),
        )
}

class MainPageViewModel : ViewModel() {
    private lateinit var server: StashServer
    private var loadJob: Job? = null
    private var statsJob: Job? = null
    private var continueWatchingRefreshJob: Job? = null
    private var loadedFrontPageVersion: Int? = null

    val frontPageRows = mutableStateListOf<FrontPageParser.FrontPageRow.Success>()

    var isLoading by mutableStateOf(true)
        private set

    var loadError by mutableStateOf<String?>(null)
        private set

    private val _serverStats = MutableLiveData<StatisticsQuery.Stats?>()
    val serverStats: LiveData<StatisticsQuery.Stats?> = _serverStats

    @Suppress("UNCHECKED_CAST")
    fun init(
        context: Context,
        server: StashServer,
        prefs: StashPreferences,
        force: Boolean = false,
        canWriteServer: Boolean = true,
    ) {
        val sameServer = this::server.isInitialized && this.server == server
        val currentVersion = MainPageStartupUtils.frontPageVersion
        val reload = force || (loadedFrontPageVersion != null && loadedFrontPageVersion != currentVersion)
        if (!MainPageStartupUtils.shouldStartInit(
                force = reload,
                sameServer = sameServer,
                hasRows = frontPageRows.isNotEmpty(),
                isJobActive = loadJob?.isActive == true,
            )
        ) {
            return
        }
        loadedFrontPageVersion = currentVersion
        this.server = server
        loadJob?.cancel()
        continueWatchingRefreshJob?.cancel()
        if (reload || !sameServer) {
            frontPageRows.clear()
        }
        isLoading = true
        loadError = null
        if (_serverStats.value == null || reload || !sameServer) {
            updateStatistics()
        }
        loadJob =
            viewModelScope.launchDefault(LoggingCoroutineExceptionHandler(server, viewModelScope)) {
                try {
                    HomeLayoutStore.selectServer(server)
                    val preSyncLayoutId =
                        HomeLayoutStore.resolveActiveLayoutId(
                            prefs.interfacePreferences.stashUiDefaultHomeOrDefault,
                        )
                    val shouldFetchServerPrefs =
                        server.serverPreferences.uiConfiguration == null ||
                            force ||
                            (reload && preSyncLayoutId == HomeLayoutIds.SERVER)
                    if (shouldFetchServerPrefs) {
                        if (server.serverPreferences.uiConfiguration == null) {
                            withContext(Dispatchers.IO) {
                                server.updateServerPrefs()
                            }
                        } else {
                            withContext(Dispatchers.IO) {
                                runCatching { server.updateServerPrefs() }
                                    .onFailure { ex ->
                                        if (ex is CancellationException) throw ex
                                        Log.w(TAG, "Failed refreshing server prefs; keeping cached uiConfiguration", ex)
                                    }
                            }
                        }
                    }
                    HomeLayoutStore.syncFromServer(server, canWriteServer)
                    val activeLayoutId =
                        HomeLayoutStore.resolveActiveLayoutId(
                            prefs.interfacePreferences.stashUiDefaultHomeOrDefault,
                        )
                    val queryEngine = QueryEngine(server)
                    val filterParser = FilterParser(server.version)
                    val configuredRows =
                        server.serverPreferences.uiConfiguration
                            ?.getCaseInsensitive("frontPageContent") as? List<Map<String, *>>
                    val frontPageContent =
                        MainPageStartupUtils.resolveFrontPageContent(
                            configuredRows = configuredRows,
                            activeLayoutId = activeLayoutId,
                            savedLayouts = HomeLayoutStore.savedLayouts(),
                        )
                    val shouldPrependClientContinueWatching =
                        activeLayoutId == HomeLayoutIds.SERVER &&
                            !HomeLayoutPresets.containsContinueWatchingRow(frontPageContent)
                    val continueWatchingJob =
                        if (shouldPrependClientContinueWatching) {
                            async(Dispatchers.IO) {
                                try {
                                    fetchContinueWatchingRow(context, queryEngine, prefs)
                                } catch (ce: CancellationException) {
                                    throw ce
                                } catch (ex: Exception) {
                                    Log.e(TAG, "Error fetching Continue Watching row", ex)
                                    null
                                }
                            }
                        } else {
                            null
                        }
                    Log.d(TAG, "${frontPageContent.size} front page rows (layout=$activeLayoutId)")
                    val frontPageParser =
                        FrontPageParser(
                            context,
                            queryEngine,
                            filterParser,
                            prefs.searchPreferences.maxResults,
                            server.serverPreferences.musicEventsMode,
                        )
                    val jobs = frontPageParser.parse(frontPageContent)

                    // Client-only Continue Watching row goes first, ahead of the server rows
                    val continueWatchingRow = continueWatchingJob?.await()
                    if (continueWatchingRow != null) {
                        withContext(Dispatchers.Main) {
                            frontPageRows.add(0, continueWatchingRow)
                        }
                    }

                    jobs.forEach { job ->
                        try {
                            job.await().let { row ->
                                if (row is FrontPageParser.FrontPageRow.Success) {
                                    withContext(Dispatchers.Main) {
                                        if (ContinueWatching.isContinueWatchingRow(row)) {
                                            frontPageRows.removeAll { ContinueWatching.isContinueWatchingRow(it) }
                                        }
                                        frontPageRows.add(row)
                                    }
                                }
                            }
                        } catch (ce: CancellationException) {
                            throw ce
                        } catch (ex: Exception) {
                            Log.e(TAG, "Error fetching row data", ex)
                        }
                    }
                } catch (ce: CancellationException) {
                    throw ce
                } catch (ex: Exception) {
                    Log.e(TAG, "Failed initializing Home rows", ex)
                    withContext(Dispatchers.Main) {
                        loadError = ex.localizedMessage ?: "Failed to load Home"
                    }
                } finally {
                    withContext(Dispatchers.Main) {
                        isLoading = false
                    }
                }
            }
    }

    fun refresh(
        context: Context,
        server: StashServer,
        prefs: StashPreferences,
        canWriteServer: Boolean = true,
    ) {
        init(context, server, prefs, force = true, canWriteServer = canWriteServer)
        updateStatistics()
    }

    private suspend fun fetchContinueWatchingRow(
        context: Context,
        queryEngine: QueryEngine,
        prefs: StashPreferences,
        forceFetch: Boolean = false,
    ): FrontPageParser.FrontPageRow.Success? {
        if (!forceFetch && !prefs.interfacePreferences.showContinueWatchingRowOrDefault) {
            return null
        }
        val data =
            queryEngine.findScenes(
                findFilter = ContinueWatching.findFilterType(prefs.searchPreferences.maxResults),
                sceneFilter = ContinueWatching.sceneFilter(),
                useRandom = false,
            )
        return ContinueWatching.buildRow(context.getString(R.string.continue_watching), data)
    }

    /**
     * Lightweight refresh of only the Continue Watching row (e.g. when returning from playback), so
     * it reflects the latest resume points. The row is replaced in place so the row focus
     * restoration keeps working.
     */
    fun refreshContinueWatching(
        context: Context,
        server: StashServer,
    ) {
        if (!this::server.isInitialized || this.server != server || loadJob?.isActive == true ||
            continueWatchingClearProgress != null
        ) {
            // Not loaded yet, a full load (which includes the row) or Clear all is in progress
            return
        }
        val hasExistingRow = frontPageRows.any { ContinueWatching.isContinueWatchingRow(it) }
        continueWatchingRefreshJob?.cancel()
        continueWatchingRefreshJob =
            viewModelScope.launchIO(LoggingCoroutineExceptionHandler(server, viewModelScope)) {
                val prefs = context.preferences.data.first()
                val row =
                    fetchContinueWatchingRow(
                        context,
                        QueryEngine(server),
                        prefs,
                        forceFetch = hasExistingRow,
                    )
                withContext(Dispatchers.Main) {
                    applyContinueWatchingRow(row)
                }
            }
    }

    private fun applyContinueWatchingRow(row: FrontPageParser.FrontPageRow.Success?) {
        val current = frontPageRows.toList()
        val updated = ContinueWatching.applyRow(current, row)
        when {
            updated == current -> {}
            updated.size == current.size -> {
                val changedIndex = updated.indices.first { updated[it] != current[it] }
                frontPageRows[changedIndex] = updated[changedIndex]
            }
            updated.size > current.size -> frontPageRows.add(0, updated[0])
            else -> {
                val removedIndex = current.indices.firstOrNull { ContinueWatching.isContinueWatchingRow(current[it]) } ?: 0
                frontPageRows.removeAt(removedIndex)
            }
        }
    }

    /**
     * Number of scenes cleared so far while "Clear all" runs, or null when not clearing
     */
    var continueWatchingClearProgress by mutableStateOf<Int?>(null)
        private set

    /**
     * Total number of scenes in Continue Watching, loaded when the Clear all confirmation opens
     */
    var continueWatchingTotal by mutableStateOf<Int?>(null)
        private set

    fun loadContinueWatchingTotal(server: StashServer) {
        continueWatchingTotal = null
        viewModelScope.launchIO(LoggingCoroutineExceptionHandler(server, viewModelScope)) {
            val total = ContinueWatching.countAll(QueryEngine(server))
            withContext(Dispatchers.Main) {
                continueWatchingTotal = total
            }
        }
    }

    /**
     * Removes every scene from Continue Watching by clearing its resume point on the server (play
     * count and play duration are kept), then shows the empty Continue Watching section.
     */
    fun clearContinueWatching(
        context: Context,
        server: StashServer,
    ) {
        if (continueWatchingClearProgress != null) return
        continueWatchingClearProgress = 0
        continueWatchingRefreshJob?.cancel()
        continueWatchingRefreshJob =
            viewModelScope.launchIO(LoggingCoroutineExceptionHandler(server, viewModelScope)) {
                try {
                    val mutationEngine = MutationEngine(server)
                    val cleared =
                        ContinueWatching.clearAll(
                            queryEngine = QueryEngine(server),
                            resetResume = { sceneId ->
                                mutationEngine.resetSceneActivity(
                                    sceneId,
                                    resetResume = true,
                                    resetDuration = false,
                                )
                            },
                            onProgress = { count ->
                                withContext(Dispatchers.Main) { continueWatchingClearProgress = count }
                            },
                        )
                    Log.i(TAG, "Cleared Continue Watching: $cleared scenes")
                    val prefs = context.preferences.data.first()
                    val row =
                        fetchContinueWatchingRow(
                            context,
                            QueryEngine(server),
                            prefs,
                            forceFetch = true,
                        )
                    withContext(Dispatchers.Main) {
                        applyContinueWatchingRow(row)
                    }
                } finally {
                    withContext(NonCancellable + Dispatchers.Main) {
                        continueWatchingClearProgress = null
                    }
                }
            }
    }

    private val _availableUpdate = MutableLiveData<Release?>()
    val availableUpdate: LiveData<Release?> = _availableUpdate

    fun dismissAvailableUpdate() {
        _availableUpdate.value = null
    }

    fun checkForUpdate(
        context: Context,
        prefs: UpdatePreferences,
        showToast: Boolean = true,
    ) {
        if (prefs.checkForUpdates) {
            viewModelScope.launchIO {
                try {
                    val release =
                        UpdateChecker.maybeShowUpdateToast(
                            context,
                            prefs.updateUrl,
                            showNegativeToast = false,
                            showToast = showToast,
                        )
                    if (release != null && !showToast) {
                        withContext(Dispatchers.Main) {
                            _availableUpdate.value = release
                        }
                    }
                } catch (ex: Exception) {
                    Log.e(TAG, "Error checking for updates", ex)
                }
            }
        }
    }

    fun updateStatistics() {
        statsJob?.cancel()
        statsJob =
            viewModelScope.launch(StashCoroutineExceptionHandler()) {
                val queryEngine = QueryEngine(server)
                _serverStats.value = queryEngine.executeQuery(StatisticsQuery()).data?.stats
            }
    }
}

@Composable
fun MainPage(
    server: StashServer,
    uiConfig: ComposeUiConfig,
    itemOnClick: ItemOnClicker<Any>,
    longClicker: LongClicker<Any>,
    modifier: Modifier = Modifier,
    refreshTrigger: Int = 0,
    onOpenUpdate: (Release) -> Unit = {},
    viewModel: MainPageViewModel = viewModel(),
) {
    val context = LocalContext.current
    val frontPageVersion = MainPageStartupUtils.frontPageVersion
    LaunchedEffect(server, frontPageVersion) {
        viewModel.init(context, server, uiConfig.preferences, canWriteServer = uiConfig.readOnlyModeDisabled)
    }
    var lastHandledRefresh by remember { mutableIntStateOf(refreshTrigger) }
    LaunchedEffect(refreshTrigger) {
        if (refreshTrigger != lastHandledRefresh) {
            lastHandledRefresh = refreshTrigger
            viewModel.refresh(context, server, uiConfig.preferences, canWriteServer = uiConfig.readOnlyModeDisabled)
        }
    }

    val frontPageRows = viewModel.frontPageRows
    val serverStats by viewModel.serverStats.observeAsState()
    val availableUpdate by viewModel.availableUpdate.observeAsState()

    val focusRequester = remember { FocusRequester() }
    val retryFocusRequester = remember { FocusRequester() }
    LaunchedEffect(server) {
        // The in-app dialog below replaces the Toast prompt on Home
        viewModel.checkForUpdate(context, uiConfig.preferences.updatePreferences, showToast = false)
    }
    val updateToShow = availableUpdate
    if (updateToShow != null) {
        val installedVersion =
            remember(updateToShow) {
                runCatching { UpdateChecker.getInstalledVersion(context) }.getOrNull()
            }
        if (installedVersion != null) {
            UpdateAvailableDialog(
                installedVersion = installedVersion,
                release = updateToShow,
                onUpdate = {
                    viewModel.dismissAvailableUpdate()
                    onOpenUpdate(updateToShow)
                },
                onLater = { viewModel.dismissAvailableUpdate() },
            )
        }
    }
    // Refresh the client-only Continue Watching row whenever Home is shown again (e.g. returning
    // from playback) or the app resumes, so it reflects the latest resume points
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, server) {
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    viewModel.refreshContinueWatching(context, server)
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    if (frontPageRows.isNotEmpty()) {
        LaunchedEffect(server, frontPageRows.isNotEmpty()) {
            focusRequester.tryRequestFocus()
        }
        HomePage(
            modifier = modifier.focusRequester(focusRequester),
            server = server,
            serverStats = serverStats,
            uiConfig = uiConfig,
            rows = frontPageRows,
            itemOnClick = itemOnClick,
            longClicker = longClicker,
            continueWatchingClearProgress = viewModel.continueWatchingClearProgress,
            continueWatchingTotal = viewModel.continueWatchingTotal,
            onOpenClearContinueWatching = { viewModel.loadContinueWatchingTotal(server) },
            onClearContinueWatching = { viewModel.clearContinueWatching(context, server) },
        )
    } else if (viewModel.isLoading) {
        Box(modifier = modifier.fillMaxSize()) {
            CircularProgress(
                modifier =
                    Modifier
                        .size(160.dp)
                        .align(Alignment.Center),
            )
        }
    } else {
        LaunchedEffect(Unit) {
            retryFocusRequester.tryRequestFocus()
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier.fillMaxSize().padding(32.dp),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = viewModel.loadError ?: "No Home sections available.",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Button(
                    onClick = { viewModel.refresh(context, server, uiConfig.preferences) },
                    modifier = Modifier.focusRequester(retryFocusRequester),
                ) {
                    Text(text = stringResource(R.string.refresh))
                }
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun HomePage(
    server: StashServer,
    serverStats: StatisticsQuery.Stats?,
    uiConfig: ComposeUiConfig,
    rows: List<FrontPageParser.FrontPageRow.Success>,
    itemOnClick: ItemOnClicker<Any>,
    longClicker: LongClicker<Any>,
    modifier: Modifier = Modifier,
    continueWatchingClearProgress: Int? = null,
    continueWatchingTotal: Int? = null,
    onOpenClearContinueWatching: () -> Unit = {},
    onClearContinueWatching: (() -> Unit)? = null,
) {
    var focusedItem by remember { mutableStateOf<Any?>(null) }
    var showClearContinueWatching by remember { mutableStateOf(false) }
    // Clearing changes server data, so it is hidden in read-only mode
    val clearContinueWatching = onClearContinueWatching?.takeIf { uiConfig.readOnlyModeDisabled }
    if (showClearContinueWatching && clearContinueWatching != null) {
        DialogPopup(
            showDialog = true,
            title = stringResource(R.string.continue_watching_clear_all_title),
            dialogItems =
                listOf(
                    // Default focus: the first non-destructive item
                    DialogItem(stringResource(R.string.stashapp_actions_cancel)) {
                        showClearContinueWatching = false
                    },
                    DialogItem(
                        headlineContent = { Text(stringResource(R.string.continue_watching_clear_all)) },
                        supportingContent = {
                            Text(
                                if (continueWatchingTotal != null) {
                                    pluralStringResource(
                                        R.plurals.continue_watching_clear_all_message,
                                        continueWatchingTotal,
                                        continueWatchingTotal,
                                    )
                                } else {
                                    stringResource(R.string.continue_watching_clear_all_message_unknown)
                                },
                            )
                        },
                        isDestructive = true,
                        onClick = {
                            showClearContinueWatching = false
                            clearContinueWatching.invoke()
                        },
                    ),
                ),
            onDismissRequest = { showClearContinueWatching = false },
            dismissOnClick = false,
            waitToLoad = false,
        )
    }
    LaunchedEffect(server) {
        HomeLayoutStore.selectServer(server)
    }
    val navigationManager = LocalGlobalContext.current.navigationManager
    val layoutState by HomeLayoutStore.state.collectAsState()
    val legacyStashUi = uiConfig.preferences.interfacePreferences.stashUiDefaultHomeOrDefault
    val activeLayoutId = HomeLayoutCodec.resolveActiveLayoutId(layoutState, legacyStashUi)
    val activeLayoutName =
        HomeLayoutStore.layoutDisplayName(
            layoutId = activeLayoutId,
            serverLabel = stringResource(R.string.home_layout_server),
            stashUiLabel = stringResource(R.string.home_layout_stash_ui),
        )
    var showLayoutPicker by remember { mutableStateOf(false) }

    HomeLayoutPickerDialog(
        show = showLayoutPicker,
        server = server,
        legacyStashUiDefaultHome = legacyStashUi,
        serverFrontPageRows = normalizeServerFrontPageRows(server.serverPreferences.uiConfiguration),
        onDismissRequest = { showLayoutPicker = false },
        canWriteServer = uiConfig.readOnlyModeDisabled,
        onOpenCustomise = { navigationManager.navigate(Destination.CustomiseHome) },
    )

    val focusRequester = remember { FocusRequester() }
    var focusedIndex by rememberSaveable(activeLayoutId) { mutableStateOf(RowColumn(0, 0)) }
    var focusedRow by rememberSaveable(activeLayoutId) { mutableIntStateOf(0) }
    // Stable identity of the focused row, so focus follows the row when the client-only Continue
    // Watching row is inserted/removed at the top (R2)
    var focusedRowKey by rememberSaveable(activeLayoutId) { mutableStateOf<String?>(null) }
    val currentRows = rows.toList()
    val rowKeys = homeRowKeys(currentRows)
    LaunchedEffect(rowKeys) {
        val key = focusedRowKey
        if (key != null) {
            val newRow = rowKeys.indexOf(key)
            if (newRow >= 0 && newRow != focusedRow) {
                focusedRow = newRow
                focusedIndex = RowColumn(newRow, focusedIndex.column)
            } else if (newRow < 0 && focusedRow >= currentRows.size) {
                focusedRow = 0
                focusedIndex = RowColumn(0, 0)
            }
        } else if (focusedRow >= currentRows.size) {
            focusedRow = 0
            focusedIndex = RowColumn(0, 0)
        }
    }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val jumpToTop = {
        scope.launch {
            focusedRow = 0
            focusedIndex = RowColumn(0, 0)
            listState.animateScrollToItem(0)
            repeat(4) {
                withFrameNanos { }
                if (focusRequester.tryRequestFocus()) return@launch
            }
        }
    }

    var lastLayoutId by rememberSaveable { mutableStateOf(activeLayoutId) }
    LaunchedEffect(activeLayoutId) {
        if (lastLayoutId != activeLayoutId) {
            lastLayoutId = activeLayoutId
            focusedRow = 0
            focusedIndex = RowColumn(0, 0)
            focusedRowKey = null
            listState.scrollToItem(0)
        }
    }

    RegisterScrollToTop(
        isAtTop = {
            focusedRow <= 0 &&
                listState.firstVisibleItemIndex == 0 &&
                listState.firstVisibleItemScrollOffset == 0
        },
        scrollToTop = { jumpToTop() },
    )

    BackHandler(
        enabled =
            shouldScrollGridToTopOnBack(
                scrollTopOnBackEnabled = uiConfig.preferences.interfacePreferences.scrollTopOnBack,
                focusedIndex = focusedRow,
                firstVisibleItemIndex = listState.firstVisibleItemIndex,
            ),
    ) {
        jumpToTop()
    }

    // Only the row index matters here: keying on focusedIndex restarted the vertical scroll
    // animation on every horizontal D-pad move, which made row browsing feel slippery/slow.
    LaunchedEffect(focusedRow) {
        listState.animateScrollToItem(focusedRow)
    }

    Box(
        modifier =
            modifier
                .fillMaxSize(),
    ) {
        val focusedImageUrl = backdropUrlFor(focusedItem).takeIf { it.isNotNullOrBlank() }
        HomeBackdrop(
            imageUrl = focusedImageUrl,
            isSceneBackground = focusedItem is SlimSceneData,
        )
        val homeColumns =
            resolveHomeCardColumns(
                homeCardSize = uiConfig.preferences.interfacePreferences.homeCardSize,
                fallbackCardSize = uiConfig.cardSettings.columns,
            )
        val homeUiConfig =
            remember(uiConfig, homeColumns) {
                uiConfig.copy(cardSettings = uiConfig.cardSettings.copy(columns = homeColumns))
            }
        val compactHomeRows = homeColumns >= 6

        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    // Backdrop above stays full-bleed; rows/text stay inside the overscan-safe
                    // area (the drawer rail already covers the start inset)
                    .padding(
                        start = 20.dp,
                        end = SafeArea.horizontal,
                        top = SafeArea.vertical,
                        bottom = SafeArea.vertical,
                    ),
        ) {
            focusedItem?.let { item ->
                MainPageHeader(
                    item = item,
                    uiConfig = uiConfig,
                    modifier = Modifier.fillMaxWidth(.7f),
                )
            }

            LazyColumn(
                state = listState,
                verticalArrangement = Arrangement.spacedBy(if (compactHomeRows) 10.dp else 16.dp),
                contentPadding = PaddingValues(bottom = 72.dp),
                modifier =
                    Modifier
                        .focusGroup()
                        .focusRestorer { focusRequester },
            ) {
                itemsIndexed(currentRows, key = { index, _ -> rowKeys[index] }) { index, row ->
                    HomePageRow(
                        uiConfig = homeUiConfig,
                        row = row,
                        itemOnClick = itemOnClick,
                        longClicker = longClicker,
                        onFocus = { idx, item ->
                            focusedIndex = RowColumn(index, idx)
                            focusedItem = item
                            focusedRow = index
                            focusedRowKey = rowKeys.getOrNull(index)
                        },
                        rowFocusRequester =
                            if (index == focusedIndex.row.coerceIn(0, (currentRows.size - 1).coerceAtLeast(0))) {
                                focusRequester
                            } else {
                                null
                            },
                        modifier = Modifier,
                        compactRows = compactHomeRows,
                        continueWatchingClearProgress = continueWatchingClearProgress,
                        onClearAll =
                            if (clearContinueWatching != null && ContinueWatching.isContinueWatchingRow(row)) {
                                {
                                    onOpenClearContinueWatching()
                                    showClearContinueWatching = true
                                }
                            } else {
                                null
                            },
                    )
                }
                item {
                    ServerStatsRow(
                        server = server,
                        serverStats = serverStats,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(top = 24.dp),
                    )
                }
                item(key = "home_layout_actions") {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(top = 16.dp, start = 16.dp),
                    ) {
                        Button(
                            onClick = { showLayoutPicker = true },
                        ) {
                            Icon(
                                imageVector = Icons.Default.Menu,
                                contentDescription = null,
                            )
                            Spacer(Modifier.size(8.dp))
                            Text(text = "${stringResource(R.string.home_layout_switch)}: $activeLayoutName")
                        }
                        Button(
                            onClick = { navigationManager.navigate(Destination.CustomiseHome) },
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = null,
                            )
                            Spacer(Modifier.size(8.dp))
                            Text(text = stringResource(R.string.customise_home_screen))
                        }
                    }
                }
            }
        }
    }
}

/**
 * The image which should be shown behind the home screen rows for the currently focused item
 */
private fun backdropUrlFor(item: Any?): String? =
    when (item) {
        is SlimSceneData -> item.paths.screenshot
        is ImageData -> item.paths.image
        is PerformerData -> item.image_path
        is StudioData -> item.image_path
        is TagData -> item.image_path
        is MarkerData -> item.screenshot
        is GroupData -> item.front_image_path
        is GalleryData -> item.paths.cover
        else -> null
    }

/**
 * Full bleed backdrop for the focused home card.
 *
 * The [ImageRequest] is remembered per URL and the URL only changes once focus has settled, so
 * quickly scrubbing along a row no longer starts a new fetch, decode and 250ms crossfade for every
 * card that is passed over. The decode size is pinned so the request no longer depends on the
 * measured layout, which keeps it stable (and therefore cached) across recompositions.
 */
@Composable
private fun BoxScope.HomeBackdrop(
    imageUrl: String?,
    isSceneBackground: Boolean,
) {
    val context = LocalContext.current
    // Debounced state: the first backdrop shows immediately, later ones only once focus settles
    var backdropUrl by remember { mutableStateOf<String?>(null) }
    var backdropIsScene by remember { mutableStateOf(isSceneBackground) }
    LaunchedEffect(imageUrl, isSceneBackground) {
        if (imageUrl == null) {
            // Nothing to show, so drop the backdrop right away
            backdropUrl = null
        } else {
            if (backdropUrl != null) {
                delay(BACKDROP_SETTLE_MILLIS)
            }
            backdropUrl = imageUrl
            backdropIsScene = isSceneBackground
        }
    }
    val url = backdropUrl ?: return
    val request =
        remember(url, context) {
            ImageRequest
                .Builder(context)
                .data(url)
                .size(Size(960, 540))
                .transitionFactory(CrossFadeFactory(150.milliseconds))
                .build()
        }
    val gradientColor = MaterialTheme.colorScheme.background
    val (verticalScrim, horizontalScrim) =
        remember(gradientColor, backdropIsScene) {
            if (backdropIsScene) {
                Brush.verticalGradient(
                    colorStops =
                        arrayOf(
                            0f to gradientColor.copy(alpha = 0.35f),
                            0.55f to gradientColor.copy(alpha = 0.65f),
                            0.95f to gradientColor,
                        ),
                    startY = 0f,
                ) to
                    Brush.horizontalGradient(
                        colorStops =
                            arrayOf(
                                0f to gradientColor.copy(alpha = 0.72f),
                                0.35f to Color.Transparent,
                            ),
                        startX = 0f,
                        endX = Float.POSITIVE_INFINITY,
                    )
            } else {
                Brush.verticalGradient(
                    colorStops =
                        arrayOf(
                            0f to Color.Transparent,
                            0.55f to gradientColor.copy(alpha = 0.55f),
                            0.95f to gradientColor,
                        ),
                    startY = 0f,
                ) to
                    Brush.horizontalGradient(
                        colorStops =
                            arrayOf(
                                0f to gradientColor,
                                0.28f to gradientColor.copy(alpha = 0.72f),
                                0.68f to Color.Transparent,
                            ),
                        startX = 0f,
                        endX = Float.POSITIVE_INFINITY,
                    )
            }
        }
    AsyncImage(
        model = request,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        alignment = if (backdropIsScene) Alignment.Center else Alignment.TopEnd,
        modifier =
            if (backdropIsScene) {
                Modifier.fillMaxSize()
            } else {
                Modifier
                    .align(Alignment.TopEnd)
                    .fillMaxWidth(0.72f)
                    .fillMaxHeight(0.82f)
            }.drawWithContent {
                drawContent()
                drawRect(verticalScrim)
                drawRect(horizontalScrim)
            },
    )
}

@Composable
fun HomePageRow(
    uiConfig: ComposeUiConfig,
    row: FrontPageParser.FrontPageRow.Success,
    itemOnClick: ItemOnClicker<Any>,
    longClicker: LongClicker<Any>,
    onFocus: (Int, Any) -> Unit,
    rowFocusRequester: FocusRequester?,
    modifier: Modifier = Modifier,
    compactRows: Boolean = false,
    /**
     * Optional per-row override for clicking an item card (not the "View all" card)
     */
    rowItemOnClick: ItemOnClicker<Any>? = null,
    /**
     * Continue Watching only: scenes cleared so far while "Clear all" runs, or null
     */
    continueWatchingClearProgress: Int? = null,
    /**
     * Continue Watching only: opens the "Clear all" confirmation. Null hides the Clear all card.
     */
    onClearAll: (() -> Unit)? = null,
) {
    val navigationManager = LocalGlobalContext.current.navigationManager
    val isContinueWatching = ContinueWatching.isContinueWatchingRow(row)
    val showClearAll = onClearAll != null && row.data.isNotEmpty()
    // Index of the trailing Clear all card (after "View all")
    val clearAllIndex = row.data.size + 1
    Column(modifier = modifier) {
        ProvideTextStyle(
            MaterialTheme.typography.titleLarge.copy(
                color = MaterialTheme.colorScheme.onBackground,
                shadow =
                    Shadow(
                        color = Color.Black.copy(alpha = 0.75f),
                        offset = Offset(0f, 1f),
                        blurRadius = 6f,
                    ),
            ),
        ) {
            Text(
                modifier =
                    Modifier.padding(
                        top = if (compactRows) 8.dp else 20.dp,
                        bottom = if (compactRows) 6.dp else 10.dp,
                        start = 16.dp,
                    ),
                text = row.name,
            )
        }
        val firstFocus = remember { FocusRequester() }
        var focusedIndex by rememberSaveable { mutableIntStateOf(0) }
        // Identity of the focused item, so focus follows the same card when the row's data is
        // replaced in place and reordered (e.g. Continue Watching after playback, R2)
        var focusedItemId by rememberSaveable { mutableStateOf<String?>(null) }
        var rowHasFocus by remember { mutableStateOf(false) }
        val rowState = rememberLazyListState()
        val itemKeys = remember(row.data) { homeRowItemKeys(row.data) }
        LaunchedEffect(row.data) {
            val newIndex =
                remapFocusedIndex(row.data, focusedIndex, focusedItemId, trailingCards = if (showClearAll) 2 else 1)
            if (newIndex != focusedIndex) {
                focusedIndex = newIndex
                if (rowHasFocus) {
                    rowState.animateScrollToItem(newIndex)
                }
            }
        }
        // After "Clear all" the focused Clear all card disappears: move focus to the empty-state card
        var refocusWhenEmpty by remember { mutableStateOf(false) }
        LaunchedEffect(continueWatchingClearProgress != null) {
            // Clear all is only started from this row's card
            if (continueWatchingClearProgress != null && isContinueWatching) refocusWhenEmpty = true
        }
        LaunchedEffect(row.data.isEmpty(), continueWatchingClearProgress) {
            if (refocusWhenEmpty && continueWatchingClearProgress == null) {
                refocusWhenEmpty = false
                if (row.data.isEmpty()) {
                    rowState.scrollToItem(0)
                    withFrameNanos { }
                    firstFocus.tryRequestFocus()
                }
            }
        }
        val rowModifier =
            if (rowFocusRequester != null) Modifier.focusRequester(rowFocusRequester) else Modifier
        val server = LocalGlobalContext.current.server
        LazyRow(
            state = rowState,
            modifier =
                rowModifier
                    .onFocusChanged {
                        rowHasFocus = it.hasFocus
                        if (it.isFocused) {
                            firstFocus.tryRequestFocus()
                        }
                    }.focusGroup()
                    .focusRestorer(firstFocus)
                    .fillMaxWidth()
                    .onKeyEvent {
                        if (isPlayKeyUp(it)) {
                            // Only item cards play (not View all / Clear all / the empty state)
                            val item = row.data.getOrNull(focusedIndex) ?: return@onKeyEvent false
                            val destination =
                                getPlayDestinationForItem(
                                    server,
                                    item,
                                    FilterAndPosition(row.filter, focusedIndex),
                                )
                            return@onKeyEvent if (destination != null) {
                                navigationManager.navigate(destination)
                                true
                            } else {
                                false
                            }
                        }
                        return@onKeyEvent false
                    },
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            itemsIndexed(row.data, key = { index, _ -> itemKeys[index] }) { index, item ->
                if (item != null) {
                    val cardModifier =
                        if (index == focusedIndex) {
                            Modifier.focusRequester(firstFocus)
                        } else {
                            Modifier
                        }.onFocusChanged { focusState ->
                            if (focusState.isFocused) {
                                focusedIndex = index
                                focusedItemId = (item as? StashData)?.id
                                onFocus(index, item)
                            }
                        }
                    StashCard(
                        modifier = cardModifier,
                        uiConfig = uiConfig,
                        item = item,
                        itemOnClick = {
                            (rowItemOnClick ?: itemOnClick).onClick(
                                item,
                                FilterAndPosition(row.filter, index),
                            )
                        },
                        longClicker = longClicker,
                        getFilterAndPosition = { FilterAndPosition(row.filter, index) },
                    )
                }
            }
            if (row.data.isNotEmpty()) {
                item(key = HOME_ROW_VIEW_ALL_KEY) {
                    ViewAllCard(
                        modifier =
                            Modifier
                                .onFocusChanged { focusState ->
                                    if (focusState.isFocused) {
                                        focusedIndex = row.data.size
                                        focusedItemId = null
                                        onFocus(row.data.size, row.filter)
                                    }
                                }.ifElse(
                                    focusedIndex == row.data.size,
                                    Modifier.focusRequester(firstFocus),
                                ),
                        filter = row.filter,
                        itemOnClick = {
                            itemOnClick.onClick(
                                row.filter,
                                FilterAndPosition(row.filter, row.data.size),
                            )
                        },
                        longClicker = longClicker,
                        uiConfig = uiConfig,
                        getFilterAndPosition = { FilterAndPosition(row.filter, row.data.size) },
                    )
                }
            }
            if (showClearAll) {
                item(key = HOME_ROW_CLEAR_ALL_KEY) {
                    ClearAllCard(
                        modifier =
                            Modifier
                                .onFocusChanged { focusState ->
                                    if (focusState.isFocused) {
                                        focusedIndex = clearAllIndex
                                        focusedItemId = null
                                        onFocus(clearAllIndex, row.filter)
                                    }
                                }.ifElse(
                                    focusedIndex == clearAllIndex,
                                    Modifier.focusRequester(firstFocus),
                                ),
                        clearedCount = continueWatchingClearProgress,
                        onClick = { onClearAll?.invoke() },
                        uiConfig = uiConfig,
                    )
                }
            }
            if (isContinueWatching && row.data.isEmpty()) {
                item(key = HOME_ROW_EMPTY_KEY) {
                    ContinueWatchingEmptyCard(
                        modifier =
                            Modifier
                                .onFocusChanged { focusState ->
                                    if (focusState.isFocused) {
                                        focusedIndex = 0
                                        focusedItemId = null
                                        onFocus(0, row.filter)
                                    }
                                }.focusRequester(firstFocus),
                        uiConfig = uiConfig,
                    )
                }
            }
        }
    }
}

@Composable
fun ServerStatsRow(
    server: StashServer,
    serverStats: StatisticsQuery.Stats?,
    modifier: Modifier = Modifier,
) {
    val musicEventsMode = LocalMusicEventsMode.current
    serverStats?.let { stats ->
        Row(
            modifier = modifier,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            TitleValueText(
                stringResource(DataType.SCENE.pluralNameRes(musicEventsMode)),
                formatNumber(stats.scene_count, server.serverPreferences.abbreviateCounters),
            )
            TitleValueText(
                stringResource(R.string.stashapp_stats_scenes_size),
                formatBytes(stats.scenes_size.toLong()),
            )
            TitleValueText(
                stringResource(R.string.stashapp_images),
                formatNumber(stats.image_count, server.serverPreferences.abbreviateCounters),
            )
            TitleValueText(
                stringResource(R.string.stashapp_stats_image_size),
                formatBytes(stats.images_size.toLong()),
            )
            TitleValueText(
                stringResource(R.string.stashapp_stats_total_play_count),
                formatNumber(stats.total_play_count, server.serverPreferences.abbreviateCounters),
            )
            TitleValueText(
                stringResource(R.string.stashapp_stats_total_play_duration),
                stats.total_play_duration
                    .toLong()
                    .seconds
                    .toString(),
            )
            if (!musicEventsMode) {
                // The O counter is an adult-only statistic, so it is not shown for a music/events library
                TitleValueText(
                    stringResource(R.string.stashapp_stats_total_o_count),
                    formatNumber(stats.total_o_count, server.serverPreferences.abbreviateCounters),
                )
            }
        }
    }
}

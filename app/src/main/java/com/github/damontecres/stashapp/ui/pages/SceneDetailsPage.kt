package com.github.damontecres.stashapp.ui.pages

import android.content.Context
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.MutableCreationExtras
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.apollographql.apollo.api.Optional
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.api.fragment.ExtraImageData
import com.github.damontecres.stashapp.api.fragment.FullMarkerData
import com.github.damontecres.stashapp.api.fragment.FullSceneData
import com.github.damontecres.stashapp.api.fragment.GalleryData
import com.github.damontecres.stashapp.api.fragment.GroupData
import com.github.damontecres.stashapp.api.fragment.GroupRelationshipData
import com.github.damontecres.stashapp.api.fragment.ImageData
import com.github.damontecres.stashapp.api.fragment.MarkerData
import com.github.damontecres.stashapp.api.fragment.MinimalSceneData
import com.github.damontecres.stashapp.api.fragment.PerformerData
import com.github.damontecres.stashapp.api.fragment.SlimImageData
import com.github.damontecres.stashapp.api.fragment.SlimPerformerData
import com.github.damontecres.stashapp.api.fragment.SlimSceneData
import com.github.damontecres.stashapp.api.fragment.SlimTagData
import com.github.damontecres.stashapp.api.fragment.StashData
import com.github.damontecres.stashapp.api.fragment.StudioData
import com.github.damontecres.stashapp.api.fragment.TagData
import com.github.damontecres.stashapp.api.fragment.VideoSceneData
import com.github.damontecres.stashapp.api.type.CriterionModifier
import com.github.damontecres.stashapp.api.type.MultiCriterionInput
import com.github.damontecres.stashapp.api.type.SceneMarkerFilterType
import com.github.damontecres.stashapp.api.type.SortDirectionEnum
import com.github.damontecres.stashapp.data.DataType
import com.github.damontecres.stashapp.data.OCounter
import com.github.damontecres.stashapp.data.Scene
import com.github.damontecres.stashapp.data.SortAndDirection
import com.github.damontecres.stashapp.data.SortOption
import com.github.damontecres.stashapp.data.StashFindFilter
import com.github.damontecres.stashapp.filter.extractTitle
import com.github.damontecres.stashapp.navigation.Destination
import com.github.damontecres.stashapp.navigation.NavigationManager
import com.github.damontecres.stashapp.playback.CodecSupport
import com.github.damontecres.stashapp.playback.ExternalPlayerLauncher
import com.github.damontecres.stashapp.playback.ExternalPlayerPrefsStore
import com.github.damontecres.stashapp.playback.ExternalPlayerRouting
import com.github.damontecres.stashapp.playback.InstalledVideoPlayer
import com.github.damontecres.stashapp.playback.PlaybackMode
import com.github.damontecres.stashapp.playback.getStreamDecision
import com.github.damontecres.stashapp.proto.StreamChoice
import com.github.damontecres.stashapp.suppliers.FilterArgs
import com.github.damontecres.stashapp.ui.ComposeUiConfig
import com.github.damontecres.stashapp.ui.FontAwesome
import com.github.damontecres.stashapp.ui.LocalGlobalContext
import com.github.damontecres.stashapp.ui.components.CircularProgress
import com.github.damontecres.stashapp.ui.components.DefaultLongClicker
import com.github.damontecres.stashapp.ui.components.DeleteDialog
import com.github.damontecres.stashapp.ui.components.DialogActionColumn
import com.github.damontecres.stashapp.ui.components.DialogItem
import com.github.damontecres.stashapp.ui.components.DialogPopup
import com.github.damontecres.stashapp.ui.components.FocusPair
import com.github.damontecres.stashapp.ui.components.ItemOnClicker
import com.github.damontecres.stashapp.ui.components.LongClicker
import com.github.damontecres.stashapp.ui.components.MarkerDurationDialog
import com.github.damontecres.stashapp.ui.components.RegisterScrollToTop
import com.github.damontecres.stashapp.ui.components.RowColumn
import com.github.damontecres.stashapp.ui.components.SceneTaggerDialog
import com.github.damontecres.stashapp.ui.components.ScrollToTopRegistry
import com.github.damontecres.stashapp.ui.components.buildNavigationLongPressItems
import com.github.damontecres.stashapp.ui.components.buildNeedsUpscalingDialogItem
import com.github.damontecres.stashapp.ui.components.buildSceneSourceMenuItems
import com.github.damontecres.stashapp.ui.components.filter.InputTextAction
import com.github.damontecres.stashapp.ui.components.filter.InputTextDialog
import com.github.damontecres.stashapp.ui.components.isSceneCurrentlyWatched
import com.github.damontecres.stashapp.ui.components.launchSceneQuickAction
import com.github.damontecres.stashapp.ui.components.playback.ChooseExternalPlayerDialog
import com.github.damontecres.stashapp.ui.components.prefs.playSceneDetailsPreviewOrDefault
import com.github.damontecres.stashapp.ui.components.scene.SceneDescriptionDialog
import com.github.damontecres.stashapp.ui.components.scene.SceneDetailsHeader
import com.github.damontecres.stashapp.ui.components.scene.ScenePreviewDialog
import com.github.damontecres.stashapp.ui.components.scene.SceneDetailsViewModel
import com.github.damontecres.stashapp.ui.components.scene.SceneLoadingState
import com.github.damontecres.stashapp.ui.components.scene.SceneTechnicalDetailsDialog
import com.github.damontecres.stashapp.ui.components.scene.SceneHistory
import com.github.damontecres.stashapp.ui.components.scene.sceneDetailsBody
import com.github.damontecres.stashapp.ui.components.scene.shouldPlaySceneHeaderPreview
import com.github.damontecres.stashapp.ui.theme.SafeArea
import com.github.damontecres.stashapp.ui.tryRequestFocus
import com.github.damontecres.stashapp.util.MutationEngine
import com.github.damontecres.stashapp.util.RightClickPickerRequest
import com.github.damontecres.stashapp.util.SceneWatchStateStore
import com.github.damontecres.stashapp.util.StashServer
import com.github.damontecres.stashapp.util.asString
import com.github.damontecres.stashapp.util.fakeMarker
import com.github.damontecres.stashapp.util.formatMarkerJumpLabel
import com.github.damontecres.stashapp.util.isFavourite
import com.github.damontecres.stashapp.util.SceneFeaturing
import com.github.damontecres.stashapp.util.isInProgress
import com.github.damontecres.stashapp.util.isSceneInProgress
import com.github.damontecres.stashapp.util.isValidEditedDate
import com.github.damontecres.stashapp.util.isValidEditedName
import com.github.damontecres.stashapp.util.isWatched
import com.github.damontecres.stashapp.util.launchGenerateSubtitles
import com.github.damontecres.stashapp.util.needsUpscaling
import com.github.damontecres.stashapp.util.resume_position
import com.github.damontecres.stashapp.util.titleOrFilename
import com.github.damontecres.stashapp.util.toLongMilliseconds
import com.github.damontecres.stashapp.util.toSeconds
import com.github.damontecres.stashapp.util.toggleSceneFavourite
import com.github.damontecres.stashapp.views.durationToString
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.yield

@Composable
fun SceneDetailsPage(
    server: StashServer,
    navigationManager: NavigationManager,
    sceneId: String,
    itemOnClick: ItemOnClicker<Any>,
    playOnClick: (position: Long, mode: PlaybackMode) -> Unit,
    uiConfig: ComposeUiConfig,
    modifier: Modifier = Modifier,
    onUpdateTitle: ((AnnotatedString) -> Unit)? = null,
    refreshTrigger: Int = 0,
) {
    val viewModel =
        ViewModelProvider.create(
            LocalViewModelStoreOwner.current!!,
            SceneDetailsViewModel.Factory,
            MutableCreationExtras().apply {
                set(SceneDetailsViewModel.SERVER_KEY, server)
                set(SceneDetailsViewModel.SCENE_ID_KEY, sceneId)
                set(
                    SceneDetailsViewModel.PAGE_SIZE_KEY,
                    uiConfig.preferences.searchPreferences.maxResults,
                )
            },
        )[SceneDetailsViewModel::class]
    val loadingState by viewModel.loadingState.observeAsState()
    val tags by viewModel.tags.observeAsState(listOf())
    val performers by viewModel.performers.observeAsState(listOf())
    val galleries by viewModel.galleries.observeAsState(listOf())
    val groups by viewModel.groups.observeAsState(listOf())
    val markers by viewModel.markers.observeAsState(listOf())
    val rating100 by viewModel.rating100.observeAsState(0)
    val oCount by viewModel.oCount.observeAsState(0)
    val studio by viewModel.studio.observeAsState(null)
    val suggestions by viewModel.suggestions.observeAsState(listOf())
    val history by viewModel.history.observeAsState(SceneHistory.EMPTY)
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.init()
    }
    var lastHandledRefresh by remember { mutableIntStateOf(refreshTrigger) }
    LaunchedEffect(refreshTrigger) {
        if (refreshTrigger != lastHandledRefresh) {
            lastHandledRefresh = refreshTrigger
            viewModel.init()
        }
    }
    val watchOverrides by SceneWatchStateStore.overrides.collectAsState()
    val sceneWatchVersion = watchOverrides[sceneId]?.version ?: 0L
    var lastHandledWatchVersion by remember(sceneId) { mutableLongStateOf(sceneWatchVersion) }
    LaunchedEffect(sceneWatchVersion) {
        if (sceneWatchVersion != lastHandledWatchVersion) {
            lastHandledWatchVersion = sceneWatchVersion
            viewModel.init()
        }
    }

    when (val state = loadingState) {
        SceneLoadingState.Error -> {
            Text(
                "Error",
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        SceneLoadingState.Loading -> {
            CircularProgress()
        }

        is SceneLoadingState.Success -> {
            LaunchedEffect(state.scene.titleOrFilename) {
                state.scene.titleOrFilename?.let {
                    onUpdateTitle?.invoke(AnnotatedString(it))
                }
            }
            SceneDetails(
                server = server,
                scene = state.scene,
                rating100 = rating100,
                oCount = oCount,
                tags = tags,
                performers = performers,
                galleries = galleries,
                groups = groups,
                markers = markers,
                studio = studio,
                suggestions = suggestions,
                history = history,
                uiConfig = uiConfig,
                itemOnClick = itemOnClick,
                playOnClick = playOnClick,
                addItem = { item ->
                    when (item) {
                        is PerformerData, is SlimPerformerData -> viewModel.addPerformer(item.id)
                        is TagData, is SlimTagData -> viewModel.addTag(item.id)
                        is GroupData, is GroupRelationshipData -> viewModel.addGroup(item.id)
                        is GalleryData -> viewModel.addGallery(item.id)
                        is StudioData -> viewModel.setStudio(item.id)
                        is MarkerData -> viewModel.addMarker(item)
                        is FullMarkerData -> throw UnsupportedOperationException()
                        is ImageData, is ExtraImageData, is SlimImageData -> throw UnsupportedOperationException()
                        is SlimSceneData, is FullSceneData, is VideoSceneData, is MinimalSceneData -> throw UnsupportedOperationException()
                    }
                },
                removeItem = { item ->
                    when (item) {
                        is PerformerData, is SlimPerformerData -> viewModel.removePerformer(item.id)
                        is TagData, is SlimTagData -> viewModel.removeTag(item.id)
                        is GroupData, is GroupRelationshipData -> viewModel.removeGroup(item.id)
                        is GalleryData -> viewModel.removeGallery(item.id)
                        is StudioData -> viewModel.removeStudio()
                        is MarkerData, is FullMarkerData -> viewModel.removeMarker(item.id)
                        is ImageData, is ExtraImageData, is SlimImageData -> throw UnsupportedOperationException()
                        is SlimSceneData, is FullSceneData, is VideoSceneData, is MinimalSceneData -> throw UnsupportedOperationException()
                    }
                },
                oCountAction = viewModel::updateOCount,
                onRatingChange = {
                    viewModel.updateRating(it)
                },
                onEditSceneTitle = { newTitle ->
                    viewModel.updateTitle(newTitle) { ok ->
                        Toast
                            .makeText(
                                context,
                                context.getString(
                                    if (ok) R.string.scene_title_updated else R.string.error_updating_scene_title,
                                ),
                                Toast.LENGTH_SHORT,
                            ).show()
                    }
                },
                onEditSceneDate = { newDate ->
                    viewModel.updateDate(newDate) { ok ->
                        Toast
                            .makeText(
                                context,
                                context.getString(
                                    if (ok) R.string.scene_date_updated else R.string.error_updating_scene_date,
                                ),
                                Toast.LENGTH_SHORT,
                            ).show()
                    }
                },
                onSceneDelete = { deleteFiles, deleteGenerated ->
                    viewModel.deleteScene(deleteFiles, deleteGenerated) {
                        if (it) {
                            Toast.makeText(context, "Deleted", Toast.LENGTH_SHORT).show()
                            navigationManager.goBack()
                        } else {
                            Toast
                                .makeText(context, "Error deleting scene", Toast.LENGTH_SHORT)
                                .show()
                        }
                    }
                },
                onRefresh = { viewModel.init() },
                modifier = modifier,
            )
        }

        null -> {}
    }
}

data class SearchForParams(
    val dataType: DataType,
    val id: Long = -1L,
)

data class DialogParams(
    val fromLongClick: Boolean,
    val title: String,
    val items: List<DialogItem>,
)

@Composable
fun SceneDetails(
    server: StashServer,
    scene: FullSceneData,
    rating100: Int,
    oCount: Int,
    tags: List<TagData>,
    performers: List<PerformerData>,
    galleries: List<GalleryData>,
    groups: List<GroupData>,
    markers: List<MarkerData>,
    studio: StudioData?,
    suggestions: List<SlimSceneData>,
    uiConfig: ComposeUiConfig,
    itemOnClick: ItemOnClicker<Any>,
    playOnClick: (position: Long, mode: PlaybackMode) -> Unit,
    addItem: (item: StashData) -> Unit,
    removeItem: (item: StashData) -> Unit,
    onSceneDelete: (deleteFiles: Boolean, deleteGenerated: Boolean) -> Unit,
    oCountAction: (action: suspend MutationEngine.(String) -> OCounter) -> Unit,
    onRatingChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    showRatingBar: Boolean = true,
    onRefresh: (() -> Unit)? = null,
    onEditSceneTitle: ((String) -> Unit)? = null,
    onEditSceneDate: ((String) -> Unit)? = null,
    history: SceneHistory = SceneHistory.EMPTY,
) {
    val context = LocalContext.current
    val navigationManager = LocalGlobalContext.current.navigationManager
    val scope = rememberCoroutineScope()

    var showDialog by remember { mutableStateOf<DialogParams?>(null) }
    var showDescriptionDialog by remember { mutableStateOf(false) }
    var showDetailsDialog by remember { mutableStateOf(false) }
    var searchForDataType by remember { mutableStateOf<SearchForParams?>(null) }
    // GigVault: pick a guest to credit as "featuring"
    var showFeaturedSearch by remember { mutableStateOf(false) }
    val featuredIds = remember(scene.custom_fields) { SceneFeaturing.featuredIds(scene.custom_fields) }
    var rightClickPicker by remember { mutableStateOf<RightClickPickerRequest?>(null) }
    var textInputAction by remember { mutableStateOf<InputTextAction?>(null) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showTaggerDialog by remember { mutableStateOf(false) }
    var showPreviewDialog by remember { mutableStateOf(false) }
    var longClickTaggerScene by remember { mutableStateOf<FullSceneData?>(null) }
    var showExternalPlayerPicker by remember { mutableStateOf(false) }
    val watchOverrides by SceneWatchStateStore.overrides.collectAsState()
    val isWatched = isSceneCurrentlyWatched(scene.play_count, watchOverrides[scene.id])
    var localFavourite by remember(scene.id, scene.isFavourite) { mutableStateOf(scene.isFavourite) }

    val installedExternalPlayers = remember(context) { ExternalPlayerLauncher.discoverInstalledPlayers(context) }
    val externalConfig = remember(context) { ExternalPlayerPrefsStore.load(context) }
    val preferredExternalPlayer =
        remember(installedExternalPlayers, externalConfig) {
            ExternalPlayerLauncher.resolvePreferredPlayer(context, externalConfig, installedExternalPlayers)
        }
    val hasStreamUrl = !scene.paths.stream.isNullOrBlank()
    val externalButtonLabel =
        if (installedExternalPlayers.isNotEmpty() && hasStreamUrl) {
            preferredExternalPlayer?.label ?: context.getString(R.string.external_player_short)
        } else {
            null
        }
    var externalLaunchStartedAtMs by rememberSaveable(scene.id) { mutableLongStateOf(0L) }
    val externalPlayerLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val sceneDurationMs =
                scene.files
                    .firstOrNull()
                    ?.videoFile
                    ?.duration
                    ?.times(1000.0)
                    ?.toLong()
            ExternalPlayerLauncher.recordPlaybackResult(
                server = server,
                uiConfig = uiConfig,
                sceneId = scene.id,
                startedAtMs = externalLaunchStartedAtMs,
                resultCode = result.resultCode,
                resultData = result.data,
                sceneDurationMs = sceneDurationMs,
                onSaved = { onRefresh?.invoke() },
            )
        }

    fun launchInExternalPlayer(player: InstalledVideoPlayer) {
        val playbackScene = Scene.fromFullSceneData(scene)
        val decision =
            getStreamDecision(
                context,
                playbackScene,
                PlaybackMode.Choose,
                uiConfig.preferences.playbackPreferences.streamChoice,
                uiConfig.preferences.playbackPreferences.transcodeAboveResolution,
                CodecSupport.getSupportedCodecs(uiConfig.preferences.playbackPreferences),
            )
        val selectedStream =
            ExternalPlayerRouting.resolveExternalStream(
                scene = playbackScene,
                decision = decision,
                preferredStreamChoice = uiConfig.preferences.playbackPreferences.streamChoice,
                targetPackage = player.packageName,
            ) ?: return
        if (selectedStream.isTranscoded) {
            Toast
                .makeText(
                    context,
                    "Exceeds TV 4K decoder — playing ${selectedStream.label} in ${player.label}",
                    Toast.LENGTH_LONG,
                ).show()
        }
        val authUrl = ExternalPlayerRouting.buildExternalStreamUrl(selectedStream.url, server.url, server.apiKey)
        val startPosMs =
            if (server.serverPreferences.alwaysStartFromBeginning) {
                0L
            } else {
                scene.resume_position ?: 0L
            }
        val intent =
            ExternalPlayerLauncher.buildViewIntent(
                streamUrl = authUrl,
                title = scene.titleOrFilename,
                startPositionMs = startPosMs,
                apiKey = server.apiKey,
                targetPlayer = player,
            )
        try {
            externalLaunchStartedAtMs = System.currentTimeMillis()
            externalPlayerLauncher.launch(intent)
        } catch (ex: Exception) {
            Log.w("SceneDetails", "Failed launching external player ${player.packageName}", ex)
            Toast
                .makeText(
                    context,
                    context.getString(R.string.external_player_launch_error),
                    Toast.LENGTH_SHORT,
                ).show()
        }
    }

    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    var focusPosition by rememberSaveable { mutableStateOf<RowColumn?>(null) }
    var savedFocusPosition by rememberSaveable { mutableStateOf<RowColumn?>(null) }
    val focusPositionRequester = remember { FocusRequester() }
    val headerFocusRequester = remember { FocusRequester() }
    /* How focus restoring works (such as entering or coming back to this page):
       Focus will be either on the SceneDetailsHeader or an ItemRow
       Each card gets an onFocus modifier to callback its row & column, which is saved in focusPosition
       When restoring focus, if focusPosition is set, then pass the focusPositionRequester into that ItemRow
       That ItemRow must assign that FocusRequester to the right card
       When this page leaves composition, save the currently focused position
       Finally, on recomposing, the FocusRequester is called. If focusPosition is null, instead
       SceneHeaderDetails will be brought into view and headerFocusRequester will be called
     */

    var showMarkerDurationDialog by remember { mutableStateOf(false) }
    if (showMarkerDurationDialog) {
        MarkerDurationDialog(
            onDismissRequest = { showMarkerDurationDialog = false },
            onClick = { playAllMarkers(navigationManager, scene.id, it) },
        )
    }

    val createFocusPair = { row: Int ->
        focusPosition?.let {
            if (it.row == row) {
                FocusPair(
                    it.row,
                    it.column,
                    focusPositionRequester,
                )
            } else {
                null
            }
        }
    }
//    LifecycleStartEffect(Unit) {
//        onStopOrDispose {
//            savedFocusPosition = focusPosition
//        }
//    }

    val cardOnFocus = { isFocused: Boolean, row: Int, column: Int ->
        if (isFocused) {
            focusPosition = RowColumn(row, column)
        } else if (focusPosition?.let { it.row == row && it.column == column } == true) {
            savedFocusPosition = focusPosition
//            focusPosition = null
        }
//        Log.v(
//            "SceneDetails",
//            "cardOnFocus: isFocused=$isFocused, row=$row, column=$column, savedFocusPosition=$savedFocusPosition, focusPosition=$focusPosition",
//        )
    }
    val focusManager = LocalFocusManager.current
    val defaultLongClicker =
        remember(server) {
            DefaultLongClicker(
                navigationManager,
                itemOnClick,
                server.serverPreferences.alwaysStartFromBeginning,
                markerPlayAllOnClick = { },
                server = server,
                scope = scope,
                onSceneMutated = onRefresh,
                onOpenPicker = { rightClickPicker = it },
                onOpenTextInput = { textInputAction = it },
                onOpenSceneTagger = { longClickTaggerScene = it },
                isOnHomeScreen = { false },
            ) { showDialog = it }
        }
    val removeLongClicker =
        remember {
            LongClicker<Any> { item, filterAndPosition ->
                item as StashData
                showDialog =
                    DialogParams(
                        title = extractTitle(item) ?: "",
                        fromLongClick = true,
                        items =
                            buildList {
                                add(
                                    DialogItem(
                                        context.getString(R.string.go_to),
                                        Icons.Default.PlayArrow,
                                    ) {
                                        itemOnClick.onClick(
                                            item,
                                            filterAndPosition,
                                        )
                                    },
                                )
                                if (Destination.getDataType(item) == DataType.MARKER) {
                                    add(
                                        DialogItem(
                                            context.getString(R.string.stashapp_details),
                                            Icons.Default.Info,
                                        ) {
                                            navigationManager.navigate(
                                                Destination.MarkerDetails(
                                                    item.id,
                                                ),
                                            )
                                        },
                                    )
                                    if (uiConfig.readOnlyModeDisabled) {
                                        add(
                                            DialogItem(
                                                context.getString(R.string.timestamps),
                                                Icons.Default.Edit,
                                            ) {
                                                navigationManager.navigate(
                                                    Destination.UpdateMarker(
                                                        item.id,
                                                    ),
                                                )
                                            },
                                        )
                                    }
                                }
                                if (uiConfig.readOnlyModeDisabled && item !is SlimSceneData) {
                                    if (item is PerformerData) {
                                        add(
                                            DialogItem(
                                                context.getString(R.string.edit_performer_name),
                                                Icons.Default.Edit,
                                            ) {
                                                textInputAction =
                                                    InputTextAction(
                                                        title = context.getString(R.string.edit_performer_name),
                                                        value = item.name,
                                                        keyboardType = KeyboardType.Text,
                                                        isValid = ::isValidEditedName,
                                                        onSubmit = { newName ->
                                                            launchSceneQuickAction(context, scope, onRefresh) {
                                                                val updated =
                                                                    MutationEngine(server).updatePerformer(
                                                                        performerId = item.id,
                                                                        name = newName,
                                                                    )
                                                                if (updated == null) {
                                                                    throw IllegalStateException(
                                                                        context.getString(R.string.error_updating_performer_name),
                                                                    )
                                                                }
                                                                context.getString(R.string.performer_name_updated)
                                                            }
                                                        },
                                                    )
                                            },
                                        )
                                    }
                                    if (item is StudioData) {
                                        add(
                                            DialogItem(
                                                context.getString(R.string.replace),
                                                Icons.Default.Edit,
                                            ) {
                                                searchForDataType = SearchForParams(DataType.STUDIO)
                                            },
                                        )
                                    }
                                    add(
                                        DialogItem(
                                            onClick = {
                                                when (item) {
                                                    is StudioData -> headerFocusRequester.tryRequestFocus()
                                                    else -> focusManager.moveFocus(FocusDirection.Previous)
                                                }
                                                removeItem(item)
                                            },
                                            headlineContent = {
                                                Text(stringResource(R.string.stashapp_actions_remove))
                                            },
                                            leadingContent = {
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = stringResource(R.string.stashapp_actions_remove),
                                                    tint = Color.Red,
                                                )
                                            },
                                        ),
                                    )
                                }
                                addAll(
                                    buildNavigationLongPressItems(
                                        context = context,
                                        onScrollToTop = ScrollToTopRegistry.activeScrollToTopAction(),
                                        onBackHome = { navigationManager.goToMain() },
                                    ),
                                )
                            },
                    )
            }
        }
    val listState = rememberLazyListState()
    val jumpToTop = {
        scope.launch {
            savedFocusPosition = null
            focusPosition = null
            listState.animateScrollToItem(0)
            repeat(4) {
                withFrameNanos { }
                if (headerFocusRequester.tryRequestFocus()) return@launch
            }
        }
    }
    RegisterScrollToTop(
        isAtTop = {
            listState.firstVisibleItemIndex == 0 &&
                listState.firstVisibleItemScrollOffset == 0
        },
        scrollToTop = { jumpToTop() },
    )
    BackHandler(
        enabled =
            uiConfig.preferences.interfacePreferences.scrollTopOnBack &&
                listState.firstVisibleItemIndex > 0,
    ) {
        jumpToTop()
    }
    val launchPlayback: (Long, PlaybackMode) -> Unit = { position, mode ->
        savedFocusPosition = null
        focusPosition = null
        playOnClick(position, mode)
    }
    val openMarkerJumpPicker = {
        showDialog =
            DialogParams(
                title = context.getString(R.string.jump_to_marker),
                fromLongClick = false,
                items =
                    markers
                        .sortedBy { it.seconds }
                        .map { marker ->
                            val label =
                                formatMarkerJumpLabel(
                                    title = marker.title,
                                    primaryTagName = marker.primary_tag.slimTagData.name,
                                    timestamp = durationToString(marker.seconds),
                                )
                            DialogItem(
                                headlineContent = { Text(text = label) },
                                leadingContent = {
                                    Icon(
                                        imageVector = Icons.Default.Place,
                                        contentDescription = null,
                                        tint = Color(0xFFFFCA28),
                                    )
                                },
                                onClick = {
                                    launchPlayback(
                                        marker.seconds.toLongMilliseconds,
                                        PlaybackMode.Choose,
                                    )
                                },
                            )
                        },
            )
    }
    val openEditDialog = {
        showDialog =
            DialogParams(
                title = context.getString(R.string.stashapp_actions_edit) + "...",
                fromLongClick = false,
                items =
                    buildList {
                        if (onEditSceneTitle != null) {
                            add(
                                DialogItem(
                                    context.getString(R.string.edit_scene_title),
                                    Icons.Default.Edit,
                                ) {
                                    textInputAction =
                                        InputTextAction(
                                            title = context.getString(R.string.edit_scene_title),
                                            value = scene.title ?: scene.titleOrFilename ?: "",
                                            keyboardType = KeyboardType.Text,
                                            isValid = ::isValidEditedName,
                                            onSubmit = { newTitle -> onEditSceneTitle.invoke(newTitle) },
                                        )
                                },
                            )
                        }
                        if (onEditSceneDate != null) {
                            add(
                                DialogItem(
                                    headlineContent = { Text(text = context.getString(R.string.edit_scene_date)) },
                                    supportingContent = {
                                        Text(text = scene.date?.takeIf { it.isNotBlank() } ?: context.getString(R.string.no_date_set))
                                    },
                                    leadingContent = { Icon(Icons.Default.DateRange, contentDescription = null) },
                                    onClick = {
                                        textInputAction =
                                            InputTextAction(
                                                title = context.getString(R.string.edit_scene_date_hint),
                                                value = scene.date ?: "",
                                                keyboardType = KeyboardType.Text,
                                                isValid = ::isValidEditedDate,
                                                onSubmit = { newDate -> onEditSceneDate.invoke(newDate) },
                                            )
                                    },
                                ),
                            )
                        }
                        add(
                            DialogItem(
                                context.getString(R.string.tag_scene),
                                Icons.Default.Search,
                            ) {
                                showTaggerDialog = true
                            },
                        )
                        add(
                            DialogItem(
                                headlineContent = {
                                    Text(
                                        text = context.getString(R.string.stashapp_actions_create_marker),
                                    )
                                },
                                supportingContent = {
                                    Text(text = durationToString(scene.resume_time ?: 0.0))
                                },
                                leadingContent = {
                                    Text(
                                        text = context.getString(DataType.MARKER.iconStringId),
                                        fontFamily = FontAwesome,
                                    )
                                },
                                onClick = {
                                    searchForDataType =
                                        SearchForParams(
                                            DataType.TAG,
                                            scene.resume_position ?: 0L,
                                        )
                                },
                            ),
                        )
                        add(
                            DialogItem(
                                context.getString(R.string.add_tag),
                                DataType.TAG.iconStringId,
                            ) {
                                searchForDataType = SearchForParams(DataType.TAG)
                            },
                        )
                        add(
                            DialogItem(
                                context.getString(R.string.add_performer),
                                DataType.PERFORMER.iconStringId,
                            ) {
                                searchForDataType = SearchForParams(DataType.PERFORMER)
                            },
                        )
                        if (uiConfig.musicEventsMode) {
                            add(
                                DialogItem(
                                    context.getString(R.string.add_featured_artist),
                                    DataType.PERFORMER.iconStringId,
                                ) {
                                    showFeaturedSearch = true
                                },
                            )
                            performers.filter { it.id in featuredIds }.forEach { guest ->
                                add(
                                    DialogItem(
                                        context.getString(R.string.remove_featured_artist, guest.name),
                                        Icons.Default.Clear,
                                    ) {
                                        launchSceneQuickAction(context, scope, onRefresh) {
                                            SceneFeaturing.setFeatured(server, scene.id, scene.custom_fields, guest.id, false)
                                            context.getString(R.string.featured_artist_removed, guest.name)
                                        }
                                    },
                                )
                            }
                        }
                        add(
                            DialogItem(
                                context.getString(R.string.set_studio),
                                DataType.STUDIO.iconStringId,
                            ) {
                                searchForDataType = SearchForParams(DataType.STUDIO)
                            },
                        )
                        add(
                            DialogItem(
                                context.getString(R.string.add_group),
                                DataType.GROUP.iconStringId,
                            ) {
                                searchForDataType = SearchForParams(DataType.GROUP)
                            },
                        )
                        add(
                            DialogItem(
                                context.getString(R.string.add_gallery),
                                DataType.GALLERY.iconStringId,
                            ) {
                                searchForDataType = SearchForParams(DataType.GALLERY)
                            },
                        )
                    },
            )
    }

    @OptIn(ExperimentalFoundationApi::class)
    val defaultBringIntoViewSpec = LocalBringIntoViewSpec.current
    @OptIn(ExperimentalFoundationApi::class)
    val headerPinnedBringIntoViewSpec =
        remember(defaultBringIntoViewSpec, listState) {
            object : BringIntoViewSpec {
                override fun calculateScrollDistance(
                    offset: Float,
                    size: Float,
                    containerSize: Float,
                ): Float {
                    val atTop =
                        listState.firstVisibleItemIndex == 0 &&
                            listState.firstVisibleItemScrollOffset == 0
                    if (atTop && offset >= 0f && offset + size <= containerSize) {
                        return 0f
                    }
                    return defaultBringIntoViewSpec.calculateScrollDistance(
                        offset = offset,
                        size = size,
                        containerSize = containerSize,
                    )
                }
            }
        }

    val headerIsAtTop by remember(listState) {
        derivedStateOf { listState.firstVisibleItemIndex == 0 }
    }
    val isOverlayDialogOpen =
        showPreviewDialog ||
            showDescriptionDialog ||
            showDetailsDialog ||
            showDeleteDialog ||
            showTaggerDialog ||
            showExternalPlayerPicker ||
            showDialog != null ||
            searchForDataType != null ||
            rightClickPicker != null ||
            textInputAction != null ||
            longClickTaggerScene != null ||
            showMarkerDurationDialog
    val playHeaderPreview =
        shouldPlaySceneHeaderPreview(
            settingEnabled = uiConfig.preferences.interfacePreferences.playSceneDetailsPreviewOrDefault,
            previewUrl = scene.paths.preview,
            isHeaderAtTop = headerIsAtTop,
            hasBodyCardFocus = focusPosition != null,
            isOverlayDialogOpen = isOverlayDialogOpen,
        )

    @OptIn(ExperimentalFoundationApi::class)
    CompositionLocalProvider(LocalBringIntoViewSpec provides headerPinnedBringIntoViewSpec) {
    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(bottom = 135.dp),
        modifier = modifier,
    ) {
        item {
            SceneDetailsHeader(
                modifier =
                    Modifier.focusProperties {
                        onEnter = {
                            savedFocusPosition = null
                            focusPosition = null
                        }
                    },
                bringIntoViewRequester = bringIntoViewRequester,
                shouldBringHeaderIntoView = {
                    listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0
                },
                focusRequester = headerFocusRequester,
                scene = scene,
                rating100 = rating100,
                oCount = oCount,
                uiConfig = uiConfig,
                itemOnClick = itemOnClick,
                playOnClick = launchPlayback,
                showRatingBar = showRatingBar,
                onRatingChange = onRatingChange,
                removeLongClicker = removeLongClicker,
                studio = studio,
                alwaysStartFromBeginning = server.serverPreferences.alwaysStartFromBeginning,
                showEditButton = uiConfig.readOnlyModeDisabled,
                isFavourite = localFavourite,
                onToggleFavourite =
                    if (uiConfig.musicEventsMode) {
                        null // in More
                    } else {
                        {
                            launchSceneQuickAction(context, scope, onRefresh) {
                                val nowFav = toggleSceneFavourite(server, scene.id)
                                localFavourite = nowFav
                                context.getString(
                                    if (nowFav) R.string.added_to_favourites else R.string.removed_from_favourites,
                                )
                            }
                        }
                    },
                creditLines =
                    if (uiConfig.musicEventsMode) {
                        listOfNotNull(
                            performers.takeIf { it.isNotEmpty() }?.let { p ->
                                val (guests, headliners) = p.partition { it.id in featuredIds }
                                context.getString(if (headliners.size > 1) R.string.music_performers else R.string.music_performer) to
                                    SceneFeaturing.creditText(headliners.map { it.name }, guests.map { it.name })
                            },
                            studio?.let { context.getString(R.string.music_studio) to it.name },
                            groups.takeIf { it.isNotEmpty() }?.let { g ->
                                context.getString(if (g.size > 1) R.string.music_groups else R.string.music_group) to
                                    g.joinToString(", ") { it.name }
                            },
                        )
                    } else {
                        emptyList()
                    },
                isWatched = isWatched,
                onToggleWatched =
                    if (uiConfig.musicEventsMode) {
                        null // Mark watched / unwatched is in More
                    } else {
                        {
                            val targetWatched = !isWatched
                            launchSceneQuickAction(context, scope, onRefresh) {
                                if (targetWatched) {
                                    MutationEngine(server).markSceneWatched(scene.id)
                                    context.getString(R.string.marked_watched)
                                } else {
                                    MutationEngine(server).markSceneUnwatched(scene.id)
                                    context.getString(R.string.marked_unwatched)
                                }
                            }
                        }
                    },
                previewLabel =
                    if (!scene.paths.preview.isNullOrBlank()) {
                        "Preview"
                    } else {
                        "Cover"
                    },
                previewOnClick =
                    if (!uiConfig.musicEventsMode && (!scene.paths.preview.isNullOrBlank() || !scene.paths.screenshot.isNullOrBlank())) {
                        { showPreviewDialog = true }
                    } else {
                        null
                    },
                playHeaderPreview = playHeaderPreview,
                editOnClick = openEditDialog,
                moreOnClick = {
                    showDialog =
                        DialogParams(
                            title = context.getString(R.string.more) + "...",
                            fromLongClick = false,
                            items =
                                moreOptionsItems(
                                    server = server,
                                    context = context,
                                    navigationManager = navigationManager,
                                    scene = scene,
                                    markers = markers,
                                    playOnClick = launchPlayback,
                                    showDurationDialog = { showMarkerDurationDialog = true },
                                    detailsOnClick = { showDetailsDialog = true },
                                    descriptionOnClick = { showDescriptionDialog = true },
                                    streamChoice = uiConfig.preferences.playbackPreferences.streamChoice,
                                    readOnlyModeDisabled = uiConfig.readOnlyModeDisabled,
                                    scope = scope,
                                    onSceneMutated = onRefresh,
                                    jumpToMarkerOnClick = openMarkerJumpPicker,
                                    tagOnClick = { showTaggerDialog = true },
                                    chooseExternalPlayerOnClick =
                                        if (installedExternalPlayers.isNotEmpty() && hasStreamUrl) {
                                            { showExternalPlayerPicker = true }
                                        } else {
                                            null
                                        },
                                    isWatched = isWatched,
                                    isFavourite = localFavourite,
                                    editOnClick = openEditDialog,
                                    oCount = oCount,
                                    sfwMode = uiConfig.hideAdultContent,
                                    onOCountIncrement = { oCountAction.invoke(MutationEngine::incrementOCounter) },
                                    deleteOnClick = { showDeleteDialog = true },
                                    previewOnClick =
                                        if (uiConfig.musicEventsMode &&
                                            (!scene.paths.preview.isNullOrBlank() || !scene.paths.screenshot.isNullOrBlank())
                                        ) {
                                            { showPreviewDialog = true }
                                        } else {
                                            null
                                        },
                                ) +
                                    if (uiConfig.readOnlyModeDisabled) {
                                        buildSceneSourceMenuItems(
                                            context = context,
                                            server = server,
                                            scope = scope,
                                            sceneId = scene.id,
                                            sceneTitle = scene.title ?: scene.titleOrFilename ?: scene.id,
                                            showSubDialog = { showDialog = it },
                                            onSceneMutated = onRefresh,
                                        )
                                    } else {
                                        emptyList()
                                    },
                        )
                },
                markerCount = markers.size,
                markersOnClick = openMarkerJumpPicker,
                externalPlayerLabel = externalButtonLabel,
                externalPlayOnClick = {
                    if (preferredExternalPlayer != null) {
                        launchInExternalPlayer(preferredExternalPlayer)
                    } else {
                        showExternalPlayerPicker = true
                    }
                },
                externalPlayOnLongClick = {
                    showExternalPlayerPicker = true
                },
                detailsOnClick = { showDescriptionDialog = true },
                oCounterOnClick = { oCountAction.invoke(MutationEngine::incrementOCounter) },
                oCounterOnLongClick = {
                    showDialog =
                        DialogParams(
                            title = context.getString(R.string.stashapp_o_count),
                            fromLongClick = true,
                            items =
                                listOf(
                                    DialogItem(context.getString(R.string.increment)) {
                                        oCountAction.invoke(MutationEngine::incrementOCounter)
                                    },
                                    DialogItem(context.getString(R.string.decrement)) {
                                        oCountAction.invoke(MutationEngine::decrementOCounter)
                                    },
                                    DialogItem(context.getString(R.string.reset)) {
                                        oCountAction.invoke(MutationEngine::resetOCounter)
                                    },
                                ),
                        )
                },
            )
        }
        val startPadding = 24.dp
        val bottomPadding = 16.dp

        sceneDetailsBody(
            scene = scene,
            tags = tags,
            performers = performers,
            galleries = galleries,
            groups = groups,
            markers = markers,
            suggestions = suggestions,
            uiConfig = uiConfig,
            itemOnClick = itemOnClick,
            removeLongClicker = removeLongClicker,
            defaultLongClicker = defaultLongClicker,
            cardOnFocus = cardOnFocus,
            createFocusPair = createFocusPair,
            startPadding = startPadding,
            bottomPadding = bottomPadding,
            // Hero art is full-bleed, but card rows stay inside the right overscan-safe edge
            endPadding = SafeArea.horizontal,
            history = history,
            studio = studio,
        )
    }
    }
    showDialog?.let { params ->
        DialogPopup(
            showDialog = true,
            title = params.title,
            dialogItems = params.items,
            onDismissRequest = { showDialog = null },
            waitToLoad = params.fromLongClick,
        )
    }
    SearchForDialog(
        show = showFeaturedSearch,
        dataType = DataType.PERFORMER,
        onItemClick = { item ->
            showFeaturedSearch = false
            if (performers.none { it.id == item.id }) addItem.invoke(item)
            launchSceneQuickAction(context, scope, onRefresh) {
                SceneFeaturing.setFeatured(server, scene.id, scene.custom_fields, item.id, true)
                context.getString(R.string.featured_artist_added, (item as? PerformerData)?.name ?: "")
            }
        },
        onDismissRequest = { showFeaturedSearch = false },
        uiConfig = uiConfig,
        dialogTitle = context.getString(R.string.add_featured_artist),
    )
    SearchForDialog(
        show = searchForDataType != null,
        dataType = searchForDataType?.dataType ?: DataType.TAG,
        onItemClick = { item ->
            val id = searchForDataType!!.id
            searchForDataType = null
            if (item is TagData && id >= 0) {
                // Marker primary tag
                val marker = fakeMarker(item.id, id.toSeconds, scene)
                addItem.invoke(marker)
            } else {
                addItem.invoke(item)
            }
        },
        onDismissRequest = { searchForDataType = null },
        dialogTitle = null,
        dismissOnClick = false,
        uiConfig = uiConfig,
    )
    rightClickPicker?.let { req ->
        SearchForDialog(
            show = true,
            dataType = req.dataType,
            dialogTitle = req.title,
            allowCreate = req.allowCreate,
            onItemClick = { picked ->
                rightClickPicker = null
                req.onSelected(picked)
            },
            onDismissRequest = { rightClickPicker = null },
            uiConfig = uiConfig,
        )
    }
    LaunchedEffect(Unit) {
        suspend fun FocusRequester.requestFocusWithRetry(maxFrames: Int = 8): Boolean {
            repeat(maxFrames) {
                if (tryRequestFocus()) return true
                withFrameNanos { }
            }
            return false
        }

        if (savedFocusPosition != null) {
            focusPosition = savedFocusPosition
            if (!focusPositionRequester.requestFocusWithRetry()) {
                savedFocusPosition = null
                focusPosition = null
                listState.scrollToItem(0)
                headerFocusRequester.requestFocusWithRetry()
                bringIntoViewRequester.bringIntoView()
            }
        } else {
            listState.scrollToItem(0)
            headerFocusRequester.requestFocusWithRetry()
            bringIntoViewRequester.bringIntoView()
        }
    }
    SceneDescriptionDialog(
        show = showDescriptionDialog,
        scene = scene,
        onDismissRequest = { showDescriptionDialog = false },
    )
    SceneTechnicalDetailsDialog(
        show = showDetailsDialog,
        scene = scene,
        onDismissRequest = { showDetailsDialog = false },
    )
    if (showDeleteDialog) {
        DeleteDialog(
            onDismissRequest = { showDeleteDialog = false },
            dataType = DataType.SCENE,
            name = scene.titleOrFilename ?: "",
            files = scene.files.map { it.videoFile.path },
            onDeleteConfirm = { deleteFiles, deleteGenerated ->
                showDeleteDialog = false
                onSceneDelete.invoke(deleteFiles, deleteGenerated)
            },
        )
    }
    if (showPreviewDialog) {
        ScenePreviewDialog(
            server = server,
            uiConfig = uiConfig,
            title = scene.titleOrFilename ?: "",
            previewUrl = scene.paths.preview,
            coverUrl = scene.paths.screenshot,
            onPlayScene = { launchPlayback(0L, PlaybackMode.Choose) },
            onDismissRequest = { showPreviewDialog = false },
        )
    }

    if (showTaggerDialog) {
        SceneTaggerDialog(
            server = server,
            scene = scene,
            onDismissRequest = { showTaggerDialog = false },
            onApplied = { onRefresh?.invoke() },
        )
    }
    longClickTaggerScene?.let { sceneToTag ->
        SceneTaggerDialog(
            server = server,
            scene = sceneToTag,
            onDismissRequest = { longClickTaggerScene = null },
            onApplied = { onRefresh?.invoke() },
        )
    }
    textInputAction?.let { action ->
        InputTextDialog(
            onDismissRequest = { textInputAction = null },
            action = action,
        )
    }
    if (showExternalPlayerPicker) {
        ChooseExternalPlayerDialog(
            sceneTitle = scene.titleOrFilename,
            players = installedExternalPlayers,
            onSelectPlayer = { chosen ->
                showExternalPlayerPicker = false
                launchInExternalPlayer(chosen)
            },
            onDismissRequest = { showExternalPlayerPicker = false },
        )
    }
}

fun moreOptionsItems(
    server: StashServer,
    context: Context,
    navigationManager: NavigationManager,
    scene: FullSceneData,
    markers: List<MarkerData>,
    streamChoice: StreamChoice,
    playOnClick: (position: Long, mode: PlaybackMode) -> Unit,
    showDurationDialog: () -> Unit,
    detailsOnClick: () -> Unit,
    readOnlyModeDisabled: Boolean = false,
    scope: CoroutineScope? = null,
    onSceneMutated: (() -> Unit)? = null,
    jumpToMarkerOnClick: (() -> Unit)? = null,
    tagOnClick: (() -> Unit)? = null,
    descriptionOnClick: (() -> Unit)? = null,
    chooseExternalPlayerOnClick: (() -> Unit)? = null,
    isWatched: Boolean = isSceneCurrentlyWatched(scene.play_count, SceneWatchStateStore.get(scene.id)),
    isFavourite: Boolean = scene.isFavourite,
    editOnClick: (() -> Unit)? = null,
    oCount: Int = scene.o_counter ?: 0,
    sfwMode: Boolean = false,
    onOCountIncrement: (() -> Unit)? = null,
    deleteOnClick: (() -> Unit)? = null,
    previewOnClick: (() -> Unit)? = null,
): List<DialogItem> {
    val leftItems =
        buildList {
            if (readOnlyModeDisabled && deleteOnClick != null) {
                add(
                    DialogItem(
                        context.getString(R.string.stashapp_actions_delete),
                        Icons.Default.Delete,
                        Color.Red,
                    ) {
                        deleteOnClick()
                    }.copy(isDestructive = true),
                )
            }
            val resumePos = scene.resume_position ?: 0L
            if (resumePos > 0L && !server.serverPreferences.alwaysStartFromBeginning) {
                add(
                    DialogItem(
                        context.getString(R.string.restart),
                        Icons.Default.Refresh,
                    ) {
                        playOnClick(0L, PlaybackMode.Choose)
                    },
                )
            }
            add(
                DialogItem(
                    context.getString(R.string.play_direct),
                    Icons.Default.PlayArrow,
                ) {
                    playOnClick(
                        if (server.serverPreferences.alwaysStartFromBeginning) {
                            0L
                        } else {
                            resumePos
                        },
                        PlaybackMode.ForcedDirectPlay,
                    )
                },
            )
            add(
                DialogItem(
                    context.getString(R.string.play_transcoding),
                    Icons.Default.PlayArrow,
                ) {
                    val format = streamChoice.asString
                    playOnClick(
                        if (server.serverPreferences.alwaysStartFromBeginning) {
                            0L
                        } else {
                            resumePos
                        },
                        PlaybackMode.ForcedTranscode(format),
                    )
                },
            )
            if (chooseExternalPlayerOnClick != null) {
                add(
                    DialogItem(
                        context.getString(R.string.play_in_external_player),
                        Icons.Default.PlayArrow,
                    ) {
                        chooseExternalPlayerOnClick()
                    },
                )
            }
            if (readOnlyModeDisabled && scope != null) {
                add(
                    DialogItem(
                        context.getString(if (isWatched) R.string.mark_unwatched else R.string.mark_watched),
                        if (isWatched) Icons.Default.Refresh else Icons.Default.Check,
                    ) {
                        launchSceneQuickAction(context, scope, onSceneMutated) {
                            if (isWatched) {
                                MutationEngine(server).markSceneUnwatched(scene.id)
                                context.getString(R.string.marked_unwatched)
                            } else {
                                MutationEngine(server).markSceneWatched(scene.id)
                                context.getString(R.string.marked_watched)
                            }
                        }
                    },
                )
                if (isSceneInProgress(scene.resume_time)) {
                    add(
                        DialogItem(
                            context.getString(R.string.clear_resume),
                            Icons.Default.Clear,
                        ) {
                            launchSceneQuickAction(context, scope, onSceneMutated) {
                                MutationEngine(server).clearSceneResume(scene.id)
                                context.getString(R.string.resume_cleared)
                            }
                        },
                    )
                }
                val favLabel =
                    if (isFavourite) {
                        context.getString(R.string.remove_favourite)
                    } else {
                        context.getString(R.string.add_favourite)
                    }
                val favIcon = if (isFavourite) Icons.Default.Favorite else Icons.Default.FavoriteBorder
                add(
                    DialogItem(favLabel, favIcon) {
                        launchSceneQuickAction(context, scope, onSceneMutated) {
                            val nowFav = toggleSceneFavourite(server, scene.id)
                            context.getString(
                                if (nowFav) {
                                    R.string.added_to_favourites
                                } else {
                                    R.string.removed_from_favourites
                                },
                            )
                        }
                    },
                )
                add(
                    buildNeedsUpscalingDialogItem(
                        context = context,
                        server = server,
                        scope = scope,
                        sceneId = scene.id,
                        isQueued = scene.needsUpscaling,
                        onSceneMutated = onSceneMutated,
                        column = DialogActionColumn.LEFT,
                    ),
                )
            }
            if (previewOnClick != null) {
                add(
                    DialogItem(
                        if (!scene.paths.preview.isNullOrBlank()) "Preview" else "Cover",
                        Icons.Default.PlayArrow,
                    ) {
                        previewOnClick()
                    },
                )
            }
        }
    val rightItems =
        buildList {
            if (markers.isNotEmpty()) {
                if (jumpToMarkerOnClick != null) {
                    add(
                        DialogItem(
                            "${context.getString(R.string.jump_to_marker)} (${markers.size})",
                            Icons.Default.Place,
                        ) {
                            jumpToMarkerOnClick()
                        },
                    )
                }
                add(
                    DialogItem(
                        context.getString(R.string.play_all_markers),
                        Icons.Default.Place,
                    ) {
                        if (markers.firstOrNull { it.end_seconds == null } != null) {
                            showDurationDialog.invoke()
                        } else {
                            playAllMarkers(navigationManager, scene.id, 0)
                        }
                    },
                )
            }
            if (readOnlyModeDisabled && scope != null) {
                if (!sfwMode && onOCountIncrement != null) {
                    add(
                        DialogItem(
                            "${context.getString(R.string.stashapp_o_count)} ($oCount) +1",
                            Icons.Default.Favorite,
                        ) {
                            onOCountIncrement()
                        },
                    )
                }
                if (editOnClick != null) {
                    add(
                        DialogItem(
                            context.getString(R.string.stashapp_actions_edit),
                            Icons.Default.Edit,
                        ) {
                            editOnClick()
                        },
                    )
                }
                if (tagOnClick != null) {
                    add(
                        DialogItem(
                            context.getString(R.string.tag_scene),
                            Icons.Default.Search,
                        ) {
                            tagOnClick()
                        },
                    )
                }
                add(
                    DialogItem(
                        onClick = {
                            launchGenerateSubtitles(
                                context = context,
                                server = server,
                                sceneId = scene.id,
                                sceneTitle = scene.titleOrFilename ?: scene.id,
                                onSceneMutated = onSceneMutated,
                            )
                        },
                        headlineContent = {
                            Text(context.getString(R.string.generate_subtitles))
                        },
                        leadingContent = {
                            Icon(
                                painter = painterResource(R.drawable.captions_svgrepo_com),
                                contentDescription = context.getString(R.string.generate_subtitles),
                                modifier = Modifier.size(24.dp),
                            )
                        },
                    ),
                )
            }
            if (descriptionOnClick != null && !scene.details.isNullOrBlank()) {
                add(
                    DialogItem(
                        context.getString(R.string.description),
                        Icons.Default.Info,
                        onClick = descriptionOnClick,
                    ),
                )
            }
            add(
                DialogItem(
                    context.getString(R.string.stashapp_details),
                    Icons.Default.Info,
                    onClick = detailsOnClick,
                ),
            )
        }
    val playbackHeader = context.getString(R.string.action_group_playback)
    val detailsHeader = context.getString(R.string.action_group_details)
    return leftItems.mapIndexed { idx, item ->
        item.copy(
            column = DialogActionColumn.LEFT,
            sectionHeader = if (idx == 0) playbackHeader else null,
        )
    } +
        rightItems.mapIndexed { idx, item ->
            item.copy(
                column = DialogActionColumn.RIGHT,
                sectionHeader = if (idx == 0) detailsHeader else null,
            )
        }
}

fun playAllMarkers(
    navigationManager: NavigationManager,
    sceneId: String,
    durationMs: Long,
) {
    val objectFilter =
        SceneMarkerFilterType(
            scenes =
                Optional.present(
                    MultiCriterionInput(
                        value = Optional.present(listOf(sceneId)),
                        modifier = CriterionModifier.INCLUDES,
                    ),
                ),
        )
    val filterArgs =
        FilterArgs(
            dataType = DataType.MARKER,
            objectFilter = objectFilter,
            findFilter =
                StashFindFilter(
                    SortAndDirection(
                        SortOption.Seconds,
                        SortDirectionEnum.ASC,
                    ),
                ),
        )
    val destination =
        Destination.Playlist(
            filterArgs = filterArgs,
            position = 0,
            duration = durationMs,
        )
    navigationManager.navigate(destination)
}

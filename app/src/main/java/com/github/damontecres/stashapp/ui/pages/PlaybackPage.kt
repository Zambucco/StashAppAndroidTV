package com.github.damontecres.stashapp.ui.pages

import android.content.Context
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.apollographql.apollo.api.Optional
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.StashExoPlayer
import com.github.damontecres.stashapp.api.fragment.FullMarkerData
import com.github.damontecres.stashapp.api.fragment.StashData
import com.github.damontecres.stashapp.api.fragment.VideoSceneData
import com.github.damontecres.stashapp.api.type.CriterionModifier
import com.github.damontecres.stashapp.api.type.IntCriterionInput
import com.github.damontecres.stashapp.api.type.SceneFilterType
import com.github.damontecres.stashapp.data.DataType
import com.github.damontecres.stashapp.data.Scene
import com.github.damontecres.stashapp.playback.CodecSupport
import com.github.damontecres.stashapp.playback.ExternalPlayerConfig
import com.github.damontecres.stashapp.playback.ExternalPlayerLauncher
import com.github.damontecres.stashapp.playback.ExternalPlayerPrefsStore
import com.github.damontecres.stashapp.playback.ExternalPlayerRouting
import com.github.damontecres.stashapp.playback.InstalledVideoPlayer
import com.github.damontecres.stashapp.playback.PlaybackMode
import com.github.damontecres.stashapp.playback.PlaylistFragment
import com.github.damontecres.stashapp.playback.buildMediaItem
import com.github.damontecres.stashapp.playback.getStreamDecision
import com.github.damontecres.stashapp.proto.PlaybackBackend
import com.github.damontecres.stashapp.proto.PlaybackPreferences
import com.github.damontecres.stashapp.suppliers.DataSupplierOverride
import com.github.damontecres.stashapp.suppliers.FilterArgs
import com.github.damontecres.stashapp.ui.ComposeUiConfig
import com.github.damontecres.stashapp.ui.FilterViewModel
import com.github.damontecres.stashapp.ui.LocalGlobalContext
import com.github.damontecres.stashapp.ui.components.CircularProgress
import com.github.damontecres.stashapp.ui.components.ItemOnClicker
import com.github.damontecres.stashapp.ui.components.playback.ChooseExternalPlayerDialog
import com.github.damontecres.stashapp.ui.components.playback.PlaybackPageContent
import com.github.damontecres.stashapp.ui.util.OneTimeLaunchedEffect
import com.github.damontecres.stashapp.util.AlphabetSearchUtils
import com.github.damontecres.stashapp.util.LoggingCoroutineExceptionHandler
import com.github.damontecres.stashapp.util.MutationEngine
import com.github.damontecres.stashapp.util.QueryEngine
import com.github.damontecres.stashapp.util.SkipParams
import com.github.damontecres.stashapp.util.StashServer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

@Composable
fun PlaybackPage(
    server: StashServer,
    uiConfig: ComposeUiConfig,
    sceneId: String,
    startPosition: Long,
    playbackMode: PlaybackMode,
    itemOnClick: ItemOnClicker<Any>,
    modifier: Modifier = Modifier,
    viewModel: PlaybackPageViewModel = viewModel(),
) {
    LaunchedEffect(server, sceneId) { viewModel.init(server, sceneId) }
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current

    val requestedChooseMode = playbackMode == PlaybackMode.Choose
    val resolvedPlaybackMode =
        remember(playbackMode, uiConfig) {
            if (uiConfig.preferences.playbackPreferences.playbackBackend == PlaybackBackend.MPV) {
                PlaybackMode.ForcedDirectPlay
            } else {
                playbackMode
            }
        }
    val externalConfig = remember(context) { ExternalPlayerPrefsStore.load(context) }
    val installedPlayers = remember(context) { ExternalPlayerLauncher.discoverInstalledPlayers(context) }
    var fallbackToBuiltIn by rememberSaveable(sceneId) { mutableStateOf(false) }

    state?.let { state ->
        val playbackScene = state.scene
        val shouldUseExternal =
            !fallbackToBuiltIn &&
                requestedChooseMode &&
                installedPlayers.isNotEmpty() &&
                ExternalPlayerRouting.shouldUseExternalPlayer(
                    mode = externalConfig.mode,
                    width = playbackScene.videoWidth,
                    height = playbackScene.videoHeight,
                ) &&
                !playbackScene.streamUrl.isNullOrBlank()

        if (shouldUseExternal) {
            ExternalPlayerPlaybackBridge(
                server = server,
                uiConfig = uiConfig,
                scene = playbackScene,
                startPosition = startPosition,
                externalConfig = externalConfig,
                installedPlayers = installedPlayers,
                onFallbackToBuiltIn = { fallbackToBuiltIn = true },
            )
            return@let
        }

        val player =
            remember {
                val skipParams =
                    uiConfig.preferences.playbackPreferences.let {
                        SkipParams.Values(
                            it.skipForwardMs,
                            it.skipBackwardMs,
                        )
                    }
                val httpClient = uiConfig.preferences.playbackPreferences.playbackHttpClient
                val debugLogging = uiConfig.preferences.playbackPreferences.debugLoggingEnabled
                val backend = uiConfig.preferences.playbackPreferences.playbackBackend
                StashExoPlayer
                    .getInstance(
                        context,
                        server,
                        uiConfig.preferences.playbackPreferences,
                    ).apply {
                        repeatMode = Player.REPEAT_MODE_OFF
                        playWhenReady = true
                    }
            }
        val decision =
            remember(playbackScene, resolvedPlaybackMode) {
                getStreamDecision(
                    context,
                    playbackScene,
                    resolvedPlaybackMode,
                    uiConfig.preferences.playbackPreferences.streamChoice,
                    uiConfig.preferences.playbackPreferences.transcodeAboveResolution,
                    CodecSupport.getSupportedCodecs(uiConfig.preferences.playbackPreferences),
                )
            }
        val media =
            remember(decision, playbackScene) {
                buildMediaItem(context, decision, playbackScene) {
                    setTag(PlaylistFragment.MediaItemTag(playbackScene, decision))
                }
            }

        PlaybackPageContent(
            server = server,
            player = player,
            playlist = listOf(media),
            startIndex = 0,
            uiConfig = uiConfig,
            markersEnabled = true,
            playlistPager = null,
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(Color.Transparent),
            controlsEnabled = true,
            startPosition = startPosition,
            onClickPlaylistItem = null,
            itemOnClick = itemOnClick,
        )
    }
}

@Composable
private fun ExternalPlayerPlaybackBridge(
    server: StashServer,
    uiConfig: ComposeUiConfig,
    scene: Scene,
    startPosition: Long,
    externalConfig: ExternalPlayerConfig,
    installedPlayers: List<InstalledVideoPlayer>,
    onFallbackToBuiltIn: () -> Unit,
) {
    val context = LocalContext.current
    val navigationManager = LocalGlobalContext.current.navigationManager

    val preferredPlayer =
        remember(externalConfig, installedPlayers) {
            ExternalPlayerLauncher.resolvePreferredPlayer(context, externalConfig, installedPlayers)
        }
    val decision =
        remember(scene, uiConfig.preferences.playbackPreferences) {
            getStreamDecision(
                context,
                scene,
                PlaybackMode.Choose,
                uiConfig.preferences.playbackPreferences.streamChoice,
                uiConfig.preferences.playbackPreferences.transcodeAboveResolution,
                CodecSupport.getSupportedCodecs(uiConfig.preferences.playbackPreferences),
            )
        }
    var launchStartedAtMs by rememberSaveable(scene.id) { mutableLongStateOf(0L) }
    var launchedAuto by rememberSaveable(scene.id) { mutableStateOf(false) }

    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            ExternalPlayerLauncher.recordPlaybackResult(
                server = server,
                uiConfig = uiConfig,
                sceneId = scene.id,
                startedAtMs = launchStartedAtMs,
                resultCode = result.resultCode,
                resultData = result.data,
                sceneDurationMs = scene.durationPosition,
            )
            navigationManager.goBack()
        }

    fun launchWithPlayer(target: InstalledVideoPlayer) {
        val stream =
            ExternalPlayerRouting.resolveExternalStream(
                scene = scene,
                decision = decision,
                preferredStreamChoice = uiConfig.preferences.playbackPreferences.streamChoice,
                targetPackage = target.packageName,
            ) ?: return onFallbackToBuiltIn()
        if (stream.isTranscoded) {
            Toast
                .makeText(
                    context,
                    "Exceeds TV 4K decoder — playing ${stream.label} in ${target.label}",
                    Toast.LENGTH_LONG,
                ).show()
        }
        val authUrl = ExternalPlayerRouting.buildExternalStreamUrl(stream.url, server.url, server.apiKey)
        val intent =
            ExternalPlayerLauncher.buildViewIntent(
                streamUrl = authUrl,
                title = scene.title,
                startPositionMs = startPosition,
                apiKey = server.apiKey,
                targetPlayer = target,
            )
        try {
            launchStartedAtMs = System.currentTimeMillis()
            launcher.launch(intent)
        } catch (ex: Exception) {
            Log.w("PlaybackPage", "Failed launching external player ${target.packageName}", ex)
            Toast
                .makeText(
                    context,
                    context.getString(R.string.external_player_launch_error),
                    Toast.LENGTH_SHORT,
                ).show()
            onFallbackToBuiltIn()
        }
    }

    if (preferredPlayer != null) {
        LaunchedEffect(scene.id, preferredPlayer.packageName) {
            if (!launchedAuto) {
                launchedAuto = true
                launchWithPlayer(preferredPlayer)
            }
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier =
            Modifier
                .fillMaxSize()
                .background(Color.Black),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(24.dp),
        ) {
            CircularProgress()
            Text(
                text = "Opening in ${preferredPlayer?.label ?: stringResource(R.string.external_player)}…",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }

    if (preferredPlayer == null) {
        ChooseExternalPlayerDialog(
            sceneTitle = scene.title,
            players = installedPlayers,
            onSelectPlayer = { chosen -> launchWithPlayer(chosen) },
            onUseBuiltIn = onFallbackToBuiltIn,
            onDismissRequest = { navigationManager.goBack() },
        )
    }
}

private fun adjustFilter(filter: FilterArgs): FilterArgs =
    if (filter.dataType == DataType.SCENE) {
        val objectFilter =
            AlphabetSearchUtils.findNullAndFilter(
                filter.objectFilter as SceneFilterType? ?: SceneFilterType(),
            )
        // Playlist cannot contain scenes with no files, so modify the filter
        val newObjectFilter =
            objectFilter.copy(
                AND =
                    Optional.present(
                        SceneFilterType(
                            file_count =
                                Optional.present(
                                    IntCriterionInput(
                                        modifier = CriterionModifier.GREATER_THAN,
                                        value = 0,
                                    ),
                                ),
                        ),
                    ),
            )

        filter.copy(
            objectFilter = newObjectFilter,
            override = DataSupplierOverride.Playlist,
        )
    } else {
        filter.copy(override = DataSupplierOverride.Playlist)
    }

const val MAX_PLAYLIST_SIZE = 50
const val PLAYLIST_THRESHOLD = 10
const val PLAYLIST_PREFETCH = 15

@Composable
fun PlaylistPlaybackPage(
    server: StashServer,
    uiConfig: ComposeUiConfig,
    filterArgs: FilterArgs,
    startIndex: Int,
    itemOnClick: ItemOnClicker<Any>,
    modifier: Modifier = Modifier,
    clipDuration: Duration = 30.seconds,
    viewModel: FilterViewModel = viewModel(key = "main"),
    playlistViewModel: FilterViewModel = viewModel(key = "playlist"),
) {
    val scope = rememberCoroutineScope()
    Log.v("PlaybackPageContent", "startIndex=$startIndex")
    val context = LocalContext.current

    LaunchedEffect(server, filterArgs) {
        // TODO switch to single query
        viewModel.setFilter(server, adjustFilter(filterArgs), uiConfig.cardSettings.columns)
        playlistViewModel.setFilter(server, filterArgs, uiConfig.cardSettings.columns)
    }
    val pager by viewModel.pager.observeAsState()
//    var playlist by remember(pager) { mutableStateOf<List<MediaItem>>(listOf()) }
    val playlist = remember(pager) { mutableStateListOf<MediaItem>() }
    val playlistPager by playlistViewModel.pager.observeAsState()
    LaunchedEffect(pager) {
        val items =
            pager?.let {
                buildList {
                    for (i in 0..<(it.size).coerceAtMost(MAX_PLAYLIST_SIZE)) {
                        it.getBlocking(i)?.let { item ->
                            val preloadedScene =
                                if (i == startIndex && filterArgs.dataType == DataType.SCENE && item is VideoSceneData) {
                                    try {
                                        withContext(Dispatchers.IO) {
                                            QueryEngine(server).getScene(item.id)
                                        }?.let { fullScene -> Scene.fromFullSceneData(fullScene) }
                                    } catch (_: Exception) {
                                        null
                                    }
                                } else {
                                    null
                                }
                            add(
                                convertToMediaItem(
                                    context,
                                    uiConfig.preferences.playbackPreferences,
                                    filterArgs.dataType,
                                    clipDuration,
                                    item,
                                    preloadedScene = preloadedScene,
                                ),
                            )
                        }
                    }
                }
            } ?: listOf()
        playlist.addAll(items)
    }
    if (playlist.isNotEmpty()) {
        val player =
            remember {
                StashExoPlayer
                    .getInstance(context, server, uiConfig.preferences.playbackPreferences)
                    .apply {
                        repeatMode = Player.REPEAT_MODE_OFF
                        playWhenReady = true
                    }
            }
        val mutex = remember { Mutex() }
        LaunchedEffect(Unit) {
            StashExoPlayer.addListener(
                object : Player.Listener {
                    override fun onMediaItemTransition(
                        mediaItem: MediaItem?,
                        reason: Int,
                    ) {
                        scope.launch(LoggingCoroutineExceptionHandler(server, scope)) {
                            mutex.withLock {
                                val currentIndex = player.currentMediaItemIndex
                                val count = player.mediaItemCount
                                pager?.let { pager ->
                                    if (count - currentIndex < PLAYLIST_THRESHOLD && pager.size > count) {
                                        val maxIndex =
                                            (count + PLAYLIST_PREFETCH)
                                                .coerceAtMost(pager.size)
                                        val newMediaItems =
                                            (count..<maxIndex).mapNotNull { index ->
                                                pager.getBlocking(index)?.let { item ->
                                                    convertToMediaItem(
                                                        context,
                                                        uiConfig.preferences.playbackPreferences,
                                                        filterArgs.dataType,
                                                        clipDuration,
                                                        item,
                                                    )
                                                }
                                            }
                                        playlist.addAll(newMediaItems)
                                        player.addMediaItems(newMediaItems)
                                    }
                                }
                            }
                        }
                    }
                },
            )
        }

        PlaybackPageContent(
            server = server,
            player = player,
            playlist = playlist,
            startIndex = startIndex,
            uiConfig = uiConfig,
            markersEnabled = filterArgs.dataType == DataType.SCENE,
            playlistPager = playlistPager,
            itemOnClick = itemOnClick,
            onClickPlaylistItem = { index ->
                if (index < player.mediaItemCount) {
                    player.seekTo(index, C.TIME_UNSET)
                } else {
                    scope.launch(LoggingCoroutineExceptionHandler(server, scope)) {
                        mutex.withLock {
                            val count = player.mediaItemCount
                            pager?.let { pager ->
                                val newMediaItems =
                                    (count..<(index + PLAYLIST_PREFETCH).coerceAtMost(pager.size)).mapNotNull { index ->
                                        pager.getBlocking(index)?.let { item ->
                                            convertToMediaItem(
                                                context,
                                                uiConfig.preferences.playbackPreferences,
                                                filterArgs.dataType,
                                                clipDuration,
                                                item,
                                            )
                                        }
                                    }
                                player.addMediaItems(newMediaItems)
                                player.seekTo(index, C.TIME_UNSET)
                            }
                        }
                    }
                }
            },
            modifier = modifier,
        )
    } else {
        CircularProgress()
    }
}

/**
 * Converts a [VideoSceneData] or [FullMarkerData] to a [MediaItem]
 */
private fun convertToMediaItem(
    context: Context,
    prefs: PlaybackPreferences,
    dataType: DataType,
    clipDuration: Duration,
    item: StashData,
    preloadedScene: Scene? = null,
): MediaItem {
    if (dataType == DataType.SCENE) {
        val scene = preloadedScene ?: Scene.fromVideoSceneData(item as VideoSceneData)
        val decision =
            getStreamDecision(
                context,
                scene,
                PlaybackMode.Choose,
                prefs.streamChoice,
                prefs.transcodeAboveResolution,
                CodecSupport.getSupportedCodecs(prefs),
            )
        return buildMediaItem(context, decision, scene) {
            setTag(PlaylistFragment.MediaItemTag(scene, decision))
        }
    } else {
        // Markers
        item as FullMarkerData
        val scene = Scene.fromMarkerData(item)
        val decision =
            getStreamDecision(
                context,
                scene,
                PlaybackMode.Choose,
                prefs.streamChoice,
                prefs.transcodeAboveResolution,
                CodecSupport.getSupportedCodecs(prefs),
            )
        val mediaItem =
            buildMediaItem(context, decision, scene) {
                setTag(PlaylistFragment.MediaItemTag(scene, decision))
                val startPos =
                    item.seconds.seconds.inWholeMilliseconds
                        .coerceAtLeast(0L)
                val endPos =
                    item.end_seconds?.seconds?.inWholeMilliseconds
                        ?: (startPos + clipDuration.inWholeMilliseconds)
                val clipConfig =
                    MediaItem.ClippingConfiguration
                        .Builder()
                        .setStartPositionMs(startPos)
                        .setEndPositionMs(endPos)
                        .build()
                setClippingConfiguration(clipConfig)
            }
        return mediaItem
    }
}

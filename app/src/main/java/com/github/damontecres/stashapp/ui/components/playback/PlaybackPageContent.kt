package com.github.damontecres.stashapp.ui.components.playback

import android.widget.Toast
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.res.stringResource
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.systemBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.text.Cue
import androidx.media3.common.text.CueGroup
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.util.Util
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.SubtitleView
import androidx.media3.ui.compose.PlayerSurface
import androidx.media3.ui.compose.SURFACE_TYPE_SURFACE_VIEW
import androidx.media3.ui.compose.SURFACE_TYPE_TEXTURE_VIEW
import androidx.media3.ui.compose.modifiers.resizeWithContentScale
import androidx.media3.ui.compose.state.rememberNextButtonState
import androidx.media3.ui.compose.state.rememberPlayPauseButtonState
import androidx.media3.ui.compose.state.rememberPresentationState
import androidx.media3.ui.compose.state.rememberPreviousButtonState
import androidx.compose.material3.MaterialTheme
import coil3.SingletonImageLoader
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.size.Scale
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.StashApplication
import com.github.damontecres.stashapp.StashExoPlayer
import com.github.damontecres.stashapp.isReleased
import com.github.damontecres.stashapp.api.fragment.FullSceneData
import com.github.damontecres.stashapp.api.fragment.PerformerData
import com.github.damontecres.stashapp.api.fragment.StashData
import com.github.damontecres.stashapp.data.DataType
import com.github.damontecres.stashapp.data.Scene
import com.github.damontecres.stashapp.data.VideoFilter
import com.github.damontecres.stashapp.data.room.PlaybackEffect
import com.github.damontecres.stashapp.navigation.NavigationManager
import com.github.damontecres.stashapp.playback.CodecSupport
import com.github.damontecres.stashapp.playback.PlaybackMode
import com.github.damontecres.stashapp.playback.PlaylistFragment
import com.github.damontecres.stashapp.playback.STREAM_URL_REFRESH_AGE_MS
import com.github.damontecres.stashapp.playback.SubtitleTrackCandidate
import com.github.damontecres.stashapp.playback.TrackActivityPlaybackListener
import com.github.damontecres.stashapp.playback.TrackSupport
import com.github.damontecres.stashapp.playback.TrackSupportReason
import com.github.damontecres.stashapp.playback.TrackType
import com.github.damontecres.stashapp.playback.TranscodeDecision
import com.github.damontecres.stashapp.playback.buildMediaItem
import com.github.damontecres.stashapp.playback.checkForSupport
import com.github.damontecres.stashapp.playback.chooseDefaultSubtitleIndex
import com.github.damontecres.stashapp.playback.currentStreamLabel
import com.github.damontecres.stashapp.playback.getStreamDecision
import com.github.damontecres.stashapp.playback.label
import com.github.damontecres.stashapp.playback.maybeMuteAudio
import com.github.damontecres.stashapp.playback.playbackModeForStreamLabel
import com.github.damontecres.stashapp.playback.shouldFallbackFromSoftwareDecoder
import com.github.damontecres.stashapp.playback.switchToTranscode
import com.github.damontecres.stashapp.playback.switchableStreamLabels
import com.github.damontecres.stashapp.proto.PlaybackFinishBehavior
import com.github.damontecres.stashapp.proto.Resolution
import com.github.damontecres.stashapp.ui.ComposeUiConfig
import com.github.damontecres.stashapp.ui.LocalGlobalContext
import com.github.damontecres.stashapp.ui.cards.interactiveHeatmapUrlForCard
import com.github.damontecres.stashapp.ui.compat.detectTvDevice
import com.github.damontecres.stashapp.ui.compat.isNotTvDevice
import com.github.damontecres.stashapp.ui.compat.isTvDevice
import com.github.damontecres.stashapp.ui.components.DeleteDialog
import com.github.damontecres.stashapp.ui.components.ItemOnClicker
import com.github.damontecres.stashapp.ui.components.TitleSuggestionDialog
import com.github.damontecres.stashapp.ui.components.image.DRAG_THROTTLE_DELAY
import com.github.damontecres.stashapp.ui.components.image.ImageFilterDialog
import com.github.damontecres.stashapp.ui.components.prefs.mediaKeysSkipMarkersOrDefault
import com.github.damontecres.stashapp.ui.components.prefs.showInteractiveHeatmapsOrDefault
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.text.style.TextOverflow
import kotlinx.coroutines.delay
import com.github.damontecres.stashapp.ui.indexOfFirstOrNull
import com.github.damontecres.stashapp.ui.pages.SearchForDialog
import com.github.damontecres.stashapp.ui.tryRequestFocus
import com.github.damontecres.stashapp.util.ComposePager
import com.github.damontecres.stashapp.util.LoggingCoroutineExceptionHandler
import com.github.damontecres.stashapp.util.MutationEngine
import com.github.damontecres.stashapp.util.QueryEngine
import com.github.damontecres.stashapp.util.StashClient
import com.github.damontecres.stashapp.util.StashCoroutineExceptionHandler
import com.github.damontecres.stashapp.util.launchGenerateSubtitles
import com.github.damontecres.stashapp.util.SpriteData
import com.github.damontecres.stashapp.util.StashServer
import com.github.damontecres.stashapp.util.parseSpriteVtt
import com.github.damontecres.stashapp.util.findActivity
import com.github.damontecres.stashapp.util.isNotNullOrBlank
import com.github.damontecres.stashapp.util.launchDefault
import com.github.damontecres.stashapp.util.launchIO
import com.github.damontecres.stashapp.util.isFavourite
import com.github.damontecres.stashapp.util.needsUpscaling
import com.github.damontecres.stashapp.util.titleOrFilename
import com.github.damontecres.stashapp.util.toggleSceneFavourite
import com.github.damontecres.stashapp.util.showSetRatingToast
import com.github.damontecres.stashapp.util.supportsDefaultMarkerPreviewDuration
import com.github.damontecres.stashapp.util.toLongMilliseconds
import com.github.damontecres.stashapp.util.toggleSceneNeedsUpscaling
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Request
import timber.log.Timber
import java.util.Locale
import kotlin.properties.Delegates
import kotlin.time.Duration.Companion.milliseconds

const val TAG = "PlaybackPageContent"

class PlaybackViewModel :
    ViewModel(),
    Player.Listener {
    private lateinit var server: StashServer
    private lateinit var exceptionHandler: CoroutineExceptionHandler
    private lateinit var uiConfig: ComposeUiConfig
    private var markersEnabled by Delegates.notNull<Boolean>()
    private var saveFilters = true
    private var videoFiltersEnabled = false

    private lateinit var player: Player
    private var trackActivity by Delegates.notNull<Boolean>()
    private var trackActivityListener: TrackActivityPlaybackListener? = null

    private val _state = MutableStateFlow(PlaybackState())
    val state: StateFlow<PlaybackState> = _state

    private val _info = MutableStateFlow(PlaybackInfo())
    val info: StateFlow<PlaybackInfo> = _info

    val subtitles = MutableStateFlow<List<Cue>>(emptyList())

    @kotlin.OptIn(FlowPreview::class)
    val videoFilter =
        state
            .map { it.videoFilter ?: VideoFilter() }
            .debounce(if (detectTvDevice) 500L else DRAG_THROTTLE_DELAY)
            .stateIn(viewModelScope, SharingStarted.Lazily, VideoFilter())

    fun init(
        server: StashServer,
        player: Player,
        trackActivity: Boolean,
        markersEnabled: Boolean,
        saveFilters: Boolean,
        videoFiltersEnabled: Boolean,
        uiConfig: ComposeUiConfig,
    ) {
        this.server = server
        this.player = player
        this.trackActivity = trackActivity
        this.markersEnabled = markersEnabled
        this.saveFilters = saveFilters
        this.videoFiltersEnabled = videoFiltersEnabled
        this.uiConfig = uiConfig
        this.exceptionHandler = LoggingCoroutineExceptionHandler(server, viewModelScope)
        player.addListener(this)
        if (!player.currentTracks.isEmpty) {
            onTracksChanged(player.currentTracks)
        }
        addCloseable { player.removeListener(this@PlaybackViewModel) }
        if (trackActivity) {
            addCloseable("tracking") {
                trackActivityListener?.let {
                    val pos = runCatching { if (!player.isReleased) player.currentPosition else -1L }.getOrDefault(-1L)
                    it.release(pos)
                    StashExoPlayer.removeListener(it)
                }
            }
        }
    }

    private var sceneJob: Job = Job()

    fun changeScene(tag: PlaylistFragment.MediaItemTag) {
        sceneJob.cancelChildren()
        _state.update {
            PlaybackState(
                mediaItemTag = tag,
            )
        }

        if (trackActivity) {
            Timber.v(
                "Setting up activity tracking scene %s, removing=%s",
                tag.item.id,
                trackActivityListener?.scene?.id,
            )
            trackActivityListener?.apply {
                release()
                StashExoPlayer.removeListener(this)
            }
            tag.item.let {
                trackActivityListener =
                    TrackActivityPlaybackListener(
                        server = server,
                        scene = it,
                        getCurrentPosition = {
                            player.currentPosition
                        },
                    )
            }
            trackActivityListener?.let { StashExoPlayer.addListener(it) }
        }

        refreshScene(tag.item.id)

        if (videoFiltersEnabled) {
            updateVideoFilter(VideoFilter())
            if (saveFilters && videoFiltersEnabled) {
                viewModelScope.launch(sceneJob + StashCoroutineExceptionHandler() + Dispatchers.IO) {
                    val vf =
                        StashApplication
                            .getDatabase()
                            .playbackEffectsDao()
                            .getPlaybackEffect(server.url, tag.item.id, DataType.SCENE)
                    if (vf != null) {
                        Timber.d("Loaded VideoFilter for scene %s", tag.item.id)
                        _state.update {
                            if (it.mediaItemTag?.item?.id == tag.item.id) {
                                it.copy(videoFilter = vf.videoFilter)
                            } else {
                                it
                            }
                        }
                    }
                }
            }
        }

        // Fetch preview sprites
        viewModelScope.launch(sceneJob + StashCoroutineExceptionHandler() + Dispatchers.IO) {
            val context = StashApplication.getApplication()
            val imageLoader = SingletonImageLoader.get(context)
            if (tag.item.spriteUrl.isNotNullOrBlank() && tag.item.vttUrl.isNotNullOrBlank()) {
                val request =
                    ImageRequest
                        .Builder(context)
                        .data(tag.item.spriteUrl)
                        .memoryCachePolicy(CachePolicy.ENABLED)
                        .scale(Scale.FILL)
                        .build()
                val result = imageLoader.enqueue(request).job.await()
                if (result.image != null) {
                    val spriteImageLoaded = fetchSprites(tag.item.id, tag.item.vttUrl)
                    _state.update {
                        if (it.mediaItemTag?.item?.id == tag.item.id) {
                            it.copy(spriteImageLoaded = spriteImageLoaded)
                        } else {
                            it
                        }
                    }
                }
            }
        }
    }

    @OptIn(UnstableApi::class)
    private suspend fun fetchSprites(
        sceneId: String,
        vttUrl: String,
    ): List<SpriteData> =
        withContext(Dispatchers.Default) {
            val res =
                withContext(Dispatchers.IO) {
                    server.okHttpClient
                        .newCall(
                            Request.Builder().url(vttUrl).build(),
                        ).execute()
                }
            if (res.isSuccessful) {
                res.body.use {
                    it?.bytes()?.let {
                        try {
                            val baseUrl = StashClient.getServerRoot(server.url)
                            return@withContext parseSpriteVtt(it, baseUrl)
                        } catch (ex: Exception) {
                            Timber.w(ex, "Error parsing sprites for %s", sceneId)
                            return@withContext emptyList()
                        }
                    }
                    emptyList()
                }
            } else {
                Timber.d("No sprites for %s", sceneId)
                return@withContext emptyList()
            }
        }

    private fun refreshScene(sceneId: String) {
        // Fetch o-count & markers
        viewModelScope.launch(sceneJob + exceptionHandler) {
            val queryEngine = QueryEngine(server)
            val scene = queryEngine.getScene(sceneId)
            if (scene != null) {
                val markers =
                    if (markersEnabled) {
                        scene.scene_markers
                            .sortedBy { it.seconds }
                            .map(::BasicMarker)
                    } else {
                        emptyList()
                    }
                val performers =
                    if (scene.performers.isNotEmpty()) {
                        queryEngine.findPerformers(performerIds = scene.performers.map { it.id })
                    } else {
                        emptyList()
                    }
                _state.update {
                    if (it.mediaItemTag?.item?.id == sceneId) {
                        it.copy(
                            scene = scene,
                            oCount = scene.o_counter ?: 0,
                            rating100 = scene.rating100 ?: 0,
                            markers = markers,
                            performers = performers,
                        )
                    } else {
                        it
                    }
                }
            }
        }
    }

    fun addMarker(
        position: Long,
        tagId: String,
    ) {
        state.value.mediaItemTag?.let {
            viewModelScope.launch(exceptionHandler) {
                val mutationEngine = MutationEngine(server)
                val newMarker = mutationEngine.createMarker(it.item.id, position, tagId)
                if (newMarker != null) {
                    // Refresh markers
                    refreshScene(it.item.id)
                    Toast
                        .makeText(
                            StashApplication.getApplication(),
                            "Created marker at ${position.milliseconds}",
                            Toast.LENGTH_SHORT,
                        ).show()
                }
            }
        }
    }

    fun incrementOCount(sceneId: String) {
        viewModelScope.launchIO(exceptionHandler) {
            val mutationEngine = MutationEngine(server)
            val result = mutationEngine.incrementOCounter(sceneId).count
            _state.update { it.copy(oCount = result) }
        }
    }

    fun toggleNeedsUpscaling(sceneId: String) {
        viewModelScope.launchIO(exceptionHandler) {
            val queued = toggleSceneNeedsUpscaling(server, sceneId)
            refreshScene(sceneId)
            withContext(Dispatchers.Main) {
                val appContext = StashApplication.getApplication()
                Toast
                    .makeText(
                        appContext,
                        appContext.getString(
                            if (queued) R.string.queued_for_upscaling else R.string.removed_from_upscale_queue,
                        ),
                        Toast.LENGTH_SHORT,
                    ).show()
            }
        }
    }

    fun updateVideoFilter(newFilter: VideoFilter?) {
        _state.update { it.copy(videoFilter = newFilter) }
    }

    fun toggleFavourite(sceneId: String) {
        viewModelScope.launchIO(exceptionHandler) {
            val nowFav = toggleSceneFavourite(server, sceneId)
            refreshScene(sceneId)
            withContext(Dispatchers.Main) {
                val appContext = StashApplication.getApplication()
                Toast
                    .makeText(
                        appContext,
                        appContext.getString(
                            if (nowFav) R.string.added_to_favourites else R.string.removed_from_favourites,
                        ),
                        Toast.LENGTH_SHORT,
                    ).show()
            }
        }
    }

    /**
     * Deletes the scene on the server. [onDeleted] is invoked on the main thread only if the delete succeeded.
     */
    fun deleteScene(
        sceneId: String,
        sceneTitle: String,
        deleteFiles: Boolean,
        deleteGenerated: Boolean,
        onDeleted: () -> Unit,
        onFailed: () -> Unit = {},
    ) {
        viewModelScope.launchIO(exceptionHandler) {
            val success =
                try {
                    MutationEngine(server).deleteScene(sceneId, deleteFiles, deleteGenerated)
                } catch (ex: Exception) {
                    Timber.e(ex, "Error deleting scene %s", sceneId)
                    false
                }
            withContext(Dispatchers.Main) {
                val appContext = StashApplication.getApplication()
                Toast
                    .makeText(
                        appContext,
                        if (success) {
                            appContext.getString(R.string.stashapp_actions_delete) + ": $sceneTitle"
                        } else {
                            appContext.getString(R.string.error_deleting_scene)
                        },
                        Toast.LENGTH_SHORT,
                    ).show()
                if (success) onDeleted() else onFailed()
            }
        }
    }

    fun saveVideoFilter() {
        state.value.mediaItemTag?.item?.let {
            viewModelScope.launchIO(StashCoroutineExceptionHandler(autoToast = true)) {
                val vf = state.value.videoFilter
                if (vf != null) {
                    StashApplication
                        .getDatabase()
                        .playbackEffectsDao()
                        .insert(PlaybackEffect(server.url, it.id, DataType.SCENE, vf))
                    Timber.d("Saved VideoFilter for scene %s", it.id)
                    withContext(Dispatchers.Main) {
                        Toast
                            .makeText(
                                StashApplication.getApplication(),
                                "Saved",
                                Toast.LENGTH_SHORT,
                            ).show()
                    }
                }
            }
        }
    }

    fun updateRating(
        sceneId: String,
        rating100: Int,
    ) {
        viewModelScope.launch(exceptionHandler) {
            val newRating =
                MutationEngine(server).setRating(sceneId, rating100)?.rating100 ?: 0
            _state.update { it.copy(rating100 = newRating) }
            showSetRatingToast(StashApplication.getApplication(), newRating)
        }
    }

    override fun onCues(cueGroup: CueGroup) {
        subtitles.update { cueGroup.cues }
    }

    override fun onTracksChanged(tracks: Tracks) {
        viewModelScope.launchDefault {
            val trackInfo = checkForSupport(tracks)
            val audioTracks =
                trackInfo
                    .filter { it.type == TrackType.AUDIO && it.supported == TrackSupportReason.HANDLED }
            val audioIndex = audioTracks.indexOfFirstOrNull { it.selected }
            val audioOptions =
                audioTracks.map { it.labels.joinToString(", ").ifBlank { "Default" } }
            val captions =
                trackInfo.filter { it.type == TrackType.TEXT && it.supported == TrackSupportReason.HANDLED }
            _info.update {
                it.copy(
                    currentTracks = trackInfo,
                    captions = captions,
                    audioIndex = audioIndex,
                    audioOptions = audioOptions,
                )
            }

            val captionsByDefault =
                uiConfig.preferences.interfacePreferences.captionsByDefault
            val activeSceneKey =
                state.value.mediaItemTag
                    ?.item
                    ?.id
                    ?: state.value.scene?.id
                    ?: "__active__"
            if (captionsByDefault && captions.isNotEmpty() && info.value.sceneSubtitlesActivated != activeSceneKey) {
                // Captions will be empty when transitioning to new media item
                // Only want to activate subtitles once in case the user turns them off
                val chosenIndex =
                    chooseDefaultSubtitleIndex(
                        captions.map { SubtitleTrackCandidate(it.format.language, it.labels, it.selected) },
                    )
                val subtitleIndex =
                    chosenIndex?.let {
                        Timber.v("Auto-selecting default subtitle track index=$it (${captions[it].format.language})")
                        withContext(Dispatchers.Main) {
                            if (toggleSubtitles(player, null, it)) {
                                it
                            } else {
                                null
                            }
                        }
                    }
                _info.update {
                    it.copy(
                        sceneSubtitlesActivated = activeSceneKey,
                        subtitleIndex = subtitleIndex,
                    )
                }
            }

            // After a stream switch, re-select the previous audio/subtitle choice when the track counts match
            val restore = pendingTrackRestore
            if (restore != null && !tracks.isEmpty && restore.sceneId == activeSceneKey) {
                pendingTrackRestore = null
                val audioTarget = trackIndexToRestore(restore.audioIndex, restore.audioCount, audioTracks.size)
                val subtitleTarget = trackIndexToRestore(restore.subtitleIndex, restore.captionCount, captions.size)
                val currentSubtitle = info.value.subtitleIndex
                withContext(Dispatchers.Main) {
                    val newAudio =
                        if (audioTarget != null && audioTarget != audioIndex && toggleAudio(player, null, audioTarget)) {
                            audioTarget
                        } else {
                            audioIndex
                        }
                    val newSubtitle =
                        when {
                            subtitleTarget != null -> {
                                if (toggleSubtitles(player, null, subtitleTarget)) subtitleTarget else null
                            }

                            // Subtitles were off before the switch: undo any default auto-selection
                            restore.subtitleIndex == null && restore.captionCount == captions.size && currentSubtitle != null -> {
                                toggleSubtitles(player, currentSubtitle, currentSubtitle)
                                subtitles.value = emptyList()
                                null
                            }

                            else -> {
                                currentSubtitle
                            }
                        }
                    _info.update {
                        it.copy(
                            audioIndex = newAudio,
                            subtitleIndex = newSubtitle,
                            sceneSubtitlesActivated = activeSceneKey,
                        )
                    }
                }
            }
        }
    }

    private data class PendingTrackRestore(
        val sceneId: String,
        val audioIndex: Int?,
        val audioCount: Int,
        val subtitleIndex: Int?,
        val captionCount: Int,
    )

    @Volatile
    private var pendingTrackRestore: PendingTrackRestore? = null

    /** Remember the current audio/subtitle choice so it is re-applied after the item is rebuilt (stream switch) */
    fun restoreTracksAfterReload(sceneId: String) {
        val current = info.value
        pendingTrackRestore =
            PendingTrackRestore(
                sceneId = sceneId,
                audioIndex = current.audioIndex,
                audioCount = current.audioOptions.size,
                subtitleIndex = current.subtitleIndex,
                captionCount = current.captions.size,
            )
    }

    override fun onMediaItemTransition(
        mediaItem: MediaItem?,
        reason: Int,
    ) {
        if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
            trackActivityListener?.markCompleted(markTerminal = true)
        }
        _info.update { PlaybackInfo(currentPlaylistIndex = player.currentMediaItemIndex) }
        if (mediaItem != null) {
            changeScene(mediaItem.localConfiguration!!.tag as PlaylistFragment.MediaItemTag)
        }
    }

    fun toggleCaptions(index: Int) {
        if (toggleSubtitles(player, info.value.subtitleIndex, index)) {
            _info.update { it.copy(subtitleIndex = index) }
        } else {
            _info.update { it.copy(subtitleIndex = null) }
            subtitles.value = emptyList()
        }
    }

    fun toggleAudion(index: Int) {
        val audioIndex =
            if (toggleAudio(player, info.value.audioIndex, index)) {
                index
            } else {
                null
            }
        _info.update { it.copy(audioIndex = audioIndex) }
    }
}

val playbackScaleOptions =
    mapOf(
        ContentScale.Fit to "Fit",
        ContentScale.None to "None",
        ContentScale.Crop to "Crop",
//        ContentScale.Inside to "Inside",
        ContentScale.FillBounds to "Fill",
        ContentScale.FillWidth to "Fill Width",
        ContentScale.FillHeight to "Fill Height",
    )

data class PlaybackState(
    val mediaItemTag: PlaylistFragment.MediaItemTag? = null,
    val markers: List<BasicMarker> = emptyList(),
    val performers: List<PerformerData> = emptyList(),
    val oCount: Int = 0,
    val rating100: Int = 0,
    val scene: FullSceneData? = null,
    val videoFilter: VideoFilter? = null,
    val spriteImageLoaded: List<SpriteData> = emptyList(),
)

data class PlaybackInfo(
    val currentPlaylistIndex: Int = 0,
    val currentTracks: List<TrackSupport> = emptyList(),
    val captions: List<TrackSupport> = emptyList(),
    val subtitleIndex: Int? = null,
    val sceneSubtitlesActivated: String? = null,
    val audioIndex: Int? = null,
    val audioOptions: List<String> = emptyList(),
)

@OptIn(UnstableApi::class)
@Composable
fun PlaybackPageContent(
    server: StashServer,
    player: Player,
    playlist: List<MediaItem>,
    startIndex: Int,
    uiConfig: ComposeUiConfig,
    markersEnabled: Boolean,
    playlistPager: ComposePager<StashData>?,
    onClickPlaylistItem: ((Int) -> Unit)?,
    itemOnClick: ItemOnClicker<Any>,
    modifier: Modifier = Modifier,
    controlsEnabled: Boolean = true,
    viewModel: PlaybackViewModel = viewModel(),
    startPosition: Long = C.TIME_UNSET,
) {
    var savedStartPosition by rememberSaveable(startPosition) { mutableLongStateOf(startPosition) }
    var currentPlaylistIndex by rememberSaveable(startIndex) { mutableIntStateOf(startIndex) }
    if (playlist.isEmpty() || playlist.size < currentPlaylistIndex) {
        return
    }

    val context = LocalContext.current
    val navigationManager = LocalGlobalContext.current.navigationManager
    val state by viewModel.state.collectAsState()
    val currentScene = state.mediaItemTag
    val markers = state.markers
    val oCount = state.oCount
    val rating100 = state.rating100
    val spriteImageLoaded = state.spriteImageLoaded
    val scene = state.scene
    val performers = state.performers

    val info by viewModel.info.collectAsState()
    val subtitles by viewModel.subtitles.collectAsState()
    val videoFilter by viewModel.videoFilter.collectAsState()
    val currentTracks = info.currentTracks
    val captions = info.captions
    val subtitleIndex = info.subtitleIndex
    val audioIndex = info.audioIndex
    val audioOptions = info.audioOptions

    var showFilterDialog by rememberSaveable { mutableStateOf(false) }
    var showSceneDetails by rememberSaveable { mutableStateOf(false) }
    // The local title-suggestion inbox is a Music & Events (GigVault) feature
    val suggestionsEnabled = server.serverPreferences.musicEventsMode
    var showSuggestTitle by rememberSaveable { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    AmbientPlayerListener(player)

    LifecycleStartEffect(Unit) {
        onStopOrDispose {
            savedStartPosition = player.currentPosition
            currentPlaylistIndex = player.currentMediaItemIndex
            StashExoPlayer.releasePlayer()
        }
    }

    var showPlaylist by remember { mutableStateOf(false) }
    var contentScale by remember { mutableStateOf(ContentScale.Fit) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }
    LaunchedEffect(playbackSpeed) { player.setPlaybackSpeed(playbackSpeed) }

    val presentationState = rememberPresentationState(player)
    val scaledModifier =
        Modifier.resizeWithContentScale(contentScale, presentationState.videoSizeDp)

    var createMarkerPosition by remember { mutableLongStateOf(-1L) }
    var playingBeforeDialog by remember { mutableStateOf(false) }

    var showDebugInfo by remember {
        mutableStateOf(
            uiConfig.preferences.playbackPreferences.showDebugInfo,
        )
    }
    val showSkipProgress = uiConfig.preferences.interfacePreferences.showProgressWhenSkipping
    val skipWithLeftRight = uiConfig.preferences.playbackPreferences.dpadSkipping
    // Enabled if the preference is enabled and playing a playlist of markers
    val nextWithUpDown =
        remember {
            playlistPager != null &&
                playlistPager.size > 1 &&
                uiConfig.preferences.interfacePreferences.useUpDownPreviousNext
        }
    val useVideoFilters = uiConfig.preferences.playbackPreferences.videoFiltersEnabled

    val controllerViewState =
        remember {
            ControllerViewState(
                uiConfig.preferences.playbackPreferences.controllerTimeoutMs,
                controlsEnabled,
            )
        }.also {
            LaunchedEffect(it) {
                it.observe()
            }
        }

    val playbackScope = rememberCoroutineScope()
    val refreshedSceneIds = remember { mutableSetOf<String>() }
    val transcodeFallbackSceneIds = remember { mutableSetOf<String>() }

    val isMarkerPlaylist = playlistPager?.filter?.dataType == DataType.MARKER

    val isTvDevice = isTvDevice

    var videoDecoder by remember { mutableStateOf<String?>(null) }
    var audioDecoder by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        viewModel.init(
            server,
            player,
            uiConfig.preferences.playbackPreferences.savePlayHistory &&
                server.serverPreferences.trackActivity &&
                !isMarkerPlaylist,
            markersEnabled,
            uiConfig.persistVideoFilters,
            useVideoFilters,
            uiConfig,
        )
        viewModel.changeScene(playlist[currentPlaylistIndex].localConfiguration!!.tag as PlaylistFragment.MediaItemTag)
        maybeMuteAudio(uiConfig.preferences, false, player)
        player.setMediaItems(playlist, startIndex, savedStartPosition)
        if (playlistPager == null) {
            player.setupFinishedBehavior(
                uiConfig.preferences.playbackPreferences.playbackFinishBehavior,
                navigationManager,
            ) {
                controllerViewState.showControls()
            }
        }
        val applyRecoveryMediaItem: (Int, Long, MediaItem, Int) -> Unit = { targetIndex, resumePos, newMediaItem, toastRes ->
            Toast.makeText(context, toastRes, Toast.LENGTH_SHORT).show()
            replaceMediaItemAtPosition(player, viewModel, targetIndex, newMediaItem, resumePos, play = true)
        }
        val triggerTranscodeFallback: (Int, Long, MediaItem, PlaylistFragment.MediaItemTag, (() -> Unit)?) -> Unit =
            { targetIndex, resumePos, current, tag, onFailed ->
                transcodeFallbackSceneIds.add(tag.item.id)
                val fallbackMaxRes =
                    if (maxOf(tag.item.videoWidth ?: 0, tag.item.videoHeight ?: 0) > 1080) {
                        Resolution.RES_1080P
                    } else {
                        Resolution.UNSPECIFIED
                    }
                playbackScope.launch {
                    val freshScene =
                        try {
                            withContext(Dispatchers.IO) {
                                QueryEngine(server).getScene(tag.item.id)
                            }?.let { Scene.fromFullSceneData(it) }
                        } catch (ex: Exception) {
                            Timber.w(ex, "Failed to refresh scene %s before transcode fallback", tag.item.id)
                            null
                        }
                    val newMediaItem =
                        switchToTranscode(
                            context = context,
                            current = current,
                            prefs = uiConfig.preferences.playbackPreferences,
                            freshScene = freshScene,
                            maxResolution = fallbackMaxRes,
                        )
                    if (newMediaItem != null) {
                        Timber.d("Using new transcoding media item: ${(newMediaItem.localConfiguration!!.tag as PlaylistFragment.MediaItemTag).streamDecision}")
                        applyRecoveryMediaItem(targetIndex, resumePos, newMediaItem, R.string.switching_to_transcode)
                    } else {
                        onFailed?.invoke()
                    }
                }
            }

        StashExoPlayer.addListener(
            StashAnalyticsListener { audio, video ->
                audioDecoder = audio
                videoDecoder = video
                val current = player.currentMediaItem
                val tag = current?.localConfiguration?.tag as? PlaylistFragment.MediaItemTag
                if (tag != null &&
                    tag.item.id !in transcodeFallbackSceneIds &&
                    shouldFallbackFromSoftwareDecoder(
                        decoderName = video,
                        videoWidth = tag.item.videoWidth,
                        videoHeight = tag.item.videoHeight,
                        decision = tag.streamDecision.transcodeDecision,
                    )
                ) {
                    Timber.w(
                        "4K software decoder %s detected on scene %s; switching to 1080p transcode",
                        video,
                        tag.item.id,
                    )
                    val currentIndex = player.currentMediaItemIndex
                    val resumePos = player.currentPosition.takeIf { it > 0L } ?: savedStartPosition
                    triggerTranscodeFallback(currentIndex, resumePos, current, tag, null)
                }
            },
        )
        StashExoPlayer.addListener(
            object : Player.Listener {
                override fun onPlayerError(error: PlaybackException) {
                    Timber.e(
                        error,
                        "PlaybackException on scene %s, errorCode=%s",
                        currentScene?.item?.id,
                        error.errorCode,
                    )
                    val current = player.currentMediaItem
                    val currentIndex = player.currentMediaItemIndex
                    val resumePos = player.currentPosition.takeIf { it > 0L } ?: savedStartPosition
                    val tag = current?.localConfiguration?.tag as? PlaylistFragment.MediaItemTag
                    val showErrorToast: () -> Unit = {
                        Toast
                            .makeText(
                                context,
                                "Play error: ${error.localizedMessage}",
                                Toast.LENGTH_LONG,
                            ).show()
                    }

                    when (error.errorCode) {
                        PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
                        PlaybackException.ERROR_CODE_DECODING_FAILED,
                        PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES,
                        PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED,
                        PlaybackException.ERROR_CODE_AUDIO_TRACK_INIT_FAILED,
                        PlaybackException.ERROR_CODE_AUDIO_TRACK_OFFLOAD_INIT_FAILED,
                        PlaybackException.ERROR_CODE_AUDIO_TRACK_WRITE_FAILED,
                        PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
                        PlaybackException.ERROR_CODE_PARSING_MANIFEST_UNSUPPORTED,
                        -> {
                            if (tag != null &&
                                tag.item.id !in transcodeFallbackSceneIds &&
                                tag.streamDecision.transcodeDecision == TranscodeDecision.DirectPlay
                            ) {
                                triggerTranscodeFallback(currentIndex, resumePos, current, tag, showErrorToast)
                            } else {
                                showErrorToast()
                            }
                        }

                        PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS,
                        PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND,
                        PlaybackException.ERROR_CODE_IO_UNSPECIFIED,
                        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
                        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
                        PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED,
                        PlaybackException.ERROR_CODE_PARSING_MANIFEST_MALFORMED,
                        PlaybackException.ERROR_CODE_UNSPECIFIED,
                        -> {
                            if (tag != null && tag.item.id !in refreshedSceneIds) {
                                refreshedSceneIds.add(tag.item.id)
                                playbackScope.launch {
                                    val freshFullScene =
                                        try {
                                            withContext(Dispatchers.IO) {
                                                QueryEngine(server).getScene(tag.item.id)
                                            }
                                        } catch (ex: Exception) {
                                            Timber.w(ex, "Failed to reload stale scene %s", tag.item.id)
                                            null
                                        }
                                    if (freshFullScene != null) {
                                        val isClipped =
                                            current.clippingConfiguration != MediaItem.ClippingConfiguration.UNSET
                                        val rawFreshScene = Scene.fromFullSceneData(freshFullScene)
                                        val freshScene =
                                            if (isClipped) {
                                                rawFreshScene.copy(
                                                    title = tag.item.title,
                                                    subtitle = tag.item.subtitle,
                                                )
                                            } else {
                                                rawFreshScene
                                            }
                                        val prefs = uiConfig.preferences.playbackPreferences
                                        val retryMode =
                                            when (val prevDecision = tag.streamDecision.transcodeDecision) {
                                                is TranscodeDecision.ForcedTranscode -> {
                                                    PlaybackMode.ForcedTranscode(prevDecision.streamLabel)
                                                }
                                                TranscodeDecision.Transcode -> {
                                                    PlaybackMode.ForcedTranscode(prefs.streamChoice.label)
                                                }
                                                else -> PlaybackMode.Choose
                                            }
                                        val freshDecision =
                                            getStreamDecision(
                                                context = context,
                                                scene = freshScene,
                                                mode = retryMode,
                                                streamChoice = prefs.streamChoice,
                                                alwaysTranscodeAbove = prefs.transcodeAboveResolution,
                                                supportedCodecs = CodecSupport.getSupportedCodecs(prefs),
                                            )
                                        val newMediaItem =
                                            buildMediaItem(context, freshDecision, freshScene) {
                                                setTag(PlaylistFragment.MediaItemTag(freshScene, freshDecision))
                                                if (isClipped) {
                                                    setClippingConfiguration(current.clippingConfiguration)
                                                }
                                            }
                                        applyRecoveryMediaItem(currentIndex, resumePos, newMediaItem, R.string.reloading_scene)
                                    } else {
                                        showErrorToast()
                                    }
                                }
                            } else {
                                showErrorToast()
                            }
                        }

                        else -> {
                            showErrorToast()
                        }
                    }
                }
            },
        )

        player.prepare()
        if (useVideoFilters) {
            Timber.d("Enabling video effects")
            (player as? ExoPlayer)?.setVideoEffects(emptyList())
        }
    }

    val windowInsetsController =
        remember {
            context
                .findActivity()
                ?.let { WindowCompat.getInsetsController(it.window, it.window.decorView) }
        }

    if (isNotTvDevice && windowInsetsController != null && controllerViewState.controlsEnabled) {
        if (controllerViewState.controlsVisible) {
            windowInsetsController.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            windowInsetsController.show(WindowInsetsCompat.Type.systemBars())
        } else {
            windowInsetsController.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_DEFAULT
            windowInsetsController.hide(WindowInsetsCompat.Type.systemBars())
        }
    }

    var skipIndicatorDuration by remember { mutableLongStateOf(0L) }
    LaunchedEffect(controllerViewState.controlsVisible) {
        // If controller shows/hides, immediately cancel the skip indicator
        skipIndicatorDuration = 0L
    }
    var skipPosition by remember { mutableLongStateOf(0L) }
    val updateSkipIndicator = { delta: Long ->
        if ((skipIndicatorDuration > 0 && delta < 0) || (skipIndicatorDuration < 0 && delta > 0)) {
            skipIndicatorDuration = 0
        }
        skipIndicatorDuration += delta
        skipPosition = player.currentPosition
    }
    val scope = rememberCoroutineScope()
    val playPauseState = rememberPlayPauseButtonState(player)
    val previousState = rememberPreviousButtonState(player)
    val nextState = rememberNextButtonState(player)
    val seekBarState = rememberSeekBarState(player, scope)

    val focusRequester = remember { FocusRequester() }
    val videoZoomState = rememberVideoZoomState()
    LaunchedEffect(Unit) {
        focusRequester.tryRequestFocus()
    }
    // Brief non-focusable "marker jumped" OSD (G11); a new jump restarts the timer
    var markerJumpOsd by remember { mutableStateOf<MarkerJumpOsd?>(null) }
    LaunchedEffect(markerJumpOsd) {
        if (markerJumpOsd != null) {
            delay(2_000L)
            markerJumpOsd = null
        }
    }
    // Player quick-action drawer (gear button or Menu key). It does not pause playback. Whether the controls were
    // visible is remembered so closing it leaves focus on the previously focused control, or none if hidden (R5)
    var showQuickSettings by remember { mutableStateOf(false) }
    var quickSettingsOpenedWithControls by remember { mutableStateOf(false) }
    val openQuickSettings = {
        quickSettingsOpenedWithControls = controllerViewState.controlsVisible
        if (controllerViewState.controlsVisible) {
            // Keep the controls (and the focused control) on screen while the drawer is open
            controllerViewState.pulseControls(Int.MAX_VALUE)
        }
        showQuickSettings = true
    }
    val dismissQuickSettings = {
        showQuickSettings = false
        if (quickSettingsOpenedWithControls && controllerViewState.controlsVisible) {
            controllerViewState.pulseControls()
        }
    }

    // A-B / marker loop (G12): remembered (not saved) while in the player, cleared when the scene changes.
    // Hiding the controls or closing the drawer keeps looping.
    var loopRange by remember { mutableStateOf(LoopRange.OFF) }
    LaunchedEffect(currentScene?.item?.id) { loopRange = LoopRange.OFF }
    if (loopRange.isActive) {
        LaunchedEffect(loopRange) {
            val range = loopRange
            while (isActive) {
                loopSeekTarget(player.currentPosition, range)?.let { player.seekTo(it) }
                delay(100L)
            }
        }
    }
    // Server defaultMarkerPreviewDuration (v0.32+ only, separate query); null = 20 s client default
    var markerPreviewSeconds by remember {
        mutableStateOf(
            server.serverPreferences
                .takeIf { supportsDefaultMarkerPreviewDuration(it.serverVersion) }
                ?.defaultMarkerPreviewDuration,
        )
    }
    LaunchedEffect(Unit) {
        if (supportsDefaultMarkerPreviewDuration(server.serverPreferences.serverVersion)) {
            withContext(Dispatchers.IO) { server.serverPreferences.fetchDefaultMarkerPreviewDuration() }?.let {
                markerPreviewSeconds = it
            }
        }
    }
    // Auto-loop single short scenes (server interface.maximumLoopDuration). Uses REPEAT_MODE_ONE, which is also
    // what the REPEAT finish behaviour sets, so the two never fight; playlists are never auto-looped.
    if (playlistPager == null) {
        val maximumLoopDuration = remember { server.serverPreferences.maximumLoopDuration }
        val finishBehavior = uiConfig.preferences.playbackPreferences.playbackFinishBehavior
        LaunchedEffect(currentScene?.item?.id) {
            val duration = currentScene?.item?.duration ?: return@LaunchedEffect
            if (shouldAutoLoop(isPlaylist = false, sceneDurationSeconds = duration, maximumLoopDurationSeconds = maximumLoopDuration)) {
                player.repeatMode = Player.REPEAT_MODE_ONE
            } else if (finishBehavior != PlaybackFinishBehavior.REPEAT) {
                player.repeatMode = Player.REPEAT_MODE_OFF
            }
        }
    }

    // The key handler is remembered once, so it reads the latest markers through this state
    val currentMarkers by rememberUpdatedState(if (isMarkerPlaylist) emptyList() else markers)
    val playbackKeyHandler =
        remember {
            PlaybackKeyHandler(
                isTvDevice = isTvDevice,
                player = player,
                controlsEnabled = controlsEnabled,
                skipWithLeftRight = skipWithLeftRight,
                nextWithUpDown = nextWithUpDown,
                controllerViewState = controllerViewState,
                updateSkipIndicator = updateSkipIndicator,
                markers = { currentMarkers },
                isPlaylist = playlistPager != null,
                mediaKeysSkipMarkers = uiConfig.preferences.playbackPreferences.mediaKeysSkipMarkersOrDefault,
                isZoomActive = { videoZoomState.active },
                onMarkerJump = { marker, index, count ->
                    markerJumpOsd = MarkerJumpOsd(marker.title, index + 1, count)
                },
                onMenu = { openQuickSettings() },
            )
        }
    val mobileTouchGesturesEnabled = isNotTvDevice && uiConfig.preferences.playbackPreferences.mobileTouchGestures

    // G14: rebuild the current item with another stream (null = Direct) at the current position
    val sceneRefetchedAtMs = remember { mutableMapOf<String, Long>() }
    val switchStream: (String?) -> Unit = switch@{ label ->
        val current = player.currentMediaItem ?: return@switch
        val tag = current.localConfiguration?.tag as? PlaylistFragment.MediaItemTag ?: return@switch
        if (currentStreamLabel(tag.streamDecision, tag.item) == label) return@switch
        val sceneId = tag.item.id
        Toast
            .makeText(
                context,
                context.getString(R.string.switching_stream, label ?: context.getString(R.string.stream_direct)),
                Toast.LENGTH_SHORT,
            ).show()
        playbackScope.launch(StashCoroutineExceptionHandler(autoToast = true)) {
            // Signed stream URLs expire after 4 h, so refetch the scene unless this player refetched it recently
            val refetchedAt = sceneRefetchedAtMs[sceneId]
            val freshScene =
                if (refetchedAt == null || System.currentTimeMillis() - refetchedAt > STREAM_URL_REFRESH_AGE_MS) {
                    try {
                        withContext(Dispatchers.IO) { QueryEngine(server).getScene(sceneId) }
                            ?.let { Scene.fromFullSceneData(it) }
                            ?.also { sceneRefetchedAtMs[sceneId] = System.currentTimeMillis() }
                    } catch (ex: Exception) {
                        Timber.w(ex, "Failed to refresh scene %s before switching stream", sceneId)
                        null
                    }
                } else {
                    null
                }
            // The user may have moved on while the scene was loading
            val latest = player.currentMediaItem ?: return@launch
            val latestTag = latest.localConfiguration?.tag as? PlaylistFragment.MediaItemTag ?: return@launch
            if (latestTag.item.id != sceneId) return@launch
            val isClipped = latest.clippingConfiguration != MediaItem.ClippingConfiguration.UNSET
            val baseScene = freshScene ?: latestTag.item
            val newScene =
                if (isClipped) baseScene.copy(title = latestTag.item.title, subtitle = latestTag.item.subtitle) else baseScene
            if (label == null && newScene.streamUrl == null) {
                Timber.w("Scene %s has no direct stream URL", sceneId)
                return@launch
            }
            val prefs = uiConfig.preferences.playbackPreferences
            val decision =
                getStreamDecision(
                    context = context,
                    scene = newScene,
                    mode = playbackModeForStreamLabel(label),
                    streamChoice = prefs.streamChoice,
                    alwaysTranscodeAbove = prefs.transcodeAboveResolution,
                    supportedCodecs = CodecSupport.getSupportedCodecs(prefs),
                )
            val newItem =
                buildMediaItem(context, decision, newScene) {
                    setTag(PlaylistFragment.MediaItemTag(newScene, decision))
                    if (isClipped) {
                        setClippingConfiguration(latest.clippingConfiguration)
                    }
                }
            // Re-select the same audio/subtitle tracks once the new stream reports its tracks
            viewModel.restoreTracksAfterReload(sceneId)
            replaceMediaItemAtPosition(
                player = player,
                viewModel = viewModel,
                index = player.currentMediaItemIndex,
                newMediaItem = newItem,
                positionMs = player.currentPosition,
                play = player.playWhenReady,
            )
        }
    }

    // Shared by the overlay controls, the quick-action drawer and the marker loop dialog
    val handlePlaybackAction: (PlaybackAction) -> Unit = handler@{
        val currentScene = currentScene ?: return@handler
        when (it) {
            PlaybackAction.CreateMarker -> {
                if (markersEnabled) {
                    playingBeforeDialog = player.isPlaying
                    player.pause()
                    controllerViewState.hideControls()
                    createMarkerPosition = player.currentPosition
                }
            }

            PlaybackAction.OCount -> {
                viewModel.incrementOCount(currentScene.item.id)
            }

            PlaybackAction.ToggleNeedsUpscaling -> {
                viewModel.toggleNeedsUpscaling(currentScene.item.id)
            }

            PlaybackAction.ShowDebug -> {
                showDebugInfo = !showDebugInfo
            }

            PlaybackAction.ShowVideoFilterDialog -> {
                showFilterDialog = true
            }

            PlaybackAction.ShowPlaylist -> {
                if (playlistPager != null && playlistPager.size > 1) {
                    showPlaylist = true
                    controllerViewState.hideControls()
                }
            }

            is PlaybackAction.ToggleCaptions -> {
                viewModel.toggleCaptions(it.index)
                controllerViewState.hideControls()
            }

            is PlaybackAction.PlaybackSpeed -> {
                playbackSpeed = it.value
            }

            is PlaybackAction.Scale -> {
                contentScale = it.scale
            }

            is PlaybackAction.ToggleAudio -> {
                viewModel.toggleAudion(it.index)
            }

            PlaybackAction.ShowSceneDetails -> {
                showSceneDetails = true
            }

            PlaybackAction.SuggestTitle -> {
                if (suggestionsEnabled && !isMarkerPlaylist) {
                    playingBeforeDialog = player.isPlaying
                    player.pause()
                    controllerViewState.hideControls()
                    showSuggestTitle = true
                }
            }

            PlaybackAction.ToggleFavourite -> {
                viewModel.toggleFavourite(currentScene.item.id)
            }

            PlaybackAction.ZoomVideo -> {
                controllerViewState.hideControls()
                videoZoomState.enter()
            }

            PlaybackAction.GenerateSubtitles -> {
                val sceneId = currentScene.item.id
                launchGenerateSubtitles(
                    context = context,
                    server = server,
                    sceneId = sceneId,
                    sceneTitle = currentScene.item.title ?: sceneId,
                    onSceneMutated = {
                        // Reload the scene so the new subtitles show up in the player
                        playbackScope.launch(StashCoroutineExceptionHandler()) {
                            val current = player.currentMediaItem ?: return@launch
                            val tag =
                                current.localConfiguration?.tag as? PlaylistFragment.MediaItemTag
                                    ?: return@launch
                            if (tag.item.id != sceneId) return@launch
                            val fresh =
                                withContext(Dispatchers.IO) {
                                    QueryEngine(server).getScene(sceneId)
                                } ?: return@launch
                            val isClipped =
                                current.clippingConfiguration != MediaItem.ClippingConfiguration.UNSET
                            val rawScene = Scene.fromFullSceneData(fresh)
                            val freshScene =
                                if (isClipped) {
                                    rawScene.copy(title = tag.item.title, subtitle = tag.item.subtitle)
                                } else {
                                    rawScene
                                }
                            val newTag = PlaylistFragment.MediaItemTag(freshScene, tag.streamDecision)
                            val newItem =
                                buildMediaItem(context, tag.streamDecision, freshScene) {
                                    setTag(newTag)
                                    if (isClipped) {
                                        setClippingConfiguration(current.clippingConfiguration)
                                    }
                                }
                            val index = player.currentMediaItemIndex
                            replaceMediaItemAtPosition(player, viewModel, index, newItem, player.currentPosition, play = player.isPlaying)
                        }
                    },
                )
            }

            PlaybackAction.DeleteScene -> {
                playingBeforeDialog = player.isPlaying
                player.pause()
                controllerViewState.hideControls()
                showDeleteDialog = true
            }

            is PlaybackAction.SetRating -> {
                viewModel.updateRating(currentScene.item.id, it.rating100)
            }

            PlaybackAction.LoopSetA -> {
                loopRange = loopRange.withA(player.currentPosition)
            }

            PlaybackAction.LoopSetB -> {
                val newRange = loopRange.withB(player.currentPosition, player.duration.coerceAtLeast(0L))
                if (newRange != null) {
                    loopRange = newRange
                } else {
                    Toast.makeText(context, R.string.loop_invalid_end, Toast.LENGTH_SHORT).show()
                }
            }

            PlaybackAction.LoopOff -> {
                loopRange = LoopRange.OFF
            }

            is PlaybackAction.LoopMarker -> {
                val range =
                    markerLoopRange(
                        markerStartMs = it.marker.seconds.inWholeMilliseconds,
                        markerEndMs = it.marker.endSeconds?.inWholeMilliseconds,
                        defaultPreviewSeconds = markerPreviewSeconds,
                        durationMs = player.duration.coerceAtLeast(0L),
                    )
                if (range.isActive) {
                    loopRange = range
                    player.seekTo(range.startMs!!)
                    Toast
                        .makeText(context, context.getString(R.string.loop_marker_started, it.marker.title), Toast.LENGTH_SHORT)
                        .show()
                }
            }

            is PlaybackAction.SwitchStream -> {
                switchStream(it.label)
            }
        }
    }

    Box(
        modifier
            .background(Color.Black)
            .onKeyEvent {
                if (!controllerViewState.controlsVisible && videoZoomState.onKeyEvent(it)) {
                    true
                } else {
                    playbackKeyHandler.onKeyEvent(it)
                }
            }.focusRequester(focusRequester)
            .focusable(),
    ) {
        if (mobileTouchGesturesEnabled) {
            PlayerSurface(
                player = player,
                surfaceType = SURFACE_TYPE_TEXTURE_VIEW,
                modifier =
                    scaledModifier.then(
                        rememberMobileGestureModifier(
                            player = player,
                            controllerViewState = controllerViewState,
                            updateSkipIndicator = updateSkipIndicator,
                        ),
                    ),
            )
        } else {
            // SurfaceView can't be scaled by Compose, so switch to a TextureView only while zoomed
            PlayerSurface(
                player = player,
                surfaceType = if (videoZoomState.active) SURFACE_TYPE_TEXTURE_VIEW else SURFACE_TYPE_SURFACE_VIEW,
                modifier =
                    scaledModifier
                        .videoZoom(videoZoomState)
                        .clickable(
                            enabled = !isTvDevice,
                            indication = null,
                            interactionSource = null,
                        ) {
                            controllerViewState.toggleControls()
                        },
            )
        }
        if (presentationState.coverSurface) {
            Box(
                Modifier
                    .matchParentSize()
                    .background(Color.Black),
            )
        }
        if (!controllerViewState.controlsVisible && skipIndicatorDuration != 0L) {
            SkipIndicator(
                durationMs = skipIndicatorDuration,
                onFinish = {
                    skipIndicatorDuration = 0L
                },
                modifier =
                    Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 70.dp),
            )
            if (showSkipProgress) {
                currentScene?.item?.duration?.let {
                    val percent =
                        skipPosition.toFloat() / (it.toLongMilliseconds).toFloat()
                    Box(
                        modifier =
                            Modifier
                                .align(Alignment.BottomStart)
                                .background(MaterialTheme.colorScheme.primary)
                                .clip(RectangleShape)
                                .height(3.dp)
                                .fillMaxWidth(percent),
                    ) {}
                }
            }
        }

        markerJumpOsd?.let { osd ->
            // Plain Text, never focusable (R5), and does not show the controls
            Text(
                text = stringResource(R.string.marker_jump_osd, osd.title, osd.position, osd.count),
                color = Color.White,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier =
                    Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 27.dp, start = 48.dp, end = 48.dp)
                        .background(Color(0x99000000), RoundedCornerShape(8.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }

        if (videoZoomState.active && !controllerViewState.controlsVisible) {
            Text(
                text =
                    stringResource(
                        R.string.zoom_video_hint,
                        String.format(java.util.Locale.getDefault(), "%.1f×", videoZoomState.zoom),
                    ),
                color = Color.White,
                style = MaterialTheme.typography.bodyMedium,
                modifier =
                    Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 16.dp)
                        .background(Color(0x99000000), RoundedCornerShape(8.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }

        if (!controllerViewState.controlsVisible && subtitleIndex != null && skipIndicatorDuration == 0L) {
            AndroidView(
                factory = {
                    SubtitleView(context).apply {
                        setUserDefaultStyle()
                        setUserDefaultTextSize()
                    }
                },
                update = {
                    it.setCues(subtitles)
                },
                onReset = {
                    it.setCues(null)
                },
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(Color.Transparent),
            )
        }

        currentScene?.let {
            AnimatedVisibility(
                controllerViewState.controlsVisible,
                Modifier,
                slideInVertically { it },
                slideOutVertically { it },
            ) {
                PlaybackOverlay(
                    modifier =
                        Modifier
                            .padding(WindowInsets.systemBars.asPaddingValues())
                            .fillMaxSize()
                            .background(Color.Transparent),
                    uiConfig = uiConfig,
                    scene = currentScene.item,
                    tracks = currentTracks,
                    captions = captions,
                    // Marker playlists play clips, so neither markers nor the heatmap apply to the seek bar
                    markers = if (isMarkerPlaylist) emptyList() else markers,
                    heatmapUrl =
                        scene?.takeIf { !isMarkerPlaylist }?.let {
                            interactiveHeatmapUrlForCard(
                                interactive = it.interactive,
                                interactiveSpeed = it.interactive_speed,
                                heatmapUrl = it.paths.interactive_heatmap,
                                showHeatmaps = uiConfig.preferences.interfacePreferences.showInteractiveHeatmapsOrDefault,
                            )
                        },
                    streamDecision = currentScene.streamDecision,
                    oCounter = oCount,
                    playerControls = PlayerControlsImpl(player),
                    onPlaybackActionClick = handlePlaybackAction,
                    onSeekBarChange = seekBarState::onValueChange,
                    controllerViewState = controllerViewState,
                    showPlay = playPauseState.showPlay,
                    previousEnabled = previousState.isEnabled,
                    nextEnabled = nextState.isEnabled,
                    seekEnabled = seekBarState.isEnabled,
                    seekPreviewEnabled = !isMarkerPlaylist,
                    showDebugInfo = showDebugInfo,
                    moreButtonOptions =
                        MoreButtonOptions(
                            buildMap {
                                val canEditScene = uiConfig.readOnlyModeDisabled && !isMarkerPlaylist
                                if (canEditScene) {
                                    // Kept at the top: quick "review then delete" workflow
                                    put(context.getString(R.string.delete_scene), PlaybackAction.DeleteScene)
                                }
                                if (markersEnabled) {
                                    put("Create marker", PlaybackAction.CreateMarker)
                                }
                                if (canEditScene) {
                                    put(
                                        context.getString(
                                            if (scene?.isFavourite == true) R.string.remove_favourite else R.string.add_favourite,
                                        ),
                                        PlaybackAction.ToggleFavourite,
                                    )
                                    put(
                                        context.getString(
                                            if (scene?.needsUpscaling == true) {
                                                R.string.remove_from_upscale_queue
                                            } else {
                                                R.string.queue_for_upscaling
                                            },
                                        ),
                                        PlaybackAction.ToggleNeedsUpscaling,
                                    )
                                }
                                if (playlistPager != null && playlistPager.size > 1) {
                                    put("Show playlist", PlaybackAction.ShowPlaylist)
                                }
                                if (useVideoFilters) {
                                    put("Set video filters", PlaybackAction.ShowVideoFilterDialog)
                                }
                                if (!mobileTouchGesturesEnabled) {
                                    put(context.getString(R.string.zoom_video), PlaybackAction.ZoomVideo)
                                }
                                // Local-only inbox (nothing is sent to the server), so this stays
                                // available in read-only mode, which only blocks server-side changes.
                                // Music & Events mode (GigVault) only.
                                if (suggestionsEnabled && !isMarkerPlaylist) {
                                    put(
                                        context.getString(R.string.suggest_title),
                                        PlaybackAction.SuggestTitle,
                                    )
                                }
                                put("Details", PlaybackAction.ShowSceneDetails)
                            },
                        ),
                    subtitleIndex = subtitleIndex,
                    audioIndex = audioIndex,
                    audioOptions = audioOptions,
                    playbackSpeed = playbackSpeed,
                    scale = contentScale,
                    playlistInfo =
                        playlistPager?.let {
                            PlaylistInfo(
                                currentPlaylistIndex,
                                it.size,
                                player.mediaItemCount,
                            )
                        },
                    videoDecoder = videoDecoder,
                    audioDecoder = audioDecoder,
                    spriteData = spriteImageLoaded,
                    loopRange = loopRangeFractions(loopRange, player.duration),
                    onShowQuickSettings = openQuickSettings,
                    onLoopMarker = { handlePlaybackAction(PlaybackAction.LoopMarker(it)) },
                )
            }
        }
        if (showQuickSettings && currentScene != null) {
            PlaybackQuickSettingsDrawer(
                uiConfig = uiConfig,
                drawerState =
                    QuickActionDrawerState(
                        rating100 = rating100.takeIf { uiConfig.readOnlyModeDisabled && !isMarkerPlaylist },
                        loopLabel = loopLabel(loopRange),
                        loopStartSet = loopRange.startMs != null,
                        loopEndSet = loopRange.endMs != null,
                        streamLabels = switchableStreamLabels(currentScene.item.streams),
                        currentStreamLabel = currentStreamLabel(currentScene.streamDecision, currentScene.item),
                    ),
                captions = captions,
                subtitleIndex = subtitleIndex,
                audioOptions = audioOptions,
                audioIndex = audioIndex,
                playbackSpeed = playbackSpeed,
                scale = contentScale,
                onPlaybackActionClick = handlePlaybackAction,
                onDismissRequest = dismissQuickSettings,
            )
        }
        val dismiss = {
            createMarkerPosition = -1
            if (playingBeforeDialog) {
                player.play()
            }
        }
        SearchForDialog(
            show = markersEnabled && createMarkerPosition >= 0,
            uiConfig = uiConfig,
            dataType = DataType.TAG,
            onItemClick = { item ->
                viewModel.addMarker(createMarkerPosition, item.id)
                dismiss.invoke()
            },
            onDismissRequest = dismiss,
            dialogTitle = "Create marker at ${createMarkerPosition.milliseconds}?",
            dismissOnClick = false,
        )
        if (playlistPager != null && onClickPlaylistItem != null) {
            PlaylistListDialog(
                show = showPlaylist,
                onDismiss = { showPlaylist = false },
                player = player,
                pager = playlistPager,
                onClickPlaylistItem = onClickPlaylistItem,
                modifier = Modifier,
            )
        }
        if (useVideoFilters) {
            LaunchedEffect(videoFilter) {
                val effectList = videoFilter.createEffectList()
                Timber.d("Applying %s effects", effectList.size)
                (player as? ExoPlayer)?.setVideoEffects(effectList)
            }
            AnimatedVisibility(showFilterDialog) {
                ImageFilterDialog(
                    filter = videoFilter,
                    showVideoOptions = true,
                    showSaveGalleryButton = false,
                    uiConfig = uiConfig,
                    onChange = viewModel::updateVideoFilter,
                    onClickSave = viewModel::saveVideoFilter,
                    onClickSaveGallery = {},
                    onDismissRequest = {
                        showFilterDialog = false
                    },
                )
            }
        }
        if (showDeleteDialog && currentScene != null) {
            val deletingId = currentScene.item.id
            val deletingTitle = scene?.titleOrFilename ?: currentScene.item.title ?: ""
            val resumeAfterDialog = {
                showDeleteDialog = false
                if (playingBeforeDialog) player.play()
            }
            DeleteDialog(
                onDismissRequest = resumeAfterDialog,
                dataType = DataType.SCENE,
                name = deletingTitle,
                files = scene?.takeIf { it.id == deletingId }?.files?.map { it.videoFile.path }.orEmpty(),
                onDeleteConfirm = { deleteFiles, deleteGenerated ->
                    showDeleteDialog = false
                    // Stop streaming the file before the server removes it
                    player.stop()
                    viewModel.deleteScene(
                        sceneId = deletingId,
                        sceneTitle = deletingTitle,
                        deleteFiles = deleteFiles,
                        deleteGenerated = deleteGenerated,
                        onDeleted = {
                            if (player.hasNextMediaItem()) {
                                // Continue with the next item in the playlist
                                player.seekToNextMediaItem()
                                player.prepare()
                                player.play()
                            } else {
                                navigationManager.goBack()
                            }
                        },
                        onFailed = {
                            player.prepare()
                            if (playingBeforeDialog) player.play()
                        },
                    )
                },
            )
        }

        AnimatedVisibility(showSceneDetails && scene != null) {
            LaunchedEffect(Unit) {
                playingBeforeDialog = player.isPlaying
                player.pause()
                controllerViewState.hideControls()
            }
            scene?.let { scene ->
                Dialog(
                    onDismissRequest = {
                        showSceneDetails = false
                        if (playingBeforeDialog) {
                            player.play()
                        }
                    },
                    properties = DialogProperties(usePlatformDefaultWidth = false),
                ) {
                    SceneDetailsOverlay(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.background.copy(alpha = .75f)),
                        server = server,
                        scene = scene,
                        performers = performers,
                        uiConfig = uiConfig,
                        itemOnClick = itemOnClick,
                        rating100 = rating100,
                        onRatingChange = { viewModel.updateRating(scene.id, it) },
                    )
                }
            }
        }
        if (suggestionsEnabled && showSuggestTitle && currentScene != null) {
            val suggestingScene = currentScene
            TitleSuggestionDialog(
                serverUrl = server.url,
                sceneId = suggestingScene.item.id,
                sceneTitle = suggestingScene.item.title ?: suggestingScene.item.id,
                onDismissRequest = {
                    showSuggestTitle = false
                    if (playingBeforeDialog) {
                        player.play()
                    }
                },
            )
        }
    }
}

/**
 * Replaces the item at [index] (normally the current one) with [newMediaItem] and resumes at [positionMs]. Shared by
 * the transcode fallback / stale-URL recovery, the subtitle reload and the mid-playback stream switch (G14).
 */
@OptIn(UnstableApi::class)
private fun replaceMediaItemAtPosition(
    player: Player,
    viewModel: PlaybackViewModel,
    index: Int,
    newMediaItem: MediaItem,
    positionMs: Long,
    play: Boolean,
) {
    val newTag = newMediaItem.localConfiguration!!.tag as PlaylistFragment.MediaItemTag
    viewModel.changeScene(newTag)
    player.replaceMediaItem(index, newMediaItem)
    player.prepare()
    if (positionMs != C.TIME_UNSET) {
        player.seekTo(positionMs)
    }
    if (play) player.play()
}

fun Player.setupFinishedBehavior(
    finishedBehavior: PlaybackFinishBehavior,
    navigationManager: NavigationManager,
    showController: () -> Unit,
) {
    when (finishedBehavior) {
        PlaybackFinishBehavior.REPEAT -> {
            repeatMode = Player.REPEAT_MODE_ONE
        }

        PlaybackFinishBehavior.GO_BACK -> {
            StashExoPlayer.addListener(
                object :
                    Player.Listener {
                    override fun onPlaybackStateChanged(playbackState: Int) {
                        if (playbackState == Player.STATE_ENDED) {
                            navigationManager.goBack()
                        }
                    }
                },
            )
        }

        PlaybackFinishBehavior.DO_NOTHING -> {
            StashExoPlayer.addListener(
                object :
                    Player.Listener {
                    override fun onPlaybackStateChanged(playbackState: Int) {
                        if (playbackState == Player.STATE_ENDED) {
                            showController()
                        }
                    }
                },
            )
        }

        else -> {
            Timber.w("Unknown playbackFinishedBehavior: %s", finishedBehavior)
        }
    }
}

/** State of the marker-jump OSD, e.g. "▶ title (3/12)" */
data class MarkerJumpOsd(
    val title: String,
    val position: Int,
    val count: Int,
    /** Makes repeated jumps to the same marker distinct, so the 2 s timer restarts */
    val shownAtNanos: Long = System.nanoTime(),
)

class PlaybackKeyHandler(
    private val isTvDevice: Boolean,
    private val player: Player,
    private val controlsEnabled: Boolean,
    private val skipWithLeftRight: Boolean,
    private val nextWithUpDown: Boolean,
    private val controllerViewState: ControllerViewState,
    private val updateSkipIndicator: (Long) -> Unit,
    private val markers: () -> List<BasicMarker> = { emptyList() },
    private val isPlaylist: Boolean = false,
    private val mediaKeysSkipMarkers: Boolean = true,
    private val isZoomActive: () -> Boolean = { false },
    private val onMarkerJump: (marker: BasicMarker, index: Int, count: Int) -> Unit = { _, _, _ -> },
    /** Opens the player quick-action drawer (Menu key), whether the controls are visible or not */
    private val onMenu: (() -> Unit)? = null,
) {
    private var keyDownKey: Key? = null
    private var holdActionTriggered = false

    /**
     * Seek to the next/previous scene marker. Returns false if there are no markers or no marker in that
     * direction, so the caller can fall back to other behaviour.
     */
    private fun jumpToMarker(forward: Boolean): Boolean {
        val sorted = sortMarkersByStart(markers())
        if (sorted.isEmpty()) return false
        val index =
            nextMarkerIndex(
                positionMs = player.currentPosition,
                startsMs = sorted.map { it.seconds.inWholeMilliseconds },
                forward = forward,
            ) ?: return false
        val marker = sorted[index]
        player.seekTo(marker.seconds.inWholeMilliseconds)
        onMarkerJump(marker, index, sorted.size)
        return true
    }

    /** Whether this key event is a key this handler acts on regardless of the D-Pad/media handling below */
    private fun isExtraKey(event: KeyEvent): Boolean =
        (isMarkerChannelKey(event) && markers().isNotEmpty()) ||
            (digitKeyValue(event) != null && !isZoomActive())

    private fun handleExtraKey(event: KeyEvent) {
        val digit = digitKeyValue(event)
        if (digit != null) {
            val duration = player.duration
            if (duration != C.TIME_UNSET && duration > 0) {
                val current = player.currentPosition
                val target = digitSeekTargetMs(digit, duration)
                player.seekTo(target)
                updateSkipIndicator(target - current)
            }
        } else {
            // Channel/Page keys only ever move between markers, never between playlist items
            jumpToMarker(forward = event.key == Key.ChannelDown || event.key == Key.PageDown)
        }
    }

    fun onKeyEvent(it: KeyEvent): Boolean {
        var result = true
        if (!controlsEnabled) {
            result = false
        } else if (onMenu != null && it.key == Key.Menu) {
            // Menu = the player quick-action drawer (same contract as long-press elsewhere); playback keeps going
            if (it.type == KeyEventType.KeyUp) {
                onMenu.invoke()
            }
        } else if (isExtraKey(it)) {
            if (it.type == KeyEventType.KeyUp) {
                handleExtraKey(it)
            }
        } else if (it.type == KeyEventType.KeyDown && !controllerViewState.controlsVisible) {
            if (nextWithUpDown && (it.key == Key.DirectionUp || it.key == Key.DirectionDown)) {
                val repeatCount = it.nativeKeyEvent.repeatCount
                if (keyDownKey == null) {
                    keyDownKey = it.key
                    holdActionTriggered = false
                } else if (keyDownKey == it.key && !holdActionTriggered && repeatCount >= 2) {
                    // Each repeat is roughly 250-300ms, so repeatCount==2 is ~500-600ms
                    holdActionTriggered = true
                    if (!controllerViewState.controlsVisible) {
                        if (it.key == Key.DirectionUp) {
                            player.seekToPreviousMediaItem()
                        } else if (it.key == Key.DirectionDown) {
                            player.seekToNextMediaItem()
                        }
                    }
                }
                result = true
            } else {
                result = false
            }
        } else if (it.type != KeyEventType.KeyUp) {
            result = false
        } else if (isDpad(it)) {
            if (!controllerViewState.controlsVisible) {
                if (skipWithLeftRight && it.key == Key.DirectionLeft) {
                    updateSkipIndicator(-player.seekBackIncrement)
                    player.seekBack()
                } else if (skipWithLeftRight && it.key == Key.DirectionRight) {
                    player.seekForward()
                    updateSkipIndicator(player.seekForwardIncrement)
                } else if (nextWithUpDown && (it.key == Key.DirectionUp || it.key == Key.DirectionDown)) {
                    val wasHeld = keyDownKey == it.key && holdActionTriggered
                    keyDownKey = null
                    holdActionTriggered = false
                    if (!wasHeld) {
                        // Only show player controls if it was a short press (not a hold)
                        controllerViewState.showControls()
                    }
                } else {
                    controllerViewState.showControls()
                }
            } else {
                // When controller is visible, its buttons will handle pulsing
            }
        } else if (isMedia(it)) {
            when (it.key) {
                Key.MediaPlay -> {
                    Util.handlePlayButtonAction(player)
                }

                Key.MediaPause -> {
                    Util.handlePauseButtonAction(player)
                    controllerViewState.showControls()
                }

                Key.MediaPlayPause -> {
                    val wasPlaying = player.isPlaying
                    Util.handlePlayPauseButtonAction(player)
                    if (wasPlaying) {
                        controllerViewState.showControls()
                    }
                }

                Key.MediaFastForward, Key.MediaSkipForward -> {
                    player.seekForward()
                    updateSkipIndicator(player.seekForwardIncrement)
                }

                Key.MediaRewind, Key.MediaSkipBackward -> {
                    player.seekBack()
                    updateSkipIndicator(-player.seekBackIncrement)
                }

                Key.MediaNext -> {
                    if (!(!isPlaylist && mediaKeysSkipMarkers && jumpToMarker(forward = true)) &&
                        player.isCommandAvailable(Player.COMMAND_SEEK_TO_NEXT)
                    ) {
                        player.seekToNext()
                    }
                }

                Key.MediaPrevious -> {
                    if (!(!isPlaylist && mediaKeysSkipMarkers && jumpToMarker(forward = false)) &&
                        player.isCommandAvailable(Player.COMMAND_SEEK_TO_PREVIOUS)
                    ) {
                        player.seekToPrevious()
                    }
                }

                else -> {
                    result = false
                }
            }
        } else if (it.key == Key.Enter && !controllerViewState.controlsVisible) {
            controllerViewState.showControls()
        } else if (it.key == Key.Back && controllerViewState.controlsVisible) {
            // TODO change this to a BackHandler?
            controllerViewState.hideControls()
            if (!isTvDevice) {
                // Allow to propagate up
                result = false
            }
        } else {
            controllerViewState.pulseControls()
            result = false
        }
        return result
    }
}

@OptIn(UnstableApi::class)
fun toggleSubtitles(
    player: Player,
    currentActiveSubtitleIndex: Int?,
    index: Int,
): Boolean {
    val subtitleTracks =
        player.currentTracks.groups.filter { it.type == C.TRACK_TYPE_TEXT && it.isSupported }
    if (index !in subtitleTracks.indices || (currentActiveSubtitleIndex != null && currentActiveSubtitleIndex == index)) {
        Timber.v("Deactivating subtitles")
        player.trackSelectionParameters =
            player.trackSelectionParameters
                .buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                .build()
        return false
    } else {
        Timber.v("Activating subtitle %s", subtitleTracks[index].mediaTrackGroup.id)
        player.trackSelectionParameters =
            player.trackSelectionParameters
                .buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                .setOverrideForType(
                    TrackSelectionOverride(
                        subtitleTracks[index].mediaTrackGroup,
                        0,
                    ),
                ).build()
        return true
    }
}

@OptIn(UnstableApi::class)
fun toggleAudio(
    player: Player,
    audioIndex: Int?,
    index: Int,
): Boolean {
    val audioTracks =
        player.currentTracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO && it.isSupported }
    if (index !in audioTracks.indices || (audioIndex != null && audioIndex == index)) {
        Timber.v("Deactivating audio")
        player.trackSelectionParameters =
            player.trackSelectionParameters
                .buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, true)
                .build()
        return false
    } else {
        Timber.v("Activating audio %s", audioTracks[index].mediaTrackGroup.id)
        player.trackSelectionParameters =
            player.trackSelectionParameters
                .buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, false)
                .setOverrideForType(
                    TrackSelectionOverride(
                        audioTracks[index].mediaTrackGroup,
                        0,
                    ),
                ).build()
        return true
    }
}

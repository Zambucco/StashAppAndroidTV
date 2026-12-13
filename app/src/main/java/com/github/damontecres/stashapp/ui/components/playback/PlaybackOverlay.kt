package com.github.damontecres.stashapp.ui.components.playback

import androidx.annotation.IntRange
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Format
import androidx.media3.common.util.UnstableApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.transformations
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.api.fragment.FullSceneData
import com.github.damontecres.stashapp.api.fragment.MarkerData
import com.github.damontecres.stashapp.data.DataType
import com.github.damontecres.stashapp.data.Scene
import com.github.damontecres.stashapp.playback.StreamDecision
import com.github.damontecres.stashapp.playback.TrackSupport
import com.github.damontecres.stashapp.playback.TrackSupportReason
import com.github.damontecres.stashapp.playback.TrackType
import com.github.damontecres.stashapp.playback.TranscodeDecision
import com.github.damontecres.stashapp.proto.StashPreferences
import com.github.damontecres.stashapp.proto.StreamChoice
import com.github.damontecres.stashapp.ui.AppColors
import com.github.damontecres.stashapp.ui.ComposeUiConfig
import com.github.damontecres.stashapp.ui.PreviewPhoneSpec
import com.github.damontecres.stashapp.ui.PreviewTheme
import com.github.damontecres.stashapp.ui.PreviewTvSpec
import com.github.damontecres.stashapp.ui.cards.RootCard
import com.github.damontecres.stashapp.ui.compat.isNotTvDevice
import com.github.damontecres.stashapp.ui.components.DialogItem
import com.github.damontecres.stashapp.ui.components.DialogPopup
import com.github.damontecres.stashapp.ui.components.StarRatingPrecision
import com.github.damontecres.stashapp.ui.dataTypePluralName
import com.github.damontecres.stashapp.ui.indexOfFirstOrNull
import com.github.damontecres.stashapp.ui.tryRequestFocus
import com.github.damontecres.stashapp.ui.util.CoilPreviewTransformation
import com.github.damontecres.stashapp.util.defaultCardHeight
import com.github.damontecres.stashapp.util.defaultCardWidth
import com.github.damontecres.stashapp.util.isNotNullOrBlank
import com.github.damontecres.stashapp.views.models.CardUiSettings
import com.github.damontecres.stashapp.util.SpriteData
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.Channel.Factory.CONFLATED
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.consumeAsFlow
import kotlinx.coroutines.flow.debounce
import timber.log.Timber
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.DurationUnit
import kotlin.time.toDuration

class ControllerViewState internal constructor(
    @IntRange(from = 0)
    private val hideMilliseconds: Int,
    val controlsEnabled: Boolean,
) {
    private val channel = Channel<Int>(CONFLATED)
    private var _controlsVisible by mutableStateOf(false)
    val controlsVisible get() = _controlsVisible

    fun showControls(milliseconds: Int = hideMilliseconds) {
        if (controlsEnabled) {
            _controlsVisible = true
        }
        pulseControls(milliseconds)
    }

    fun hideControls() {
        _controlsVisible = false
    }

    fun toggleControls() {
        if (_controlsVisible) hideControls() else showControls()
    }

    fun pulseControls(milliseconds: Int = hideMilliseconds) {
//        Log.i("PlaybackPageContent", "pulseControls=$milliseconds")
        channel.trySend(milliseconds)
    }

    @OptIn(FlowPreview::class)
    suspend fun observe() {
        channel
            .consumeAsFlow()
            .debounce { it.toLong() }
            .collect {
//                Log.i("PlaybackPageContent", "collect")
                _controlsVisible = false
            }
    }
}

@Composable
fun PlaybackOverlay(
    uiConfig: ComposeUiConfig,
    scene: Scene,
    tracks: List<TrackSupport>,
    captions: List<TrackSupport>,
    markers: List<BasicMarker>,
    streamDecision: StreamDecision?,
    oCounter: Int,
    playerControls: PlayerControls,
    controllerViewState: ControllerViewState,
    showPlay: Boolean,
    previousEnabled: Boolean,
    nextEnabled: Boolean,
    seekEnabled: Boolean,
    seekPreviewEnabled: Boolean,
    onPlaybackActionClick: (PlaybackAction) -> Unit,
    onSeekBarChange: (Float) -> Unit,
    showDebugInfo: Boolean,
    moreButtonOptions: MoreButtonOptions,
    subtitleIndex: Int?,
    audioIndex: Int?,
    audioOptions: List<String>,
    playbackSpeed: Float,
    scale: ContentScale,
    playlistInfo: PlaylistInfo?,
    videoDecoder: String?,
    audioDecoder: String?,
    spriteData: List<SpriteData>,
    modifier: Modifier = Modifier,
    seekPreviewPlaceholder: Painter? = null,
    seekBarInteractionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    heatmapUrl: String? = null,
    loopRange: Pair<Float, Float>? = null,
    onShowQuickSettings: () -> Unit = {},
    /** Null disables the marker card long-press "Loop this marker" dialog */
    onLoopMarker: ((BasicMarker) -> Unit)? = null,
) {
    var seekProgress by remember { mutableFloatStateOf(-1f) }
    val seekBarFocused by seekBarInteractionSource.collectIsFocusedAsState()
    var seekBarDragging by remember { mutableStateOf(false) }
    // Marker the seek bar last snapped to while scrubbing, shown above the seek preview
    var snappedMarker by remember { mutableStateOf<BasicMarker?>(null) }

    val imageLoader = SingletonImageLoader.get(LocalPlatformContext.current)

    if (showDebugInfo) {
        LaunchedEffect(Unit) {
            while (true) {
                val nativeSize = android.os.Debug.getNativeHeapSize()
                val nativeFree = android.os.Debug.getNativeHeapFreeSize()
                val nativeAllocated = android.os.Debug.getNativeHeapAllocatedSize()
                val runtime = Runtime.getRuntime()
                val freeSize = runtime.freeMemory()
                val totalSize = runtime.totalMemory()
                val usedSize = totalSize - freeSize

                val msg =
                    "Native heap: ${nativeAllocated / 1024}k/${nativeSize / 1024}k, nativeFree=${nativeFree / 1024}k " +
                        "JVM: ${usedSize / 1024}k/${totalSize / 1024}k"
                Timber.d(msg)
                delay(1500L)
            }
        }
    }

    Box(
        modifier,
    ) {
        if (showDebugInfo && streamDecision != null) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier =
                    Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp),
            ) {
                PlaybackDebugInfo(
                    scene = scene,
                    streamDecision = streamDecision,
                    playlistInfo = playlistInfo,
                    modifier =
                        Modifier
                            .background(AppColors.TransparentBlack50)
                            // TODO the width isn't be used correctly
                            .width(248.dp),
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PlaybackTrackInfo(
                        trackSupport = tracks,
                        modifier =
                            Modifier
                                .background(AppColors.TransparentBlack50),
                    )
                    Column(
                        verticalArrangement = Arrangement.spacedBy(0.dp),
                        modifier =
                            Modifier
                                .background(AppColors.TransparentBlack50),
                    ) {
                        if (videoDecoder.isNotNullOrBlank()) {
                            Text(
                                text = "Video decoder: $videoDecoder",
                                color = MaterialTheme.colorScheme.onBackground,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(4.dp),
                            )
                        }
                        if (audioDecoder.isNotNullOrBlank()) {
                            Text(
                                text = "Audio decoder: $audioDecoder",
                                color = MaterialTheme.colorScheme.onBackground,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(4.dp),
                            )
                        }
                    }
                }
            }
        }
        var showControls by remember { mutableStateOf(true) }
        AnimatedContent(
            targetState = showControls,
            transitionSpec = {
                if (targetState) {
                    // Moving up to show controls
                    (slideInVertically { -it / 2 } + fadeIn()).togetherWith(slideOutVertically { it / 2 } + fadeOut())
                } else {
                    // Moving down to show markers
                    (slideInVertically { it / 2 } + fadeIn()).togetherWith(slideOutVertically { -it / 2 } + fadeOut())
                }
            },
            modifier =
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.35f to Color(0x88000000),
                            1f to Color(0xD9000000),
                        ),
                    ).padding(top = 24.dp),
        ) { targetState ->
            if (targetState) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (uiConfig.showTitleDuringPlayback) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier =
                                Modifier
                                    .padding(start = 8.dp)
                                    .fillMaxWidth(.7f),
                        ) {
                            if (scene.title.isNotNullOrBlank()) {
                                Text(
                                    text = scene.title,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    fontSize = 24.sp,
                                    style = MaterialTheme.typography.titleLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            val detailsLine =
                                listOfNotNull(
                                    scene.subtitle?.takeIf { it.isNotBlank() },
                                    scene.studioName?.takeIf { it.isNotBlank() },
                                    scene.resolution,
                                ).joinToString("  •  ")
                            if (detailsLine.isNotBlank()) {
                                Text(
                                    text = detailsLine,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    fontSize = 16.sp,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            val performersLine =
                                scene.performerNames
                                    .filter { it.isNotBlank() }
                                    .joinToString(", ")
                            if (performersLine.isNotBlank()) {
                                Text(
                                    text = performersLine,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    fontSize = 16.sp,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    PlaybackControls(
                        modifier = Modifier.fillMaxWidth(),
                        scene = scene,
                        captions = captions,
                        oCounter = oCounter,
                        playerControls = playerControls,
                        onPlaybackActionClick = onPlaybackActionClick,
                        controllerViewState = controllerViewState,
                        showDebugInfo = showDebugInfo,
                        onSeekProgress = {
                            seekProgress = it
                            onSeekBarChange(it)
                        },
                        showPlay = showPlay,
                        previousEnabled = previousEnabled,
                        nextEnabled = nextEnabled,
                        seekEnabled = seekEnabled,
                        seekBarInteractionSource = seekBarInteractionSource,
                        moreButtonOptions = moreButtonOptions,
                        subtitleIndex = subtitleIndex,
                        audioIndex = audioIndex,
                        audioOptions = audioOptions,
                        playbackSpeed = playbackSpeed,
                        scale = scale,
                        seekBarIntervals = uiConfig.preferences.playbackPreferences.seekBarSteps,
                        sfwMode = uiConfig.hideAdultContent,
                        markers = markers,
                        heatmapUrl = heatmapUrl,
                        onSnapMarker = { snappedMarker = it },
                        loopRange = loopRange,
                        onShowQuickSettings = onShowQuickSettings,
                    )
                    if (markers.isNotEmpty()) {
                        Text(
                            modifier =
                                Modifier
                                    .padding(start = 8.dp)
                                    .onFocusChanged {
                                        if (it.isFocused) showControls = false
                                    }.focusable()
                                    .clickable { showControls = false },
                            text = dataTypePluralName(DataType.MARKER),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }
            } else {
                val focusRequester = remember { FocusRequester() }
                LaunchedEffect(Unit) { focusRequester.tryRequestFocus() }
                Column(
                    modifier =
                        Modifier
                            .padding(start = 8.dp)
                            .fillMaxWidth(),
                ) {
                    Text(
                        modifier =
                            Modifier
                                .onFocusChanged {
                                    if (it.isFocused) showControls = true
                                }.focusable()
                                .clickable { showControls = true },
                        text = dataTypePluralName(DataType.MARKER),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )

                    SceneMarkerBar(
                        modifier =
                            Modifier
                                .focusRequester(focusRequester)
                                .fillMaxWidth(),
                        markers = markers,
                        player = playerControls,
                        controllerViewState = controllerViewState,
                        uiConfig = uiConfig,
                        onCardFocus = {},
                        onLoopMarker = onLoopMarker,
                    )
                }
            }
        }

        if (isNotTvDevice) {
            // Playback will be paused while dragging, but want to resume if it was playing
            var wasPlaying by remember { mutableStateOf(true) }
            LaunchedEffect(seekBarInteractionSource) {
                seekBarInteractionSource.interactions.collect {
                    when (it) {
                        is DragInteraction.Start -> {
                            seekBarDragging = true
                            controllerViewState.pulseControls(Int.MAX_VALUE)
                            wasPlaying = playerControls.isPlaying
                            playerControls.pause()
                        }

                        is DragInteraction.Stop,
                        is DragInteraction.Cancel,
                        -> {
                            seekBarDragging = false
                            controllerViewState.pulseControls()
                            if (wasPlaying) playerControls.play()
                        }
                    }
                }
            }
        }
        AnimatedVisibility(seekPreviewEnabled && seekProgress >= 0 && (seekBarFocused || seekBarDragging)) {
            LaunchedEffect(Unit) {
                seekProgress = playerControls.currentPosition.toFloat() / playerControls.duration
            }
            val density = LocalDensity.current
            val markerTitle = snappedMarker?.title?.takeIf { seekBarFocused }
            val heightPx =
                remember(density, spriteData, markers, markerTitle != null) {
                    val yOffsetDp =
                        160.dp +
                            (if (spriteData.isNotEmpty()) (160.dp) else 24.dp) +
                            (if (markers.isEmpty()) (-24).dp else 0.dp) +
                            (if (markerTitle != null) 28.dp else 0.dp)
                    with(density) { yOffsetDp.toPx().toInt() }
                }

            SeekPreviewImage(
                modifier =
                    Modifier
                        .align(Alignment.TopStart)
                        .offsetByPercent(
                            xPercentage = seekProgress.coerceIn(0f, 1f),
                            yOffset = heightPx,
//                                yPercentage = 1 - controlHeight,
                        ),
                imageLoader = imageLoader,
                duration = playerControls.duration,
                seekProgress = seekProgress,
                spriteData = spriteData,
                placeHolder = seekPreviewPlaceholder,
                markerTitle = markerTitle,
            )
        }
    }
}

fun Modifier.offsetByPercent(
    xPercentage: Float,
    yOffset: Int,
) = this.then(
    Modifier.layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        layout(placeable.width, placeable.height) {
            placeable.placeRelative(
                x =
                    ((constraints.maxWidth * xPercentage).toInt() - placeable.width / 2)
                        .coerceIn(0, constraints.maxWidth - placeable.width),
                y = constraints.maxHeight - yOffset, // (constraints.maxHeight * yPercentage).toInt() - (placeable.height / 1.33f).toInt(),
            )
        }
    },
)

@Composable
fun SeekPreviewImage(
    imageLoader: ImageLoader,
    duration: Long,
    seekProgress: Float,
    spriteData: List<SpriteData>,
    modifier: Modifier = Modifier,
    placeHolder: Painter? = null,
    markerTitle: String? = null,
) {
    val context = LocalContext.current

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (markerTitle != null) {
            Text(
                text = markerTitle,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier =
                    Modifier
                        .background(AppColors.TransparentBlack50)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }
        if (spriteData.isNotEmpty()) {
            val position = (duration * seekProgress.toDouble()).milliseconds
            spriteData.firstOrNull { position >= it.start && position < it.end }?.let { s ->
                val height = 160.dp
                val width = height * (s.w.toFloat() / s.h)
                val heightPx = with(LocalDensity.current) { height.toPx().toInt() }
                val widthPx = with(LocalDensity.current) { width.toPx().toInt() }

                AsyncImage(
                    modifier =
                        Modifier
                            .width(width)
                            .height(height)
                            .background(Color.Black)
                            .border(1.5.dp, color = MaterialTheme.colorScheme.primary),
                    model =
                        ImageRequest
                            .Builder(context)
                            .data(s.url)
                            .memoryCachePolicy(CachePolicy.ENABLED)
                            .transformations(
                                CoilPreviewTransformation(
                                    s,
                                    widthPx,
                                    heightPx,
                                ),
                            ).build(),
                    contentScale = ContentScale.None,
                    imageLoader = imageLoader,
                    contentDescription = null,
                    placeholder = placeHolder,
                )
            }
        }
        Text(
            text = (seekProgress * duration / 1000).toLong().seconds.toString(),
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

@Composable
fun SceneMarkerBar(
    uiConfig: ComposeUiConfig,
    markers: List<BasicMarker>,
    player: PlayerControls,
    controllerViewState: ControllerViewState,
    onCardFocus: () -> Unit,
    modifier: Modifier = Modifier,
    onLoopMarker: ((BasicMarker) -> Unit)? = null,
) {
    if (markers.isNotEmpty()) {
        // Marker whose long-press "Loop this marker" dialog is open
        var loopDialogMarker by remember { mutableStateOf<BasicMarker?>(null) }
        val focusRequesters =
            remember(markers.size) {
                List(markers.size) { FocusRequester() }
            }
        val firstFocus =
            remember {
                val pos = player.currentPosition.milliseconds
                val nextMarkerIndex =
                    markers.indexOfFirstOrNull { it.seconds >= pos }
                        ?: markers.lastIndex
                if (nextMarkerIndex in focusRequesters.indices) {
                    focusRequesters[nextMarkerIndex]
                } else {
                    focusRequesters.first()
                }
            }
        LazyRow(
            modifier =
                modifier
                    .focusRestorer(firstFocus),
            contentPadding = PaddingValues(8.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            itemsIndexed(markers, key = { _, item -> item.id }) { index, item ->
                BasicMarkerCard(
                    marker = item,
                    onClick = {
                        player.seekTo(item.seconds.inWholeMilliseconds)
                        controllerViewState.hideControls()
                    },
                    uiConfig = uiConfig,
                    onLongClick =
                        onLoopMarker?.let {
                            {
                                // Keep the controls (and this card) on screen while the dialog is open
                                controllerViewState.pulseControls(Int.MAX_VALUE)
                                loopDialogMarker = item
                            }
                        },
                    modifier =
                        Modifier
                            .focusRequester(focusRequesters[index])
                            .onFocusChanged {
//                                    Log.i(TAG, "Marker ${item.id} focused: ${it.isFocused}")
                                if (it.isFocused) {
                                    controllerViewState.pulseControls(Int.MAX_VALUE)
                                    onCardFocus.invoke()
                                } else {
                                    controllerViewState.pulseControls()
                                }
                            },
                )
            }
        }
        val dialogMarker = loopDialogMarker
        if (dialogMarker != null && onLoopMarker != null) {
            // A separate dialog window: Back closes it and focus stays on the same marker card (R1).
            // "Loop this marker" is the first, non-destructive item and gets the default focus.
            DialogPopup(
                showDialog = true,
                title = dialogMarker.title,
                dialogItems =
                    listOf(
                        DialogItem(stringResource(R.string.loop_this_marker)) {
                            onLoopMarker(dialogMarker)
                            controllerViewState.hideControls()
                        },
                        DialogItem(stringResource(R.string.stashapp_actions_cancel)) {},
                    ),
                onDismissRequest = {
                    loopDialogMarker = null
                    // The card keeps focus, so keep the controls visible like a focused card does
                    if (controllerViewState.controlsVisible) controllerViewState.pulseControls(Int.MAX_VALUE)
                },
            )
        }
    }
}

data class BasicMarker(
    val id: String,
    val title: String,
    val seconds: Duration,
    val imageUrl: String,
    val videoUrl: String?,
    /** Optional end of the marker range (Stash `end_seconds`), null for point markers */
    val endSeconds: Duration? = null,
    /** Primary tag id, used for a stable per-tag seek bar colour */
    val primaryTagId: String = "",
) {
    constructor(marker: MarkerData) : this(
        id = marker.id,
        title =
            marker.title.ifBlank {
                marker.primary_tag.slimTagData.name
            } + " - ${marker.seconds.toInt().toDuration(DurationUnit.SECONDS)}",
        seconds = marker.seconds.seconds,
        imageUrl = marker.screenshot,
        videoUrl = marker.stream,
        endSeconds = marker.end_seconds?.seconds,
        primaryTagId = marker.primary_tag.slimTagData.id,
    )
    constructor(marker: FullSceneData.Scene_marker) : this(
        id = marker.id,
        title =
            marker.title.ifBlank {
                marker.primary_tag.tagData.name
            } + " - ${marker.seconds.toInt().toDuration(DurationUnit.SECONDS)}",
        seconds = marker.seconds.seconds,
        imageUrl = marker.screenshot,
        videoUrl = marker.stream,
        endSeconds = marker.end_seconds?.seconds,
        primaryTagId = marker.primary_tag.tagData.id,
    )
}

@Composable
fun BasicMarkerCard(
    marker: BasicMarker,
    onClick: () -> Unit,
    uiConfig: ComposeUiConfig,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
) {
    RootCard(
        item = marker,
        modifier =
            modifier
                .padding(0.dp)
                .width(DataType.MARKER.defaultCardWidth.dp / 2),
        onClick = onClick,
        longClicker = { _, _ -> onLongClick?.invoke() },
        getFilterAndPosition = null,
        // Keep Menu free for the player (PlaybackKeyHandler); marker cards have no actions anyway
        menuKeyOpensActions = false,
        uiConfig = uiConfig,
        imageWidth = DataType.MARKER.defaultCardWidth.dp / 2,
        imageHeight = DataType.MARKER.defaultCardHeight.dp / 2,
        imageUrl = marker.imageUrl,
        defaultImageDrawableRes = R.drawable.default_scene,
        videoUrl = null,
        title = AnnotatedString(marker.title),
        subtitle = {},
        description = {},
        imageOverlay = {},
    )
}

@UnstableApi
@PreviewTvSpec
@PreviewPhoneSpec
@Composable
private fun PlaybackOverlayPreview() {
    PreviewTheme {
        val controllerViewState = ControllerViewState(3000, true)
        controllerViewState.showControls(Int.MAX_VALUE)
        PlaybackOverlay(
            uiConfig =
                ComposeUiConfig(
                    preferences = StashPreferences.getDefaultInstance(),
                    ratingAsStars = true,
                    starPrecision = StarRatingPrecision.FULL,
                    showStudioAsText = true,
                    debugTextEnabled = true,
                    showTitleDuringPlayback = true,
                    readOnlyModeEnabled = false,
                    showCardProgress = true,
                    playSoundOnFocus = true,
                    sfwMode = false,
                    cardSettings =
                        CardUiSettings(
                            maxSearchResults = 25,
                            playVideoPreviews = true,
                            videoPreviewAudio = false,
                            columns = 5,
                            showRatings = true,
                            imageCrop = true,
                            videoDelay = 3000,
                        ),
                ),
            scene =
                Scene(
                    id = "id",
                    title = "The scene title",
                    subtitle = "2025-01-01",
                    streamUrl = "",
                    screenshotUrl = "",
                    streams = mapOf(),
                    spriteUrl = "",
                    vttUrl = "",
                    duration = 600.2,
                    resumeTime = 0.0,
                    videoCodec = "h264",
                    videoWidth = 1920,
                    videoHeight = 1080,
                    audioCodec = "aac",
                    format = "mkv",
                    oCounter = 1,
                    captionUrl = "",
                    captions = listOf(),
                ),
            captions = listOf(),
            markers =
                List(1) {
                    BasicMarker(
                        id = "123",
                        title = "Title - 3m2s",
                        seconds = 182.seconds,
                        imageUrl = "",
                        videoUrl = null,
                    )
                },
            streamDecision =
                StreamDecision(
                    sceneId = "id",
                    transcodeDecision = TranscodeDecision.DirectPlay,
                    videoSupported = true,
                    audioSupported = true,
                    containerSupported = true,
                    streamChoice = StreamChoice.HLS,
                ),
            oCounter = 1,
            playerControls = FakePlayerControls,
            controllerViewState = controllerViewState,
            onPlaybackActionClick = {},
            onSeekBarChange = {},
            showDebugInfo = true,
            showPlay = true,
            previousEnabled = true,
            seekPreviewEnabled = true,
            nextEnabled = true,
            seekEnabled = true,
            moreButtonOptions = MoreButtonOptions(mapOf()),
            subtitleIndex = 1,
            modifier =
                Modifier
                    .fillMaxSize(),
            audioIndex = null,
            audioOptions = listOf(),
            playbackSpeed = 1.0f,
            scale = ContentScale.Fit,
            playlistInfo = PlaylistInfo(3, 45, 20),
            tracks =
                listOf(
                    TrackSupport(
                        "ID1",
                        type = TrackType.VIDEO,
                        supported = TrackSupportReason.HANDLED,
                        selected = true,
                        labels = listOf("Label1", "Label2"),
                        codecs = "h264",
                        format = Format.Builder().build(),
                    ),
                    TrackSupport(
                        "ID1",
                        type = TrackType.VIDEO,
                        supported = TrackSupportReason.HANDLED,
                        selected = false,
                        labels = listOf("Label1", "Label2"),
                        codecs = "h264",
                        format = Format.Builder().build(),
                    ),
                ),
            spriteData = emptyList(),
            videoDecoder = "OMX.video.decoder",
            audioDecoder = "OMX.audio.decoder",
        )
    }
}

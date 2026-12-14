@file:kotlin.OptIn(ExperimentalMaterial3Api::class)

package com.github.damontecres.stashapp.ui.components.playback

import android.util.Log
import android.view.Gravity
import androidx.annotation.DrawableRes
import androidx.annotation.OptIn
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.media3.common.util.UnstableApi
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.data.Scene
import com.github.damontecres.stashapp.playback.TrackSupport
import com.github.damontecres.stashapp.ui.AppColors
import com.github.damontecres.stashapp.ui.ComposeUiConfig
import com.github.damontecres.stashapp.ui.FontAwesome
import com.github.damontecres.stashapp.ui.PreviewTheme
import com.github.damontecres.stashapp.ui.compat.Button
import com.github.damontecres.stashapp.ui.compat.FilterChipButton
import com.github.damontecres.stashapp.ui.compat.ListItem
import com.github.damontecres.stashapp.ui.compat.isTvDevice
import com.github.damontecres.stashapp.ui.components.DialogItem
import com.github.damontecres.stashapp.ui.components.DialogPopup
import com.github.damontecres.stashapp.ui.components.PlaybackOCountButton
import com.github.damontecres.stashapp.ui.components.Rating100
import com.github.damontecres.stashapp.ui.theme.LocalAppDesignTokens
import com.github.damontecres.stashapp.ui.theme.SafeArea
import com.github.damontecres.stashapp.ui.theme.TABULAR_NUMS
import com.github.damontecres.stashapp.ui.tryRequestFocus
import com.github.damontecres.stashapp.util.StashCoroutineExceptionHandler
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

sealed interface PlaybackAction {
    data object OCount : PlaybackAction

    data object ToggleNeedsUpscaling : PlaybackAction

    data object ShowDebug : PlaybackAction

    data object CreateMarker : PlaybackAction

    data object ShowPlaylist : PlaybackAction

    data object ShowVideoFilterDialog : PlaybackAction

    data object ShowSceneDetails : PlaybackAction

    /** Suggest a different title for the current scene (stored locally, see TitleSuggestion) */
    data object SuggestTitle : PlaybackAction

    data object DeleteScene : PlaybackAction

    data object ToggleFavourite : PlaybackAction

    data object GenerateSubtitles : PlaybackAction

    data object ZoomVideo : PlaybackAction

    data class ToggleCaptions(
        val index: Int,
    ) : PlaybackAction

    data class ToggleAudio(
        val index: Int,
    ) : PlaybackAction

    data class PlaybackSpeed(
        val value: Float,
    ) : PlaybackAction

    data class Scale(
        val scale: ContentScale,
    ) : PlaybackAction

    /** Save a new rating from the quick-action drawer (G10) */
    data class SetRating(
        val rating100: Int,
    ) : PlaybackAction

    /** A-B loop (G12): set the loop start to the current position */
    data object LoopSetA : PlaybackAction

    /** A-B loop (G12): set the loop end to the current position */
    data object LoopSetB : PlaybackAction

    data object LoopOff : PlaybackAction

    /** Loop a scene marker's range (G12) */
    data class LoopMarker(
        val marker: BasicMarker,
    ) : PlaybackAction

    /** Switch the stream mid-playback (G14); null label = direct play */
    data class SwitchStream(
        val label: String?,
    ) : PlaybackAction
}

/** State for the player quick-action drawer rows added in Phase 2 (rating, loop, quality / source) */
data class QuickActionDrawerState(
    /** Null hides the rating row (read-only mode, marker playlists) */
    val rating100: Int?,
    val loopLabel: String?,
    val loopStartSet: Boolean,
    val loopEndSet: Boolean,
    /** `sceneStreams` labels besides Direct; the row is hidden when empty */
    val streamLabels: List<String>,
    /** Currently playing stream label, null = Direct */
    val currentStreamLabel: String?,
)

@OptIn(UnstableApi::class)
@Composable
fun PlaybackControls(
    sfwMode: Boolean,
    scene: Scene,
    captions: List<TrackSupport>,
    oCounter: Int,
    playerControls: PlayerControls,
    controllerViewState: ControllerViewState,
    onPlaybackActionClick: (PlaybackAction) -> Unit,
    showDebugInfo: Boolean,
    onSeekProgress: (Float) -> Unit,
    showPlay: Boolean,
    previousEnabled: Boolean,
    nextEnabled: Boolean,
    seekEnabled: Boolean,
    moreButtonOptions: MoreButtonOptions,
    subtitleIndex: Int?,
    audioIndex: Int?,
    audioOptions: List<String>,
    playbackSpeed: Float,
    scale: ContentScale,
    seekBarIntervals: Int,
    modifier: Modifier = Modifier,
    initialFocusRequester: FocusRequester = remember { FocusRequester() },
    seekBarInteractionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    markers: List<BasicMarker> = emptyList(),
    heatmapUrl: String? = null,
    onSnapMarker: (BasicMarker?) -> Unit = {},
    loopRange: Pair<Float, Float>? = null,
    onShowQuickSettings: () -> Unit = {},
) {
    val scope = rememberCoroutineScope()

    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val onControllerInteraction = {
        scope.launch(StashCoroutineExceptionHandler()) {
            bringIntoViewRequester.bringIntoView()
        }
        controllerViewState.pulseControls()
    }
    val onControllerInteractionForDialog = {
        scope.launch(StashCoroutineExceptionHandler()) {
            bringIntoViewRequester.bringIntoView()
        }
        controllerViewState.pulseControls(Int.MAX_VALUE)
    }
    LaunchedEffect(controllerViewState.controlsVisible) {
        if (controllerViewState.controlsVisible) {
            initialFocusRequester.tryRequestFocus()
        }
    }
    Column(
        modifier = modifier.bringIntoViewRequester(bringIntoViewRequester),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        SeekBar(
            scene = scene,
            player = playerControls,
            controllerViewState = controllerViewState,
            onSeekProgress = onSeekProgress,
            interactionSource = seekBarInteractionSource,
            isEnabled = seekEnabled,
            intervals = seekBarIntervals,
            markers = markers,
            heatmapUrl = heatmapUrl,
            onSnapMarker = onSnapMarker,
            loopRange = loopRange,
            modifier =
                Modifier
                    .padding(vertical = 4.dp)
                    .fillMaxWidth(.95f),
        )
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier =
                Modifier
                    .padding(horizontal = 8.dp)
                    .fillMaxWidth(),
        ) {
            LeftPlaybackButtons(
                onControllerInteraction = onControllerInteraction,
                onControllerInteractionForDialog = onControllerInteractionForDialog,
                onPlaybackActionClick = onPlaybackActionClick,
                showDebugInfo = showDebugInfo,
                oCount = oCounter,
                moreButtonOptions = moreButtonOptions,
                sfwMode = sfwMode,
                modifier = Modifier,
            )
            PlaybackButtons(
                player = playerControls,
                initialFocusRequester = initialFocusRequester,
                onControllerInteraction = onControllerInteraction,
                showPlay = showPlay,
                previousEnabled = previousEnabled,
                nextEnabled = nextEnabled,
                modifier = Modifier,
            )
            RightPlaybackButtons(
                modifier = Modifier,
                captions = captions,
                onControllerInteraction = onControllerInteraction,
                onControllerInteractionForDialog = onControllerInteractionForDialog,
                onPlaybackActionClick = onPlaybackActionClick,
                subtitleIndex = subtitleIndex,
                onShowQuickSettings = onShowQuickSettings,
                audioOptions = audioOptions,
                audioIndex = audioIndex,
                playbackSpeed = playbackSpeed,
                scale = scale,
            )
        }
    }
}

@OptIn(UnstableApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SeekBar(
    scene: Scene,
    player: PlayerControls,
    isEnabled: Boolean,
    intervals: Int,
    controllerViewState: ControllerViewState,
    onSeekProgress: (Float) -> Unit,
    modifier: Modifier = Modifier,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    markers: List<BasicMarker> = emptyList(),
    heatmapUrl: String? = null,
    onSnapMarker: (BasicMarker?) -> Unit = {},
    loopRange: Pair<Float, Float>? = null,
) {
    var bufferedProgress by remember(player) { mutableFloatStateOf(player.bufferedPosition.toFloat() / player.duration) }
    var position by remember(player) { mutableLongStateOf(player.currentPosition) }
    var progress by remember(player) { mutableFloatStateOf(player.currentPosition.toFloat() / player.duration) }
    LaunchedEffect(player) {
        while (isActive) {
            bufferedProgress = player.bufferedPosition.toFloat() / player.duration
            position = player.currentPosition
            progress = player.currentPosition.toFloat() / player.duration
            delay(250L)
        }
    }
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val aspectRatio =
            if (scene.videoWidth != null && scene.videoHeight != null) scene.videoWidth.toFloat() / scene.videoHeight else 16f / 9
        if (isTvDevice) {
            SeekBarImpl(
                progress = progress,
                bufferedProgress = bufferedProgress,
                duration = player.duration,
                onSeek = {
                    onSeekProgress(it)
                },
                controllerViewState = controllerViewState,
                intervals = intervals,
                aspectRatio = aspectRatio,
                previewImageUrl = scene.spriteUrl,
                modifier = Modifier.fillMaxWidth(),
                interactionSource = interactionSource,
                markers = markers,
                heatmapUrl = heatmapUrl,
                onSnapMarker = onSnapMarker,
                loopRange = loopRange,
            )
        } else {
            val sliderState = rememberSliderState(progress)
            Slider(
                state = sliderState,
                onValueChange = {
                    sliderState.value = it
                    onSeekProgress(it)
                },
                onValueChangeFinished = { onSeekProgress(sliderState.value) },
                interactionSource = interactionSource,
                thumb = {
                    SliderDefaults.Thumb(
                        thumbSize = DpSize(4.dp, 24.dp),
                        interactionSource = interactionSource,
                        modifier = Modifier,
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = (position / 1000).seconds.toString(),
                color = Color.White,
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = TABULAR_NUMS),
                modifier =
                    Modifier
                        .padding(8.dp),
            )
            Text(
                text = "-" + ((player.duration - position) / 1000).seconds.toString(),
                color = Color.White,
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = TABULAR_NUMS),
                modifier =
                    Modifier
                        .padding(8.dp),
            )
        }
    }
}

private val buttonSpacing = 4.dp

@Composable
fun LeftPlaybackButtons(
    sfwMode: Boolean,
    onControllerInteraction: () -> Unit,
    onPlaybackActionClick: (PlaybackAction) -> Unit,
    showDebugInfo: Boolean,
    oCount: Int,
    moreButtonOptions: MoreButtonOptions,
    modifier: Modifier = Modifier,
    onControllerInteractionForDialog: () -> Unit = onControllerInteraction,
) {
    var showMoreOptions by remember { mutableStateOf(false) }
    Row(
        modifier = modifier.focusGroup(),
        horizontalArrangement = Arrangement.spacedBy(buttonSpacing),
    ) {
        // More options
        PlaybackButton(
            iconRes = R.drawable.baseline_more_vert_96,
            onClick = {
                // Keep the controls (and this menu) visible until the menu is closed
                onControllerInteractionForDialog.invoke()
                showMoreOptions = true
            },
            enabled = true,
            onControllerInteraction = onControllerInteraction,
        )
        // OCount
        Row(
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PlaybackOCountButton(
                sfwMode = sfwMode,
                onClick = {
                    onControllerInteraction.invoke()
                    onPlaybackActionClick.invoke(PlaybackAction.OCount)
                },
                enabled = true,
                onControllerInteraction = onControllerInteraction,
            )
            Text(
                text = oCount.toString(),
                color = MaterialTheme.colorScheme.onBackground,
                fontSize = 16.sp,
            )
        }
    }
    if (showMoreOptions) {
        // TODO options need context about what to display
        val options =
            buildList {
                addAll(moreButtonOptions.options.keys)
                add(if (showDebugInfo) "Hide transcode info" else "Show transcode info")
            }
        BottomDialog(
            choices = options,
            onDismissRequest = {
                onControllerInteraction.invoke()
                showMoreOptions = false
            },
            onSelectChoice = { index, choice ->
                val action = moreButtonOptions.options[choice] ?: PlaybackAction.ShowDebug
                onPlaybackActionClick.invoke(action)
            },
            gravity = Gravity.START,
            // "Delete scene" stays at the top, but is never the default focus target
            initialFocusIndex = moreButtonOptions.defaultFocusIndex(options),
        )
    }
}

private val speedOptions = listOf(".25", ".5", ".75", "1.0", "1.25", "1.5", "2.0")

@Composable
fun RightPlaybackButtons(
    captions: List<TrackSupport>,
    onControllerInteraction: () -> Unit,
    onControllerInteractionForDialog: () -> Unit,
    onPlaybackActionClick: (PlaybackAction) -> Unit,
    subtitleIndex: Int?,
    audioOptions: List<String>,
    audioIndex: Int?,
    playbackSpeed: Float,
    scale: ContentScale,
    modifier: Modifier = Modifier,
    onShowQuickSettings: () -> Unit = {},
) {
    var showCaptionDialog by remember { mutableStateOf(false) }
    var showGenerateSubtitlesDialog by remember { mutableStateOf(false) }
    Row(
        modifier = modifier.focusGroup(),
        horizontalArrangement = Arrangement.spacedBy(buttonSpacing),
    ) {
        // Captions: pick a track, or offer to create subtitles when none exist
        PlaybackButton(
            enabled = true,
            iconRes = R.drawable.captions_svgrepo_com,
            onClick = {
                onControllerInteractionForDialog.invoke()
                if (captions.isNotEmpty()) {
                    showCaptionDialog = true
                } else {
                    showGenerateSubtitlesDialog = true
                }
            },
            onControllerInteraction = onControllerInteraction,
        )
        // Unified Playback Quick Settings Drawer, hosted by PlaybackPageContent so Menu can open it too
        PlaybackButton(
            iconRes = R.drawable.vector_settings,
            onClick = {
                onControllerInteractionForDialog.invoke()
                onShowQuickSettings.invoke()
            },
            enabled = true,
            onControllerInteraction = onControllerInteraction,
        )
    }
    if (showCaptionDialog) {
        val context = LocalContext.current
        val options = captions.map { it.displayString(context) }
        Log.v(TAG, "subtitleIndex=$subtitleIndex, options=$options")
        BottomDialog(
            choices = options,
            currentChoice = subtitleIndex,
            onDismissRequest = {
                onControllerInteraction.invoke()
                showCaptionDialog = false
            },
            onSelectChoice = { index, _ ->
                onPlaybackActionClick.invoke(PlaybackAction.ToggleCaptions(index))
            },
            gravity = Gravity.END,
        )
    }
    if (showGenerateSubtitlesDialog) {
        val context = LocalContext.current
        val dismiss = {
            onControllerInteraction.invoke()
            showGenerateSubtitlesDialog = false
        }
        DialogPopup(
            showDialog = true,
            title = context.getString(R.string.create_subtitles_prompt),
            dialogItems =
                listOf(
                    DialogItem(context.getString(R.string.create_subtitles_confirm)) {
                        onPlaybackActionClick.invoke(PlaybackAction.GenerateSubtitles)
                    },
                    DialogItem(context.getString(R.string.stashapp_actions_cancel)) {},
                ),
            onDismissRequest = dismiss,
            waitToLoad = false,
        )
    }
}

@Composable
private fun DrawerSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = LocalAppDesignTokens.current.accent,
    )
}

/**
 * Player quick-action drawer, opened from the gear button or the Menu key. It is a separate dialog window, so
 * closing it hands focus back to whatever was focused in the player (a control, or nothing if they were hidden).
 */
@Composable
fun PlaybackQuickSettingsDrawer(
    uiConfig: ComposeUiConfig,
    drawerState: QuickActionDrawerState,
    captions: List<TrackSupport>,
    subtitleIndex: Int?,
    audioOptions: List<String>,
    audioIndex: Int?,
    playbackSpeed: Float,
    scale: ContentScale,
    onPlaybackActionClick: (PlaybackAction) -> Unit,
    onDismissRequest: () -> Unit,
) {
    val context = LocalContext.current
    val tokens = LocalAppDesignTokens.current
    val dialogShape = RoundedCornerShape(tokens.dialogCornerRadius)
    val scaleEntries = remember { playbackScaleOptions.entries.toList() }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = true),
    ) {
        val dialogWindowProvider = LocalView.current.parent as? DialogWindowProvider
        dialogWindowProvider?.window?.let { window ->
            window.setGravity(Gravity.BOTTOM or Gravity.END)
            window.setDimAmount(0f)
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier =
                Modifier
                    // Keep the drawer inside the overscan-safe area; scroll when the rows do not fit
                    .padding(end = SafeArea.horizontal - 10.dp, bottom = SafeArea.vertical - 10.dp)
                    .widthIn(min = 340.dp, max = 460.dp)
                    .heightIn(max = 540.dp - SafeArea.vertical * 2)
                    .padding(10.dp)
                    .background(tokens.elevatedSurface, dialogShape)
                    .border(1.dp, tokens.subtleBorder, dialogShape)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
        ) {
            Text(
                text = stringResource(R.string.playback_quick_settings),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )

            // G10: rate without leaving the player. L/R moves between stars, Center saves; focus stays (R3)
            if (drawerState.rating100 != null) {
                DrawerSectionLabel(stringResource(R.string.playback_drawer_rating))
                Rating100(
                    rating100 = drawerState.rating100,
                    onRatingChange = { onPlaybackActionClick(PlaybackAction.SetRating(it)) },
                    uiConfig = uiConfig,
                    enabled = true,
                    bgColor = Color.Transparent,
                    modifier = Modifier.height(36.dp),
                )
            }

            // G12: A-B loop
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DrawerSectionLabel(stringResource(R.string.playback_drawer_loop))
                drawerState.loopLabel?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = TABULAR_NUMS),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChipButton(
                    label = stringResource(R.string.loop_set_a),
                    selected = drawerState.loopStartSet,
                    onClick = { onPlaybackActionClick(PlaybackAction.LoopSetA) },
                )
                FilterChipButton(
                    label = stringResource(R.string.loop_set_b),
                    selected = drawerState.loopEndSet,
                    onClick = { onPlaybackActionClick(PlaybackAction.LoopSetB) },
                )
                FilterChipButton(
                    label = stringResource(R.string.loop_off),
                    selected = !drawerState.loopStartSet && !drawerState.loopEndSet,
                    onClick = { onPlaybackActionClick(PlaybackAction.LoopOff) },
                )
            }

            // G14: switch stream / quality mid-playback
            if (drawerState.streamLabels.isNotEmpty()) {
                DrawerSectionLabel(stringResource(R.string.playback_drawer_quality))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item(key = "stream_direct") {
                        FilterChipButton(
                            label = stringResource(R.string.stream_direct),
                            selected = drawerState.currentStreamLabel == null,
                            onClick = { onPlaybackActionClick(PlaybackAction.SwitchStream(null)) },
                        )
                    }
                    itemsIndexed(drawerState.streamLabels, key = { _, label -> "stream_$label" }) { _, label ->
                        FilterChipButton(
                            label = label,
                            selected = drawerState.currentStreamLabel == label,
                            onClick = { onPlaybackActionClick(PlaybackAction.SwitchStream(label)) },
                        )
                    }
                }
            }

            Text(
                text = "Speed",
                style = MaterialTheme.typography.labelLarge,
                color = tokens.accent,
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                itemsIndexed(speedOptions, key = { _, spd -> "spd_$spd" }) { _, rawSpeed ->
                    val speedVal = rawSpeed.toFloat()
                    FilterChipButton(
                        label = "${rawSpeed}x",
                        selected = playbackSpeed == speedVal,
                        onClick = { onPlaybackActionClick(PlaybackAction.PlaybackSpeed(speedVal)) },
                    )
                }
            }

            Text(
                text = "Video scale",
                style = MaterialTheme.typography.labelLarge,
                color = tokens.accent,
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                itemsIndexed(scaleEntries, key = { idx, _ -> "scl_$idx" }) { _, entry ->
                    FilterChipButton(
                        label = entry.value,
                        selected = scale == entry.key,
                        onClick = { onPlaybackActionClick(PlaybackAction.Scale(entry.key)) },
                    )
                }
            }

            if (audioOptions.isNotEmpty()) {
                Text(
                    text = "Audio track",
                    style = MaterialTheme.typography.labelLarge,
                    color = tokens.accent,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    itemsIndexed(audioOptions, key = { idx, _ -> "aud_$idx" }) { idx, label ->
                        FilterChipButton(
                            label = label,
                            selected = audioIndex == idx,
                            onClick = { onPlaybackActionClick(PlaybackAction.ToggleAudio(idx)) },
                        )
                    }
                }
            }

            if (captions.isNotEmpty()) {
                Text(
                    text = "Subtitles",
                    style = MaterialTheme.typography.labelLarge,
                    color = tokens.accent,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    itemsIndexed(captions, key = { idx, _ -> "cap_$idx" }) { idx, track ->
                        FilterChipButton(
                            label = track.displayString(context),
                            selected = subtitleIndex == idx,
                            onClick = { onPlaybackActionClick(PlaybackAction.ToggleCaptions(idx)) },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
fun PlaybackButtons(
    player: PlayerControls,
    initialFocusRequester: FocusRequester,
    onControllerInteraction: () -> Unit,
    showPlay: Boolean,
    previousEnabled: Boolean,
    nextEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.focusGroup(),
        horizontalArrangement = Arrangement.spacedBy(buttonSpacing),
    ) {
        PlaybackButton(
            iconRes = R.drawable.baseline_skip_previous_24,
            onClick = {
                onControllerInteraction.invoke()
                player.seekToPrevious()
            },
            enabled = previousEnabled,
            onControllerInteraction = onControllerInteraction,
        )
        PlaybackButton(
            iconRes = R.drawable.baseline_fast_rewind_24,
            onClick = {
                onControllerInteraction.invoke()
                player.seekBack()
            },
            onControllerInteraction = onControllerInteraction,
        )
        PlaybackButton(
            modifier = Modifier.focusRequester(initialFocusRequester),
            iconRes = if (showPlay) R.drawable.baseline_play_arrow_24 else R.drawable.baseline_pause_24,
            onClick = {
                onControllerInteraction.invoke()
                player.playOrPause()
            },
            onControllerInteraction = onControllerInteraction,
        )
        PlaybackButton(
            iconRes = R.drawable.baseline_fast_forward_24,
            onClick = {
                onControllerInteraction.invoke()
                player.seekForward()
            },
            onControllerInteraction = onControllerInteraction,
        )
        PlaybackButton(
            iconRes = R.drawable.baseline_skip_next_24,
            onClick = {
                onControllerInteraction.invoke()
                player.seekToNext()
            },
            enabled = nextEnabled,
            onControllerInteraction = onControllerInteraction,
        )
    }
}

private val buttonPadding = 4.dp
private val buttonSize = 40.dp

@Composable
fun PlaybackButton(
    @DrawableRes iconRes: Int,
    onClick: () -> Unit,
    onControllerInteraction: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val tokens = LocalAppDesignTokens.current
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val buttonShape = RoundedCornerShape(tokens.buttonCornerRadius)
    Surface(
        enabled = enabled,
        onClick = onClick,
        shape = buttonShape,
        color =
            when {
                !enabled -> Color(0x33000000)
                focused -> tokens.accent
                else -> Color(0x66000000)
            },
        contentColor =
            when {
                !enabled -> Color.White.copy(alpha = 0.35f)
                focused -> tokens.onAccent
                else -> Color.White
            },
        border =
            if (focused) {
                BorderStroke(tokens.focusBorderWidth, tokens.focusBorder)
            } else {
                BorderStroke(1.dp, tokens.subtleBorder.copy(alpha = 0.75f))
            },
        interactionSource = interactionSource,
        modifier =
            modifier
                .padding(buttonPadding)
                .size(buttonSize)
                .onFocusChanged { onControllerInteraction.invoke() },
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(buttonPadding),
        ) {
            Icon(
                modifier = Modifier.fillMaxSize(),
                painter = painterResource(iconRes),
                contentDescription = "",
                tint =
                    when {
                        !enabled -> Color.White.copy(alpha = 0.35f)
                        focused -> tokens.onAccent
                        else -> Color.White
                    },
            )
        }
    }
}

@Composable
fun PlaybackFaButton(
    @StringRes iconRes: Int,
    onClick: () -> Unit,
    onControllerInteraction: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val tokens = LocalAppDesignTokens.current
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val buttonShape = RoundedCornerShape(tokens.buttonCornerRadius)
    Surface(
        enabled = enabled,
        onClick = onClick,
        shape = buttonShape,
        color =
            when {
                !enabled -> Color(0x33000000)
                focused -> tokens.accent
                else -> Color(0x66000000)
            },
        contentColor = if (focused) tokens.onAccent else Color.White,
        border =
            if (focused) {
                BorderStroke(tokens.focusBorderWidth, tokens.focusBorder)
            } else {
                BorderStroke(1.dp, tokens.subtleBorder.copy(alpha = 0.75f))
            },
        interactionSource = interactionSource,
        modifier =
            modifier
                .padding(buttonPadding)
                .size(buttonSize)
                .onFocusChanged { onControllerInteraction.invoke() },
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(buttonPadding),
        ) {
            Text(
                text = stringResource(iconRes),
                fontFamily = FontAwesome,
                color = if (focused) tokens.onAccent else Color.White,
                fontSize = 22.sp,
                modifier = Modifier.align(Alignment.Center),
            )
        }
    }
}

@Composable
private fun BottomDialog(
    choices: List<String>,
    onDismissRequest: () -> Unit,
    onSelectChoice: (Int, String) -> Unit,
    gravity: Int,
    currentChoice: Int? = null,
    initialFocusIndex: Int? = null,
) {
    val initialFocusRequester = remember { FocusRequester() }
    // TODO enforcing a width ends up ignore the gravity
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = true),
    ) {
        val dialogWindowProvider = LocalView.current.parent as? DialogWindowProvider
        dialogWindowProvider?.window?.let { window ->
            window.setGravity(Gravity.BOTTOM or gravity) // Move down, by default dialogs are in the centre
            window.setDimAmount(0f) // Remove dimmed background of ongoing playback
        }

        val tokens = LocalAppDesignTokens.current
        val dialogShape = RoundedCornerShape(tokens.dialogCornerRadius)
        Box(
            modifier =
                Modifier
                    .wrapContentSize()
                    .padding(8.dp)
                    .background(tokens.elevatedSurface, dialogShape)
                    .border(1.dp, tokens.subtleBorder, dialogShape)
                    .padding(vertical = 6.dp),
        ) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
//                        .widthIn(max = 240.dp)
                        .wrapContentWidth(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                choices.forEachIndexed { index, choice ->
                    val interactionSource = remember { MutableInteractionSource() }
                    val focused = interactionSource.collectIsFocusedAsState().value
                    val color =
                        if (focused) {
                            MaterialTheme.colorScheme.inverseOnSurface
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    ListItem(
                        selected = index == currentChoice,
                        onClick = {
                            onDismissRequest()
                            onSelectChoice(index, choice)
                        },
                        leadingContent = {
                            if (index == currentChoice) {
                                Box(
                                    modifier =
                                        Modifier
                                            .padding(horizontal = 4.dp)
                                            .clip(CircleShape)
                                            .align(Alignment.Center)
                                            .background(color)
                                            .size(8.dp),
                                )
                            }
                        },
                        headlineContent = {
                            Text(
                                text = choice,
                                color = color,
                            )
                        },
                        interactionSource = interactionSource,
                        modifier =
                            if (index == initialFocusIndex) {
                                Modifier.focusRequester(initialFocusRequester)
                            } else {
                                Modifier
                            },
                    )
                }
            }
        }
        if (initialFocusIndex != null && initialFocusIndex in choices.indices) {
            LaunchedEffect(Unit) {
                initialFocusRequester.tryRequestFocus()
            }
        }
    }
}

@Preview
@Composable
private fun PlaybackButtonsPreview() {
    PreviewTheme {
        PlaybackButtons(
            player = FakePlayerControls,
            initialFocusRequester = remember { FocusRequester() },
            onControllerInteraction = {},
            showPlay = true,
            previousEnabled = true,
            nextEnabled = true,
        )
    }
}

@Preview
@Composable
private fun RightPlaybackButtonsPreview() {
    PreviewTheme {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            RightPlaybackButtons(
                captions = listOf(),
                onControllerInteraction = {},
                onControllerInteractionForDialog = {},
                onPlaybackActionClick = {},
                subtitleIndex = 1,
                modifier = Modifier,
                audioOptions = listOf(),
                audioIndex = null,
                playbackSpeed = 1.0f,
                scale = ContentScale.Fit,
            )
            PlaybackFaButton(
                iconRes = R.string.fa_thumbs_up,
                onClick = {},
                onControllerInteraction = {},
                modifier = Modifier,
                enabled = true,
            )
        }
    }
}

data class MoreButtonOptions(
    val options: Map<String, PlaybackAction>,
) {
    /** Whether selecting [choice] performs a destructive action (never focused by default). */
    fun isDestructive(choice: String): Boolean = options[choice] == PlaybackAction.DeleteScene

    /** Index of the first non-destructive entry in [choices], falling back to 0 (or -1 if empty). */
    fun defaultFocusIndex(choices: List<String>): Int {
        val idx = choices.indexOfFirst { !isDestructive(it) }
        return if (idx >= 0) idx else if (choices.isEmpty()) -1 else 0
    }
}

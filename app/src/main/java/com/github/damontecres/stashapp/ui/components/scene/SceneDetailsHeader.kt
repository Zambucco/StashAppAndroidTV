package com.github.damontecres.stashapp.ui.components.scene

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Place
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.api.fragment.FullSceneData
import com.github.damontecres.stashapp.api.fragment.StudioData
import com.github.damontecres.stashapp.playback.PlaybackMode
import com.github.damontecres.stashapp.ui.ComposeUiConfig
import com.github.damontecres.stashapp.ui.compat.isTvDevice
import com.github.damontecres.stashapp.ui.components.DotSeparatedRow
import com.github.damontecres.stashapp.ui.components.ItemOnClicker
import com.github.damontecres.stashapp.ui.components.LongClicker
import com.github.damontecres.stashapp.ui.components.Rating100
import com.github.damontecres.stashapp.ui.components.TitleValueText
import com.github.damontecres.stashapp.ui.components.ratingBarHeight
import com.github.damontecres.stashapp.ui.theme.LocalAppDesignTokens
import com.github.damontecres.stashapp.ui.theme.TABULAR_NUMS
import com.github.damontecres.stashapp.ui.util.ifElse
import com.github.damontecres.stashapp.ui.util.playOnClickSound
import com.github.damontecres.stashapp.ui.util.playSoundOnFocus
import com.github.damontecres.stashapp.util.StashCoroutineExceptionHandler
import com.github.damontecres.stashapp.util.isNotNullOrBlank
import com.github.damontecres.stashapp.util.listOfNotNullOrBlank
import com.github.damontecres.stashapp.util.resolutionName
import com.github.damontecres.stashapp.util.resume_position
import com.github.damontecres.stashapp.util.titleOrFilename
import com.github.damontecres.stashapp.views.durationToString
import kotlinx.coroutines.launch

@Composable
fun SceneDetailsHeader(
    scene: FullSceneData,
    studio: StudioData?,
    rating100: Int,
    oCount: Int,
    uiConfig: ComposeUiConfig,
    itemOnClick: ItemOnClicker<Any>,
    playOnClick: (position: Long, mode: PlaybackMode) -> Unit,
    editOnClick: () -> Unit,
    moreOnClick: () -> Unit,
    detailsOnClick: () -> Unit,
    oCounterOnClick: () -> Unit,
    oCounterOnLongClick: () -> Unit,
    onRatingChange: (Int) -> Unit,
    focusRequester: FocusRequester,
    bringIntoViewRequester: BringIntoViewRequester,
    removeLongClicker: LongClicker<Any>,
    showEditButton: Boolean,
    alwaysStartFromBeginning: Boolean,
    modifier: Modifier = Modifier,
    showRatingBar: Boolean = true,
    markerCount: Int = 0,
    markersOnClick: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    Box(
        modifier =
            modifier
                .fillMaxWidth()
//                .fillMaxHeight(.33f)
                .height(460.dp)
                .bringIntoViewRequester(bringIntoViewRequester),
    ) {
        if (scene.paths.screenshot.isNotNullOrBlank()) {
            val gradientColor = MaterialTheme.colorScheme.background
            AsyncImage(
                model = scene.paths.screenshot,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopEnd,
                modifier =
                    Modifier
                        .fillMaxSize()
                        .drawWithContent {
                            drawContent()
                            drawRect(
                                Brush.verticalGradient(
                                    colorStops =
                                        arrayOf(
                                            0f to gradientColor.copy(alpha = 0.22f),
                                            0.42f to gradientColor.copy(alpha = 0.55f),
                                            0.85f to gradientColor.copy(alpha = 0.94f),
                                            1f to gradientColor,
                                        ),
                                    startY = 0f,
                                ),
                            )
                            drawRect(
                                Brush.horizontalGradient(
                                    colorStops =
                                        arrayOf(
                                            0f to gradientColor,
                                            0.38f to gradientColor.copy(alpha = 0.88f),
                                            0.68f to gradientColor.copy(alpha = 0.48f),
                                            1f to Color.Transparent,
                                        ),
                                    startX = 0f,
                                    endX = size.width,
                                ),
                            )
                        },
            )
        }
        Column(modifier = Modifier.ifElse(isTvDevice, Modifier.fillMaxWidth(0.8f))) {
            if (isTvDevice) Spacer(modifier = Modifier.height(60.dp))
            SceneDetailsHeaderInfo(
                scene = scene,
                studio = studio,
                rating100 = rating100,
                uiConfig = uiConfig,
                itemOnClick = itemOnClick,
                detailsOnClick = detailsOnClick,
                onRatingChange = onRatingChange,
                bringIntoViewRequester = bringIntoViewRequester,
                removeLongClicker = removeLongClicker,
                modifier = Modifier.padding(start = 16.dp),
                showRatingBar = showRatingBar,
                markerCount = markerCount,
            )
            // Playback controls
            PlayButtons(
                resumePosition = scene.resume_position ?: 0,
                oCount = oCount,
                playOnClick = playOnClick,
                editOnClick = editOnClick,
                moreOnClick = moreOnClick,
                oCounterOnClick = oCounterOnClick,
                oCounterOnLongClick = oCounterOnLongClick,
                focusRequester = focusRequester,
                buttonOnFocusChanged = {
                    if (it.isFocused) {
                        scope.launch(StashCoroutineExceptionHandler()) { bringIntoViewRequester.bringIntoView() }
                    }
                },
                alwaysStartFromBeginning = alwaysStartFromBeginning,
                showEditButton = showEditButton,
                sfwMode = uiConfig.sfwMode,
                modifier = Modifier.padding(vertical = 16.dp),
                markerCount = markerCount,
                markersOnClick = markersOnClick,
            )
        }
    }
}

@Composable
fun SceneDetailsHeaderInfo(
    scene: FullSceneData,
    studio: StudioData?,
    rating100: Int,
    uiConfig: ComposeUiConfig,
    itemOnClick: ItemOnClicker<Any>,
    detailsOnClick: () -> Unit,
    onRatingChange: (Int) -> Unit,
    bringIntoViewRequester: BringIntoViewRequester,
    removeLongClicker: LongClicker<Any>,
    modifier: Modifier = Modifier,
    showRatingBar: Boolean = true,
    markerCount: Int = 0,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tokens = LocalAppDesignTokens.current
    val textShadow =
        remember {
            Shadow(
                color = Color.Black.copy(alpha = 0.8f),
                offset = Offset(0f, 2f),
                blurRadius = 6f,
            )
        }
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // Title
        Text(
            text = scene.titleOrFilename ?: "",
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.displayMedium.copy(shadow = textShadow),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )

        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            // Rating
            if (showRatingBar) {
                Rating100(
                    rating100 = rating100,
                    uiConfig = uiConfig,
                    onRatingChange = onRatingChange,
                    enabled = true,
                    modifier =
                        Modifier
                            .height(ratingBarHeight)
                            .padding(start = 12.dp),
                )
            }
            // Quick info
            val file = scene.files.firstOrNull()?.videoFile
            Row(
                modifier = Modifier.padding(top = 4.dp, start = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DotSeparatedRow(
                    textStyle =
                        MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontFeatureSettings = TABULAR_NUMS,
                            shadow = textShadow,
                        ),
                    texts =
                        listOfNotNullOrBlank(
                            scene.date,
                            file?.let { durationToString(it.duration) },
                            file?.resolutionName(),
                        ),
                )
                if (markerCount > 0) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Place,
                            contentDescription = null,
                            tint = tokens.accent,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = stringResource(R.string.markers_count, markerCount),
                            color = MaterialTheme.colorScheme.onSurface,
                            style =
                                MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = TABULAR_NUMS,
                                    shadow = textShadow,
                                ),
                        )
                    }
                }
            }
            // Description
            if (scene.details.isNotNullOrBlank()) {
                val interactionSource = remember { MutableInteractionSource() }
                val isFocused = interactionSource.collectIsFocusedAsState().value
                val descShape = RoundedCornerShape(tokens.buttonCornerRadius)
                val bgColor =
                    if (isFocused) {
                        tokens.elevatedSurface
                    } else {
                        tokens.drawerBackground.copy(alpha = 0.45f)
                    }
                Box(
                    modifier =
                        Modifier
                            .background(bgColor, shape = descShape)
                            .ifElse(
                                isFocused,
                                Modifier.border(1.5.dp, tokens.focusBorder, descShape),
                            ).onFocusChanged {
                                if (it.isFocused) {
                                    scope.launch(StashCoroutineExceptionHandler()) { bringIntoViewRequester.bringIntoView() }
                                }
                            }.playSoundOnFocus(uiConfig.playSoundOnFocus)
                            .clickable(
                                enabled = true,
                                interactionSource = interactionSource,
                                indication = LocalIndication.current,
                            ) {
                                if (uiConfig.playSoundOnFocus) playOnClickSound(context)
                                detailsOnClick.invoke()
                            },
                ) {
                    Text(
                        text = scene.details,
                        style = MaterialTheme.typography.bodyLarge.copy(shadow = textShadow),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(8.dp),
                    )
                }
            }
            // Key-Values in a translucent theme-tinted metadata bar for high legibility
            val metaBarShape = RoundedCornerShape(tokens.buttonCornerRadius)
            Box(
                modifier =
                    Modifier
                        .padding(top = 8.dp, start = 8.dp)
                        .wrapContentWidth()
                        .background(
                            color = tokens.drawerBackground.copy(alpha = 0.82f),
                            shape = metaBarShape,
                        ).border(
                            width = 1.dp,
                            color = tokens.subtleBorder.copy(alpha = 0.7f),
                            shape = metaBarShape,
                        ).padding(horizontal = 14.dp, vertical = 8.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (studio != null) {
                        TitleValueText(
                            stringResource(R.string.stashapp_studio),
                            studio.name,
                            playSoundOnFocus = uiConfig.playSoundOnFocus,
                            modifier =
                                Modifier.onFocusChanged {
                                    if (it.isFocused) {
                                        scope.launch(StashCoroutineExceptionHandler()) { bringIntoViewRequester.bringIntoView() }
                                    }
                                },
                            onClick = {
                                itemOnClick.onClick(studio, null)
                            },
                            onLongClick = {
                                removeLongClicker.longClick(studio, null)
                            },
                        )
                    }
                    if (scene.code.isNotNullOrBlank()) {
                        TitleValueText(
                            stringResource(R.string.stashapp_scene_code),
                            scene.code,
                        )
                    }
                    if (scene.director.isNotNullOrBlank()) {
                        TitleValueText(
                            stringResource(R.string.stashapp_director),
                            scene.director,
                        )
                    }
                    TitleValueText(
                        stringResource(R.string.stashapp_play_count),
                        (scene.play_count ?: 0).toString(),
                    )
                    TitleValueText(
                        stringResource(R.string.stashapp_play_duration),
                        durationToString(scene.play_duration ?: 0.0),
                    )
                }
            }
        }
    }
}

package com.github.damontecres.stashapp.ui.components.scene

import android.util.Log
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import com.github.damontecres.stashapp.ui.theme.SafeArea
import com.github.damontecres.stashapp.ui.theme.TABULAR_NUMS
import com.github.damontecres.stashapp.ui.util.ifElse
import com.github.damontecres.stashapp.ui.util.playOnClickSound
import com.github.damontecres.stashapp.ui.util.playSoundOnFocus
import com.github.damontecres.stashapp.ui.LocalGlobalContext
import com.github.damontecres.stashapp.util.QueryEngine
import com.github.damontecres.stashapp.util.StashCoroutineExceptionHandler
import com.github.damontecres.stashapp.util.isNotNullOrBlank
import com.github.damontecres.stashapp.util.listOfNotNullOrBlank
import com.github.damontecres.stashapp.util.resolutionName
import com.github.damontecres.stashapp.util.resume_position
import com.github.damontecres.stashapp.util.titleOrFilename
import kotlinx.coroutines.CancellationException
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
    externalPlayerLabel: String? = null,
    externalPlayOnClick: (() -> Unit)? = null,
    externalPlayOnLongClick: (() -> Unit)? = null,
    isFavourite: Boolean = false,
    onToggleFavourite: (() -> Unit)? = null,
    isWatched: Boolean = false,
    onToggleWatched: (() -> Unit)? = null,
    shouldBringHeaderIntoView: () -> Boolean = { true },
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val bringHeaderIntoViewIfNeeded = {
        if (shouldBringHeaderIntoView()) {
            scope.launch(StashCoroutineExceptionHandler()) { bringIntoViewRequester.bringIntoView() }
        }
    }

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .height(460.dp)
                .bringIntoViewRequester(bringIntoViewRequester),
    ) {
        if (scene.paths.screenshot.isNotNullOrBlank()) {
            val gradientColor = MaterialTheme.colorScheme.background
            AsyncImage(
                model = scene.paths.screenshot,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter,
                modifier =
                    Modifier
                        .fillMaxSize()
                        .drawWithContent {
                            drawContent()
                            drawRect(
                                Brush.verticalGradient(
                                    colorStops =
                                        arrayOf(
                                            0f to Color.Transparent,
                                            0.48f to Color.Transparent,
                                            0.68f to gradientColor.copy(alpha = 0.62f),
                                            0.88f to gradientColor.copy(alpha = 0.94f),
                                            1f to gradientColor,
                                        ),
                                    startY = 0f,
                                ),
                            )
                            drawRect(
                                Brush.horizontalGradient(
                                    colorStops =
                                        arrayOf(
                                            0f to gradientColor.copy(alpha = 0.35f),
                                            0.22f to Color.Transparent,
                                        ),
                                    startX = 0f,
                                    endX = size.width,
                                ),
                            )
                        },
            )
        }
        Column(
            modifier =
                Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    // Hero art stays full-bleed; text/controls clear the right overscan edge
                    .padding(start = 16.dp, end = SafeArea.horizontal, bottom = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            SceneDetailsHeaderInfo(
                scene = scene,
                studio = studio,
                rating100 = rating100,
                uiConfig = uiConfig,
                itemOnClick = itemOnClick,
                detailsOnClick = detailsOnClick,
                onRatingChange = onRatingChange,
                bringIntoViewRequester = bringIntoViewRequester,
                onBringHeaderIntoView = bringHeaderIntoViewIfNeeded,
                removeLongClicker = removeLongClicker,
                modifier = Modifier.fillMaxWidth(),
                showRatingBar = showRatingBar,
                markerCount = markerCount,
                showMetadataBar = !isTvDevice,
                compactLayout = isTvDevice,
            )
            // Playback controls (+ Metadata bar alongside on TV)
            if (isTvDevice) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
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
                                bringHeaderIntoViewIfNeeded()
                            }
                        },
                        alwaysStartFromBeginning = alwaysStartFromBeginning,
                        showEditButton = showEditButton,
                        sfwMode = uiConfig.sfwMode,
                        modifier = Modifier.weight(1f, fill = false).padding(vertical = 2.dp),
                        markerCount = markerCount,
                        markersOnClick = markersOnClick,
                        externalPlayerLabel = externalPlayerLabel,
                        externalPlayOnClick = externalPlayOnClick,
                        externalPlayOnLongClick = externalPlayOnLongClick,
                        isFavourite = isFavourite,
                        onToggleFavourite = onToggleFavourite,
                        isWatched = isWatched,
                        onToggleWatched = onToggleWatched,
                    )
                    SceneMetadataBar(
                        scene = scene,
                        studio = studio,
                        oCount = oCount,
                        uiConfig = uiConfig,
                        itemOnClick = itemOnClick,
                        bringIntoViewRequester = bringIntoViewRequester,
                        onBringHeaderIntoView = bringHeaderIntoViewIfNeeded,
                        removeLongClicker = removeLongClicker,
                    )
                }
            } else {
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
                            bringHeaderIntoViewIfNeeded()
                        }
                    },
                    alwaysStartFromBeginning = alwaysStartFromBeginning,
                    showEditButton = showEditButton,
                    sfwMode = uiConfig.sfwMode,
                    modifier = Modifier.padding(vertical = 8.dp),
                    markerCount = markerCount,
                    markersOnClick = markersOnClick,
                    externalPlayerLabel = externalPlayerLabel,
                    externalPlayOnClick = externalPlayOnClick,
                    externalPlayOnLongClick = externalPlayOnLongClick,
                    isFavourite = isFavourite,
                    onToggleFavourite = onToggleFavourite,
                    isWatched = isWatched,
                    onToggleWatched = onToggleWatched,
                )
            }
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
    onBringHeaderIntoView: () -> Unit = {},
    showRatingBar: Boolean = true,
    markerCount: Int = 0,
    showMetadataBar: Boolean = true,
    compactLayout: Boolean = false,
) {
    val tokens = LocalAppDesignTokens.current
    val scope = rememberCoroutineScope()
    val textShadow =
        remember {
            Shadow(
                color = Color.Black.copy(alpha = 0.85f),
                offset = Offset(0f, 2f),
                blurRadius = 6f,
            )
        }
    val file = scene.files.firstOrNull()?.videoFile
    val productionDate = rememberSceneProductionDate(scene.id)

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(if (compactLayout) 4.dp else 6.dp),
    ) {
        if (compactLayout) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = scene.titleOrFilename ?: "",
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.displaySmall.copy(shadow = textShadow),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (showRatingBar) {
                    Rating100(
                        rating100 = rating100,
                        uiConfig = uiConfig,
                        onRatingChange = onRatingChange,
                        enabled = true,
                        modifier =
                            Modifier
                                .height(ratingBarHeight)
                                .onFocusChanged {
                                    if (it.isFocused) {
                                        onBringHeaderIntoView()
                                    }
                                },
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SceneQuickInfoRow(
                    date = scene.date,
                    productionDate = productionDate,
                    duration = file?.let { durationToString(it.duration) },
                    resolution = file?.resolutionName(),
                    markerCount = markerCount,
                    textShadow = textShadow,
                    accentColor = tokens.accent,
                )
                val detailsText = scene.details
                if (!detailsText.isNullOrBlank()) {
                    SceneDescriptionChip(
                        details = detailsText,
                        uiConfig = uiConfig,
                        detailsOnClick = detailsOnClick,
                        bringIntoViewRequester = bringIntoViewRequester,
                        onBringHeaderIntoView = onBringHeaderIntoView,
                        textShadow = textShadow,
                        maxLines = 1,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        } else {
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
                SceneQuickInfoRow(
                    date = scene.date,
                    productionDate = productionDate,
                    duration = file?.let { durationToString(it.duration) },
                    resolution = file?.resolutionName(),
                    markerCount = markerCount,
                    textShadow = textShadow,
                    accentColor = tokens.accent,
                    modifier = Modifier.padding(top = 4.dp, start = 8.dp),
                )
                val detailsText = scene.details
                if (!detailsText.isNullOrBlank()) {
                    SceneDescriptionChip(
                        details = detailsText,
                        uiConfig = uiConfig,
                        detailsOnClick = detailsOnClick,
                        bringIntoViewRequester = bringIntoViewRequester,
                        onBringHeaderIntoView = onBringHeaderIntoView,
                        textShadow = textShadow,
                        maxLines = 3,
                    )
                }
            }
        }

        if (showMetadataBar) {
            SceneMetadataBar(
                scene = scene,
                studio = studio,
                uiConfig = uiConfig,
                itemOnClick = itemOnClick,
                bringIntoViewRequester = bringIntoViewRequester,
                onBringHeaderIntoView = onBringHeaderIntoView,
                removeLongClicker = removeLongClicker,
                modifier = Modifier.padding(top = 4.dp, start = 4.dp),
            )
        }
    }
}

@Composable
private fun SceneQuickInfoRow(
    date: String?,
    productionDate: String? = null,
    duration: String?,
    resolution: CharSequence?,
    markerCount: Int,
    textShadow: Shadow,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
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
                    date,
                    productionDateToShow(date, productionDate)?.let {
                        stringResource(R.string.stashapp_production_date) + ": " + it
                    },
                    duration,
                    resolution,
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
                    tint = accentColor,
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
}

@Composable
private fun SceneDescriptionChip(
    details: String,
    uiConfig: ComposeUiConfig,
    detailsOnClick: () -> Unit,
    bringIntoViewRequester: BringIntoViewRequester,
    textShadow: Shadow,
    maxLines: Int,
    modifier: Modifier = Modifier,
    onBringHeaderIntoView: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tokens = LocalAppDesignTokens.current
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused = interactionSource.collectIsFocusedAsState().value
    val descShape = RoundedCornerShape(tokens.buttonCornerRadius)
    val bgColor =
        if (isFocused) {
            tokens.elevatedSurface
        } else {
            tokens.drawerBackground.copy(alpha = 0.50f)
        }
    Box(
        modifier =
            modifier
                .background(bgColor, shape = descShape)
                .ifElse(
                    isFocused,
                    Modifier.border(1.5.dp, tokens.focusBorder, descShape),
                ).onFocusChanged {
                    if (it.isFocused) {
                        onBringHeaderIntoView()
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
            text = details,
            style = MaterialTheme.typography.bodyMedium.copy(shadow = textShadow),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        )
    }
}

@Composable
private fun SceneMetadataBar(
    scene: FullSceneData,
    studio: StudioData?,
    uiConfig: ComposeUiConfig,
    itemOnClick: ItemOnClicker<Any>,
    bringIntoViewRequester: BringIntoViewRequester,
    removeLongClicker: LongClicker<Any>,
    modifier: Modifier = Modifier,
    oCount: Int = scene.o_counter ?: 0,
    onBringHeaderIntoView: () -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    val tokens = LocalAppDesignTokens.current
    val metaBarShape = RoundedCornerShape(tokens.buttonCornerRadius)
    Box(
        modifier =
            modifier
                .wrapContentWidth()
                .background(
                    color = tokens.drawerBackground.copy(alpha = 0.84f),
                    shape = metaBarShape,
                ).border(
                    width = 1.dp,
                    color = tokens.subtleBorder.copy(alpha = 0.7f),
                    shape = metaBarShape,
                ).padding(horizontal = 14.dp, vertical = 6.dp),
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
                                onBringHeaderIntoView()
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
            TitleValueText(
                stringResource(R.string.stashapp_play_count),
                (scene.play_count ?: 0).toString(),
            )
            TitleValueText(
                stringResource(R.string.stashapp_play_duration),
                durationToString(scene.play_duration ?: 0.0),
            )
            if (!uiConfig.sfwMode && oCount > 0) {
                TitleValueText(
                    stringResource(R.string.stashapp_o_count),
                    oCount.toString(),
                )
            }
        }
    }
}

/**
 * The production date to show next to [date] in the scene header, or null if it is blank or the same as [date]
 */
internal fun productionDateToShow(
    date: String?,
    productionDate: String?,
): String? = productionDate?.trim()?.takeIf { it.isNotEmpty() && it != date?.trim() }

/**
 * Production date of the scene, loaded separately because `Scene.production_date` only exists on Stash >= v0.32.0.
 * Stays null on older servers (no request is made) or if the request fails.
 */
@Composable
private fun rememberSceneProductionDate(sceneId: String): String? {
    val server = LocalGlobalContext.current.server
    val productionDate by produceState<String?>(null, server, sceneId) {
        value =
            try {
                QueryEngine(server).getSceneProductionDate(sceneId)
            } catch (ex: CancellationException) {
                throw ex
            } catch (ex: Exception) {
                Log.w("SceneDetailsHeader", "Failed to fetch production date for scene $sceneId", ex)
                null
            }
    }
    return productionDate
}

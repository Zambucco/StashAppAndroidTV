package com.github.damontecres.stashapp.ui.cards

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import coil3.compose.AsyncImage
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.api.fragment.SlimSceneData
import com.github.damontecres.stashapp.data.DataType
import com.github.damontecres.stashapp.navigation.FilterAndPosition
import com.github.damontecres.stashapp.presenters.ScenePresenter
import com.github.damontecres.stashapp.ui.ComposeUiConfig
import com.github.damontecres.stashapp.ui.FontAwesome
import com.github.damontecres.stashapp.ui.components.LongClicker
import com.github.damontecres.stashapp.ui.components.prefs.showInteractiveHeatmapsOrDefault
import com.github.damontecres.stashapp.ui.enableMarquee
import com.github.damontecres.stashapp.ui.theme.LocalAppDesignTokens
import com.github.damontecres.stashapp.ui.theme.TABULAR_NUMS
import com.github.damontecres.stashapp.util.SceneWatchStateStore
import com.github.damontecres.stashapp.util.formatCompactCardRating
import com.github.damontecres.stashapp.util.hasCaptions
import com.github.damontecres.stashapp.util.isFavourite
import com.github.damontecres.stashapp.util.isNotNullOrBlank
import com.github.damontecres.stashapp.util.isSceneWatched
import com.github.damontecres.stashapp.util.resolutionName
import com.github.damontecres.stashapp.util.titleOrFilename
import com.github.damontecres.stashapp.views.durationToString
import java.util.EnumMap

@Composable
fun SceneCard(
    uiConfig: ComposeUiConfig,
    item: SlimSceneData?,
    onClick: (() -> Unit),
    longClicker: LongClicker<Any>,
    getFilterAndPosition: ((item: Any) -> FilterAndPosition)?,
    modifier: Modifier = Modifier,
    cardContext: CardContext.SceneCardContext? = null,
) {
    val tokens = LocalAppDesignTokens.current
    val watchOverrides by SceneWatchStateStore.overrides.collectAsState()
    val watchOverlay = item?.id?.let { watchOverrides[it] }
    val effectivePlayCount = SceneWatchStateStore.resolvePlayCount(item?.play_count, watchOverlay)
    val effectiveResumeTime = SceneWatchStateStore.resolveResumeTime(item?.resume_time, watchOverlay)
    val dataTypeMap =
        remember(item) {
            EnumMap<DataType, Int>(DataType::class.java).apply {
                item?.let {
                    this[DataType.TAG] = item.tags.size
                    this[DataType.PERFORMER] = item.performers.size
                    this[DataType.GROUP] = item.groups.size
                    this[DataType.MARKER] = item.scene_markers.size
                    this[DataType.GALLERY] = item.galleries.size
                }
            }
        }

    val studioLogoUrl =
        item?.studio?.image_path?.takeIf {
            !uiConfig.showStudioAsText &&
                it.isNotNullOrBlank() &&
                !it.contains("default=true")
        }
    val studioName = item?.studio?.name?.takeIf { it.isNotBlank() }
    val showRatings = uiConfig.preferences.interfacePreferences.showRatingOnCards
    val ratingLabel =
        if (item != null && showRatings && item.rating100 != null) {
            formatCompactCardRating(item.rating100, uiConfig.ratingAsStars)
        } else {
            null
        }
    val showStudioRow = studioLogoUrl != null || studioName != null || ratingLabel != null
    val heatmapUrl =
        interactiveHeatmapUrlForCard(
            interactive = item?.interactive,
            interactiveSpeed = item?.interactive_speed,
            heatmapUrl = item?.paths?.interactive_heatmap,
            showHeatmaps = uiConfig.preferences.interfacePreferences.showInteractiveHeatmapsOrDefault,
        )

    RootCard(
        item = item,
        modifier = modifier.padding(0.dp),
        contentPadding = PaddingValues(0.dp),
        onClick = onClick,
        longClicker = longClicker,
        getFilterAndPosition = getFilterAndPosition,
        uiConfig = uiConfig,
        imageWidth = ScenePresenter.CARD_WIDTH.dp / 2,
        imageHeight = ScenePresenter.CARD_HEIGHT.dp / 2,
        imageUrl = item?.paths?.screenshot,
        defaultImageDrawableRes = R.drawable.default_scene,
        videoUrl = item?.paths?.preview,
        title = AnnotatedString(item?.titleOrFilename ?: ""),
        subtitle = {
            val index =
                cardContext?.let { ctx ->
                    item?.groups?.firstOrNull { ctx.sceneInGroupId == it.group.id }?.scene_index
                }
            val metaParts =
                buildList {
                    item?.date?.takeIf { it.isNotBlank() }?.let { add(it) }
                    if (index != null) {
                        add("${stringResource(R.string.stashapp_scene)} #$index")
                    }
                }
            Text(
                text = metaParts.joinToString(" • "),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style =
                    MaterialTheme.typography.bodySmall.copy(
                        fontFeatureSettings = TABULAR_NUMS,
                    ),
            )
        },
        footerBadges =
            if (showStudioRow) {
                {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (studioLogoUrl != null) {
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                AsyncImage(
                                    modifier =
                                        Modifier
                                            .height(20.dp)
                                            .widthIn(max = 136.dp),
                                    model = studioLogoUrl,
                                    contentDescription = studioName,
                                    alignment = Alignment.CenterStart,
                                    contentScale = ContentScale.Fit,
                                )
                            }
                        } else if (studioName != null) {
                            Text(
                                text = studioName,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style =
                                    MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                modifier = Modifier.weight(1f),
                            )
                        } else {
                            Spacer(Modifier.weight(1f))
                        }

                        if (ratingLabel != null) {
                            Text(
                                text = if (uiConfig.ratingAsStars) "★ $ratingLabel" else ratingLabel,
                                color = tokens.ratingStarTint,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                style =
                                    MaterialTheme.typography.labelSmall.copy(
                                        fontFeatureSettings = TABULAR_NUMS,
                                    ),
                            )
                        }
                    }
                }
            } else {
                null
            },
        description = {
            IconRowText(
                sfwMode = uiConfig.hideAdultContent,
                dataTypeMap,
                item?.o_counter ?: -1,
                Modifier
                    .enableMarquee(it)
                    .align(Alignment.Center),
                leadingIcons =
                    if (item != null) {
                        {
                            val watched = isSceneWatched(effectivePlayCount)
                            val playCount = effectivePlayCount ?: 0
                            if (watched) {
                                withStyle(
                                    SpanStyle(
                                        fontFamily = FontAwesome,
                                        color = tokens.watchedInk,
                                    ),
                                ) {
                                    append(stringResource(R.string.fa_eye))
                                }
                                if (playCount > 1) {
                                    withStyle(
                                        SpanStyle(
                                            color = tokens.watchedInk,
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                    ) {
                                        append(" $playCount")
                                    }
                                }
                            } else {
                                withStyle(
                                    SpanStyle(
                                        fontFamily = FontAwesome,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                    ),
                                ) {
                                    append(stringResource(R.string.fa_eye_slash))
                                }
                            }
                            append("  ")
                            if (item.hasCaptions) {
                                withStyle(
                                    SpanStyle(
                                        fontFamily = FontAwesome,
                                        color = tokens.accent,
                                    ),
                                ) {
                                    append(stringResource(R.string.fa_closed_captioning))
                                }
                                append("  ")
                            }
                            if (item.organized) {
                                withStyle(
                                    SpanStyle(
                                        fontFamily = FontAwesome,
                                        color = OrganizedGlyphTint,
                                    ),
                                ) {
                                    append(stringResource(R.string.fa_circle_check))
                                }
                                append("  ")
                            }
                        }
                    } else {
                        null
                    },
            )
        },
        imageOverlay = {
            Box(modifier = Modifier.fillMaxSize()) {
                val videoFile = item?.files?.firstOrNull()?.videoFile
                if (videoFile != null) {
                    // Bottom scrim over lower 45% so resolution & duration read crisply without box cages
                    Box(
                        modifier =
                            Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .fillMaxHeight(0.45f)
                                .background(
                                    Brush.verticalGradient(
                                        0f to Color.Transparent,
                                        1f to Color(0xCC000000),
                                    ),
                                ),
                    )
                }

                CardCornerGlyphs(
                    favorite = item?.isFavourite == true,
                    organized = false,
                    modifier = Modifier.align(Alignment.TopEnd),
                )

                if (videoFile != null) {
                    val hasProgress = (effectiveResumeTime ?: 0.0) > 0.0 && uiConfig.showCardProgress
                    val bottomPad = if (hasProgress) 8.dp else 6.dp
                    Text(
                        text = videoFile.resolutionName().toString(),
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        style =
                            MaterialTheme.typography.labelSmall.copy(
                                fontFeatureSettings = TABULAR_NUMS,
                            ),
                        modifier =
                            Modifier
                                .align(Alignment.BottomStart)
                                .padding(start = 8.dp, bottom = bottomPad),
                    )
                    Text(
                        text = durationToString(videoFile.duration),
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        style =
                            MaterialTheme.typography.labelSmall.copy(
                                fontFeatureSettings = TABULAR_NUMS,
                            ),
                        modifier =
                            Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 8.dp, bottom = bottomPad),
                    )
                    if (hasProgress) {
                        val percentWatched = (effectiveResumeTime!! / videoFile.duration).toFloat().coerceIn(0f, 1f)
                        Box(
                            modifier =
                                Modifier
                                    .align(Alignment.BottomStart)
                                    .fillMaxWidth()
                                    .height(SCENE_CARD_PROGRESS_HEIGHT)
                                    .background(tokens.progressTrack),
                        ) {
                            Box(
                                modifier =
                                    Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(percentWatched)
                                        .background(tokens.progressFill),
                            )
                        }
                    }
                }
            }
        },
        focusedImageFooter =
            if (heatmapUrl != null) {
                {
                    // Interactive (funscript) heatmap strip, sits directly above the resume progress bar if shown
                    val hasProgress =
                        item?.files?.firstOrNull()?.videoFile != null &&
                            (effectiveResumeTime ?: 0.0) > 0.0 &&
                            uiConfig.showCardProgress
                    AsyncImage(
                        model = heatmapUrl,
                        contentDescription = null,
                        contentScale = ContentScale.FillBounds,
                        modifier =
                            Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = if (hasProgress) SCENE_CARD_PROGRESS_HEIGHT else 0.dp)
                                .fillMaxWidth()
                                .height(4.dp),
                    )
                }
            } else {
                null
            },
    )
}

private val SCENE_CARD_PROGRESS_HEIGHT = 3.dp

/**
 * Returns the interactive heatmap URL to show on a focused scene card, or null if the strip should not be shown
 */
fun interactiveHeatmapUrlForCard(
    interactive: Boolean?,
    interactiveSpeed: Int?,
    heatmapUrl: String?,
    showHeatmaps: Boolean,
): String? =
    if (showHeatmaps && interactive == true && interactiveSpeed != null && !heatmapUrl.isNullOrBlank()) {
        heatmapUrl
    } else {
        null
    }

package com.github.damontecres.stashapp.ui.cards

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.api.fragment.SlimSceneData
import com.github.damontecres.stashapp.data.DataType
import com.github.damontecres.stashapp.navigation.FilterAndPosition
import com.github.damontecres.stashapp.presenters.ScenePresenter
import com.github.damontecres.stashapp.ui.ComposeUiConfig
import com.github.damontecres.stashapp.ui.components.LongClicker
import com.github.damontecres.stashapp.ui.enableMarquee
import com.github.damontecres.stashapp.ui.theme.LocalAppDesignTokens
import com.github.damontecres.stashapp.ui.theme.TABULAR_NUMS
import com.github.damontecres.stashapp.util.formatCompactCardRating
import com.github.damontecres.stashapp.util.hasCaptions
import com.github.damontecres.stashapp.util.isFavourite
import com.github.damontecres.stashapp.util.isNotNullOrBlank
import com.github.damontecres.stashapp.util.isWatched
import com.github.damontecres.stashapp.util.resolutionName
import com.github.damontecres.stashapp.util.titleOrFilename
import com.github.damontecres.stashapp.views.durationToString
import java.util.EnumMap

@OptIn(ExperimentalLayoutApi::class)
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
                    if (studioLogoUrl == null) {
                        item?.studio?.name?.takeIf { it.isNotBlank() }?.let { add(it) }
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
        footerBadges = {
            if (item != null) {
                val showRatings = uiConfig.preferences.interfacePreferences.showRatingOnCards
                val ratingLabel =
                    if (showRatings) {
                        formatCompactCardRating(item.rating100, uiConfig.ratingAsStars)
                    } else {
                        null
                    }
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    val watched = item.isWatched
                    val badgeColor = if (watched) tokens.watchedBg else tokens.unwatchedBg
                    val badgeTextColor = if (watched) tokens.watchedInk else tokens.unwatchedInk
                    val playCount = item.play_count ?: 0
                    val badgeLabel =
                        if (watched) {
                            val base = stringResource(R.string.filter_watched)
                            if (playCount > 1) "$base ($playCount)" else base
                        } else {
                            stringResource(R.string.filter_unwatched)
                        }
                    Row(
                        modifier =
                            Modifier
                                .background(badgeColor, RoundedCornerShape(4.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (watched) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = badgeTextColor,
                                modifier = Modifier.size(11.dp),
                            )
                        }
                        Text(
                            text = badgeLabel,
                            color = badgeTextColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            style =
                                MaterialTheme.typography.labelSmall.copy(
                                    fontFeatureSettings = TABULAR_NUMS,
                                ),
                        )
                    }
                    if (ratingLabel != null && item.rating100 != null) {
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
                    if (item.hasCaptions) {
                        Icon(
                            painter = painterResource(R.drawable.captions_svgrepo_com),
                            contentDescription = stringResource(R.string.subtitles_available),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                    if (studioLogoUrl != null) {
                        AsyncImage(
                            modifier =
                                Modifier
                                    .height(12.dp)
                                    .widthIn(max = 72.dp),
                            model = studioLogoUrl,
                            contentDescription = item.studio?.name,
                            contentScale = ContentScale.Fit,
                        )
                    }
                }
            }
        },
        description = {
            IconRowText(
                sfwMode = uiConfig.sfwMode,
                dataTypeMap,
                item?.o_counter ?: -1,
                Modifier
                    .enableMarquee(it)
                    .align(Alignment.Center),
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

                if (item?.isFavourite == true) {
                    Icon(
                        imageVector = Icons.Default.Favorite,
                        contentDescription = stringResource(R.string.filter_favourites),
                        tint = tokens.favoriteTint,
                        modifier =
                            Modifier
                                .align(Alignment.TopEnd)
                                .padding(7.dp)
                                .size(15.dp),
                    )
                }

                if (videoFile != null) {
                    val hasProgress = item.resume_time != null && uiConfig.showCardProgress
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
                        val percentWatched = (item.resume_time!! / videoFile.duration).toFloat().coerceIn(0f, 1f)
                        Box(
                            modifier =
                                Modifier
                                    .align(Alignment.BottomStart)
                                    .fillMaxWidth()
                                    .height(3.dp)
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
    )
}

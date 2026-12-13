package com.github.damontecres.stashapp.ui.cards

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import coil3.compose.AsyncImage
import com.apollographql.apollo.api.Optional
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.api.fragment.GalleryData
import com.github.damontecres.stashapp.api.type.CriterionModifier
import com.github.damontecres.stashapp.api.type.ImageFilterType
import com.github.damontecres.stashapp.api.type.MultiCriterionInput
import com.github.damontecres.stashapp.data.DataType
import com.github.damontecres.stashapp.data.StashFindFilter
import com.github.damontecres.stashapp.navigation.FilterAndPosition
import com.github.damontecres.stashapp.presenters.GalleryPresenter
import com.github.damontecres.stashapp.ui.ComposeUiConfig
import com.github.damontecres.stashapp.ui.LocalGlobalContext
import com.github.damontecres.stashapp.ui.components.LongClicker
import com.github.damontecres.stashapp.ui.enableMarquee
import com.github.damontecres.stashapp.util.PageFilterKey
import com.github.damontecres.stashapp.util.QueryEngine
import com.github.damontecres.stashapp.util.concatIfNotBlank
import com.github.damontecres.stashapp.util.formatPerformerNames
import com.github.damontecres.stashapp.util.isNotNullOrBlank
import com.github.damontecres.stashapp.util.name
import java.util.EnumMap

private const val TAG = "GalleryCard"

@Composable
fun GalleryCard(
    uiConfig: ComposeUiConfig,
    item: GalleryData?,
    onClick: (() -> Unit),
    longClicker: LongClicker<Any>,
    getFilterAndPosition: ((item: Any) -> FilterAndPosition)?,
    modifier: Modifier = Modifier,
) {
    val dataTypeMap = EnumMap<DataType, Int>(DataType::class.java)
    item?.let {
        dataTypeMap[DataType.TAG] = item.tags.size
        dataTypeMap[DataType.PERFORMER] = item.performers.size
        dataTypeMap[DataType.SCENE] = item.scenes.size
        dataTypeMap[DataType.IMAGE] = item.image_count
    }

    val imageUrl = item?.paths?.cover
    var extraImageUrls by remember(item) { mutableStateOf<List<String>>(listOf()) }

    val details = mutableListOf<String?>()
    details.add(item?.studio?.name)
    details.add(item?.date)
    val studioDateLine = concatIfNotBlank(" • ", details)
    val performerSummary =
        formatPerformerNames(
            item?.performers?.map { it.slimPerformerData.name }.orEmpty(),
            maxShown = 2,
        )

    val interactionSource = remember { MutableInteractionSource() }
    if (item != null && interactionSource.collectIsFocusedAsState().value) {
        val server = LocalGlobalContext.current.server
        LaunchedEffect(Unit) {
            try {
                val findFilter =
                    (
                        server.serverPreferences.getDefaultPageFilter(PageFilterKey.GALLERY_IMAGES).findFilter
                            ?: StashFindFilter(sortAndDirection = DataType.IMAGE.defaultSort)
                    ).toFindFilterType(perPage = 120)
                val queryEngine = QueryEngine(server)
                val images =
                    queryEngine.findSlimImages(
                        findFilter = findFilter,
                        imageFilter =
                            ImageFilterType(
                                galleries =
                                    Optional.present(
                                        MultiCriterionInput(
                                            value = Optional.present(listOf(item.id)),
                                            modifier = CriterionModifier.INCLUDES_ALL,
                                        ),
                                    ),
                            ),
                    )
                extraImageUrls = images.mapNotNull { it.paths.thumbnail }
            } catch (ex: Exception) {
                Log.e(TAG, "Exception while fetching gallery (${item.id}) images", ex)
            }
        }
    }

    RootCard(
        item = item,
        modifier =
            modifier
                .padding(0.dp),
        onClick = onClick,
        longClicker = longClicker,
        getFilterAndPosition = getFilterAndPosition,
        uiConfig = uiConfig,
        imageWidth = uniformCardImageSize(GalleryPresenter.CARD_WIDTH.dp / 2, GalleryPresenter.CARD_HEIGHT.dp / 2).first,
        imageHeight = uniformCardImageSize(GalleryPresenter.CARD_WIDTH.dp / 2, GalleryPresenter.CARD_HEIGHT.dp / 2).second,
        imageUrl = imageUrl,
        defaultImageDrawableRes = R.drawable.default_gallery,
        videoUrl = null,
        title = AnnotatedString(item?.name ?: ""),
        subtitle = { focused ->
            Column {
                if (performerSummary.isNotBlank()) {
                    Text(
                        text = performerSummary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.enableMarquee(focused),
                    )
                }
                if (studioDateLine.isNotBlank()) {
                    Text(
                        text = studioDateLine,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        },
        description = {
            IconRowText(
                sfwMode = uiConfig.hideAdultContent,
                dataTypeMap,
                null,
                Modifier
                    .enableMarquee(it)
                    .align(Alignment.Center),
            )
        },
        imageOverlay = {
            ImageOverlay(
                uiConfig.ratingAsStars,
                rating100 = item?.rating100,
                organized = item?.organized == true,
            ) {
                // Studio sits at BottomEnd so the TopEnd corner stays free for the status glyphs
                item?.studio?.let { studio ->
                    val studioImageUrl = studio.image_path
                    if (!uiConfig.showStudioAsText &&
                        studioImageUrl.isNotNullOrBlank() &&
                        !studioImageUrl.contains("default=true")
                    ) {
                        AsyncImage(
                            modifier =
                                Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(4.dp)
                                    .fillMaxWidth(.4f),
                            model = studioImageUrl,
                            contentDescription = studio.name,
                            contentScale = ContentScale.Fit,
                        )
                    } else {
                        Box(
                            modifier =
                                Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(6.dp)
                                    .background(Color(0xA8000000), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 6.dp, vertical = 3.dp),
                        ) {
                            Text(
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                text = studio.name,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        },
        interactionSource = interactionSource,
        extraImageUrls = extraImageUrls,
    )
}

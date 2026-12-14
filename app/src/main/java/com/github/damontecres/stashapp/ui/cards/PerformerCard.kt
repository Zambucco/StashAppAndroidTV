package com.github.damontecres.stashapp.ui.cards

import android.os.Build
import android.util.Log
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.material3.Text
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.api.fragment.PerformerData
import com.github.damontecres.stashapp.data.DataType
import com.github.damontecres.stashapp.navigation.FilterAndPosition
import com.github.damontecres.stashapp.presenters.PerformerPresenter
import com.github.damontecres.stashapp.ui.ComposeUiConfig
import com.github.damontecres.stashapp.ui.components.LongClicker
import com.github.damontecres.stashapp.ui.enableMarquee
import com.github.damontecres.stashapp.util.ageInYears
import com.github.damontecres.stashapp.util.isNotNullOrBlank
import com.github.damontecres.stashapp.util.yearsBetween
import java.util.EnumMap

private const val TAG = "PerformerCard"

@Composable
fun PerformerCard(
    uiConfig: ComposeUiConfig,
    item: PerformerData?,
    onClick: (() -> Unit),
    longClicker: LongClicker<Any>,
    getFilterAndPosition: ((item: Any) -> FilterAndPosition)?,
    modifier: Modifier = Modifier,
    ageOnDate: String? = null,
    interactionSource: MutableInteractionSource? = null,
) {
    val dataTypeMap = EnumMap<DataType, Int>(DataType::class.java)
    item?.let {
        dataTypeMap[DataType.SCENE] = item.scene_count
        dataTypeMap[DataType.TAG] = item.tags.size
        dataTypeMap[DataType.GROUP] = item.group_count
        dataTypeMap[DataType.IMAGE] = item.image_count
        dataTypeMap[DataType.GALLERY] = item.gallery_count
    }

    val title =
        item?.let {
            buildAnnotatedString {
                append(item.name)
                if (item.disambiguation.isNotNullOrBlank()) {
                    withStyle(SpanStyle(fontSize = .75f.em, color = Color.LightGray)) {
                        append(" (")
                        append(item.disambiguation)
                        append(")")
                    }
                }
            }
        } ?: AnnotatedString("")

    val subtitle =
        item?.let {
            if (ageOnDate.isNotNullOrBlank() &&
                item.birthdate.isNotNullOrBlank() &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
            ) {
                val ctx = LocalContext.current
                try {
                    yearsBetween(item.birthdate, ageOnDate)?.let {
                        ctx.getString(
                            R.string.stashapp_media_info_performer_card_age_context,
                            it.toString(),
                            ctx.getString(R.string.stashapp_years_old),
                        )
                    }
                } catch (ex: Exception) {
                    Log.w(TAG, "Exception calculating age", ex)
                    item.birthdate
                }
            } else if (item.birthdate.isNotNullOrBlank() &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
            ) {
                val yearsOldStr = stringResource(R.string.stashapp_years_old)
                "${item.ageInYears} $yearsOldStr"
            } else if (item.birthdate.isNotNullOrBlank()) {
                item.birthdate
            } else {
                ""
            }
        } ?: ""

    // Music & Events (GigVault): band/artist photos tend to be landscape, so use a 3:2 landscape card
    // and a band/singer silhouette instead of Stash's portrait person silhouette
    val musicMode = com.github.damontecres.stashapp.ui.LocalMusicEventsMode.current
    val isBand =
        musicMode &&
            item?.tags?.any { it.slimTagData.name.equals("Band", ignoreCase = true) } == true
    val cardImageWidth =
        if (musicMode) {
            (com.github.damontecres.stashapp.presenters.ScenePresenter.CARD_WIDTH / 2).dp
        } else {
            PerformerPresenter.CARD_WIDTH.dp / 2
        }
    val cardImageHeight =
        if (musicMode) {
            (com.github.damontecres.stashapp.presenters.ScenePresenter.CARD_WIDTH / 3).dp
        } else {
            PerformerPresenter.CARD_HEIGHT.dp / 2
        }
    val effectiveImageUrl =
        if (musicMode && item?.image_path?.contains("default=true") == true) {
            null
        } else {
            item?.image_path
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
        imageWidth = cardImageWidth,
        imageHeight = cardImageHeight,
        imageUrl = effectiveImageUrl,
        defaultImageDrawableRes =
            when {
                !musicMode -> null
                isBand -> R.drawable.default_band
                else -> R.drawable.default_artist
            },
        title = title,
        subtitle = { Text(subtitle) },
        description = {
            IconRowText(
                sfwMode = uiConfig.hideAdultContent,
                dataTypeMap,
                item?.o_counter ?: -1,
                Modifier
                    .enableMarquee(it)
                    .align(Alignment.Center),
            )
        },
        imageOverlay = {
            item?.let {
                ImageOverlay(
                    uiConfig.ratingAsStars,
                    favorite = item.favorite,
                    rating100 = item.rating100,
                )
            }
        },
    )
}

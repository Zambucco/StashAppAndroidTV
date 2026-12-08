package com.github.damontecres.stashapp.ui.cards

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.data.DataType
import com.github.damontecres.stashapp.navigation.FilterAndPosition
import com.github.damontecres.stashapp.presenters.GalleryPresenter
import com.github.damontecres.stashapp.presenters.GroupPresenter
import com.github.damontecres.stashapp.presenters.ImagePresenter
import com.github.damontecres.stashapp.presenters.MarkerPresenter
import com.github.damontecres.stashapp.presenters.PerformerPresenter
import com.github.damontecres.stashapp.presenters.ScenePresenter
import com.github.damontecres.stashapp.presenters.StudioPresenter
import com.github.damontecres.stashapp.presenters.TagPresenter
import com.github.damontecres.stashapp.suppliers.FilterArgs
import com.github.damontecres.stashapp.ui.ComposeUiConfig
import com.github.damontecres.stashapp.ui.components.LongClicker

fun dataTypeImageWidth(dataType: DataType) =
    when (dataType) {
        DataType.GALLERY -> GalleryPresenter.CARD_WIDTH
        DataType.IMAGE -> ImagePresenter.CARD_WIDTH
        DataType.MARKER -> MarkerPresenter.CARD_WIDTH
        DataType.GROUP -> GroupPresenter.CARD_WIDTH
        DataType.PERFORMER -> PerformerPresenter.CARD_WIDTH
        DataType.SCENE -> ScenePresenter.CARD_WIDTH
        DataType.STUDIO -> StudioPresenter.CARD_WIDTH
        DataType.TAG -> TagPresenter.CARD_WIDTH
    }

fun dataTypeImageHeight(dataType: DataType) =
    when (dataType) {
        DataType.GALLERY -> GalleryPresenter.CARD_HEIGHT
        DataType.IMAGE -> ImagePresenter.CARD_HEIGHT
        DataType.MARKER -> MarkerPresenter.CARD_HEIGHT
        DataType.GROUP -> GroupPresenter.CARD_HEIGHT
        DataType.PERFORMER -> PerformerPresenter.CARD_HEIGHT
        DataType.SCENE -> ScenePresenter.CARD_HEIGHT
        DataType.STUDIO -> StudioPresenter.CARD_HEIGHT
        DataType.TAG -> TagPresenter.CARD_HEIGHT
    }

@Composable
fun ViewAllCard(
    filter: FilterArgs,
    itemOnClick: (Any) -> Unit,
    longClicker: LongClicker<Any>,
    getFilterAndPosition: ((item: Any) -> FilterAndPosition)?,
    uiConfig: ComposeUiConfig,
    modifier: Modifier = Modifier,
) {
    val width = dataTypeImageWidth(filter.dataType)
    val height = dataTypeImageHeight(filter.dataType)

    RootCard(
        item = filter,
        modifier =
            modifier
                .padding(0.dp),
        onClick = {
            itemOnClick(filter)
        },
        longClicker = longClicker,
        getFilterAndPosition = getFilterAndPosition,
        uiConfig = uiConfig,
        imageWidth = width.dp / 2,
        imageContent = {
            Image(
                imageVector = ImageVector.vectorResource(id = R.drawable.baseline_camera_indoor_48),
                contentDescription = "",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
        },
        imageHeight = height.dp / 2,
        imageUrl = null,
        videoUrl = null,
        title = AnnotatedString(stringResource(R.string.stashapp_view_all)),
        subtitle = {
            Text("")
        },
        description = {
            Text("")
        },
    )
}

/**
 * Trailing card of the Continue Watching home row that opens the "Clear all" confirmation.
 * While clearing runs, [clearedCount] is non-null: the card shows progress and ignores clicks.
 */
@Composable
fun ClearAllCard(
    clearedCount: Int?,
    onClick: () -> Unit,
    uiConfig: ComposeUiConfig,
    modifier: Modifier = Modifier,
) {
    val width = dataTypeImageWidth(DataType.SCENE)
    val height = dataTypeImageHeight(DataType.SCENE)
    val clearing = clearedCount != null
    RootCard(
        item = null,
        modifier = modifier.padding(0.dp),
        onClick = { if (!clearing) onClick() },
        longClicker = { _, _ -> },
        getFilterAndPosition = null,
        uiConfig = uiConfig,
        imageWidth = width.dp / 2,
        imageHeight = height.dp / 2,
        imageContent = {
            Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = if (clearing) 0.4f else 1f),
                modifier = Modifier.fillMaxSize().padding(24.dp),
            )
        },
        title =
            AnnotatedString(
                if (clearing) {
                    stringResource(R.string.continue_watching_clearing, clearedCount)
                } else {
                    stringResource(R.string.continue_watching_clear_all)
                },
            ),
        subtitle = { Text("") },
        description = { Text("") },
        menuKeyOpensActions = false,
    )
}

/**
 * Focusable empty state of the Continue Watching home row, so the section stays reachable with the
 * D-pad (and focus has somewhere to land after "Clear all")
 */
@Composable
fun ContinueWatchingEmptyCard(
    uiConfig: ComposeUiConfig,
    modifier: Modifier = Modifier,
) {
    val width = dataTypeImageWidth(DataType.SCENE)
    val height = dataTypeImageHeight(DataType.SCENE)
    RootCard(
        item = null,
        modifier = modifier.padding(0.dp),
        onClick = {},
        longClicker = { _, _ -> },
        getFilterAndPosition = null,
        uiConfig = uiConfig,
        imageWidth = width.dp / 2,
        imageHeight = height.dp / 2,
        imageContent = {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxSize().padding(24.dp),
            )
        },
        title = AnnotatedString(stringResource(R.string.continue_watching_empty)),
        subtitle = { Text(stringResource(R.string.continue_watching_empty_hint)) },
        description = { Text("") },
        menuKeyOpensActions = false,
    )
}

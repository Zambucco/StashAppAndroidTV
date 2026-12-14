package com.github.damontecres.stashapp.ui.components

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.api.fragment.PerformerData
import com.github.damontecres.stashapp.api.fragment.StashData
import com.github.damontecres.stashapp.api.fragment.TagData
import com.github.damontecres.stashapp.data.DataType
import com.github.damontecres.stashapp.filter.extractTitle
import com.github.damontecres.stashapp.navigation.Destination
import com.github.damontecres.stashapp.ui.ComposeUiConfig
import com.github.damontecres.stashapp.ui.FontAwesome
import com.github.damontecres.stashapp.ui.compat.Button
import com.github.damontecres.stashapp.ui.components.prefs.compactHeaderTypesWith
import com.github.damontecres.stashapp.ui.components.prefs.isCompactHeader
import com.github.damontecres.stashapp.ui.components.scene.AddRemove
import com.github.damontecres.stashapp.ui.pages.DialogParams
import com.github.damontecres.stashapp.ui.pages.SearchForDialog
import com.github.damontecres.stashapp.ui.pages.SearchForParams
import com.github.damontecres.stashapp.ui.titleCount
import com.github.damontecres.stashapp.util.customFieldEntries
import com.github.damontecres.stashapp.util.isNotNullOrBlank
import com.github.damontecres.stashapp.util.preferences
import com.github.damontecres.stashapp.util.updateInterfacePreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Composable
fun ItemDetails(
    uiConfig: ComposeUiConfig,
    imageUrl: String?,
    tableRows: List<TableRow>,
    itemOnClick: ItemOnClicker<Any>,
    longClicker: LongClicker<Any>,
    onEdit: (EditItem) -> Unit,
    editableTypes: Set<DataType>,
    modifier: Modifier = Modifier,
    favorite: Boolean? = null,
    favoriteClick: (() -> Unit)? = null,
    rating100: Int? = null,
    rating100Click: ((rating100: Int) -> Unit)? = null,
    basicItemInfo: BasicItemInfo? = null,
    tags: List<TagData>? = null,
    performers: List<PerformerData>? = null,
    onDelete: (() -> Unit)? = null,
    onTagClick: (() -> Unit)? = null,
    tagButtonFocusRequester: FocusRequester? = null,
    stashBoxLabel: String? = null,
    onStashBoxClick: (() -> Unit)? = null,
    extraEditItems: List<DialogItem> = emptyList(),
    customFields: Any? = null,
    dataType: DataType? = null,
    extraHeaderButtons: (@Composable RowScope.() -> Unit)? = null,
    // Rows shown straight under the header buttons, above the details and tags (eg a band's line-up)
    topContent: (LazyListScope.() -> Unit)? = null,
    bodyContent: (LazyListScope.() -> Unit)? = null,
) {
    val context = LocalContext.current
    val moreInfoEntries = remember(customFields) { customFieldEntries(customFields) }
    val focusManager = LocalFocusManager.current
    val compactHeader = rememberCompactHeader(dataType, uiConfig)
    val compact = compactHeader.compact

    var showDialog by remember { mutableStateOf<DialogParams?>(null) }
    var searchForDataType by remember { mutableStateOf<SearchForParams?>(null) }

    val removeLongClicker =
        remember(uiConfig.readOnlyModeDisabled, editableTypes, onEdit) {
            LongClicker<Any> { item, filterAndPosition ->
                item as StashData
                val dataType = Destination.getDataType(item)
                showDialog =
                    DialogParams(
                        title = extractTitle(item) ?: "",
                        fromLongClick = true,
                        items =
                            buildList {
                                add(
                                    DialogItem(
                                        context.getString(R.string.go_to),
                                        Icons.Default.PlayArrow,
                                    ) {
                                        itemOnClick.onClick(
                                            item,
                                            filterAndPosition,
                                        )
                                    },
                                )
                                if (uiConfig.readOnlyModeDisabled && dataType in editableTypes) {
                                    add(
                                        DialogItem(
                                            onClick = {
                                                focusManager.moveFocus(FocusDirection.Previous)
                                                onEdit.invoke(
                                                    EditItem(
                                                        item.id,
                                                        dataType,
                                                        AddRemove.REMOVE,
                                                    ),
                                                )
                                            },
                                            headlineContent = {
                                                Text(stringResource(R.string.stashapp_actions_remove))
                                            },
                                            leadingContent = {
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = stringResource(R.string.stashapp_actions_remove),
                                                    tint = Color.Red,
                                                )
                                            },
                                            isDestructive = true,
                                        ),
                                    )
                                }
                            },
                    )
            }
        }

    Row(
        modifier =
            modifier
                .fillMaxSize(),
    ) {
        if (imageUrl.isNotNullOrBlank()) {
            AsyncImage(
                modifier =
                    Modifier
                        .padding(12.dp)
                        .fillMaxWidth(.5f)
                        .fillMaxHeight(),
                model =
                    ImageRequest
                        .Builder(LocalContext.current)
                        .data(imageUrl)
                        .crossfade(false)
                        .build(),
                contentDescription = null,
                contentScale = ContentScale.Fit,
            )
        }
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(top = 16.dp),
            modifier = Modifier.padding(12.dp),
        ) {
            // Stable key so that toggling compact mode keeps focus on the toggle button (R3)
            item(key = "item_details_header") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    itemVerticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier,
                ) {
                    if (favorite != null && favoriteClick != null) {
                        // Same pill size/style as the Edit button (was a displayLarge-sized heart glyph)
                        Button(
                            onClick = favoriteClick,
                            contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                        ) {
                            if (favorite) {
                                Icon(
                                    imageVector = Icons.Default.Favorite,
                                    contentDescription = null,
                                    tint = Color.Red,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.FavoriteBorder,
                                    contentDescription = null,
                                )
                            }
                            Spacer(Modifier.size(8.dp))
                            Text(
                                text = if (favorite) "Favourited" else "Favourite",
                                style = MaterialTheme.typography.titleSmall,
                            )
                        }
                    }
                    if (uiConfig.readOnlyModeDisabled && (editableTypes.isNotEmpty() || extraEditItems.isNotEmpty())) {
                        EditButton(
                            onClick = {
                                val baseItems =
                                    extraEditItems +
                                        buildEditList(context, editableTypes) {
                                            searchForDataType = it
                                        }
                                val allItems =
                                    if (DataType.PERFORMER in editableTypes && !performers.isNullOrEmpty()) {
                                        baseItems +
                                            DialogItem(
                                                onClick = {
                                                    showDialog =
                                                        DialogParams(
                                                            fromLongClick = false,
                                                            title = context.getString(R.string.remove_performer),
                                                            items =
                                                                performers.map { perf ->
                                                                    DialogItem(
                                                                        onClick = {
                                                                            onEdit.invoke(
                                                                                EditItem(
                                                                                    perf.id,
                                                                                    DataType.PERFORMER,
                                                                                    AddRemove.REMOVE,
                                                                                ),
                                                                            )
                                                                        },
                                                                        headlineContent = { Text(perf.name) },
                                                                        leadingContent = {
                                                                            Icon(
                                                                                imageVector = Icons.Default.Delete,
                                                                                contentDescription = stringResource(R.string.remove_performer),
                                                                                tint = Color.Red,
                                                                            )
                                                                        },
                                                                    )
                                                                },
                                                        )
                                                },
                                                headlineContent = {
                                                    Text(context.getString(R.string.remove_performer))
                                                },
                                                leadingContent = {
                                                    Icon(
                                                        imageVector = Icons.Default.Delete,
                                                        contentDescription = stringResource(R.string.remove_performer),
                                                        tint = Color.Red,
                                                    )
                                                },
                                            )
                                    } else {
                                        baseItems
                                    }
                                showDialog =
                                    DialogParams(
                                        false,
                                        context.getString(R.string.stashapp_actions_edit),
                                        allItems,
                                    )
                            },
                        )
                    }
                    if (uiConfig.readOnlyModeDisabled && onTagClick != null) {
                        Button(
                            onClick = onTagClick,
                            contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                            modifier =
                                if (tagButtonFocusRequester != null) {
                                    Modifier.focusRequester(tagButtonFocusRequester)
                                } else {
                                    Modifier
                                },
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = stringResource(R.string.tag_performer),
                            )
                            Spacer(Modifier.size(8.dp))
                            Text(
                                text = stringResource(R.string.tagger_button),
                                style = MaterialTheme.typography.titleSmall,
                            )
                        }
                    }
                    if (onStashBoxClick != null) {
                        Button(
                            onClick = onStashBoxClick,
                            contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                        ) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = stashBoxLabel ?: stringResource(R.string.performer_stashdb_scenes),
                            )
                            Spacer(Modifier.size(8.dp))
                            Text(
                                text = stashBoxLabel ?: stringResource(R.string.performer_stashdb_scenes),
                                style = MaterialTheme.typography.titleSmall,
                            )
                        }
                    }
                    extraHeaderButtons?.invoke(this)
                    if (uiConfig.readOnlyModeDisabled && onDelete != null) {
                        Button(
                            onClick = onDelete,
                            colors =
                                ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.errorContainer,
                                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                ),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = stringResource(R.string.stashapp_actions_delete),
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                    }
                    if (dataType != null) {
                        CompactHeaderToggleButton(
                            compact = compact,
                            onClick = compactHeader.toggle,
                        )
                    }
                }
            }
            topContent?.invoke(this)
            if (rating100Click != null) {
                item(key = "item_details_rating") {
                    Rating100(
                        rating100 = rating100 ?: 0,
                        uiConfig = uiConfig,
                        onRatingChange = rating100Click,
                        enabled = uiConfig.readOnlyModeDisabled,
                        modifier =
                            Modifier
                                .height(ratingBarHeight)
                                .padding(start = 0.dp),
                    )
                }
            }
            items(visibleDetailRows(tableRows, compact)) { row ->
                TableRowComposable(row)
            }

            if (!compact && !tags.isNullOrEmpty()) {
                item {
                    ItemsRow(
                        title = titleCount(R.string.stashapp_tags, tags),
                        items = tags,
                        uiConfig = uiConfig,
                        itemOnClick = itemOnClick,
                        longClicker = removeLongClicker,
                        modifier =
                            Modifier
                                .padding(top = 12.dp)
                                .animateItem(),
                    )
                }
            }

            if (!compact && !performers.isNullOrEmpty()) {
                item {
                    ItemsRow(
                        title = titleCount(R.string.stashapp_performers, performers),
                        items = performers,
                        uiConfig = uiConfig,
                        itemOnClick = itemOnClick,
                        longClicker = removeLongClicker,
                        modifier =
                            Modifier
                                .padding(top = 12.dp)
                                .animateItem(),
                    )
                }
            }

            bodyContent?.invoke(this)

            if (!compact) {
                moreInfoSection(moreInfoEntries)
            }

            basicItemInfo?.takeIf { !compact }?.let {
                item {
                    ItemDetailsFooter(
                        id = it.id,
                        createdAt = it.createdAt?.toString(),
                        updatedAt = it.updatedAt?.toString(),
                        modifier =
                            Modifier
                                .padding(top = 32.dp)
                                .fillMaxWidth(),
                    )
                }
            }
        }
    }

    showDialog?.let { params ->
        DialogPopup(
            showDialog = true,
            title = params.title,
            dialogItems = params.items,
            onDismissRequest = { showDialog = null },
            waitToLoad = params.fromLongClick,
        )
    }
    SearchForDialog(
        show = searchForDataType != null,
        dataType = searchForDataType?.dataType ?: DataType.TAG,
        onItemClick = { item ->
            onEdit?.invoke(EditItem(item.id, searchForDataType!!.dataType, AddRemove.ADD))
            searchForDataType = null
        },
        onDismissRequest = { searchForDataType = null },
        dialogTitle = showDialog?.title,
        dismissOnClick = false,
        uiConfig = uiConfig,
    )
}

/**
 * Number of table rows still shown when a details header is compact
 */
const val COMPACT_HEADER_ROW_COUNT = 3

/**
 * The table rows to show: all of them, or only the first [COMPACT_HEADER_ROW_COUNT] when [compact]
 */
fun <T> visibleDetailRows(
    rows: List<T>,
    compact: Boolean,
): List<T> = if (compact) rows.take(COMPACT_HEADER_ROW_COUNT) else rows

/**
 * Whether a details header is compact, and how to toggle it
 */
class CompactHeaderState(
    val compact: Boolean,
    val toggle: () -> Unit,
)

/**
 * Reads the per-[DataType] compact header preference (local to this device) and provides a toggle that persists it.
 *
 * If [dataType] is null, the header is never compact and toggling does nothing.
 */
@Composable
fun rememberCompactHeader(
    dataType: DataType?,
    uiConfig: ComposeUiConfig,
): CompactHeaderState {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefsFlow = remember(context) { context.preferences.data }
    val prefs by prefsFlow.collectAsState(initial = uiConfig.preferences)
    val compact = dataType != null && prefs.interfacePreferences.isCompactHeader(dataType)
    return remember(dataType, compact) {
        CompactHeaderState(compact) {
            if (dataType != null) {
                scope.launch(Dispatchers.IO) {
                    context.preferences.updateData { current ->
                        current.updateInterfacePreferences {
                            val newTypes =
                                compactHeaderTypesWith(
                                    compactHeaderTypesList,
                                    dataType,
                                    !compactHeaderTypesList.contains(dataType.name),
                                )
                            clearCompactHeaderTypes()
                            addAllCompactHeaderTypes(newTypes)
                        }
                    }
                }
            }
        }
    }
}

/**
 * The "Show more" / "Show less" button at the end of a details header
 */
@Composable
fun CompactHeaderToggleButton(
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = stringResource(if (compact) R.string.details_show_more else R.string.details_show_less)
    Button(
        onClick = onClick,
        contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
        modifier = modifier,
    ) {
        Icon(
            imageVector = if (compact) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowUp,
            contentDescription = null,
        )
        Spacer(Modifier.size(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
        )
    }
}

data class BasicItemInfo(
    val id: String,
    val createdAt: Any?,
    val updatedAt: Any?,
)

@Composable
fun ItemDetailsFooter(
    id: String,
    createdAt: String?,
    updatedAt: String?,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.Start),
    ) {
        CreatedTimestamp(createdAt)
        UpdatedTimestamp(updatedAt)
        TitleValueText(stringResource(R.string.id), id)
    }
}

data class EditItem(
    val id: String,
    val dataType: DataType,
    val action: AddRemove,
)

fun buildEditList(
    context: Context,
    editableTypes: Set<DataType>,
    onClick: (SearchForParams) -> Unit,
) = buildList {
    if (DataType.TAG in editableTypes) {
        add(
            DialogItem(
                context.getString(R.string.add_tag),
                DataType.TAG.iconStringId,
            ) {
                onClick.invoke(SearchForParams(DataType.TAG))
            },
        )
    }
    if (DataType.PERFORMER in editableTypes) {
        add(
            DialogItem(
                context.getString(R.string.add_performer),
                DataType.PERFORMER.iconStringId,
            ) {
                onClick.invoke(SearchForParams(DataType.PERFORMER))
            },
        )
    }

    if (DataType.STUDIO in editableTypes) {
        add(
            DialogItem(
                context.getString(R.string.set_studio),
                DataType.STUDIO.iconStringId,
            ) {
                onClick.invoke(SearchForParams(DataType.STUDIO))
            },
        )
    }
    if (DataType.GROUP in editableTypes) {
        add(
            DialogItem(
                context.getString(R.string.add_group),
                DataType.GROUP.iconStringId,
            ) {
                onClick.invoke(SearchForParams(DataType.GROUP))
            },
        )
    }
    if (DataType.GALLERY in editableTypes) {
        add(
            DialogItem(
                context.getString(R.string.add_gallery),
                DataType.GALLERY.iconStringId,
            ) {
                onClick.invoke(SearchForParams(DataType.GALLERY))
            },
        )
    }
}

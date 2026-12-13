package com.github.damontecres.stashapp.ui.pages

import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.api.fragment.PerformerData
import com.github.damontecres.stashapp.api.type.SceneFilterType
import com.github.damontecres.stashapp.data.DataType
import com.github.damontecres.stashapp.navigation.Destination
import com.github.damontecres.stashapp.navigation.NavigationManagerCompose
import com.github.damontecres.stashapp.suppliers.FilterArgs
import com.github.damontecres.stashapp.ui.ComposeUiConfig
import com.github.damontecres.stashapp.ui.FilterViewModel
import com.github.damontecres.stashapp.ui.compat.FilterChipButton
import com.github.damontecres.stashapp.ui.compat.isNotTvDevice
import com.github.damontecres.stashapp.ui.dataTypePluralName
import com.github.damontecres.stashapp.ui.components.BatchSceneTaggerDialog
import com.github.damontecres.stashapp.ui.components.CircularProgress
import com.github.damontecres.stashapp.ui.components.CreateFilter
import com.github.damontecres.stashapp.ui.components.DialogItem
import com.github.damontecres.stashapp.ui.components.DialogPopup
import com.github.damontecres.stashapp.ui.components.FilterUiMode
import com.github.damontecres.stashapp.ui.components.ItemOnClicker
import com.github.damontecres.stashapp.ui.components.LongClicker
import com.github.damontecres.stashapp.ui.components.StashGridControls
import com.github.damontecres.stashapp.ui.components.main.MainPagePerformerDetails
import com.github.damontecres.stashapp.util.SceneQuickFilter
import com.github.damontecres.stashapp.util.StashServer
import com.github.damontecres.stashapp.util.applySceneQuickFilter
import com.github.damontecres.stashapp.util.findFavouriteTagId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun FilterPage(
    server: StashServer,
    navigationManager: NavigationManagerCompose,
    initialFilter: FilterArgs,
    scrollToNextPage: Boolean,
    uiConfig: ComposeUiConfig,
    itemOnClick: ItemOnClicker<Any>,
    longClicker: LongClicker<Any>,
    modifier: Modifier = Modifier,
    onUpdateTitle: ((AnnotatedString) -> Unit)? = null,
    refreshTrigger: Int = 0,
    viewModel: FilterViewModel = viewModel(),
) {
    if (viewModel.currentFilter == null) {
        // If the view model is populated, don't do it again
        LaunchedEffect(server, initialFilter) {
            viewModel.setFilter(server, initialFilter, uiConfig.cardSettings.columns)
        }
    }
    var lastHandledRefresh by remember { mutableIntStateOf(refreshTrigger) }
    LaunchedEffect(refreshTrigger) {
        if (refreshTrigger != lastHandledRefresh) {
            lastHandledRefresh = refreshTrigger
            viewModel.refresh()
        }
    }
    val pager by viewModel.pager.observeAsState()

    var selectedQuickFilter by rememberSaveable(initialFilter) {
        mutableStateOf(SceneQuickFilter.ALL)
    }
    var baseObjectFilter by remember(initialFilter) {
        mutableStateOf(initialFilter.objectFilter as? SceneFilterType)
    }
    var favouriteTagId by remember(server) { mutableStateOf<String?>(null) }

    val activeDataType = pager?.filter?.dataType ?: initialFilter.dataType
    LaunchedEffect(server, activeDataType) {
        if (activeDataType == DataType.SCENE && favouriteTagId == null) {
            favouriteTagId =
                try {
                    withContext(Dispatchers.IO) {
                        findFavouriteTagId(server)
                    }
                } catch (_: Exception) {
                    null
                }
        }
    }

    val initialPosition =
        if (scrollToNextPage) {
            uiConfig.preferences.searchPreferences.maxResults
        } else {
            0
        }
    val showPerformerHeader = false
    var focusedPerformer by remember(pager) { mutableStateOf<PerformerData?>(null) }

    Column(
        modifier = modifier,
    ) {
        val title = pager?.filter?.name ?: dataTypePluralName(initialFilter.dataType)
        if (onUpdateTitle != null) {
            LaunchedEffect(title) { onUpdateTitle.invoke(AnnotatedString(title)) }
        }
        if (showPerformerHeader) {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(156.dp)
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .focusProperties { canFocus = false },
            ) {
                val performer = focusedPerformer
                if (performer != null) {
                    MainPagePerformerDetails(
                        perf = performer,
                        uiConfig = uiConfig,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.align(Alignment.TopEnd),
                    )
                } else {
                    ProvideTextStyle(MaterialTheme.typography.displayMedium) {
                        Text(
                            modifier = Modifier.align(Alignment.Center),
                            text = title,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }
            }
        }
        var showQuickFilterDialog by remember { mutableStateOf(false) }
        var showBatchTaggerDialog by remember { mutableStateOf(false) }
        val applyQuickFilter: (SceneQuickFilter) -> Unit = { quickFilter ->
            selectedQuickFilter = quickFilter
            val current = viewModel.currentFilter ?: initialFilter
            val updatedObjectFilter =
                applySceneQuickFilter(
                    baseFilter = baseObjectFilter,
                    quickFilter = quickFilter,
                    favouriteTagId = favouriteTagId,
                )
            viewModel.setFilter(
                server,
                current.copy(objectFilter = updatedObjectFilter),
                uiConfig.cardSettings.columns,
            )
        }
        if (pager != null) {
            StashGridControls(
                modifier = Modifier,
                uiConfig = uiConfig,
                server = server,
                pager = pager!!,
                filterUiMode = FilterUiMode.SAVED_FILTERS,
                createFilter = {
                    val dataType = initialFilter.dataType
                    val currentFilter = viewModel.currentFilter
                    when (it) {
                        CreateFilter.FROM_CURRENT -> {
                            navigationManager.navigate(
                                Destination.CreateFilter(
                                    dataType,
                                    currentFilter,
                                ),
                            )
                        }

                        CreateFilter.NEW_FILTER -> {
                            navigationManager.navigate(
                                Destination.CreateFilter(
                                    dataType,
                                    null,
                                ),
                            )
                        }
                    }
                },
                itemOnClick = itemOnClick,
                longClicker = longClicker,
                initialPosition = initialPosition,
                updateFilter = { newFilter ->
                    val prev = viewModel.currentFilter
                    if (newFilter.name != prev?.name || newFilter.objectFilter != prev?.objectFilter) {
                        baseObjectFilter = newFilter.objectFilter as? SceneFilterType
                        selectedQuickFilter = SceneQuickFilter.ALL
                    }
                    viewModel.setFilter(server, newFilter, uiConfig.cardSettings.columns)
                },
                letterPosition = viewModel::findLetterPosition,
                requestFocus = true,
                onRefresh = { viewModel.refresh() },
                onItemFocused =
                    if (showPerformerHeader) {
                        { item ->
                            if (item is PerformerData) {
                                focusedPerformer = item
                            } else if ((pager?.size ?: 0) <= 0) {
                                focusedPerformer = null
                            }
                        }
                    } else {
                        null
                    },
                inlineTitle = if (!showPerformerHeader && onUpdateTitle == null) title else null,
                leadingControls =
                    if (activeDataType == DataType.SCENE) {
                        { rowFocusRequester, gridFocusRequester ->
                            sceneQuickFilterToolbarItems(
                                selected = selectedQuickFilter,
                                rowFocusRequester = rowFocusRequester,
                                gridFocusRequester = gridFocusRequester,
                                onOpenPicker = { showQuickFilterDialog = true },
                            )
                            if (uiConfig.readOnlyModeDisabled && !uiConfig.hideAdultContent) {
                                item(key = "batch_tagger_btn") {
                                    FilterChipButton(
                                        label = stringResource(R.string.batch_tagger_button),
                                        selected = false,
                                        onClick = { showBatchTaggerDialog = true },
                                        modifier = Modifier.focusProperties { down = gridFocusRequester },
                                    )
                                }
                            }
                        }
                    } else {
                        null
                    },
            )
            if (activeDataType == DataType.SCENE) {
                SceneQuickFilterPickerDialog(
                    show = showQuickFilterDialog,
                    selected = selectedQuickFilter,
                    onSelect = applyQuickFilter,
                    onDismissRequest = { showQuickFilterDialog = false },
                )
                if (showBatchTaggerDialog) {
                    BatchSceneTaggerDialog(
                        server = server,
                        initialSceneFilter = viewModel.currentFilter?.objectFilter as? SceneFilterType,
                        initialFilterLabel = title,
                        onDismissRequest = { showBatchTaggerDialog = false },
                        onCompleted = { viewModel.refresh() },
                    )
                }
            }
        } else {
            CircularProgress()
        }
    }
}

internal fun sceneQuickFilterLabelRes(filter: SceneQuickFilter): Int =
    when (filter) {
        SceneQuickFilter.ALL -> R.string.all
        SceneQuickFilter.UNWATCHED -> R.string.filter_unwatched
        SceneQuickFilter.WATCHED -> R.string.filter_watched
        SceneQuickFilter.FAVOURITES -> R.string.filter_favourites
        SceneQuickFilter.MARKERS -> R.string.filter_markers
    }

internal fun LazyListScope.sceneQuickFilterToolbarItems(
    selected: SceneQuickFilter,
    rowFocusRequester: FocusRequester,
    gridFocusRequester: FocusRequester,
    onOpenPicker: () -> Unit,
) {
    item(key = "qf_dropdown") {
        val activeLabel = stringResource(sceneQuickFilterLabelRes(selected))
        FilterChipButton(
            label = "Show: $activeLabel ▾",
            selected = selected != SceneQuickFilter.ALL,
            onClick = onOpenPicker,
            modifier =
                Modifier
                    .focusRequester(rowFocusRequester)
                    .focusProperties { down = gridFocusRequester },
        )
    }
}

@Composable
internal fun SceneQuickFilterPickerDialog(
    show: Boolean,
    selected: SceneQuickFilter,
    onSelect: (SceneQuickFilter) -> Unit,
    onDismissRequest: () -> Unit,
) {
    val choices =
        listOf(
            SceneQuickFilter.ALL,
            SceneQuickFilter.UNWATCHED,
            SceneQuickFilter.WATCHED,
            SceneQuickFilter.FAVOURITES,
            SceneQuickFilter.MARKERS,
        )
    val labels = choices.map { it to stringResource(sceneQuickFilterLabelRes(it)) }
    DialogPopup(
        showDialog = show,
        title = "Show scenes",
        dialogItems =
            labels.map { (filter, label) ->
                DialogItem(
                    headlineContent = { Text(label) },
                    trailingContent =
                        if (selected == filter) {
                            { Icon(Icons.Default.Check, contentDescription = null) }
                        } else {
                            null
                        },
                    onClick = { onSelect(filter) },
                )
            },
        onDismissRequest = onDismissRequest,
        waitToLoad = false,
    )
}

@Composable
internal fun SceneQuickFilterBar(
    selected: SceneQuickFilter,
    onSelect: (SceneQuickFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val entries =
        listOf(
            SceneQuickFilter.ALL to stringResource(R.string.all),
            SceneQuickFilter.UNWATCHED to stringResource(R.string.filter_unwatched),
            SceneQuickFilter.WATCHED to stringResource(R.string.filter_watched),
            SceneQuickFilter.FAVOURITES to stringResource(R.string.filter_favourites),
            SceneQuickFilter.MARKERS to stringResource(R.string.filter_markers),
        )
    LazyRow(
        modifier = modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 4.dp),
    ) {
        items(entries, key = { it.first }) { (filter, label) ->
            FilterChipButton(
                label = label,
                selected = selected == filter,
                onClick = { onSelect(filter) },
            )
        }
    }
}

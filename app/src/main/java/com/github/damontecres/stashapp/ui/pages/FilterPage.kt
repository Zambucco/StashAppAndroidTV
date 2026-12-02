package com.github.damontecres.stashapp.ui.pages

import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.ProvideTextStyle
import androidx.tv.material3.Text
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.api.type.SceneFilterType
import com.github.damontecres.stashapp.data.DataType
import com.github.damontecres.stashapp.navigation.Destination
import com.github.damontecres.stashapp.navigation.NavigationManagerCompose
import com.github.damontecres.stashapp.suppliers.FilterArgs
import com.github.damontecres.stashapp.ui.ComposeUiConfig
import com.github.damontecres.stashapp.ui.FilterViewModel
import com.github.damontecres.stashapp.ui.compat.FilterChipButton
import com.github.damontecres.stashapp.ui.components.CircularProgress
import com.github.damontecres.stashapp.ui.components.CreateFilter
import com.github.damontecres.stashapp.ui.components.FilterUiMode
import com.github.damontecres.stashapp.ui.components.ItemOnClicker
import com.github.damontecres.stashapp.ui.components.LongClicker
import com.github.damontecres.stashapp.ui.components.StashGridControls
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
    LaunchedEffect(refreshTrigger) {
        if (refreshTrigger > 0) {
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
    Column(
        modifier = modifier,
    ) {
        val title = pager?.filter?.name ?: stringResource(initialFilter.dataType.pluralStringId)
        if (onUpdateTitle == null) {
            ProvideTextStyle(MaterialTheme.typography.displayMedium) {
                Text(
                    modifier = Modifier.fillMaxWidth(),
                    text = title,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
        } else {
            LaunchedEffect(title) { onUpdateTitle.invoke(AnnotatedString(title)) }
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
                topHeader =
                    if (activeDataType == DataType.SCENE) {
                        { downFocusRequester ->
                            SceneQuickFilterBar(
                                selected = selectedQuickFilter,
                                onSelect = { quickFilter ->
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
                                },
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .focusGroup()
                                        .focusProperties { down = downFocusRequester },
                            )
                        }
                    } else {
                        null
                    },
            )
        } else {
            CircularProgress()
        }
    }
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

package com.github.damontecres.stashapp.ui.pages

import android.util.Log
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.api.type.SortDirectionEnum
import com.github.damontecres.stashapp.data.DataType
import com.github.damontecres.stashapp.data.SortAndDirection
import com.github.damontecres.stashapp.data.SortOption
import com.github.damontecres.stashapp.data.StashFindFilter
import com.github.damontecres.stashapp.navigation.FilterAndPosition
import com.github.damontecres.stashapp.navigation.NavigationManager
import com.github.damontecres.stashapp.suppliers.FilterArgs
import com.github.damontecres.stashapp.ui.ComposeUiConfig
import com.github.damontecres.stashapp.ui.cards.StashCard
import com.github.damontecres.stashapp.ui.compat.FilterChipButton
import com.github.damontecres.stashapp.ui.dataTypePluralName
import com.github.damontecres.stashapp.ui.components.CircularProgress
import com.github.damontecres.stashapp.ui.components.ItemOnClicker
import com.github.damontecres.stashapp.ui.components.LongClicker
import com.github.damontecres.stashapp.ui.components.RegisterScrollToTop
import com.github.damontecres.stashapp.ui.components.RowColumn
import com.github.damontecres.stashapp.ui.components.SearchEditTextBox
import com.github.damontecres.stashapp.ui.tryRequestFocus
import com.github.damontecres.stashapp.ui.util.OneTimeLaunchedEffect
import com.github.damontecres.stashapp.ui.util.ifElse
import com.github.damontecres.stashapp.util.FrontPageParser
import com.github.damontecres.stashapp.util.QueryEngine
import com.github.damontecres.stashapp.util.StashServer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class SearchViewModel : ViewModel() {
    private var server: StashServer? = null
    private var currentQuery = ""
    private var currentCategory: DataType? = null
    private var searchJob: Job? = null

    val selectedCategory = MutableStateFlow<DataType?>(null)
    val isSearching = MutableStateFlow(false)

    val scenes = MutableLiveData<List<Any>>(listOf())
    val groups = MutableLiveData<List<Any>>(listOf())
    val markers = MutableLiveData<List<Any>>(listOf())
    val performers = MutableLiveData<List<Any>>(listOf())
    val studios = MutableLiveData<List<Any>>(listOf())
    val tags = MutableLiveData<List<Any>>(listOf())
    val images = MutableLiveData<List<Any>>(listOf())
    val galleries = MutableLiveData<List<Any>>(listOf())

    val mapping =
        mapOf(
            DataType.SCENE to scenes,
            DataType.GROUP to groups,
            DataType.MARKER to markers,
            DataType.PERFORMER to performers,
            DataType.STUDIO to studios,
            DataType.TAG to tags,
            DataType.IMAGE to images,
            DataType.GALLERY to galleries,
        )

    fun init(
        server: StashServer,
        initialQuery: String,
        perPage: Int,
    ) {
        this.server = server
        search(initialQuery, perPage)
    }

    fun selectCategory(
        category: DataType?,
        perPage: Int,
    ) {
        selectedCategory.value = category
        if (currentQuery.isNotBlank()) {
            search(
                query = currentQuery,
                perPage = perPage,
                category = category,
                debounceMs = 0L,
                force = true,
            )
        } else if (category != null) {
            mapping.forEach { (type, liveData) ->
                if (type != category) {
                    liveData.postValue(emptyList())
                }
            }
        }
    }

    fun search(
        query: String,
        perPage: Int,
        category: DataType? = selectedCategory.value,
        debounceMs: Long = 0L,
        force: Boolean = false,
    ) {
        val trimmed = query.trim()
        searchJob?.cancel()

        if (trimmed.isBlank()) {
            currentQuery = ""
            currentCategory = category
            isSearching.value = false
            mapping.values.forEach { it.postValue(emptyList()) }
            return
        }

        if (!force && trimmed == currentQuery && category == currentCategory) {
            return
        }

        currentQuery = trimmed
        currentCategory = category
        val activeServer = this.server ?: return
        val effectivePerPage = if (category != null) perPage.coerceIn(1, 50) else perPage.coerceIn(1, 20)

        searchJob =
            viewModelScope.launch(Dispatchers.IO) {
                if (debounceMs > 0L) {
                    delay(debounceMs)
                }
                if (!isActive) return@launch

                isSearching.value = true
                mapping.values.forEach { it.postValue(emptyList()) }

                val typesToSearch = if (category != null) listOf(category) else DataType.entries
                val queryEngine = QueryEngine(activeServer)

                try {
                    coroutineScope {
                        typesToSearch.forEach { dataType ->
                            launch {
                                val data = mapping[dataType]!!
                                val stashFindFilter =
                                    StashFindFilter(
                                        q = trimmed,
                                        sortAndDirection =
                                            SortAndDirection(
                                                SortOption.sortByName(dataType),
                                                SortDirectionEnum.ASC,
                                            ),
                                    )
                                val findFilter =
                                    stashFindFilter.toFindFilterType(
                                        perPage = effectivePerPage,
                                        page = 1,
                                    )
                                try {
                                    val results = queryEngine.find(dataType, findFilter)
                                    if (isActive && results.isNotEmpty()) {
                                        data.postValue(results)
                                    }
                                } catch (ce: CancellationException) {
                                    throw ce
                                } catch (ex: Exception) {
                                    Log.e("SearchViewModel", "Search for $dataType failed", ex)
                                }
                            }
                        }
                    }
                } finally {
                    if (currentQuery == trimmed && currentCategory == category) {
                        isSearching.value = false
                    }
                }
            }
    }
}

private val SEARCH_CATEGORIES =
    listOf(
        null,
        DataType.PERFORMER,
        DataType.SCENE,
        DataType.STUDIO,
        DataType.TAG,
        DataType.GROUP,
        DataType.MARKER,
        DataType.GALLERY,
        DataType.IMAGE,
    )

@Composable
fun SearchPage(
    server: StashServer,
    navigationManager: NavigationManager,
    uiConfig: ComposeUiConfig,
    itemOnClick: ItemOnClicker<Any>,
    longClicker: LongClicker<Any>,
    modifier: Modifier = Modifier,
    initialQuery: String = "",
    viewModel: SearchViewModel = viewModel(),
) {
    val searchBoxFocusRequester = remember { FocusRequester() }
    val categoryRowFocusRequester = remember { FocusRequester() }
    val resultsFocusRequester = remember { FocusRequester() }

    var searchQuery by rememberSaveable { mutableStateOf(initialQuery) }
    val perPage = uiConfig.preferences.searchPreferences.maxResults
    val searchDelay = uiConfig.preferences.searchPreferences.searchDelayMs

    val selectedCategory by viewModel.selectedCategory.collectAsState()
    val isSearching by viewModel.isSearching.collectAsState()

    val scenes by viewModel.scenes.observeAsState(listOf())
    val groups by viewModel.groups.observeAsState(listOf())
    val markers by viewModel.markers.observeAsState(listOf())
    val performers by viewModel.performers.observeAsState(listOf())
    val studios by viewModel.studios.observeAsState(listOf())
    val tags by viewModel.tags.observeAsState(listOf())
    val images by viewModel.images.observeAsState(listOf())
    val galleries by viewModel.galleries.observeAsState(listOf())

    val itemLists =
        mapOf(
            DataType.SCENE to scenes,
            DataType.GROUP to groups,
            DataType.MARKER to markers,
            DataType.PERFORMER to performers,
            DataType.STUDIO to studios,
            DataType.TAG to tags,
            DataType.IMAGE to images,
            DataType.GALLERY to galleries,
        )

    val visibleTypes =
        DataType.entries.filter { dataType ->
            (selectedCategory == null || selectedCategory == dataType) &&
                !itemLists[dataType].isNullOrEmpty()
        }
    val hasResults = visibleTypes.isNotEmpty()

    OneTimeLaunchedEffect {
        viewModel.init(server, initialQuery, perPage)
        searchBoxFocusRequester.tryRequestFocus()
    }

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var focusedIndex by rememberSaveable { mutableStateOf(RowColumn(0, 0)) }
    var focusedRow by rememberSaveable { mutableIntStateOf(-1) }
    val targetRowIndex = focusedRow.coerceIn(0, (visibleTypes.size - 1).coerceAtLeast(0))

    RegisterScrollToTop(
        isAtTop = {
            focusedRow <= 0 &&
                listState.firstVisibleItemIndex == 0 &&
                listState.firstVisibleItemScrollOffset == 0
        },
        scrollToTop = {
            scope.launch {
                focusedRow = -1
                focusedIndex = RowColumn(0, 0)
                listState.animateScrollToItem(0)
                repeat(4) {
                    withFrameNanos { }
                    if (searchBoxFocusRequester.tryRequestFocus()) return@launch
                }
            }
        },
    )

    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SearchEditTextBox(
            modifier =
                Modifier
                    .focusRequester(searchBoxFocusRequester)
                    .focusProperties {
                        down = categoryRowFocusRequester
                    },
            value = searchQuery,
            onValueChange = { newQuery ->
                searchQuery = newQuery
                focusedRow = -1
                viewModel.search(newQuery, perPage, debounceMs = searchDelay)
            },
            onSearchClick = {
                focusedRow = -1
                viewModel.search(searchQuery, perPage, debounceMs = 0L, force = true)
            },
        )

        LazyRow(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .focusGroup()
                    .focusRestorer(categoryRowFocusRequester),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(SEARCH_CATEGORIES) { category ->
                val isSelected = selectedCategory == category
                val label =
                    if (category == null) {
                        stringResource(R.string.all)
                    } else {
                        dataTypePluralName(category)
                    }
                FilterChipButton(
                    label = label,
                    selected = isSelected,
                    onClick = {
                        focusedRow = -1
                        viewModel.selectCategory(category, perPage)
                    },
                    modifier =
                        Modifier
                            .ifElse(isSelected, Modifier.focusRequester(categoryRowFocusRequester))
                            .focusProperties {
                                up = searchBoxFocusRequester
                                if (hasResults) {
                                    down = resultsFocusRequester
                                }
                            },
                )
            }
        }

        if (isSearching && !hasResults) {
            Box(
                modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgress()
            }
        }

        LazyColumn(
            state = listState,
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .focusGroup()
                    .focusProperties {
                        up = categoryRowFocusRequester
                    },
            contentPadding = PaddingValues(bottom = 16.dp),
        ) {
            itemsIndexed(
                items = visibleTypes,
                key = { _, dataType -> dataType.name },
            ) { visibleIndex, dataType ->
                val data = itemLists[dataType]!!
                HomePageRow(
                    uiConfig = uiConfig,
                    row =
                        FrontPageParser.FrontPageRow.Success(
                            name = dataTypePluralName(dataType),
                            filter =
                                FilterArgs(
                                    dataType = dataType,
                                    findFilter =
                                        StashFindFilter(
                                            q = searchQuery.trim(),
                                            sortAndDirection =
                                                SortAndDirection(
                                                    SortOption.sortByName(dataType),
                                                    SortDirectionEnum.ASC,
                                                ),
                                        ),
                                ),
                            data = data,
                        ),
                    itemOnClick = itemOnClick,
                    longClicker = longClicker,
                    onFocus = { idx, _ ->
                        focusedIndex = RowColumn(visibleIndex, idx)
                        focusedRow = visibleIndex
                    },
                    rowFocusRequester = if (visibleIndex == targetRowIndex) resultsFocusRequester else null,
                    modifier = Modifier,
                )
            }
        }
    }
}

@Composable
fun SearchItemsRow(
    title: String,
    items: List<Any>,
    uiConfig: ComposeUiConfig,
    itemOnClick: ItemOnClicker<Any>,
    longClicker: LongClicker<Any>,
    filterArgs: FilterArgs,
    modifier: Modifier = Modifier,
) {
    val firstFocus = remember { FocusRequester() }
    val listState = rememberLazyListState()
    Column(
        modifier = modifier,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        LazyRow(
            modifier =
                Modifier
                    .padding(top = 8.dp)
                    .focusGroup()
                    .focusRestorer(firstFocus),
            state = listState,
            contentPadding = PaddingValues(8.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            itemsIndexed(items) { index, item ->
                StashCard(
                    modifier = Modifier.ifElse(index == 0, Modifier.focusRequester(firstFocus)),
                    uiConfig = uiConfig,
                    item = item,
                    itemOnClick = {
                        itemOnClick.onClick(
                            item,
                            FilterAndPosition(filterArgs, index),
                        )
                    },
                    longClicker = longClicker,
                    getFilterAndPosition = null,
                )
            }
        }
    }
}

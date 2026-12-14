package com.github.damontecres.stashapp.ui.components

import android.content.res.Configuration
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.api.fragment.StashData
import com.github.damontecres.stashapp.data.DataType
import com.github.damontecres.stashapp.data.SortOption
import com.github.damontecres.stashapp.navigation.Destination
import com.github.damontecres.stashapp.navigation.FilterAndPosition
import com.github.damontecres.stashapp.presenters.ScenePresenter
import com.github.damontecres.stashapp.suppliers.FilterArgs
import com.github.damontecres.stashapp.ui.AppColors
import com.github.damontecres.stashapp.ui.ComposeUiConfig
import com.github.damontecres.stashapp.ui.FontAwesome
import com.github.damontecres.stashapp.ui.LocalGlobalContext
import com.github.damontecres.stashapp.ui.cards.CardContext
import com.github.damontecres.stashapp.ui.cards.StashCard
import com.github.damontecres.stashapp.ui.compat.Button
import com.github.damontecres.stashapp.ui.compat.isNotTvDevice
import com.github.damontecres.stashapp.ui.components.filter.InputTextAction
import com.github.damontecres.stashapp.ui.components.filter.InputTextDialog
import com.github.damontecres.stashapp.ui.components.playback.isBackwardButton
import com.github.damontecres.stashapp.ui.components.playback.isForwardButton
import com.github.damontecres.stashapp.ui.isPlayKeyUp
import com.github.damontecres.stashapp.ui.theme.LocalAppDesignTokens
import com.github.damontecres.stashapp.ui.theme.TABULAR_NUMS
import com.github.damontecres.stashapp.ui.tryRequestFocus
import com.github.damontecres.stashapp.ui.util.getPlayDestinationForItem
import com.github.damontecres.stashapp.ui.util.ifElse
import com.github.damontecres.stashapp.util.AlphabetSearchUtils
import com.github.damontecres.stashapp.util.CARD_SIZE_COLUMNS
import com.github.damontecres.stashapp.util.ComposePager
import com.github.damontecres.stashapp.util.StashCoroutineExceptionHandler
import com.github.damontecres.stashapp.util.StashServer
import com.github.damontecres.stashapp.util.canMakeCardsLarger
import com.github.damontecres.stashapp.util.canMakeCardsSmaller
import com.github.damontecres.stashapp.util.defaultCardWidth
import com.github.damontecres.stashapp.util.preferences
import com.github.damontecres.stashapp.util.stepCardSize
import com.github.damontecres.stashapp.util.updateInterfacePreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.yield
import kotlin.math.max

private const val TAG = "StashGrid"
private const val DEBUG = false

internal fun shouldScrollGridToTopOnBack(
    scrollTopOnBackEnabled: Boolean,
    focusedIndex: Int,
    firstVisibleItemIndex: Int,
): Boolean = scrollTopOnBackEnabled && (focusedIndex > 0 || firstVisibleItemIndex > 0)

internal fun resolveGridFocusTarget(
    savedFocusedIndex: Int,
    focusedIndex: Int,
    focusedIndexOnExit: Int,
    itemCount: Int,
): Int {
    if (itemCount <= 0) return -1
    return when {
        savedFocusedIndex in 0..<itemCount -> savedFocusedIndex
        focusedIndex in 0..<itemCount -> focusedIndex
        focusedIndexOnExit in 0..<itemCount -> focusedIndexOnExit
        else -> 0
    }
}

private const val RESTORE_FOCUS_MAX_FRAMES = 8

/**
 * Whether a [StashGrid] restored from saved state may pull focus back to its last focused card.
 *
 * [TabPage] sets this to false for tab content composed because the user moved between tabs, so that
 * re-entering a previously visited tab (tabs select on focus) keeps focus on the tab row instead of
 * jumping into the restored grid. Back navigation recreates the page, which enables it again (R2).
 */
val LocalGridFocusRestoreEnabled = compositionLocalOf { true }

/**
 * Index to refocus when a grid is recomposed from saved state, or -1 for none.
 *
 * [savedFocusedIndex] (set when the focused card lost focus) wins. Depending on disposal order the
 * card may never report losing focus when navigating away, so on a restore ([isRestoredFromBackStack])
 * the still-saved [focusedIndex] is used. On a first composition only [savedFocusedIndex] counts, so
 * grids that don't request focus never steal it.
 */
internal fun resolveRestoreFocusIndex(
    savedFocusedIndex: Int,
    focusedIndex: Int,
    itemCount: Int,
    isRestoredFromBackStack: Boolean,
): Int =
    when {
        savedFocusedIndex in 0..<itemCount -> savedFocusedIndex
        isRestoredFromBackStack && focusedIndex in 0..<itemCount -> focusedIndex
        else -> -1
    }

internal fun resolveFocusedItemIndex(
    focusedIndex: Int,
    savedFocusedIndex: Int,
    focusedIndexOnExit: Int,
    itemCount: Int,
): Int {
    if (itemCount <= 0) return -1
    return when {
        focusedIndex in 0..<itemCount -> focusedIndex
        focusedIndexOnExit in 0..<itemCount -> focusedIndexOnExit
        savedFocusedIndex in 0..<itemCount -> savedFocusedIndex
        else -> 0
    }
}

enum class FilterUiMode {
    SAVED_FILTERS,
    CREATE_FILTER,
}

enum class CreateFilter {
    FROM_CURRENT,
    NEW_FILTER,
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun StashGridControls(
    server: StashServer,
    pager: ComposePager<StashData>,
    updateFilter: (FilterArgs) -> Unit,
    itemOnClick: ItemOnClicker<Any>,
    longClicker: LongClicker<Any>,
    uiConfig: ComposeUiConfig,
    filterUiMode: FilterUiMode,
    createFilter: (CreateFilter) -> Unit,
    letterPosition: suspend (Char) -> Int,
    requestFocus: Boolean,
    modifier: Modifier = Modifier,
    initialPosition: Int = 0,
    itemOnLongClick: ((Any) -> Unit)? = null,
    positionCallback: ((columns: Int, position: Int) -> Unit)? = null,
    subToggleLabel: String? = null,
    onSubToggleCheck: ((Boolean) -> Unit)? = null,
    subToggleChecked: Boolean = false,
    subToggleEnabled: Boolean = true,
    cardContext: ((index: Int, item: StashData) -> CardContext)? = null,
    onRefresh: (() -> Unit)? = null,
    onItemFocused: ((StashData?) -> Unit)? = null,
    topHeader: (@Composable (downFocusRequester: FocusRequester) -> Unit)? = null,
    inlineTitle: String? = null,
    leadingControls: (LazyListScope.(rowFocusRequester: FocusRequester, gridFocusRequester: FocusRequester) -> Unit)? = null,
    extraViewMenuItems: List<DialogItem> = emptyList(),
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val filterArgs = pager.filter
    val dataType = filterArgs.dataType
    var showTopRowRaw by rememberSaveable { mutableStateOf(true) }
    val showTopRow by remember { derivedStateOf { showTopRowRaw } }
    var checked by rememberSaveable(filterArgs) { mutableStateOf(subToggleChecked) }
    var searchQuery by rememberSaveable(filterArgs) {
        mutableStateOf(
            filterArgs.findFilter?.q ?: "",
        )
    }
    var shouldRequestFocus by remember { mutableStateOf(requestFocus) }
    val gridFocusRequester = remember { FocusRequester() }
//    LaunchedEffect(Unit) {
//        gridFocusRequester.tryRequestFocus()
//    }

    val navManager = LocalGlobalContext.current.navigationManager
    val rowFocusRequester = remember { FocusRequester() }

//    LaunchedEffect(Unit) {
//        if (requestFocus && showTopRowRaw) {
//            rowFocusRequester.tryRequestFocus()
//        } else if (requestFocus) {
//            gridFocusRequester.tryRequestFocus()
//        }
//    }
    var showMarkerDialog by rememberSaveable { mutableStateOf(false) }
    var showSearchDialog by remember { mutableStateOf(false) }
    var showViewDialog by remember { mutableStateOf(false) }
    var showCardSizeDialog by remember { mutableStateOf(false) }

    Column(modifier = modifier) {
        if (showTopRow) {
            topHeader?.invoke(rowFocusRequester)
            ProvideTextStyle(MaterialTheme.typography.titleMedium) {
                LazyRow(
                    modifier =
                        Modifier
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .focusGroup()
                            .onFocusChanged {
                                if (it.isFocused) rowFocusRequester.tryRequestFocus()
                            }.focusable(true),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (!inlineTitle.isNullOrBlank()) {
                        item(key = "inline_title") {
                            Text(
                                text = inlineTitle,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(end = 6.dp),
                            )
                        }
                    }
                    leadingControls?.invoke(this, rowFocusRequester, gridFocusRequester)
                    if (filterUiMode == FilterUiMode.SAVED_FILTERS) {
                        item(key = "saved_filters") {
                            SavedFiltersButton(
                                modifier =
                                    Modifier
                                        .ifElse(
                                            leadingControls == null,
                                            Modifier.focusRequester(rowFocusRequester),
                                        ).focusProperties { down = gridFocusRequester },
                                dataType = dataType,
                                onFilterChange = { updateFilter(it) },
                                onCreateFilter = { createFilter.invoke(CreateFilter.NEW_FILTER) },
                                onFCreateFromFilter = { createFilter.invoke(CreateFilter.FROM_CURRENT) },
                            )
                        }
                    }
                    item(key = "sort_by") {
                        SortByButton(
                            modifier =
                                Modifier
                                    .ifElse(
                                        leadingControls == null && filterUiMode != FilterUiMode.SAVED_FILTERS,
                                        { Modifier.focusRequester(rowFocusRequester) },
                                    ).focusProperties { down = gridFocusRequester },
                            dataType = dataType,
                            current = filterArgs.sortAndDirection,
                            onSortChange = {
                                updateFilter(filterArgs.with(it).withResolvedRandom())
                            },
                        )
                    }
                    if (dataType.supportsPlaylists || dataType == DataType.IMAGE) {
                        item(key = "play_all") {
                            Button(
                                onClick = {
                                    when (dataType) {
                                        DataType.IMAGE -> {
                                            navManager.navigate(
                                                Destination.Slideshow(
                                                    filterArgs,
                                                    0,
                                                    true,
                                                ),
                                            )
                                        }

                                        DataType.MARKER -> {
                                            showMarkerDialog = true
                                        }

                                        else -> {
                                            navManager.navigate(
                                                Destination.Playlist(
                                                    filterArgs,
                                                    0,
                                                    0,
                                                ),
                                            )
                                        }
                                    }
                                },
                                modifier = Modifier.focusProperties { down = gridFocusRequester },
                            ) {
                                Text(text = stringResource(R.string.play_all))
                            }
                        }
                    }

                    item(key = "search_btn") {
                        Button(
                            onClick = { showSearchDialog = true },
                            contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                            modifier = Modifier.focusProperties { down = gridFocusRequester },
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = stringResource(R.string.stashapp_actions_search),
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text =
                                    if (searchQuery.isNotBlank()) {
                                        "\"$searchQuery\""
                                    } else {
                                        stringResource(R.string.stashapp_actions_search)
                                    },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (searchQuery.isNotBlank()) {
                        item(key = "clear_search_btn") {
                            Button(
                                onClick = {
                                    searchQuery = ""
                                    updateFilter(filterArgs.withQuery(""))
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier.focusProperties { down = gridFocusRequester },
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = stringResource(R.string.stashapp_actions_clear),
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }

                    item(key = "view_menu_btn") {
                        Button(
                            onClick = { showViewDialog = true },
                            contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                            modifier = Modifier.focusProperties { down = gridFocusRequester },
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(text = stringResource(R.string.view_options))
                        }
                    }
                }
            }
        }
        StashGrid(
            pager,
            uiConfig,
            itemOnClick,
            longClicker,
            requestFocus = shouldRequestFocus,
            letterPosition = letterPosition,
            initialPosition = initialPosition,
            positionCallback = { columns, position ->
                showTopRowRaw = position < columns
                positionCallback?.invoke(columns, position)
            },
            gridFocusRequester = gridFocusRequester,
            cardContext = cardContext,
            onItemFocused = onItemFocused,
            modifier =
                Modifier
                    .fillMaxSize()
                    .focusProperties {
                        exit = {
                            if (it == FocusDirection.Up) {
                                rowFocusRequester
                            } else {
                                FocusRequester.Default
                            }
                        }
                    },
        )
    }
    if (showMarkerDialog) {
        MarkerDurationDialog(
            onDismissRequest = { showMarkerDialog = false },
            onClick = {
                showMarkerDialog = false
                val destination = Destination.Playlist(filterArgs, 0, it)
                navManager.navigate(destination)
            },
        )
    }
    if (showSearchDialog) {
        InputTextDialog(
            onDismissRequest = { showSearchDialog = false },
            action =
                InputTextAction(
                    title = stringResource(R.string.stashapp_actions_search),
                    value = searchQuery,
                    keyboardType = KeyboardType.Text,
                    onSubmit = { q ->
                        val trimmed = q.trim()
                        shouldRequestFocus = true
                        searchQuery = trimmed
                        if ((filterArgs.findFilter?.q ?: "") != trimmed) {
                            updateFilter(filterArgs.withQuery(trimmed))
                        }
                        gridFocusRequester.tryRequestFocus()
                    },
                ),
        )
    }
    if (showViewDialog) {
        val currentCols = uiConfig.cardSettings.columns
        val viewItems =
            buildList<DialogItemEntry> {
                if (subToggleLabel != null && subToggleEnabled) {
                    add(
                        DialogItem(
                            headlineContent = { Text(subToggleLabel) },
                            trailingContent =
                                if (checked) {
                                    { Icon(Icons.Default.Check, contentDescription = null) }
                                } else {
                                    null
                                },
                            onClick = {
                                val next = !checked
                                checked = next
                                onSubToggleCheck?.invoke(next)
                            },
                        ),
                    )
                }
                addAll(extraViewMenuItems)
                if (extraViewMenuItems.isNotEmpty() || subToggleLabel != null) {
                    add(DialogItemDivider)
                }
                if (onRefresh != null) {
                    add(
                        DialogItem(
                            text = stringResource(R.string.refresh),
                            icon = Icons.Default.Refresh,
                        ) { onRefresh() },
                    )
                }
                if (filterUiMode == FilterUiMode.CREATE_FILTER) {
                    add(
                        DialogItem(
                            text = "Create filter",
                            icon = Icons.Default.Add,
                        ) { createFilter.invoke(CreateFilter.FROM_CURRENT) },
                    )
                }
                val cardSizeLabels = context.resources.getStringArray(R.array.card_sizes)
                val currentSizeIdx = CARD_SIZE_COLUMNS.indexOf(currentCols)
                val currentSizeLabel =
                    cardSizeLabels.getOrNull(currentSizeIdx) ?: "$currentCols cols"
                add(
                    DialogItem(
                        headlineContent = {
                            Text("${stringResource(R.string.card_size_title)}: $currentSizeLabel")
                        },
                        onClick = { showCardSizeDialog = true },
                    ),
                )
            }
        DialogPopup(
            showDialog = true,
            title = stringResource(R.string.view_options),
            dialogItems = viewItems,
            onDismissRequest = { showViewDialog = false },
            waitToLoad = false,
        )
    }
    if (showCardSizeDialog) {
        val currentCols = uiConfig.cardSettings.columns
        val cardSizeLabels = context.resources.getStringArray(R.array.card_sizes)
        DialogPopup(
            showDialog = true,
            title = stringResource(R.string.card_size_title),
            dialogItems =
                CARD_SIZE_COLUMNS.mapIndexed { idx, cols ->
                    val sizeLabel = cardSizeLabels.getOrNull(idx) ?: "$cols cols"
                    DialogItem(
                        headlineContent = { Text("$sizeLabel ($cols)") },
                        trailingContent =
                            if (currentCols == cols) {
                                { Icon(Icons.Default.Check, contentDescription = null) }
                            } else {
                                null
                            },
                        onClick = {
                            Toast
                                .makeText(
                                    context,
                                    "${context.getString(R.string.card_size_title)}: $sizeLabel",
                                    Toast.LENGTH_SHORT,
                                ).show()
                            scope.launch(Dispatchers.IO) {
                                context.preferences.updateData { prefs ->
                                    prefs.updateInterfacePreferences { cardSize = cols }
                                }
                            }
                        },
                    )
                },
            onDismissRequest = { showCardSizeDialog = false },
            waitToLoad = false,
        )
    }
}

@Composable
fun StashGrid(
    pager: ComposePager<StashData>,
    uiConfig: ComposeUiConfig,
    itemOnClick: ItemOnClicker<Any>,
    longClicker: LongClicker<Any>,
    letterPosition: suspend (Char) -> Int,
    requestFocus: Boolean,
    gridFocusRequester: FocusRequester,
    modifier: Modifier = Modifier,
    initialPosition: Int = 0,
    positionCallback: ((columns: Int, position: Int) -> Unit)? = null,
    cardContext: ((index: Int, item: StashData) -> CardContext)? = null,
    onItemFocused: ((StashData?) -> Unit)? = null,
) {
    val orientation = LocalConfiguration.current.orientation
    val navigationManager = LocalGlobalContext.current.navigationManager
    val startPosition = initialPosition.coerceIn(0, (pager.size - 1).coerceAtLeast(0))
    // GigVault: every non-video card shares one uniform width (see uniformCardImageSize)
    val musicMode = com.github.damontecres.stashapp.ui.LocalMusicEventsMode.current
    val gridDataType = pager.filter.dataType
    val cardWidthForColumns =
        if (musicMode && gridDataType == com.github.damontecres.stashapp.data.DataType.PERFORMER) {
            com.github.damontecres.stashapp.presenters.ScenePresenter.CARD_WIDTH
        } else if (musicMode &&
            gridDataType != com.github.damontecres.stashapp.data.DataType.SCENE &&
            gridDataType != com.github.damontecres.stashapp.data.DataType.MARKER
        ) {
            com.github.damontecres.stashapp.presenters.PerformerPresenter.CARD_WIDTH
        } else {
            gridDataType.defaultCardWidth
        }
    val columns =
        (
            uiConfig.cardSettings.columns * (ScenePresenter.CARD_WIDTH.toDouble() / cardWidthForColumns) +
                // TODO better sizing
                if (isNotTvDevice && orientation == Configuration.ORIENTATION_LANDSCAPE) 1 else 0
        ).toInt().coerceAtLeast(1)

    val gridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()
    val filterArgs = pager.filter
    val firstFocus = remember { FocusRequester() }
    val zeroFocus = remember { FocusRequester() }
    var previouslyFocusedIndex by rememberSaveable { mutableIntStateOf(0) }
    var focusedIndex by rememberSaveable { mutableIntStateOf(initialPosition) }
    var focusedIndexOnExit by rememberSaveable { mutableIntStateOf(-1) }

    // Tracks whether the very first requestFocus has run, if the caller isn't requesting focus,
    // then the first time will never run
    var hasRequestFocusRun by rememberSaveable { mutableStateOf(!requestFocus) }
    var savedFocusedIndex by rememberSaveable { mutableIntStateOf(-1) }

    // True once this grid has been composed before, so a later composition with restored saved
    // state (Back from a details page, or switching back to a TabPage tab) is a restore
    var hasComposedBefore by rememberSaveable { mutableStateOf(false) }
    val isRestoredFromBackStack = remember { hasComposedBefore }
    val focusRestoreEnabled = LocalGridFocusRestoreEnabled.current
    val activeItemIndex =
        if (onItemFocused != null) {
            resolveFocusedItemIndex(
                focusedIndex = focusedIndex,
                savedFocusedIndex = savedFocusedIndex,
                focusedIndexOnExit = focusedIndexOnExit,
                itemCount = pager.size,
            )
        } else {
            -1
        }
    val activeFocusedItem =
        if (onItemFocused != null && activeItemIndex in 0..<pager.size) {
            pager[activeItemIndex]
        } else {
            null
        }
    LaunchedEffect(onItemFocused, pager, activeItemIndex, activeFocusedItem) {
        if (onItemFocused != null) {
            onItemFocused(activeFocusedItem)
        }
    }

    if (DEBUG) {
        Log.d(
            TAG,
            "StashGrid: hasRun=$hasRequestFocusRun, requestFocus=$requestFocus, initialPosition=$initialPosition, focusedIndex=$focusedIndex",
        )
    }

    LaunchedEffect(Unit) {
        if (!hasRequestFocusRun) {
            // On very first composition, if parent wants to focus on the grid, scroll to the item
            if (requestFocus && initialPosition >= 0) {
                if (DEBUG) {
                    Log.d(
                        TAG,
                        "focus on startPosition=$startPosition, from initialPosition=$initialPosition",
                    )
                }
                focusedIndex = startPosition
                gridState.scrollToItem(startPosition, 0)
                firstFocus.tryRequestFocus()
            }
        } else {
            // R2: returning to this grid (e.g. Back from details) refocuses the last card.
            // The grid scroll position itself is restored by the saveable LazyGridState.
            val index =
                resolveRestoreFocusIndex(
                    savedFocusedIndex = savedFocusedIndex,
                    focusedIndex = focusedIndex,
                    itemCount = pager.size,
                    isRestoredFromBackStack = isRestoredFromBackStack,
                )
            if (DEBUG) Log.d(TAG, "restore focus index=$index, savedFocusedIndex=$savedFocusedIndex")
            if (index >= 0 && focusRestoreEnabled) {
                // The lazy item may not be composed on the first frame, so retry briefly
                for (attempt in 0 until RESTORE_FOCUS_MAX_FRAMES) {
                    if (firstFocus.tryRequestFocus()) break
                    withFrameNanos { }
                }
            }
            savedFocusedIndex = -1
        }
        hasComposedBefore = true
//        hasRun = true
    }

    val context = LocalContext.current
    val showJumpButtons = uiConfig.preferences.interfacePreferences.showGridJumpButtons

    var alphabetFocus by remember { mutableStateOf(false) }
    val focusOn = { index: Int ->
        if (DEBUG) Log.v(TAG, "focusOn: focusedIndex=$focusedIndex, index=$index")
        if (index != focusedIndex) {
            previouslyFocusedIndex = focusedIndex
        }
        focusedIndex = index
    }

    if (isNotTvDevice) {
        // Only focusing invokes positionCallback, so on touch, listen to changes
        // TODO Maybe can use this for both tv & touch?
        LaunchedEffect(gridState) {
            snapshotFlow { gridState.firstVisibleItemIndex }
                .collect {
                    positionCallback?.invoke(columns, it)
                    focusOn.invoke(it)
                }
        }
    }

    // Wait for a recomposition to focus
    LaunchedEffect(alphabetFocus) {
        if (alphabetFocus) {
            firstFocus.tryRequestFocus()
        }
        alphabetFocus = false
    }

    val useBackToJump = uiConfig.preferences.interfacePreferences.scrollTopOnBack
    val showFooter = uiConfig.preferences.interfacePreferences.showPositionFooter
    val useJumpRemoteButtons = uiConfig.preferences.interfacePreferences.pageWithRemoteButtons
    val jump2 =
        remember(columns, pager.size) {
            if (pager.size >= 25_000) {
                columns * 2000
            } else if (pager.size >= 7_000) {
                columns * 200
            } else if (pager.size >= 2_000) {
                columns * 50
            } else {
                columns * 20
            }
        }
    val jump1 =
        remember(columns, pager.size) {
            if (pager.size >= 25_000) {
                columns * 500
            } else if (pager.size >= 7_000) {
                columns * 50
            } else if (pager.size >= 2_000) {
                columns * 15
            } else {
                columns * 6
            }
        }

    val jump = { jump: Int ->
        scope.launch(StashCoroutineExceptionHandler(autoToast = true)) {
            val newPosition =
                (gridState.firstVisibleItemIndex + jump).coerceIn(0..<pager.size)
            if (DEBUG) Log.d(TAG, "newPosition=$newPosition")
            savedFocusedIndex = newPosition
            focusOn(newPosition)
            gridState.scrollToItem(newPosition, 0)
        }
    }
    val jumpToTop = {
        scope.launch(StashCoroutineExceptionHandler()) {
            positionCallback?.invoke(columns, 0)
            savedFocusedIndex = 0
            val wasClose = focusedIndex < (columns * 6) && gridState.firstVisibleItemIndex < (columns * 6)
            focusOn(0)
            if (wasClose) {
                gridState.animateScrollToItem(0, 0)
            } else {
                gridState.scrollToItem(0, 0)
            }
            repeat(4) {
                withFrameNanos { }
                if (zeroFocus.tryRequestFocus()) return@launch
            }
        }
    }
    RegisterScrollToTop(
        isAtTop = {
            focusedIndex <= 0 &&
                gridState.firstVisibleItemIndex == 0 &&
                gridState.firstVisibleItemScrollOffset == 0
        },
        scrollToTop = { jumpToTop() },
    )
    BackHandler(
        enabled =
            shouldScrollGridToTopOnBack(
                scrollTopOnBackEnabled = useBackToJump,
                focusedIndex = focusedIndex,
                firstVisibleItemIndex = gridState.firstVisibleItemIndex,
            ),
    ) {
        jumpToTop()
    }
    val server = LocalGlobalContext.current.server

    var longPressing by remember { mutableStateOf(false) }
    Row(
//        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier =
            modifier
                .fillMaxSize()
                .onKeyEvent {
                    if (DEBUG) Log.d(TAG, "onKeyEvent: ${it.nativeKeyEvent}")
                    if (useBackToJump && it.key == Key.Back && it.nativeKeyEvent.isLongPress) {
                        longPressing = true
                        val newPosition = previouslyFocusedIndex
                        if (DEBUG) Log.d(TAG, "Back long pressed: newPosition=$newPosition")
                        if (newPosition > 0) {
                            focusOn(newPosition)
                            scope.launch(StashCoroutineExceptionHandler()) {
                                gridState.scrollToItem(newPosition, -columns)
                                firstFocus.tryRequestFocus()
                            }
                        }
                        return@onKeyEvent true
                    } else if (it.type == KeyEventType.KeyUp) {
                        if (longPressing && it.key == Key.Back) {
                            longPressing = false
                            return@onKeyEvent true
                        }
                        longPressing = false
                    }
                    if (it.type != KeyEventType.KeyUp) {
                        return@onKeyEvent false
                    } else if (isPlayKeyUp(it)) {
                        val destination =
                            getPlayDestinationForItem(
                                server,
                                pager[focusedIndex],
                                FilterAndPosition(pager.filter, focusedIndex),
                            )
                        return@onKeyEvent if (destination != null) {
                            navigationManager.navigate(destination)
                            true
                        } else {
                            false
                        }
                    } else if (useJumpRemoteButtons && isForwardButton(it)) {
                        jump(jump1)
                        return@onKeyEvent true
                    } else if (useJumpRemoteButtons && isBackwardButton(it)) {
                        jump(-jump1)
                        return@onKeyEvent true
                    } else {
                        return@onKeyEvent false
                    }
                },
    ) {
        if (showJumpButtons && pager.size > 0) {
            JumpButtons(
                jump1 = jump1,
                jump2 = jump2,
                jumpClick = { jump(it) },
                modifier = Modifier.align(Alignment.CenterVertically),
            )
        }
        Box(
            modifier = Modifier.weight(1f),
        ) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                state = gridState,
                contentPadding = PaddingValues(16.dp),
                modifier =
                    Modifier
                        .fillMaxSize()
                        .focusGroup()
                        .focusRequester(gridFocusRequester)
                        .focusProperties {
                            onExit = {
                                // Leaving the grid, remember last focused index so returning restores it
                                if (focusedIndex >= 0) {
                                    focusedIndexOnExit = focusedIndex
                                }
                                focusedIndex = -1
                                savedFocusedIndex = -1
                            }
                            onEnter = {
                                val restoreIndex = focusedIndexOnExit
                                focusedIndexOnExit = -1
                                if (focusedIndex < 0) {
                                    if (restoreIndex in 0..<pager.size &&
                                        gridState.layoutInfo.visibleItemsInfo.any { it.index == restoreIndex }
                                    ) {
                                        focusedIndex = restoreIndex
                                        firstFocus.tryRequestFocus()
                                    } else if (gridState.firstVisibleItemIndex <= startPosition) {
                                        focusedIndex = startPosition
                                        firstFocus.tryRequestFocus()
                                    }
                                }
                            }
                        },
            ) {
                val targetFocusIndex =
                    resolveGridFocusTarget(
                        savedFocusedIndex = savedFocusedIndex,
                        focusedIndex = focusedIndex,
                        focusedIndexOnExit = focusedIndexOnExit,
                        itemCount = pager.size,
                    )
                items(pager.size) { index ->
                    val mod =
                        if (index == targetFocusIndex) {
                            if (DEBUG) Log.d(TAG, "Adding firstFocus to targetFocusIndex $index")
                            Modifier.focusRequester(firstFocus)
                        } else {
                            Modifier
                        }
                    val item = pager[index]
                    if (!hasRequestFocusRun && requestFocus && initialPosition >= 0) {
                        // On very first composition, if parent wants to focus on the grid, do so
                        LaunchedEffect(Unit) {
                            if (DEBUG) {
                                Log.d(
                                    TAG,
                                    "non-null focus on startPosition=$startPosition, from initialPosition=$initialPosition",
                                )
                            }
                            // focus on startPosition
                            gridState.scrollToItem(startPosition, 0)
                            firstFocus.tryRequestFocus()
                            hasRequestFocusRun = true
                        }
                    }
                    StashCard(
                        modifier =
                            mod
                                .ifElse(index == 0, Modifier.focusRequester(zeroFocus))
                                .onFocusChanged { focusState ->
                                    if (DEBUG) {
                                        Log.v(
                                            TAG,
                                            "$index isFocused=${focusState.isFocused}",
                                        )
                                    }
                                    if (focusState.isFocused) {
                                        // Focused, so set that up
                                        focusOn(index)
                                        positionCallback?.invoke(columns, index)
                                    } else if (focusedIndex == index) {
                                        savedFocusedIndex = index
                                        // Was focused on this, so mark unfocused
                                        focusedIndex = -1
                                    }
                                },
                        uiConfig = uiConfig,
                        item = item,
                        itemOnClick = {
                            itemOnClick.onClick(
                                it,
                                FilterAndPosition(filterArgs, index),
                            )
                        },
                        longClicker = longClicker,
                        getFilterAndPosition = {
                            FilterAndPosition(
                                filterArgs,
                                index,
                            )
                        },
                        cardContext =
                            item?.let { cardContext?.invoke(index, item) }
                                ?: CardContext.None,
                        placeholderDataType = filterArgs.dataType,
                    )
                }
            }
            if (pager.size == 0) {
//                focusedIndex = -1
                Box(modifier = Modifier.fillMaxSize()) {
                    Text(
                        text = stringResource(R.string.stashapp_studio_tagger_no_results_found),
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
            }
            if (showFooter) {
                // Footer
                val tokens = LocalAppDesignTokens.current
                val pillShape = RoundedCornerShape(999.dp)
                Box(
                    modifier =
                        Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 10.dp)
                            .background(androidx.compose.ui.graphics.Color(0xCC0D0E12), pillShape)
                            .border(1.dp, tokens.subtleBorder, pillShape),
                ) {
                    val index =
                        if (focusedIndex >= 0) {
                            focusedIndex + 1
                        } else {
                            max(savedFocusedIndex, focusedIndexOnExit) + 1
                        }
                    Text(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        color = androidx.compose.ui.graphics.Color.White,
                        style =
                            MaterialTheme.typography.labelMedium.copy(
                                fontFeatureSettings = TABULAR_NUMS,
                            ),
                        text = "$index / ${pager.size}",
                    )
                }
            }
            if (isNotTvDevice) {
                androidx.compose.animation.AnimatedVisibility(
                    focusedIndex > columns,
                    modifier = Modifier.align(Alignment.BottomEnd),
                ) {
                    // Can use material3 here since it's only for non-TV
                    androidx.compose.material3.Button(
                        onClick = { jumpToTop() },
                        modifier = Modifier.padding(32.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowUp,
                            contentDescription = null,
                            modifier = Modifier.size(40.dp),
                        )
                    }
                }
            }
        }
        // Letters
        if (pager.isNotEmpty() &&
            SortOption.isJumpSupported(
                filterArgs.dataType,
                filterArgs.sortAndDirection.sort,
            )
        ) {
            AlphabetButtons(
                modifier = Modifier.align(Alignment.CenterVertically),
                letterClicked = { letter ->
                    scope.launch(StashCoroutineExceptionHandler()) {
                        val jumpPosition = letterPosition.invoke(letter)
                        Log.d(TAG, "Alphabet jump to $jumpPosition")
                        gridState.scrollToItem(jumpPosition)
                        focusOn(jumpPosition)
                        alphabetFocus = true
//                        firstFocus.tryRequestFocus()
                    }
                },
            )
        }
    }
}

@Composable
fun JumpButtons(
    jump1: Int,
    jump2: Int,
    jumpClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
    ) {
        JumpButton(R.string.fa_angles_up, -jump2, jumpClick)
        JumpButton(R.string.fa_angle_up, -jump1, jumpClick)
        JumpButton(R.string.fa_angle_down, jump1, jumpClick)
        JumpButton(R.string.fa_angles_down, jump2, jumpClick)
    }
}

@Composable
fun JumpButton(
    @StringRes stringRes: Int,
    jumpAmount: Int,
    jumpClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Button(
        modifier = modifier.width(40.dp),
        contentPadding = PaddingValues(4.dp),
        onClick = {
            jumpClick.invoke(jumpAmount)
        },
    ) {
        Text(text = stringResource(stringRes), fontFamily = FontAwesome)
    }
}

@Composable
fun AlphabetButtons(
    letterClicked: (Char) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(modifier = modifier) {
        items(
            AlphabetSearchUtils.LETTERS.length,
            key = { AlphabetSearchUtils.LETTERS[it] },
        ) { index ->
            Button(
                modifier =
                    Modifier.size(24.dp),
                contentPadding = PaddingValues(2.dp),
                onClick = {
                    letterClicked.invoke(AlphabetSearchUtils.LETTERS[index])
                },
            ) {
                Text(text = AlphabetSearchUtils.LETTERS[index].toString())
            }
        }
    }
}

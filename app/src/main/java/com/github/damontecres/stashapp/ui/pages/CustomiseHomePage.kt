package com.github.damontecres.stashapp.ui.pages

import android.content.Context
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.api.fragment.SavedFilter
import com.github.damontecres.stashapp.api.type.FilterMode
import com.github.damontecres.stashapp.data.DataType
import com.github.damontecres.stashapp.navigation.NavigationManager
import com.github.damontecres.stashapp.ui.ComposeUiConfig
import com.github.damontecres.stashapp.ui.compat.Button
import com.github.damontecres.stashapp.ui.compat.ListItem
import com.github.damontecres.stashapp.ui.compat.PrimaryActionButton
import com.github.damontecres.stashapp.ui.components.CircularProgress
import com.github.damontecres.stashapp.ui.components.DialogItem
import com.github.damontecres.stashapp.ui.components.DialogItemEntry
import com.github.damontecres.stashapp.ui.components.DialogPopup
import com.github.damontecres.stashapp.ui.theme.LocalAppDesignTokens
import com.github.damontecres.stashapp.ui.tryRequestFocus
import com.github.damontecres.stashapp.util.ContinueWatching
import com.github.damontecres.stashapp.util.MutationEngine
import com.github.damontecres.stashapp.util.QueryEngine
import com.github.damontecres.stashapp.util.StashServer
import com.github.damontecres.stashapp.util.getCaseInsensitive
import com.github.damontecres.stashapp.util.preferences
import com.github.damontecres.stashapp.util.updateInterfacePreferences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicLong

private const val TAG = "CustomiseHomePage"

/**
 * One row of the home screen (one entry of the server's `frontPageContent` UI setting).
 * [raw] is kept untouched so unknown/unsupported entries survive a save.
 */
data class HomeRowEntry(
    val key: Long,
    val raw: Map<String, Any?>,
)

class CustomiseHomeViewModel : ViewModel() {
    private val keyGenerator = AtomicLong(0)
    private var initializedServer: StashServer? = null
    private var originalList: List<Map<String, Any?>> = emptyList()

    val entries = mutableStateListOf<HomeRowEntry>()
    val savedFilters = mutableStateMapOf<String, SavedFilter>()
    val savedFiltersByType = mutableStateMapOf<DataType, List<SavedFilter>>()

    var isLoading by mutableStateOf(true)
        private set
    var isSaving by mutableStateOf(false)
        private set
    var dirty by mutableStateOf(false)
        private set

    fun init(server: StashServer) {
        if (initializedServer == server) return
        initializedServer = server
        isLoading = true
        viewModelScope.launch {
            try {
                if (server.serverPreferences.uiConfiguration == null) {
                    withContext(Dispatchers.IO) { server.updateServerPrefs() }
                }
                val configured =
                    (server.serverPreferences.uiConfiguration?.getCaseInsensitive("frontPageContent") as? List<*>)
                        ?.mapNotNull { normalizeMap(it) }
                        ?.takeIf { it.isNotEmpty() }
                // Same fallback the home page uses when nothing is configured
                val content = configured ?: MainPageStartupUtils.defaultFrontPageContent().map { HashMap<String, Any?>(it) }
                originalList = content
                entries.clear()
                entries.addAll(content.map { HomeRowEntry(keyGenerator.incrementAndGet(), it) })
                dirty = false

                val queryEngine = QueryEngine(server)
                val results =
                    withContext(Dispatchers.IO) {
                        DataType.entries
                            .map { type ->
                                async {
                                    try {
                                        type to queryEngine.getSavedFilters(type)
                                    } catch (ce: CancellationException) {
                                        throw ce
                                    } catch (ex: Exception) {
                                        Log.w(TAG, "Failed to load saved filters for $type", ex)
                                        type to emptyList()
                                    }
                                }
                            }.awaitAll()
                    }
                results.forEach { (type, filters) ->
                    savedFiltersByType[type] = filters
                    filters.forEach { savedFilters[it.id] = it }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (ex: Exception) {
                Log.e(TAG, "Failed to load home screen configuration", ex)
            } finally {
                isLoading = false
            }
        }
    }

    private fun updateDirty() {
        dirty = entries.map { it.raw } != originalList
    }

    private fun move(
        from: Int,
        to: Int,
    ) {
        if (from !in entries.indices || to !in entries.indices || from == to) return
        val entry = entries.removeAt(from)
        entries.add(to, entry)
        updateDirty()
    }

    fun moveUp(index: Int) = move(index, index - 1)

    fun moveDown(index: Int) = move(index, index + 1)

    fun moveToTop(index: Int) = move(index, 0)

    fun moveToBottom(index: Int) = move(index, entries.lastIndex)

    fun remove(index: Int) {
        if (index !in entries.indices) return
        entries.removeAt(index)
        updateDirty()
    }

    /**
     * Appends a saved filter row, using the same shape the Stash web UI writes
     */
    fun addSavedFilter(filter: SavedFilter): Long {
        val key = keyGenerator.incrementAndGet()
        entries.add(
            HomeRowEntry(
                key,
                mapOf(
                    "__typename" to "SavedFilter",
                    "savedFilterId" to (filter.id.toIntOrNull() ?: filter.id),
                ),
            ),
        )
        updateDirty()
        return key
    }

    fun resetToDefault() {
        entries.clear()
        entries.addAll(
            MainPageStartupUtils.defaultFrontPageContent().map {
                HomeRowEntry(keyGenerator.incrementAndGet(), HashMap<String, Any?>(it))
            },
        )
        updateDirty()
    }

    fun isOnHomeScreen(filterId: String): Boolean = entries.any { savedFilterIdOf(it.raw) == filterId }

    fun hasServerContinueWatching(): Boolean =
        entries.any { entry ->
            val filter = savedFilterIdOf(entry.raw)?.let { savedFilters[it] }
            filter != null && ContinueWatching.isContinueWatchingSavedFilter(filter)
        }

    fun addContinueWatchingToServer(
        context: Context,
        server: StashServer,
        onSuccess: (Long) -> Unit,
        onError: (Exception) -> Unit,
    ) {
        if (isSaving) return
        isSaving = true
        viewModelScope.launch {
            try {
                val existingFilter =
                    savedFiltersByType[DataType.SCENE]
                        .orEmpty()
                        .firstOrNull { ContinueWatching.isContinueWatchingSavedFilter(it) }
                val filter =
                    withContext(Dispatchers.IO) {
                        val resolved =
                            existingFilter ?: MutationEngine(server).saveFilter(
                                ContinueWatching.buildSaveFilterInput(
                                    context.getString(R.string.continue_watching),
                                ),
                            )
                        val newEntry =
                            if (!isOnHomeScreen(resolved.id)) {
                                HomeRowEntry(
                                    keyGenerator.incrementAndGet(),
                                    mapOf(
                                        "__typename" to "SavedFilter",
                                        "savedFilterId" to (resolved.id.toIntOrNull() ?: resolved.id),
                                    ),
                                )
                            } else {
                                null
                            }
                        val nextContent =
                            buildList {
                                if (newEntry != null) add(newEntry.raw)
                                addAll(entries.map { it.raw })
                            }
                        MutationEngine(server).setFrontPageContent(nextContent)
                        server.updateServerPrefs()
                        context.preferences.updateData { prefs ->
                            prefs.updateInterfacePreferences { showContinueWatchingRow = false }
                        }
                        Pair(resolved, newEntry)
                    }
                val (resolved, newEntry) = filter
                savedFilters[resolved.id] = resolved
                val currentSceneFilters = savedFiltersByType[DataType.SCENE].orEmpty()
                if (currentSceneFilters.none { it.id == resolved.id }) {
                    savedFiltersByType[DataType.SCENE] = currentSceneFilters + resolved
                }
                if (newEntry != null) {
                    entries.add(0, newEntry)
                }
                val content = entries.map { it.raw }
                originalList = content
                dirty = false
                MainPageStartupUtils.frontPageVersion++
                val focusKey =
                    newEntry?.key
                        ?: entries.firstOrNull { savedFilterIdOf(it.raw) == resolved.id }?.key
                        ?: entries.firstOrNull()?.key
                        ?: 0L
                onSuccess(focusKey)
            } catch (ce: CancellationException) {
                throw ce
            } catch (ex: Exception) {
                Log.e(TAG, "Failed to sync Continue Watching to server", ex)
                onError(ex)
            } finally {
                isSaving = false
            }
        }
    }

    fun save(
        server: StashServer,
        onSuccess: () -> Unit,
        onError: (Exception) -> Unit,
    ) {
        if (isSaving) return
        isSaving = true
        val content = entries.map { it.raw }
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    MutationEngine(server).setFrontPageContent(content)
                    server.updateServerPrefs()
                }
                originalList = content
                dirty = false
                MainPageStartupUtils.frontPageVersion++
                onSuccess()
            } catch (ce: CancellationException) {
                throw ce
            } catch (ex: Exception) {
                Log.e(TAG, "Failed to save home screen rows", ex)
                onError(ex)
            } finally {
                isSaving = false
            }
        }
    }

    companion object {
        private fun normalizeMap(value: Any?): Map<String, Any?>? =
            (value as? Map<*, *>)?.let { map ->
                LinkedHashMap<String, Any?>().apply {
                    map.forEach { (k, v) -> if (k != null) put(k.toString(), v) }
                }
            }
    }
}

private fun savedFilterIdOf(raw: Map<String, Any?>): String? {
    val value = raw.entries.firstOrNull { it.key.equals("savedFilterId", ignoreCase = true) }?.value ?: return null
    return when (value) {
        is Double -> if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()
        is Float -> if (value % 1f == 0f) value.toLong().toString() else value.toString()
        else -> value.toString()
    }
}

private fun pluralName(
    context: Context,
    dataType: DataType?,
): String = dataType?.let { context.getString(it.pluralStringId) } ?: "Unknown type"

/**
 * Returns (title, subtitle) for a home row entry. Never throws.
 */
fun describeHomeRow(
    context: Context,
    raw: Map<String, Any?>,
    savedFilters: Map<String, SavedFilter>,
): Pair<String, String> =
    try {
        val typename = raw["__typename"]?.toString().orEmpty()
        when (typename.lowercase()) {
            "customfilter" -> {
                val message = raw["message"] as? Map<*, *>
                val id = message?.get("id")?.toString()
                val objects = (message?.get("values") as? Map<*, *>)?.get("objects")?.toString()
                val title =
                    when (id) {
                        "recently_added_objects" ->
                            context.getString(R.string.stashapp_recently_added_objects, objects ?: "")

                        "recently_released_objects" ->
                            context.getString(R.string.stashapp_recently_released_objects, objects ?: "")

                        else -> objects ?: "Custom row"
                    }
                val mode = raw["mode"]?.toString()?.let { FilterMode.safeValueOf(it) }
                val dataType = mode?.let { DataType.fromFilterMode(it) }
                title to "Built-in · ${pluralName(context, dataType)}"
            }

            "savedfilter" -> {
                val id = savedFilterIdOf(raw)
                val filter = id?.let { savedFilters[it] }
                if (filter != null) {
                    filter.name to "Saved filter · ${pluralName(context, DataType.fromFilterMode(filter.mode))}"
                } else {
                    "Missing saved filter (#${id ?: "?"})" to "Saved filter not found on server · kept as-is"
                }
            }

            else -> "Unsupported row (${typename.ifBlank { "unknown" }})" to "Not shown in the app · kept as-is"
        }
    } catch (ex: Exception) {
        Log.w(TAG, "Error describing home row $raw", ex)
        "Unknown row" to "Kept as-is"
    }

@Composable
fun CustomiseHomePage(
    server: StashServer,
    navigationManager: NavigationManager,
    uiConfig: ComposeUiConfig,
    modifier: Modifier = Modifier,
    viewModel: CustomiseHomeViewModel = viewModel(),
) {
    val context = LocalContext.current
    val tokens = LocalAppDesignTokens.current

    LaunchedEffect(server) {
        viewModel.init(server)
    }

    if (!uiConfig.readOnlyModeDisabled) {
        val backFocus = remember { FocusRequester() }
        LaunchedEffect(Unit) { backFocus.tryRequestFocus() }
        Column(
            modifier = modifier.fillMaxSize().padding(32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "Read-only mode is enabled",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Button(
                onClick = { navigationManager.goBack() },
                modifier = Modifier.focusRequester(backFocus),
            ) {
                Text("Back")
            }
        }
        return
    }

    val listState = rememberLazyListState()
    val rowFocusRequesters = remember { mutableMapOf<Long, FocusRequester>() }
    val addFocusRequester = remember { FocusRequester() }
    var pendingFocusKey by remember { mutableStateOf<Long?>(null) }
    var focusAddButton by remember { mutableStateOf(false) }

    var actionRowKey by remember { mutableStateOf<Long?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }

    // Move focus to a row after it was moved/added/removed
    LaunchedEffect(pendingFocusKey) {
        val key = pendingFocusKey ?: return@LaunchedEffect
        val index = viewModel.entries.indexOfFirst { it.key == key }
        if (index >= 0) {
            listState.animateScrollToItem(index)
            for (attempt in 0 until 5) {
                withFrameNanos { }
                if (rowFocusRequesters[key]?.tryRequestFocus() == true) break
            }
        }
        pendingFocusKey = null
    }
    LaunchedEffect(focusAddButton) {
        if (focusAddButton) {
            withFrameNanos { }
            addFocusRequester.tryRequestFocus()
            focusAddButton = false
        }
    }

    // Initial focus once loaded
    LaunchedEffect(viewModel.isLoading) {
        if (!viewModel.isLoading) {
            val first = viewModel.entries.firstOrNull()
            if (first != null) pendingFocusKey = first.key else focusAddButton = true
        }
    }

    BackHandler(enabled = viewModel.dirty) {
        showDiscardDialog = true
    }

    fun doSave() {
        viewModel.save(
            server = server,
            onSuccess = {
                Toast.makeText(context, "Home screen saved", Toast.LENGTH_SHORT).show()
                navigationManager.goBack()
            },
            onError = { ex ->
                Toast
                    .makeText(context, "Failed to save: ${ex.localizedMessage ?: ex.javaClass.simpleName}", Toast.LENGTH_LONG)
                    .show()
            },
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (viewModel.isLoading) {
            CircularProgress(modifier = Modifier.size(120.dp).align(Alignment.Center))
        } else {
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = 48.dp, vertical = 28.dp),
            ) {
                Text(
                    text = "Customise home screen",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "Press OK on a row to move or remove it. Changes sync with the Stash web UI front page.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
                val hasServerContinueWatching = viewModel.hasServerContinueWatching()
                if (!hasServerContinueWatching) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(top = 12.dp),
                    ) {
                        Button(
                            onClick = {
                                viewModel.addContinueWatchingToServer(
                                    context = context,
                                    server = server,
                                    onSuccess = { key ->
                                        if (key != 0L) pendingFocusKey = key
                                        Toast
                                            .makeText(
                                                context,
                                                context.getString(R.string.continue_watching_synced_toast),
                                                Toast.LENGTH_SHORT,
                                            ).show()
                                    },
                                    onError = { ex ->
                                        Toast
                                            .makeText(
                                                context,
                                                "Failed to sync: ${ex.localizedMessage ?: ex.javaClass.simpleName}",
                                                Toast.LENGTH_LONG,
                                            ).show()
                                    },
                                )
                            },
                            enabled = !viewModel.isSaving,
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(Modifier.size(8.dp))
                            Text(text = stringResource(R.string.sync_continue_watching_button))
                        }
                        Text(
                            text = stringResource(R.string.sync_continue_watching_summary),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    Text(
                        text = stringResource(R.string.continue_watching_synced_status),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(vertical = 16.dp),
                ) {
                    PrimaryActionButton(
                        onClick = { doSave() },
                        enabled = viewModel.dirty && !viewModel.isSaving,
                    ) {
                        if (viewModel.isSaving) {
                            CircularProgress(modifier = Modifier.size(20.dp))
                        } else {
                            Icon(Icons.Default.Check, contentDescription = null)
                        }
                        Spacer(Modifier.size(8.dp))
                        Text("Save")
                    }
                    Button(
                        onClick = { showAddDialog = true },
                        enabled = !viewModel.isSaving,
                        modifier = Modifier.focusRequester(addFocusRequester),
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                        Text("Add row")
                    }
                    Button(
                        onClick = { showResetDialog = true },
                        enabled = !viewModel.isSaving,
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                        Text("Reset to default")
                    }
                    Button(
                        onClick = {
                            if (viewModel.dirty) showDiscardDialog = true else navigationManager.goBack()
                        },
                    ) {
                        Icon(Icons.Default.Close, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                        Text("Cancel")
                    }
                }

                val panelShape = RoundedCornerShape(12.dp)
                if (viewModel.entries.isEmpty()) {
                    Text(
                        text = "No rows. The app will show the default rows. Use \"Add row\" to add saved filters.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                } else {
                    LazyColumn(
                        state = listState,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        contentPadding = PaddingValues(8.dp),
                        modifier =
                            Modifier
                                .fillMaxWidth(0.75f)
                                .weight(1f)
                                .background(tokens.cardContainer, panelShape)
                                .border(1.dp, tokens.subtleBorder, panelShape),
                    ) {
                        itemsIndexed(viewModel.entries, key = { _, entry -> entry.key }) { index, entry ->
                            val (title, subtitle) = describeHomeRow(context, entry.raw, viewModel.savedFilters)
                            val focusRequester = rowFocusRequesters.getOrPut(entry.key) { FocusRequester() }
                            ListItem(
                                selected = false,
                                enabled = !viewModel.isSaving,
                                onClick = { actionRowKey = entry.key },
                                leadingContent = {
                                    Text(
                                        text = "${index + 1}",
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                },
                                headlineContent = {
                                    Text(text = title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                },
                                supportingContent = {
                                    Text(text = subtitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                },
                                modifier = Modifier.focusRequester(focusRequester),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }

    // Per-row actions
    actionRowKey?.let { key ->
        val index = viewModel.entries.indexOfFirst { it.key == key }
        if (index < 0) {
            return@let
        }
        val entry = viewModel.entries[index]
        val lastIndex = viewModel.entries.lastIndex
        val title = describeHomeRow(context, entry.raw, viewModel.savedFilters).first
        val items =
            listOf<DialogItemEntry>(
                DialogItem(
                    headlineContent = { Text("Move to top") },
                    onClick = {
                        viewModel.moveToTop(index)
                        pendingFocusKey = key
                    },
                    enabled = index > 0,
                ),
                DialogItem(
                    headlineContent = { Text("Move up") },
                    onClick = {
                        viewModel.moveUp(index)
                        pendingFocusKey = key
                    },
                    enabled = index > 0,
                ),
                DialogItem(
                    headlineContent = { Text("Move down") },
                    onClick = {
                        viewModel.moveDown(index)
                        pendingFocusKey = key
                    },
                    enabled = index < lastIndex,
                ),
                DialogItem(
                    headlineContent = { Text("Move to bottom") },
                    onClick = {
                        viewModel.moveToBottom(index)
                        pendingFocusKey = key
                    },
                    enabled = index < lastIndex,
                ),
                DialogItem(
                    headlineContent = { Text("Remove") },
                    onClick = {
                        viewModel.remove(index)
                        val next = viewModel.entries.getOrNull(index) ?: viewModel.entries.lastOrNull()
                        if (next != null) pendingFocusKey = next.key else focusAddButton = true
                    },
                    isDestructive = true,
                ),
            )
        DialogPopup(
            showDialog = true,
            title = title,
            dialogItems = items,
            onDismissRequest = {
                actionRowKey = null
                if (pendingFocusKey == null && !focusAddButton) pendingFocusKey = key
            },
            dismissOnClick = true,
            waitToLoad = false,
        )
    }

    if (showAddDialog) {
        val items = mutableListOf<DialogItemEntry>()
        DataType.entries.forEach { type ->
            val filters = viewModel.savedFiltersByType[type].orEmpty().sortedBy { it.name.lowercase() }
            filters.forEachIndexed { idx, filter ->
                val onHome = viewModel.isOnHomeScreen(filter.id)
                items.add(
                    DialogItem(
                        headlineContent = { Text(filter.name) },
                        supportingContent = if (onHome) ({ Text("Already on home screen") }) else null,
                        onClick = {
                            val key = viewModel.addSavedFilter(filter)
                            pendingFocusKey = key
                        },
                        enabled = !onHome,
                        sectionHeader = if (idx == 0) context.getString(type.pluralStringId) else null,
                    ),
                )
            }
        }
        if (items.isEmpty()) {
            items.add(
                DialogItem(
                    headlineContent = { Text("No saved filters on server") },
                    supportingContent = { Text("Create a saved filter first (in the app filter view or the web UI)") },
                    onClick = {},
                    enabled = false,
                ),
            )
        }
        DialogPopup(
            showDialog = true,
            title = "Add row",
            dialogItems = items,
            onDismissRequest = { showAddDialog = false },
            dismissOnClick = true,
            waitToLoad = false,
        )
    }

    if (showResetDialog) {
        DialogPopup(
            showDialog = true,
            title = "Reset to default rows?",
            dialogItems =
                listOf(
                    DialogItem(
                        headlineContent = { Text("Reset") },
                        supportingContent = { Text("Replaces all rows with Recently added / Recently released scenes. Not saved until you press Save.") },
                        onClick = {
                            viewModel.resetToDefault()
                            viewModel.entries.firstOrNull()?.let { pendingFocusKey = it.key }
                        },
                        isDestructive = true,
                    ),
                    DialogItem(headlineContent = { Text("Keep current") }, onClick = {}),
                ),
            onDismissRequest = { showResetDialog = false },
            dismissOnClick = true,
            waitToLoad = false,
        )
    }

    if (showDiscardDialog) {
        DialogPopup(
            showDialog = true,
            title = "Discard unsaved changes?",
            dialogItems =
                listOf(
                    DialogItem(
                        headlineContent = { Text("Discard") },
                        onClick = { navigationManager.goBack() },
                        isDestructive = true,
                    ),
                    DialogItem(headlineContent = { Text("Keep editing") }, onClick = {}),
                ),
            onDismissRequest = { showDiscardDialog = false },
            dismissOnClick = true,
            waitToLoad = false,
        )
    }
}

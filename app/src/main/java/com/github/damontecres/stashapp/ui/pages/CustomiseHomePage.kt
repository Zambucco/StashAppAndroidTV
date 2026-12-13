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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.api.fragment.SavedFilter
import com.github.damontecres.stashapp.api.type.FilterMode
import com.github.damontecres.stashapp.data.DataType
import com.github.damontecres.stashapp.navigation.NavigationManager
import com.github.damontecres.stashapp.ui.ComposeUiConfig
import com.github.damontecres.stashapp.ui.LocalMusicEventsMode
import com.github.damontecres.stashapp.ui.compat.Button
import com.github.damontecres.stashapp.ui.compat.ListItem
import com.github.damontecres.stashapp.ui.compat.PrimaryActionButton
import com.github.damontecres.stashapp.ui.components.CircularProgress
import com.github.damontecres.stashapp.ui.components.DialogItem
import com.github.damontecres.stashapp.ui.components.DialogItemDivider
import com.github.damontecres.stashapp.ui.components.DialogItemEntry
import com.github.damontecres.stashapp.ui.components.DialogPopup
import com.github.damontecres.stashapp.ui.components.filter.InputTextAction
import com.github.damontecres.stashapp.ui.components.filter.InputTextDialog
import com.github.damontecres.stashapp.ui.components.normalizeServerFrontPageRows
import com.github.damontecres.stashapp.ui.components.prefs.stashUiDefaultHomeOrDefault
import com.github.damontecres.stashapp.ui.dataTypePluralName
import com.github.damontecres.stashapp.ui.theme.LocalAppDesignTokens
import com.github.damontecres.stashapp.ui.tryRequestFocus
import com.github.damontecres.stashapp.util.ContinueWatching
import com.github.damontecres.stashapp.util.HomeBuiltInRowIds
import com.github.damontecres.stashapp.util.HomeLayoutCodec
import com.github.damontecres.stashapp.util.HomeLayoutIds
import com.github.damontecres.stashapp.util.HomeLayoutPresets
import com.github.damontecres.stashapp.util.HomeLayoutStore
import com.github.damontecres.stashapp.util.HomeRowNaming
import com.github.damontecres.stashapp.util.MutationEngine
import com.github.damontecres.stashapp.util.QueryEngine
import com.github.damontecres.stashapp.util.SavedHomeLayout
import com.github.damontecres.stashapp.util.StashServer
import com.github.damontecres.stashapp.util.getCaseInsensitive
import com.github.damontecres.stashapp.util.isValidEditedName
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
 * One row of the home screen (one entry of `frontPageContent` or a local layout).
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

    var editingLayoutId by mutableStateOf(HomeLayoutIds.SERVER)
        private set
    var isLoading by mutableStateOf(true)
        private set
    var isSaving by mutableStateOf(false)
        private set
    var dirty by mutableStateOf(false)
        private set

    fun init(
        server: StashServer,
        legacyStashUiDefaultHome: Boolean,
        canWriteServer: Boolean = true,
    ) {
        if (initializedServer == server) return
        initializedServer = server
        isLoading = true
        viewModelScope.launch {
            try {
                HomeLayoutStore.selectServer(server)
                if (server.serverPreferences.uiConfiguration == null) {
                    withContext(Dispatchers.IO) { server.updateServerPrefs() }
                } else {
                    withContext(Dispatchers.IO) {
                        runCatching { server.updateServerPrefs() }
                            .onFailure { ex ->
                                if (ex is CancellationException) throw ex
                                Log.w(TAG, "Failed refreshing server prefs; keeping cached uiConfiguration", ex)
                            }
                    }
                }
                HomeLayoutStore.syncFromServer(server, canWriteServer)
                val initialLayoutId = HomeLayoutStore.resolveActiveLayoutId(legacyStashUiDefaultHome)
                loadLayoutIntoEditor(initialLayoutId, server)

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

    private fun serverRowsOrDefault(server: StashServer): List<Map<String, Any?>> {
        val configured =
            (server.serverPreferences.uiConfiguration?.getCaseInsensitive("frontPageContent") as? List<*>)
                ?.mapNotNull { normalizeMap(it) }
                ?.takeIf { it.isNotEmpty() }
        return configured ?: MainPageStartupUtils.defaultFrontPageContent().map { HashMap<String, Any?>(it) }
    }

    private fun rowsForLayout(
        layoutId: String,
        server: StashServer,
    ): List<Map<String, Any?>> =
        when (layoutId) {
            HomeLayoutIds.STASH_UI ->
                HomeLayoutPresets.stashUiFrontPageContent().map { HashMap<String, Any?>(it) }

            HomeLayoutIds.SERVER -> serverRowsOrDefault(server)

            else -> {
                val saved = HomeLayoutStore.findLayout(layoutId)
                saved?.rows?.map { HashMap<String, Any?>(it) }
                    ?: serverRowsOrDefault(server)
            }
        }

    private fun loadLayoutIntoEditor(
        layoutId: String,
        server: StashServer,
    ) {
        val resolvedId =
            if (layoutId == HomeLayoutIds.SERVER ||
                layoutId == HomeLayoutIds.STASH_UI ||
                HomeLayoutStore.findLayout(layoutId) != null
            ) {
                layoutId
            } else {
                HomeLayoutIds.SERVER
            }
        editingLayoutId = resolvedId
        val content = rowsForLayout(resolvedId, server)
        originalList = content
        entries.clear()
        entries.addAll(content.map { HomeRowEntry(keyGenerator.incrementAndGet(), it) })
        dirty = false
    }

    fun switchEditingLayout(
        layoutId: String,
        server: StashServer,
    ) {
        loadLayoutIntoEditor(layoutId, server)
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

    fun addBuiltInRow(raw: Map<String, Any?>): Long {
        val key = keyGenerator.incrementAndGet()
        entries.add(HomeRowEntry(key, HashMap(raw)))
        updateDirty()
        return key
    }

    fun hasBuiltInRow(messageId: String): Boolean =
        entries.any { entry ->
            entry.raw["__typename"]?.toString().equals("CustomFilter", ignoreCase = true) &&
                HomeLayoutPresets.customFilterMessageId(entry.raw) == messageId
        }

    fun resetToDefault() {
        val defaults =
            if (editingLayoutId == HomeLayoutIds.STASH_UI) {
                HomeLayoutPresets.stashUiFrontPageContent()
            } else {
                MainPageStartupUtils.defaultFrontPageContent()
            }
        entries.clear()
        entries.addAll(
            defaults.map {
                HomeRowEntry(keyGenerator.incrementAndGet(), HashMap<String, Any?>(it))
            },
        )
        updateDirty()
    }

    fun isOnHomeScreen(filterId: String): Boolean = entries.any { savedFilterIdOf(it.raw) == filterId }

    fun hasServerContinueWatching(): Boolean =
        entries.any { entry ->
            if (HomeLayoutPresets.customFilterMessageId(entry.raw) == HomeBuiltInRowIds.CONTINUE_WATCHING) {
                return@any true
            }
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

    fun saveCurrentLayout(
        server: StashServer,
        defaultSnapshotName: String,
        canWriteServer: Boolean = true,
        onSuccess: () -> Unit,
        onError: (Exception) -> Unit,
    ) {
        if (isSaving) return
        val content = entries.map { it.raw }
        val serverRows = normalizeServerFrontPageRows(server.serverPreferences.uiConfiguration)

        if (editingLayoutId == HomeLayoutIds.SERVER) {
            if (!dirty) {
                HomeLayoutStore.setActiveLayout(
                    layoutId = HomeLayoutIds.SERVER,
                    currentServerRows = serverRows,
                    defaultSnapshotName = defaultSnapshotName,
                )
                if (canWriteServer) {
                    HomeLayoutStore.pushToServerAsync(server)
                }
                MainPageStartupUtils.frontPageVersion++
                onSuccess()
                return
            }
            isSaving = true
            viewModelScope.launch {
                try {
                    HomeLayoutStore.setActiveLayout(HomeLayoutIds.SERVER)
                    withContext(Dispatchers.IO) {
                        MutationEngine(server).setFrontPageContent(content)
                        server.updateServerPrefs()
                    }
                    if (canWriteServer) {
                        HomeLayoutStore.pushToServer(server)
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
        } else if (editingLayoutId == HomeLayoutIds.STASH_UI) {
            HomeLayoutStore.setActiveLayout(
                layoutId = HomeLayoutIds.STASH_UI,
                currentServerRows = serverRows,
                defaultSnapshotName = defaultSnapshotName,
            )
            if (canWriteServer) {
                HomeLayoutStore.pushToServerAsync(server)
            }
            MainPageStartupUtils.frontPageVersion++
            onSuccess()
        } else {
            val updated = HomeLayoutStore.updateLayout(editingLayoutId, content, activate = true)
            if (updated != null) {
                HomeLayoutStore.setActiveLayout(
                    layoutId = editingLayoutId,
                    currentServerRows = serverRows,
                    defaultSnapshotName = defaultSnapshotName,
                )
                if (canWriteServer) {
                    HomeLayoutStore.pushToServerAsync(server)
                }
                originalList = updated.rows
                dirty = false
                MainPageStartupUtils.frontPageVersion++
                onSuccess()
            } else {
                onError(IllegalStateException("Saved layout not found"))
            }
        }
    }

    fun saveAsNewLayout(
        name: String,
        server: StashServer,
        defaultSnapshotName: String,
        canWriteServer: Boolean = true,
    ): SavedHomeLayout {
        val content = entries.map { it.raw }
        val serverRows = normalizeServerFrontPageRows(server.serverPreferences.uiConfiguration)
        val created =
            HomeLayoutStore.saveNewLayout(
                name = name,
                rows = content,
                activate = true,
                currentServerRowsToPreserve = serverRows,
                defaultSnapshotName = defaultSnapshotName,
            )
        if (canWriteServer) {
            HomeLayoutStore.pushToServerAsync(server)
        }
        editingLayoutId = created.id
        originalList = created.rows
        dirty = false
        MainPageStartupUtils.frontPageVersion++
        return created
    }

    fun activateLayout(
        layoutId: String,
        server: StashServer,
        defaultSnapshotName: String,
        canWriteServer: Boolean = true,
    ) {
        val serverRows = normalizeServerFrontPageRows(server.serverPreferences.uiConfiguration)
        HomeLayoutStore.setActiveLayout(
            layoutId = layoutId,
            currentServerRows = serverRows,
            defaultSnapshotName = defaultSnapshotName,
        )
        if (canWriteServer) {
            HomeLayoutStore.pushToServerAsync(server)
        }
        MainPageStartupUtils.frontPageVersion++
    }

    fun pushRowsToServer(
        rows: List<Map<String, Any?>>,
        server: StashServer,
        canWriteServer: Boolean = true,
        onSuccess: () -> Unit,
        onError: (Exception) -> Unit,
    ) {
        if (isSaving) return
        isSaving = true
        viewModelScope.launch {
            try {
                HomeLayoutStore.setActiveLayout(HomeLayoutIds.SERVER)
                withContext(Dispatchers.IO) {
                    MutationEngine(server).setFrontPageContent(rows)
                    server.updateServerPrefs()
                }
                if (canWriteServer) {
                    HomeLayoutStore.pushToServer(server)
                }
                loadLayoutIntoEditor(HomeLayoutIds.SERVER, server)
                MainPageStartupUtils.frontPageVersion++
                onSuccess()
            } catch (ce: CancellationException) {
                throw ce
            } catch (ex: Exception) {
                Log.e(TAG, "Failed to sync layout to server", ex)
                onError(ex)
            } finally {
                isSaving = false
            }
        }
    }

    fun renameSavedLayout(
        id: String,
        newName: String,
        server: StashServer,
        canWriteServer: Boolean = true,
    ): Boolean {
        val renamed = HomeLayoutStore.renameLayout(id, newName)
        if (renamed && canWriteServer) {
            HomeLayoutStore.pushToServerAsync(server)
        }
        return renamed
    }

    fun deleteSavedLayout(
        id: String,
        server: StashServer,
        canWriteServer: Boolean = true,
    ): Boolean {
        val wasActive = HomeLayoutStore.state.value.activeLayoutId == id
        val deleted = HomeLayoutStore.deleteLayout(id)
        if (deleted) {
            if (canWriteServer) {
                HomeLayoutStore.pushToServerAsync(server)
            }
            if (editingLayoutId == id) {
                loadLayoutIntoEditor(HomeLayoutIds.SERVER, server)
            }
            if (wasActive) {
                MainPageStartupUtils.frontPageVersion++
            }
        }
        return deleted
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
    musicEventsMode: Boolean,
): String = dataType?.let { context.getString(it.pluralNameRes(musicEventsMode)) } ?: "Unknown type"

/**
 * Returns (title, subtitle) for a home row entry. Never throws.
 */
fun describeHomeRow(
    context: Context,
    raw: Map<String, Any?>,
    savedFilters: Map<String, SavedFilter>,
    musicEventsMode: Boolean = false,
): Pair<String, String> =
    try {
        val typename = raw["__typename"]?.toString().orEmpty()
        when (typename.lowercase()) {
            "customfilter" -> {
                val message = raw["message"] as? Map<*, *>
                val id = message?.get("id")?.toString()
                val objects = (message?.get("values") as? Map<*, *>)?.get("objects")?.toString()
                val mode = raw["mode"]?.toString()?.let { FilterMode.safeValueOf(it) }
                val dataType = mode?.let { DataType.fromFilterMode(it) }
                val title =
                    HomeRowNaming.title(
                        context = context,
                        messageId = id,
                        serverObjects = objects,
                        dataType = dataType,
                        musicEventsMode = musicEventsMode,
                        defaultTitle = objects ?: "Custom row",
                    )
                title to "Built-in · ${pluralName(context, dataType, musicEventsMode)}"
            }

            "savedfilter" -> {
                val id = savedFilterIdOf(raw)
                val filter = id?.let { savedFilters[it] }
                if (filter != null) {
                    filter.name to "Saved filter · ${pluralName(context, DataType.fromFilterMode(filter.mode), musicEventsMode)}"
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
    val legacyStashUi = uiConfig.preferences.interfacePreferences.stashUiDefaultHomeOrDefault
    val layoutState by HomeLayoutStore.state.collectAsState()
    val activeLayoutId = HomeLayoutCodec.resolveActiveLayoutId(layoutState, legacyStashUi)

    val serverTitle = stringResource(R.string.home_layout_server)
    val stashUiTitle = stringResource(R.string.home_layout_stash_ui)
    val defaultSnapshotName = stringResource(R.string.home_layout_saved_default_name)

    LaunchedEffect(server) {
        viewModel.init(server, legacyStashUi, uiConfig.readOnlyModeDisabled)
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
    var showLayoutsDialog by remember { mutableStateOf(false) }
    var layoutActionTargetId by remember { mutableStateOf<String?>(null) }
    var textInputAction by remember { mutableStateOf<InputTextAction?>(null) }
    var deleteConfirmLayout by remember { mutableStateOf<SavedHomeLayout?>(null) }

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

    fun openSaveAsDialog() {
        val defaultName =
            when (viewModel.editingLayoutId) {
                HomeLayoutIds.SERVER -> defaultSnapshotName
                HomeLayoutIds.STASH_UI -> "Custom Stash UI"
                else -> "${HomeLayoutStore.findLayout(viewModel.editingLayoutId)?.name ?: "Custom"} Copy"
            }
        textInputAction =
            InputTextAction(
                title = context.getString(R.string.home_layout_name_title),
                value = defaultName,
                keyboardType = KeyboardType.Text,
                isValid = ::isValidEditedName,
                onSubmit = { entered ->
                    val created = viewModel.saveAsNewLayout(entered, server, defaultSnapshotName, uiConfig.readOnlyModeDisabled)
                    Toast.makeText(context, "Saved layout \"${created.name}\"", Toast.LENGTH_SHORT).show()
                },
            )
    }

    fun doSave() {
        if (viewModel.editingLayoutId == HomeLayoutIds.STASH_UI && viewModel.dirty) {
            openSaveAsDialog()
            return
        }
        viewModel.saveCurrentLayout(
            server = server,
            defaultSnapshotName = defaultSnapshotName,
            canWriteServer = uiConfig.readOnlyModeDisabled,
            onSuccess = {
                Toast.makeText(context, "Home layout saved", Toast.LENGTH_SHORT).show()
                navigationManager.goBack()
            },
            onError = { ex ->
                Toast
                    .makeText(context, "Failed to save: ${ex.localizedMessage ?: ex.javaClass.simpleName}", Toast.LENGTH_LONG)
                    .show()
            },
        )
    }

    val editingLayoutName =
        HomeLayoutStore.layoutDisplayName(
            layoutId = viewModel.editingLayoutId,
            serverLabel = serverTitle,
            stashUiLabel = stashUiTitle,
        )
    val isEditingServer = viewModel.editingLayoutId == HomeLayoutIds.SERVER
    val isEditingStashUi = viewModel.editingLayoutId == HomeLayoutIds.STASH_UI
    val isEditingActive = activeLayoutId == viewModel.editingLayoutId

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
                    text = stringResource(R.string.customise_home_screen),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                val subtitle =
                    when {
                        isEditingServer && !uiConfig.readOnlyModeDisabled ->
                            "Layout: $editingLayoutName · Read-only mode: use \"Save as layout…\" to save locally"
                        isEditingServer ->
                            "Layout: $editingLayoutName · Syncs with Stash web UI front page"
                        isEditingStashUi ->
                            "Layout: $editingLayoutName (Preset) · Edit rows and press \"Save as layout…\" to save a custom copy"
                        !uiConfig.readOnlyModeDisabled ->
                            "Layout: $editingLayoutName (Saved) · Read-only mode: changes save locally on this TV"
                        else ->
                            "Layout: $editingLayoutName (Saved) · Syncs across your TVs via Stash server"
                    }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
                if (isEditingServer && uiConfig.readOnlyModeDisabled) {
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
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(vertical = 16.dp),
                ) {
                    val saveEnabled =
                        !viewModel.isSaving &&
                            when {
                                isEditingStashUi -> viewModel.dirty || !isEditingActive
                                isEditingServer ->
                                    (!viewModel.dirty && !isEditingActive) ||
                                        (uiConfig.readOnlyModeDisabled && (viewModel.dirty || !isEditingActive))
                                else -> viewModel.dirty || !isEditingActive
                            }
                    val saveLabel =
                        when {
                            isEditingStashUi && viewModel.dirty -> stringResource(R.string.home_layout_save_as)
                            !viewModel.dirty && !isEditingActive -> "Use layout"
                            else -> "Save"
                        }
                    PrimaryActionButton(
                        onClick = { doSave() },
                        enabled = saveEnabled,
                    ) {
                        if (viewModel.isSaving) {
                            CircularProgress(modifier = Modifier.size(20.dp))
                        } else {
                            Icon(Icons.Default.Check, contentDescription = null)
                        }
                        Spacer(Modifier.size(8.dp))
                        Text(saveLabel)
                    }
                    Button(
                        onClick = { openSaveAsDialog() },
                        enabled = !viewModel.isSaving,
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                        Text(stringResource(R.string.home_layout_save_as))
                    }
                    Button(
                        onClick = { showLayoutsDialog = true },
                        enabled = !viewModel.isSaving,
                    ) {
                        Icon(Icons.Default.Menu, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                        Text("Layouts (${layoutState.layouts.size + 2})")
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
                        Text("Reset")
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
                        text = "No rows. Use \"Add row\" to add built-in rows or saved filters.",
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
                            val (title, subtitle) = describeHomeRow(context, entry.raw, viewModel.savedFilters, LocalMusicEventsMode.current)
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
        val title = describeHomeRow(context, entry.raw, viewModel.savedFilters, LocalMusicEventsMode.current).first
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
        val builtInRows = HomeLayoutPresets.builtInAddableRows()
        builtInRows.forEachIndexed { idx, raw ->
            val msgId = HomeLayoutPresets.customFilterMessageId(raw).orEmpty()
            val (rowTitle, _) = describeHomeRow(context, raw, viewModel.savedFilters, LocalMusicEventsMode.current)
            val alreadyAdded = viewModel.hasBuiltInRow(msgId)
            items.add(
                DialogItem(
                    headlineContent = { Text(rowTitle) },
                    supportingContent = if (alreadyAdded) ({ Text("Already in this layout") }) else null,
                    onClick = {
                        val key = viewModel.addBuiltInRow(raw)
                        pendingFocusKey = key
                    },
                    enabled = !alreadyAdded,
                    sectionHeader = if (idx == 0) "Built-in rows" else null,
                ),
            )
        }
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
                        sectionHeader = if (idx == 0) dataTypePluralName(type) else null,
                    ),
                )
            }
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

    if (showLayoutsDialog) {
        val items =
            buildList<DialogItemEntry> {
                add(
                    DialogItem(
                        headlineContent = { Text(serverTitle) },
                        supportingContent = { Text(stringResource(R.string.home_layout_server_desc)) },
                        trailingContent =
                            if (activeLayoutId == HomeLayoutIds.SERVER) {
                                { Icon(Icons.Default.Check, contentDescription = null, tint = tokens.accent) }
                            } else {
                                null
                            },
                        sectionHeader = "Presets",
                        onClick = { layoutActionTargetId = HomeLayoutIds.SERVER },
                    ),
                )
                add(
                    DialogItem(
                        headlineContent = { Text(stashUiTitle) },
                        supportingContent = { Text(stringResource(R.string.home_layout_stash_ui_desc)) },
                        trailingContent =
                            if (activeLayoutId == HomeLayoutIds.STASH_UI) {
                                { Icon(Icons.Default.Check, contentDescription = null, tint = tokens.accent) }
                            } else {
                                null
                            },
                        onClick = { layoutActionTargetId = HomeLayoutIds.STASH_UI },
                    ),
                )
                layoutState.layouts.forEachIndexed { idx, saved ->
                    val rowCount = saved.rows.size
                    add(
                        DialogItem(
                            headlineContent = { Text(saved.name) },
                            supportingContent = { Text(if (rowCount == 1) "1 row" else "$rowCount rows") },
                            trailingContent =
                                if (activeLayoutId == saved.id) {
                                    { Icon(Icons.Default.Check, contentDescription = null, tint = tokens.accent) }
                                } else {
                                    null
                                },
                            sectionHeader = if (idx == 0) "Saved Layouts" else null,
                            onClick = { layoutActionTargetId = saved.id },
                        ),
                    )
                }
            }
        DialogPopup(
            showDialog = true,
            title = stringResource(R.string.home_layout_title),
            dialogItems = items,
            onDismissRequest = { showLayoutsDialog = false },
            dismissOnClick = true,
            waitToLoad = false,
        )
    }

    layoutActionTargetId?.let { targetId ->
        val saved = layoutState.layouts.firstOrNull { it.id == targetId }
        val targetTitle =
            HomeLayoutStore.layoutDisplayName(
                layoutId = targetId,
                serverLabel = serverTitle,
                stashUiLabel = stashUiTitle,
            )
        val items =
            buildList<DialogItemEntry> {
                add(
                    DialogItem(
                        headlineContent = { Text("Use on Home screen") },
                        supportingContent = { Text("Activate without discarding editor state") },
                        leadingContent = { Icon(Icons.Default.Check, contentDescription = null) },
                        onClick = {
                            viewModel.activateLayout(targetId, server, defaultSnapshotName, uiConfig.readOnlyModeDisabled)
                            Toast.makeText(context, "Active layout: $targetTitle", Toast.LENGTH_SHORT).show()
                        },
                    ),
                )
                add(
                    DialogItem(
                        headlineContent = { Text("Edit in customiser") },
                        leadingContent = { Icon(Icons.Default.Edit, contentDescription = null) },
                        onClick = {
                            viewModel.switchEditingLayout(targetId, server)
                            viewModel.entries.firstOrNull()?.let { pendingFocusKey = it.key }
                        },
                    ),
                )
                if (saved != null) {
                    add(
                        DialogItem(
                            headlineContent = { Text(stringResource(R.string.home_layout_rename)) },
                            leadingContent = { Icon(Icons.Default.Edit, contentDescription = null) },
                            onClick = {
                                textInputAction =
                                    InputTextAction(
                                        title = context.getString(R.string.home_layout_rename),
                                        value = saved.name,
                                        keyboardType = KeyboardType.Text,
                                        isValid = ::isValidEditedName,
                                        onSubmit = { newName ->
                                            viewModel.renameSavedLayout(saved.id, newName, server, uiConfig.readOnlyModeDisabled)
                                        },
                                    )
                            },
                        ),
                    )
                    if (uiConfig.readOnlyModeDisabled) {
                        add(
                            DialogItem(
                                headlineContent = { Text(stringResource(R.string.home_layout_push_to_server)) },
                                supportingContent = { Text("Replace the Stash server's frontPageContent with this layout") },
                                onClick = {
                                    viewModel.pushRowsToServer(
                                        rows = saved.rows,
                                        server = server,
                                        canWriteServer = uiConfig.readOnlyModeDisabled,
                                        onSuccess = {
                                            Toast.makeText(context, "Synced \"$targetTitle\" to server", Toast.LENGTH_SHORT).show()
                                        },
                                        onError = { ex ->
                                            Toast
                                                .makeText(context, "Failed to sync: ${ex.localizedMessage}", Toast.LENGTH_LONG)
                                                .show()
                                        },
                                    )
                                },
                            ),
                        )
                    }
                    add(DialogItemDivider)
                    add(
                        DialogItem(
                            headlineContent = { Text(stringResource(R.string.home_layout_delete)) },
                            leadingContent = { Icon(Icons.Default.Delete, contentDescription = null) },
                            isDestructive = true,
                            onClick = { deleteConfirmLayout = saved },
                        ),
                    )
                }
            }
        DialogPopup(
            showDialog = true,
            title = targetTitle,
            dialogItems = items,
            onDismissRequest = { layoutActionTargetId = null },
            dismissOnClick = true,
            waitToLoad = false,
        )
    }

    deleteConfirmLayout?.let { saved ->
        DialogPopup(
            showDialog = true,
            title = "${stringResource(R.string.home_layout_delete)} \"${saved.name}\"?",
            dialogItems =
                listOf(
                    DialogItem(
                        headlineContent = { Text(stringResource(R.string.stashapp_actions_cancel)) },
                        onClick = {},
                    ),
                    DialogItem(
                        headlineContent = { Text(stringResource(R.string.home_layout_delete)) },
                        isDestructive = true,
                        onClick = { viewModel.deleteSavedLayout(saved.id, server, uiConfig.readOnlyModeDisabled) },
                    ),
                ),
            onDismissRequest = { deleteConfirmLayout = null },
            dismissOnClick = true,
            waitToLoad = false,
        )
    }

    textInputAction?.let { action ->
        InputTextDialog(
            onDismissRequest = { textInputAction = null },
            action = action,
        )
    }

    if (showResetDialog) {
        val resetDesc =
            if (isEditingStashUi) {
                "Restores the default Stash UI rows. Press \"Save as layout…\" to save as a custom layout."
            } else {
                "Replaces all rows with default Scene rows. Not saved until you press Save."
            }
        DialogPopup(
            showDialog = true,
            title = "Reset to default rows?",
            dialogItems =
                listOf(
                    DialogItem(
                        headlineContent = { Text("Reset") },
                        supportingContent = { Text(resetDesc) },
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

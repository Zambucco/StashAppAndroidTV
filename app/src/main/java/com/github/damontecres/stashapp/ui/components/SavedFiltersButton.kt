package com.github.damontecres.stashapp.ui.components

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material3.Text
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.api.fragment.SavedFilter
import com.github.damontecres.stashapp.data.DataType
import com.github.damontecres.stashapp.suppliers.FilterArgs
import com.github.damontecres.stashapp.suppliers.toFilterArgs
import com.github.damontecres.stashapp.ui.LocalGlobalContext
import com.github.damontecres.stashapp.ui.compat.Button
import com.github.damontecres.stashapp.ui.components.filter.InputTextAction
import com.github.damontecres.stashapp.ui.components.filter.InputTextDialog
import com.github.damontecres.stashapp.util.FilterParser
import com.github.damontecres.stashapp.util.LoggingCoroutineExceptionHandler
import com.github.damontecres.stashapp.util.MutationEngine
import com.github.damontecres.stashapp.util.QueryEngine
import com.github.damontecres.stashapp.util.StashServer
import com.github.damontecres.stashapp.util.focusIdAfterDelete
import com.github.damontecres.stashapp.util.isNotNullOrBlank
import com.github.damontecres.stashapp.util.sortSavedFilters
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/**
 * Number of entries ("Create filter", "Create filter from current", divider) before the saved
 * filters in the saved filters list
 */
private const val SAVED_FILTER_LIST_OFFSET = 3

@Composable
fun SavedFiltersButton(
    dataType: DataType,
    /**
     * Called when user clicks a saved filter
     */
    onFilterChange: (FilterArgs) -> Unit,
    /**
     * Called when user us creating a filter from current
     */
    onFCreateFromFilter: () -> Unit,
    /**
     * Called when user us creating a new filter
     */
    onCreateFilter: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showDialog by remember { mutableStateOf(false) }
    var savedFilters by remember { mutableStateOf(listOf<SavedFilter>()) }
    val filterParser = FilterParser(StashServer.requireCurrentServer().version)

    // Rename/delete actions (hidden in read-only PIN mode)
    var actionFilter by remember { mutableStateOf<SavedFilter?>(null) }
    var renameFilter by remember { mutableStateOf<SavedFilter?>(null) }
    var deleteFilter by remember { mutableStateOf<SavedFilter?>(null) }
    var mutationInProgress by remember { mutableStateOf(false) }
    // Which entry to focus when the list is (re)opened: a saved filter id, else the default
    var listFocusId by remember { mutableStateOf<String?>(null) }

    val context = LocalContext.current
    val globalContext = LocalGlobalContext.current
    val server = globalContext.server
    val canEdit = !globalContext.preferences.pinPreferences.readOnlyPin.isNotNullOrBlank()
    val scope = rememberCoroutineScope()
    LaunchedEffect(dataType) {
        scope.launch(
            LoggingCoroutineExceptionHandler(
                server,
                scope,
                toastMessage = "Failed to get saved filters",
            ),
        ) {
            savedFilters = QueryEngine(StashServer.requireCurrentServer()).getSavedFilters(dataType)
        }
    }

    fun reopenList(focusId: String?) {
        listFocusId = focusId
        showDialog = true
    }

    /**
     * Runs [block] (a mutation returning the id to focus and a toast message), then reloads the
     * list and reopens it with the focus on that entry
     */
    fun runMutation(
        fallbackFocusId: String?,
        block: suspend () -> Pair<String?, String>,
    ) {
        mutationInProgress = true
        scope.launch {
            var focusId = fallbackFocusId
            try {
                val (newFocusId, message) = block.invoke()
                focusId = newFocusId
                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            } catch (ex: CancellationException) {
                throw ex
            } catch (ex: Exception) {
                Toast
                    .makeText(
                        context,
                        "${context.getString(R.string.saved_filter_action_failed)}: ${ex.localizedMessage}",
                        Toast.LENGTH_LONG,
                    ).show()
            }
            try {
                savedFilters = QueryEngine(StashServer.requireCurrentServer()).getSavedFilters(dataType)
            } catch (ex: CancellationException) {
                throw ex
            } catch (ex: Exception) {
                Toast.makeText(context, "Failed to get saved filters", Toast.LENGTH_SHORT).show()
            }
            mutationInProgress = false
            reopenList(focusId?.takeIf { id -> savedFilters.any { it.id == id } })
        }
    }

    val sortedFilters = sortSavedFilters(savedFilters)
    val dialogItems = mutableListOf<DialogItemEntry>()
    dialogItems.add(
        DialogItem("Create filter") {
            onCreateFilter.invoke()
        },
    )
    dialogItems.add(
        DialogItem("Create filter from current") {
            onFCreateFromFilter.invoke()
        },
    )
    dialogItems.add(DialogItem.divider())
    dialogItems.addAll(
        sortedFilters.map {
            DialogItem(it.name) {
                onFilterChange.invoke(it.toFilterArgs(filterParser))
            }.copy(
                onLongClick =
                    if (canEdit) {
                        {
                            listFocusId = it.id
                            actionFilter = it
                        }
                    } else {
                        null
                    },
            )
        },
    )
    // R1/R3/R4: focus the requested saved filter, otherwise the default ("Create filter")
    val initialFocusIndex =
        listFocusId
            ?.let { id -> sortedFilters.indexOfFirst { it.id == id } }
            ?.takeIf { it >= 0 }
            ?.plus(SAVED_FILTER_LIST_OFFSET)

    Button(
        onClick = {
            listFocusId = null
            showDialog = true
        },
        modifier = modifier,
    ) {
        Text(text = stringResource(R.string.stashapp_search_filter_saved_filters))
    }

    DialogPopup(
        showDialog = showDialog,
        title = stringResource(R.string.stashapp_search_filter_saved_filters),
        dialogItems = dialogItems,
        onDismissRequest = { showDialog = false },
        waitToLoad = false,
        initialFocusIndex = initialFocusIndex,
    )

    actionFilter?.let { saved ->
        DialogPopup(
            showDialog = true,
            title = saved.name,
            dialogItems =
                listOf(
                    DialogItem(stringResource(R.string.stashapp_actions_rename)) {
                        actionFilter = null
                        renameFilter = saved
                    },
                    DialogItem(stringResource(R.string.stashapp_actions_delete)) {
                        actionFilter = null
                        deleteFilter = saved
                    }.copy(isDestructive = true),
                    DialogItem(stringResource(R.string.stashapp_actions_cancel)) {
                        actionFilter = null
                        reopenList(saved.id)
                    },
                ),
            onDismissRequest = {
                // Back: return to the same entry in the list (R1)
                actionFilter = null
                reopenList(saved.id)
            },
            dismissOnClick = false,
            // Swallow the release of the long press that opened this dialog
            waitToLoad = true,
        )
    }

    renameFilter?.let { saved ->
        InputTextDialog(
            onDismissRequest = {
                renameFilter = null
                if (!mutationInProgress) {
                    reopenList(saved.id)
                }
            },
            action =
                InputTextAction(
                    title = stringResource(R.string.saved_filter_rename_title),
                    value = saved.name,
                    keyboardType = KeyboardType.Text,
                    isValid = { it.isNotBlank() },
                    onSubmit = { newName ->
                        val name = newName.trim()
                        runMutation(saved.id) {
                            val renamed = MutationEngine(server).renameSavedFilter(saved, name)
                            // R3: focus the renamed entry
                            renamed.id to context.getString(R.string.saved_filter_renamed, renamed.name)
                        }
                    },
                ),
        )
    }

    deleteFilter?.let { saved ->
        DialogPopup(
            showDialog = true,
            title = stringResource(R.string.saved_filter_delete_title, saved.name),
            dialogItems =
                listOf(
                    // Default focus: the first non-destructive item
                    DialogItem(stringResource(R.string.stashapp_actions_cancel)) {
                        deleteFilter = null
                        reopenList(saved.id)
                    },
                    DialogItem(
                        headlineContent = { Text(stringResource(R.string.stashapp_actions_delete)) },
                        supportingContent = { Text(stringResource(R.string.saved_filter_delete_message)) },
                        isDestructive = true,
                        onClick = {
                            deleteFilter = null
                            // R4: next entry, else previous, else "Create filter"
                            val focusAfter = focusIdAfterDelete(sortedFilters.map { it.id }, saved.id)
                            runMutation(saved.id) {
                                MutationEngine(server).destroySavedFilter(saved.id)
                                focusAfter to context.getString(R.string.saved_filter_deleted, saved.name)
                            }
                        },
                    ),
                ),
            onDismissRequest = {
                deleteFilter = null
                reopenList(saved.id)
            },
            dismissOnClick = false,
            waitToLoad = false,
        )
    }
}

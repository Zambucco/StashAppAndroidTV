package com.github.damontecres.stashapp.ui.components

import android.content.Context
import android.util.Log
import android.widget.Toast
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.ui.pages.DialogParams
import com.github.damontecres.stashapp.util.SceneRedownloadResult
import com.github.damontecres.stashapp.util.StashServer
import com.github.damontecres.stashapp.util.redownloadSceneFromWhisparr
import com.github.damontecres.stashapp.util.refreshSceneFromStashBox
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "SceneRedownloadActions"

/**
 * Context-menu items that fetch a scene again from its external source:
 * - **Re-download from Whisparr** asks Whisparr to grab the file again (see
 *   [redownloadSceneFromWhisparr])
 * - **Refresh Metadata from StashDB** re-scrapes metadata/cover without touching the file
 *
 * Empty in Music & Events mode, which must not expose adult sources/tools.
 */
internal fun buildSceneSourceMenuItems(
    context: Context,
    server: StashServer,
    scope: CoroutineScope,
    sceneId: String,
    sceneTitle: String,
    showSubDialog: (DialogParams) -> Unit,
    onSceneMutated: (() -> Unit)? = null,
    column: DialogActionColumn = DialogActionColumn.RIGHT,
): List<DialogItem> {
    if (server.serverPreferences.musicEventsMode) return emptyList()
    return listOf(
        DialogItem(
            text = context.getString(R.string.rc_redownload_from_whisparr),
            icon = Icons.Default.Refresh,
        ) {
            triggerRedownloadSceneFromWhisparr(
                context = context,
                server = server,
                scope = scope,
                sceneId = sceneId,
                sceneTitle = sceneTitle,
                showDialog = showSubDialog,
                onSceneMutated = onSceneMutated,
            )
        }.copy(column = column),
        DialogItem(
            text = context.getString(R.string.rc_refresh_from_stashdb),
            icon = Icons.Default.Refresh,
        ) {
            triggerRefreshSceneMetadata(
                context = context,
                server = server,
                scope = scope,
                sceneId = sceneId,
                onSceneMutated = onSceneMutated,
            )
        }.copy(column = column),
    )
}

/**
 * Open the "Re-download from Whisparr" confirmation sub-menu for a local scene.
 *
 * Replacing a badly upscaled file has to delete the file Whisparr already has (Whisparr never
 * re-downloads a scene that still has a file), so the destructive variant is offered separately
 * from a plain re-search.
 */
internal fun triggerRedownloadSceneFromWhisparr(
    context: Context,
    server: StashServer,
    scope: CoroutineScope,
    sceneId: String,
    sceneTitle: String,
    showDialog: (DialogParams) -> Unit,
    onSceneMutated: (() -> Unit)? = null,
) {
    val name = sceneTitle.ifBlank { sceneId }
    showDialog(
        DialogParams(
            fromLongClick = false,
            title = context.getString(R.string.rc_redownload_title, name),
            items =
                listOf(
                    DialogItem(
                        text = context.getString(R.string.rc_redownload_delete_file),
                        icon = Icons.Default.Delete,
                    ) {
                        launchRedownload(context, server, scope, sceneId, deleteCurrentFile = true, onSceneMutated)
                    }.copy(
                        column = DialogActionColumn.LEFT,
                        sectionHeader = context.getString(R.string.rc_redownload_options_header),
                        isDestructive = true,
                    ),
                    DialogItem(
                        text = context.getString(R.string.rc_redownload_search_again),
                        icon = Icons.Default.Refresh,
                    ) {
                        launchRedownload(context, server, scope, sceneId, deleteCurrentFile = false, onSceneMutated)
                    }.copy(column = DialogActionColumn.LEFT),
                ),
        ),
    )
}

/**
 * Re-scrape a local scene's metadata, cover and StashDB link from its Stash-Box (the file is kept).
 */
internal fun triggerRefreshSceneMetadata(
    context: Context,
    server: StashServer,
    scope: CoroutineScope,
    sceneId: String,
    onSceneMutated: (() -> Unit)? = null,
) {
    launchSceneQuickAction(context, scope, onSceneMutated) {
        val result =
            refreshSceneFromStashBox(
                server = server,
                sceneId = sceneId,
                preferredEndpoint = null,
                musicEventsMode = server.serverPreferences.musicEventsMode,
            )
        if (!result.success) {
            throw IllegalStateException(result.message)
        }
        result.message
    }
}

private fun launchRedownload(
    context: Context,
    server: StashServer,
    scope: CoroutineScope,
    sceneId: String,
    deleteCurrentFile: Boolean,
    onSceneMutated: (() -> Unit)?,
) {
    scope.launch(Dispatchers.Main) {
        val result =
            withContext(Dispatchers.IO) {
                runCatching {
                    redownloadSceneFromWhisparr(
                        context = context,
                        server = server,
                        sceneId = sceneId,
                        deleteCurrentFile = deleteCurrentFile,
                    )
                }.getOrElse { err ->
                    Log.e(TAG, "Re-download failed for scene $sceneId", err)
                    SceneRedownloadResult(
                        success = false,
                        message = err.localizedMessage ?: context.getString(R.string.failed_update),
                    )
                }
            }
        Toast.makeText(context, result.message, Toast.LENGTH_LONG).show()
        if (result.success) {
            onSceneMutated?.invoke()
        }
    }
}

package com.github.damontecres.stashapp.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.ui.pages.MainPageStartupUtils
import com.github.damontecres.stashapp.ui.theme.LocalAppDesignTokens
import com.github.damontecres.stashapp.util.HomeLayoutCodec
import com.github.damontecres.stashapp.util.HomeLayoutIds
import com.github.damontecres.stashapp.util.HomeLayoutStore
import com.github.damontecres.stashapp.util.StashServer
import com.github.damontecres.stashapp.util.getCaseInsensitive

@Composable
fun HomeLayoutPickerDialog(
    show: Boolean,
    server: StashServer,
    legacyStashUiDefaultHome: Boolean,
    serverFrontPageRows: List<Map<String, Any?>>?,
    onDismissRequest: () -> Unit,
    canWriteServer: Boolean = true,
    onLayoutSelected: ((String) -> Unit)? = null,
    onOpenCustomise: (() -> Unit)? = null,
) {
    if (!show) return
    val context = LocalContext.current
    val tokens = LocalAppDesignTokens.current
    HomeLayoutStore.selectServer(server)
    val layoutState by HomeLayoutStore.state.collectAsState()
    val activeId = HomeLayoutCodec.resolveActiveLayoutId(layoutState, legacyStashUiDefaultHome)

    val serverTitle = stringResource(R.string.home_layout_server)
    val serverDesc = stringResource(R.string.home_layout_server_desc)
    val stashUiTitle = stringResource(R.string.home_layout_stash_ui)
    val stashUiDesc = stringResource(R.string.home_layout_stash_ui_desc)
    val defaultSnapshotName = stringResource(R.string.home_layout_saved_default_name)

    fun selectLayout(layoutId: String) {
        HomeLayoutStore.setActiveLayout(
            layoutId = layoutId,
            currentServerRows = serverFrontPageRows,
            defaultSnapshotName = defaultSnapshotName,
        )
        if (canWriteServer) {
            HomeLayoutStore.pushToServerAsync(server)
        }
        MainPageStartupUtils.frontPageVersion++
        onLayoutSelected?.invoke(layoutId)
    }

    val items =
        buildList<DialogItemEntry> {
            add(
                DialogItem(
                    headlineContent = { Text(serverTitle) },
                    supportingContent = { Text(serverDesc) },
                    trailingContent =
                        if (activeId == HomeLayoutIds.SERVER) {
                            { Icon(Icons.Default.Check, contentDescription = null, tint = tokens.accent) }
                        } else {
                            null
                        },
                    sectionHeader = "Presets",
                    onClick = { selectLayout(HomeLayoutIds.SERVER) },
                ),
            )
            add(
                DialogItem(
                    headlineContent = { Text(stashUiTitle) },
                    supportingContent = { Text(stashUiDesc) },
                    trailingContent =
                        if (activeId == HomeLayoutIds.STASH_UI) {
                            { Icon(Icons.Default.Check, contentDescription = null, tint = tokens.accent) }
                        } else {
                            null
                        },
                    onClick = { selectLayout(HomeLayoutIds.STASH_UI) },
                ),
            )
            layoutState.layouts.forEachIndexed { idx, saved ->
                val rowCount = saved.rows.size
                val rowLabel = if (rowCount == 1) "1 row" else "$rowCount rows"
                add(
                    DialogItem(
                        headlineContent = { Text(saved.name) },
                        supportingContent = { Text(rowLabel) },
                        trailingContent =
                            if (activeId == saved.id) {
                                { Icon(Icons.Default.Check, contentDescription = null, tint = tokens.accent) }
                            } else {
                                null
                            },
                        sectionHeader = if (idx == 0) "Saved Layouts" else null,
                        onClick = { selectLayout(saved.id) },
                    ),
                )
            }
            if (onOpenCustomise != null) {
                add(DialogItemDivider)
                add(
                    DialogItem(
                        headlineContent = {
                            Text(
                                text = context.getString(R.string.customise_home_screen),
                                color = MaterialTheme.colorScheme.primary,
                            )
                        },
                        leadingContent = {
                            Icon(Icons.Default.Edit, contentDescription = null)
                        },
                        onClick = onOpenCustomise,
                    ),
                )
            }
        }

    val initialFocusIdx =
        items
            .indexOfFirst { entry ->
                entry is DialogItem && entry.trailingContent != null
            }.takeIf { it >= 0 }

    DialogPopup(
        showDialog = true,
        title = stringResource(R.string.home_layout_title),
        dialogItems = items,
        onDismissRequest = onDismissRequest,
        dismissOnClick = true,
        waitToLoad = false,
        initialFocusIndex = initialFocusIdx,
    )
}

@Suppress("UNCHECKED_CAST")
fun normalizeServerFrontPageRows(rawConfig: Map<*, *>?): List<Map<String, Any?>>? =
    ((rawConfig as? Map<String, *>)?.getCaseInsensitive("frontPageContent") as? List<*>)
        ?.mapNotNull { entry ->
            (entry as? Map<*, *>)?.let { map ->
                LinkedHashMap<String, Any?>().apply {
                    map.forEach { (k, v) -> if (k != null) put(k.toString(), v) }
                }
            }
        }?.takeIf { it.isNotEmpty() }

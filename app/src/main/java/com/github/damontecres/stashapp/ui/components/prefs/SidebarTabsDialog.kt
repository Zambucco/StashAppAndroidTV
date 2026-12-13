package com.github.damontecres.stashapp.ui.components.prefs

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Star
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.surfaceColorAtElevation
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.ui.FontAwesome
import com.github.damontecres.stashapp.ui.compat.Button
import com.github.damontecres.stashapp.ui.components.BasicDialog
import com.github.damontecres.stashapp.ui.LocalMusicEventsMode
import com.github.damontecres.stashapp.ui.drawerPageName

import com.github.damontecres.stashapp.ui.nav.DrawerPage
import com.github.damontecres.stashapp.ui.nav.SidebarTab
import com.github.damontecres.stashapp.ui.nav.buildEditableSidebarEntries
import com.github.damontecres.stashapp.ui.nav.extractEnabledSidebarKeys
import com.github.damontecres.stashapp.ui.nav.moveSidebarEntry
import com.github.damontecres.stashapp.ui.nav.toggleSidebarEntry

@Composable
fun SidebarTabsDialog(
    savedKeys: List<String>,
    customized: Boolean,
    onSave: (List<String>) -> Unit,
    onDismissRequest: () -> Unit,
) {
    // Discover is a stash-box adult content browser, so it cannot be added in music/events mode
    val musicEventsMode = LocalMusicEventsMode.current
    var entries by remember(savedKeys, customized, musicEventsMode) {
        mutableStateOf(hideDiscoverIfNeeded(buildEditableSidebarEntries(savedKeys, customized), musicEventsMode))
    }

    BasicDialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        elevation = 8.dp,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier =
                Modifier
                    .fillMaxWidth(0.75f)
                    .fillMaxHeight(0.85f)
                    .padding(20.dp),
        ) {
            Text(
                text = stringResource(R.string.sidebar_tabs),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(R.string.sidebar_tabs_summary),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
            )
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 4.dp),
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) {
                itemsIndexed(
                    items = entries,
                    key = { _, item -> item.first.key },
                ) { index, (tab, enabled) ->
                    SidebarTabEditorRow(
                        tab = tab,
                        enabled = enabled,
                        canMoveUp = index > 0,
                        canMoveDown = index < entries.lastIndex,
                        onMoveUp = { entries = moveSidebarEntry(entries, index, -1) },
                        onMoveDown = { entries = moveSidebarEntry(entries, index, 1) },
                        onToggle = { entries = toggleSidebarEntry(entries, index) },
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Button(
                    onClick = {
                        entries = hideDiscoverIfNeeded(buildEditableSidebarEntries(emptyList(), false), musicEventsMode)
                    },
                ) {
                    Text(text = stringResource(R.string.reset_defaults))
                }
                Button(onClick = onDismissRequest) {
                    Text(text = stringResource(R.string.stashapp_actions_cancel))
                }
                Button(
                    onClick = { onSave(extractEnabledSidebarKeys(entries)) },
                ) {
                    Text(text = stringResource(R.string.stashapp_actions_save))
                }
            }
        }
    }
}

@Composable
private fun SidebarTabEditorRow(
    tab: SidebarTab,
    enabled: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onToggle: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier =
            Modifier
                .fillMaxWidth()
                .background(
                    MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp),
                    shape = RoundedCornerShape(10.dp),
                ).padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        val labelAlpha = if (enabled) 1f else 0.45f
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f).alpha(labelAlpha),
        ) {
            when (val page = tab.drawerPage) {
                DrawerPage.SettingPage -> {
                    Icon(
                        painter = painterResource(id = R.drawable.vector_settings),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                }

                DrawerPage.UtilitiesPage -> {
                    Icon(
                        imageVector = Icons.Default.Build,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                }

                DrawerPage.DiscoverPage -> {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                }

                DrawerPage.BrowsePage -> {
                    Icon(
                        imageVector = Icons.Default.Menu,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                }

                else -> {
                    Text(
                        text = stringResource(id = page.iconString),
                        fontFamily = FontAwesome,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(24.dp),
                    )
                }
            }
            Text(
                text = drawerPageName(tab.drawerPage),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = if (enabled) FontWeight.SemiBold else FontWeight.Normal,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Button(
            onClick = onMoveUp,
            enabled = canMoveUp,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
        ) {
            Icon(
                imageVector = Icons.Default.KeyboardArrowUp,
                contentDescription = stringResource(R.string.sidebar_tab_move_up),
            )
        }
        Button(
            onClick = onMoveDown,
            enabled = canMoveDown,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
        ) {
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = stringResource(R.string.sidebar_tab_move_down),
            )
        }
        Button(
            onClick = onToggle,
            enabled = !tab.required,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
        ) {
            val statusText =
                when {
                    tab.required -> stringResource(R.string.sidebar_tab_required)
                    enabled -> stringResource(R.string.sidebar_tab_shown)
                    else -> stringResource(R.string.sidebar_tab_hidden)
                }
            Text(text = statusText)
        }
    }
}

/**
 * Removes the tabs that cannot be shown for the current server's library mode:
 * - Discover is a stash-box adult content browser, so it is hidden for a music/events library
 * - Bands only exists for a music/events library
 */
private fun hideDiscoverIfNeeded(
    entries: List<Pair<SidebarTab, Boolean>>,
    musicEventsMode: Boolean,
): List<Pair<SidebarTab, Boolean>> =
    if (musicEventsMode) {
        entries.filterNot { it.first == SidebarTab.DISCOVER }
    } else {
        entries.filterNot { it.first == SidebarTab.BANDS }
    }


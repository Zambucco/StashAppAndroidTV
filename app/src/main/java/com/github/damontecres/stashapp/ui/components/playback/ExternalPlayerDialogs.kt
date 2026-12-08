package com.github.damontecres.stashapp.ui.components.playback

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.playback.ExternalPlayerLauncher
import com.github.damontecres.stashapp.playback.ExternalPlayerMode
import com.github.damontecres.stashapp.playback.ExternalPlayerPrefsStore
import com.github.damontecres.stashapp.playback.ExternalPlayerRouting
import com.github.damontecres.stashapp.playback.InstalledVideoPlayer
import com.github.damontecres.stashapp.ui.compat.Button
import com.github.damontecres.stashapp.ui.compat.ListItem
import com.github.damontecres.stashapp.ui.compat.isTvDevice
import com.github.damontecres.stashapp.ui.components.BasicDialog
import com.github.damontecres.stashapp.ui.theme.LocalAppDesignTokens
import com.github.damontecres.stashapp.ui.tryRequestFocus

@Composable
fun ExternalPlayerSettingsDialog(
    onDismissRequest: () -> Unit,
    onSaved: (String) -> Unit,
) {
    val context = LocalContext.current
    val tokens = LocalAppDesignTokens.current
    val isTv = isTvDevice
    val initialFocusRequester = remember { FocusRequester() }

    val installedPlayers = remember { ExternalPlayerLauncher.discoverInstalledPlayers(context) }
    var config by remember { mutableStateOf(ExternalPlayerPrefsStore.load(context)) }

    LaunchedEffect(Unit) {
        initialFocusRequester.tryRequestFocus()
    }

    fun updateConfig(newConfig: com.github.damontecres.stashapp.playback.ExternalPlayerConfig) {
        config = newConfig
        ExternalPlayerPrefsStore.save(context, newConfig)
        onSaved(ExternalPlayerPrefsStore.formatSummary(context))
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
                    .fillMaxWidth(if (isTv) 0.70f else 0.92f)
                    .fillMaxHeight(if (isTv) 0.88f else 0.85f)
                    .padding(20.dp),
        ) {
            Text(
                text = stringResource(R.string.external_player_settings_title),
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.headlineSmall,
            )

            Box(
                modifier =
                    Modifier
                        .background(
                            color = tokens.accent.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(8.dp),
                        ).padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text(
                    text = ExternalPlayerPrefsStore.formatSummary(context),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium,
                    color = tokens.accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(vertical = 4.dp),
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxWidth(),
            ) {
                item(key = "hdr_when") {
                    Text(
                        text = stringResource(R.string.external_player_when_label),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.accent,
                        modifier = Modifier.padding(top = 4.dp, bottom = 2.dp),
                    )
                }

                items(
                    items = ExternalPlayerMode.entries,
                    key = { "mode:${it.prefValue}" },
                ) { mode ->
                    val isSelected = config.mode == mode
                    val focusMod =
                        if (mode == ExternalPlayerMode.entries.first()) {
                            Modifier.focusRequester(initialFocusRequester)
                        } else {
                            Modifier
                        }
                    ListItem(
                        selected = isSelected,
                        onClick = { updateConfig(config.copy(mode = mode)) },
                        headlineContent = { Text(mode.label) },
                        supportingContent = { Text(mode.description) },
                        trailingContent =
                            if (isSelected) {
                                {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                    )
                                }
                            } else {
                                null
                            },
                        modifier = focusMod,
                    )
                }

                item(key = "hdr_app") {
                    Text(
                        text = stringResource(R.string.external_player_app_label),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.accent,
                        modifier = Modifier.padding(top = 12.dp, bottom = 2.dp),
                    )
                }

                if (installedPlayers.isEmpty()) {
                    item(key = "none_installed") {
                        Text(
                            text = stringResource(R.string.external_player_none_installed),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 6.dp),
                        )
                    }
                } else {
                    item(key = "app:ask") {
                        val isAskSelected = config.preferredPackage.isBlank()
                        ListItem(
                            selected = isAskSelected,
                            onClick = { updateConfig(config.copy(preferredPackage = "")) },
                            headlineContent = { Text(stringResource(R.string.external_player_ask_every_time)) },
                            trailingContent =
                                if (isAskSelected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                        )
                                    }
                                } else {
                                    null
                                },
                        )
                    }

                    items(
                        items = installedPlayers,
                        key = { "app:${it.packageName}" },
                    ) { player ->
                        val isSelected = config.preferredPackage == player.packageName
                        ListItem(
                            selected = isSelected,
                            onClick = { updateConfig(config.copy(preferredPackage = player.packageName)) },
                            headlineContent = { Text(player.label) },
                            supportingContent = { Text(formatPlayerSupportingText(player)) },
                            trailingContent =
                                if (isSelected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                        )
                                    }
                                } else {
                                    null
                                },
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.End,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Button(onClick = onDismissRequest) {
                    Text(stringResource(R.string.close))
                }
            }
        }
    }
}

@Composable
fun ChooseExternalPlayerDialog(
    sceneTitle: String?,
    players: List<InstalledVideoPlayer>,
    onSelectPlayer: (InstalledVideoPlayer) -> Unit,
    onDismissRequest: () -> Unit,
    onUseBuiltIn: (() -> Unit)? = null,
) {
    val isTv = isTvDevice
    val firstFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        firstFocusRequester.tryRequestFocus()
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
                    .fillMaxWidth(if (isTv) 0.56f else 0.90f)
                    .padding(24.dp),
        ) {
            Text(
                text = stringResource(R.string.external_player_choose_title),
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.headlineSmall,
            )
            if (!sceneTitle.isNullOrBlank()) {
                Text(
                    text = sceneTitle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(vertical = 4.dp),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
            ) {
                if (players.isEmpty()) {
                    item(key = "no_players") {
                        Text(
                            text = stringResource(R.string.external_player_none_installed),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 6.dp),
                        )
                    }
                } else {
                    items(
                        items = players,
                        key = { it.packageName },
                    ) { player ->
                        val isFirst = player == players.firstOrNull()
                        ListItem(
                            selected = false,
                            onClick = { onSelectPlayer(player) },
                            leadingContent = {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = null,
                                )
                            },
                            headlineContent = { Text(player.label) },
                            supportingContent = { Text(formatPlayerSupportingText(player)) },
                            modifier = if (isFirst) Modifier.focusRequester(firstFocusRequester) else Modifier,
                        )
                    }
                }

                if (onUseBuiltIn != null) {
                    item(key = "built_in") {
                        ListItem(
                            selected = false,
                            onClick = onUseBuiltIn,
                            leadingContent = {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = null,
                                )
                            },
                            headlineContent = { Text(stringResource(R.string.external_player_use_built_in)) },
                            modifier = if (players.isEmpty()) Modifier.focusRequester(firstFocusRequester) else Modifier,
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Button(onClick = onDismissRequest) {
                    Spacer(Modifier.size(2.dp))
                    Text(stringResource(R.string.stashapp_actions_cancel))
                }
            }
        }
    }
}

private fun formatPlayerSupportingText(player: InstalledVideoPlayer): String =
    when (player.packageName) {
        ExternalPlayerRouting.VLC_PACKAGE -> "Full 4K direct play · ${player.packageName}"
        ExternalPlayerRouting.JUST_PLAYER_PACKAGE -> "ExoPlayer external · ${player.packageName}"
        else -> player.packageName
    }

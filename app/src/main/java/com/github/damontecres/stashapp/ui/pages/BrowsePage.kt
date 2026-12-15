package com.github.damontecres.stashapp.ui.pages

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.surfaceColorAtElevation
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.data.DataType
import com.github.damontecres.stashapp.navigation.Destination
import com.github.damontecres.stashapp.navigation.NavigationManagerCompose
import com.github.damontecres.stashapp.ui.ComposeUiConfig
import com.github.damontecres.stashapp.ui.FontAwesome
import com.github.damontecres.stashapp.ui.dataTypePluralName
import com.github.damontecres.stashapp.ui.theme.LocalAppDesignTokens
import com.github.damontecres.stashapp.ui.tryRequestFocus
import com.github.damontecres.stashapp.ui.util.playSoundOnFocus
import com.github.damontecres.stashapp.util.StashServer

private val BROWSE_CATALOG_ORDER =
    listOf(
        DataType.STUDIO,
        DataType.TAG,
        DataType.GROUP,
        DataType.GALLERY,
        DataType.MARKER,
        DataType.IMAGE,
    )

private val MUSIC_BROWSE_CATALOG_ORDER =
    listOf(
        DataType.STUDIO,
        DataType.GROUP,
        DataType.MARKER,
        DataType.GALLERY,
        DataType.IMAGE,
        DataType.TAG,
    )

internal fun resolveBrowseCatalogTypes(
    musicEventsMode: Boolean = false,
    showDataType: (DataType) -> Boolean,
): List<DataType> =
    (if (musicEventsMode) MUSIC_BROWSE_CATALOG_ORDER else BROWSE_CATALOG_ORDER).filter(showDataType)

/**
 * Consolidated hub for secondary library catalogs (Studios, Tags, Groups, Galleries, Markers, Images)
 * and server administration tools so the primary TV navigation drawer stays compact and zero-scroll.
 */
@Composable
fun BrowsePage(
    server: StashServer,
    navigationManager: NavigationManagerCompose,
    uiConfig: ComposeUiConfig,
    modifier: Modifier = Modifier,
    onUpdateTitle: ((AnnotatedString) -> Unit)? = null,
) {
    val tokens = LocalAppDesignTokens.current
    val browseTitle = stringResource(R.string.browse)
    LaunchedEffect(browseTitle) {
        onUpdateTitle?.invoke(AnnotatedString(browseTitle))
    }

    val catalogs =
        remember(server.serverPreferences, uiConfig.musicEventsMode) {
            resolveBrowseCatalogTypes(musicEventsMode = uiConfig.musicEventsMode) { dataType ->
                server.serverPreferences.showMenuItem(dataType)
            }
        }
    val firstTileFocus = remember { FocusRequester() }
    LaunchedEffect(catalogs) {
        firstTileFocus.tryRequestFocus()
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier =
            modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 24.dp, vertical = 18.dp),
    ) {
        if (onUpdateTitle == null) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = browseTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = stringResource(R.string.browse_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 230.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) {
            item(key = "hdr_catalogs", span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    text = stringResource(R.string.browse_catalogs_section),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.accent,
                )
            }

            itemsIndexed(
                items = catalogs,
                key = { _, type -> "catalog_${type.name}" },
            ) { index, dataType ->
                BrowseHubTile(
                    title = dataTypePluralName(dataType),
                    subtitle = stringResource(R.string.browse_catalogs_section),
                    faIconRes = dataType.iconStringId,
                    playSound = uiConfig.playSoundOnFocus,
                    onClick = {
                        navigationManager.navigateFromNavDrawer(
                            Destination.Filter(
                                server.serverPreferences.getDefaultFilter(dataType),
                            ),
                        )
                    },
                    modifier = if (index == 0) Modifier.focusRequester(firstTileFocus) else Modifier,
                )
            }

            item(key = "hdr_tools", span = { GridItemSpan(maxLineSpan) }) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.browse_tools_section),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.accent,
                )
            }

            if (uiConfig.musicEventsMode) {
                item(key = "tool_gigvault_web") {
                    BrowseHubTile(
                        title = "GigVault Web App",
                        subtitle = "gigvault.nasassistant.uk",
                        drawableRes = R.drawable.brand_logo,
                        playSound = uiConfig.playSoundOnFocus,
                        onClick = {
                            navigationManager.navigate(
                                Destination.WebPreview(
                                    url = "https://gigvault.nasassistant.uk",
                                    title = "GigVault Web",
                                ),
                            )
                        },
                    )
                }
            }

            item(key = "tool_utilities") {
                BrowseHubTile(
                    title = stringResource(R.string.utilities_and_scan),
                    subtitle = stringResource(R.string.scan_and_generate),
                    vectorIcon = Icons.Default.Build,
                    playSound = uiConfig.playSoundOnFocus,
                    onClick = {
                        navigationManager.navigate(Destination.Utilities)
                    },
                    modifier = if (catalogs.isEmpty()) Modifier.focusRequester(firstTileFocus) else Modifier,
                )
            }

            item(key = "tool_switch_server") {
                BrowseHubTile(
                    title = stringResource(R.string.switch_server),
                    subtitle = server.url,
                    drawableRes = R.drawable.brand_logo,
                    playSound = uiConfig.playSoundOnFocus,
                    onClick = {
                        navigationManager.navigate(Destination.ManageServers(false))
                    },
                )
            }
        }
    }
}

@Composable
private fun BrowseHubTile(
    title: String,
    subtitle: String,
    playSound: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    faIconRes: Int? = null,
    vectorIcon: ImageVector? = null,
    drawableRes: Int? = null,
) {
    val tokens = LocalAppDesignTokens.current
    val tileShape = RoundedCornerShape(tokens.cardCornerRadius)
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    Surface(
        onClick = onClick,
        shape = tileShape,
        color =
            if (focused) {
                MaterialTheme.colorScheme.surfaceColorAtElevation(4.dp)
            } else {
                tokens.cardContainer
            },
        contentColor = MaterialTheme.colorScheme.onSurface,
        border =
            if (focused) {
                BorderStroke(tokens.focusBorderWidth, tokens.focusBorder)
            } else {
                BorderStroke(1.dp, tokens.subtleBorder)
            },
        interactionSource = interactionSource,
        modifier = modifier.fillMaxWidth().playSoundOnFocus(playSound),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier =
                    Modifier
                        .size(42.dp)
                        .background(tokens.accentMuted, RoundedCornerShape(10.dp))
                        .border(1.dp, tokens.accent.copy(alpha = 0.35f), RoundedCornerShape(10.dp)),
            ) {
                when {
                    vectorIcon != null -> {
                        Icon(
                            imageVector = vectorIcon,
                            contentDescription = null,
                            tint = tokens.accent,
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    drawableRes != null -> {
                        Icon(
                            painter = painterResource(drawableRes),
                            contentDescription = null,
                            tint = tokens.accent,
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    faIconRes != null -> {
                        Text(
                            text = stringResource(faIconRes),
                            fontFamily = FontAwesome,
                            style = MaterialTheme.typography.titleLarge,
                            color = tokens.accent,
                        )
                    }
                }
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

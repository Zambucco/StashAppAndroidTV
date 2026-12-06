package com.github.damontecres.stashapp.ui.nav

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Star
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.NavigationDrawerScope
import androidx.tv.material3.ProvideTextStyle
import androidx.tv.material3.SelectableSurfaceDefaults
import androidx.tv.material3.SelectableSurfaceScale
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.ui.ComposeUiConfig
import com.github.damontecres.stashapp.ui.FontAwesome
import com.github.damontecres.stashapp.ui.compat.isNotTvDevice
import com.github.damontecres.stashapp.ui.isElementVisible
import com.github.damontecres.stashapp.ui.theme.LocalAppDesignTokens
import com.github.damontecres.stashapp.ui.theme.NavActiveIndicatorStyle
import com.github.damontecres.stashapp.ui.theme.StashUiHatchedBar
import com.github.damontecres.stashapp.ui.util.ifElse
import com.github.damontecres.stashapp.ui.util.playSoundOnFocus

/**
 * Width of a [CompactNavDrawerItem] in the collapsed rail: 24dp icon + 8dp row padding and 4dp
 * surface padding on each side.
 */
internal val COMPACT_NAV_DRAWER_ITEM_WIDTH = 48.dp

@Composable
fun CompactNavDrawerItem(
    selected: Boolean,
    drawerOpen: Boolean,
    onClick: () -> Unit,
    leadingContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    showLeftAccentBar: Boolean = false,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable () -> Unit,
) {
    val tokens = LocalAppDesignTokens.current
    val selectedBg =
        if (tokens.navActiveStyle == NavActiveIndicatorStyle.PILL_GLASS) {
            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)
        } else {
            tokens.accent.copy(alpha = 0.16f)
        }
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (showLeftAccentBar) {
            Box(
                modifier =
                    Modifier
                        .width(3.dp)
                        .height(20.dp)
                        .background(tokens.accent, RoundedCornerShape(2.dp)),
            )
        }
        Surface(
            selected = selected,
            onClick = onClick,
            modifier =
                modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp)
                    .height(44.dp),
            shape = SelectableSurfaceDefaults.shape(shape = RoundedCornerShape(10.dp)),
            scale = SelectableSurfaceScale.None,
            colors =
                SelectableSurfaceDefaults.colors(
                    containerColor = Color.Transparent,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    focusedContainerColor = MaterialTheme.colorScheme.inverseSurface,
                    focusedContentColor = MaterialTheme.colorScheme.inverseOnSurface,
                    pressedContainerColor = MaterialTheme.colorScheme.inverseSurface,
                    pressedContentColor = MaterialTheme.colorScheme.inverseOnSurface,
                    selectedContainerColor = selectedBg,
                    selectedContentColor = MaterialTheme.colorScheme.onSurface,
                    focusedSelectedContainerColor = MaterialTheme.colorScheme.inverseSurface,
                    focusedSelectedContentColor = MaterialTheme.colorScheme.inverseOnSurface,
                    pressedSelectedContainerColor = MaterialTheme.colorScheme.inverseSurface,
                    pressedSelectedContentColor = MaterialTheme.colorScheme.inverseOnSurface,
                ),
            interactionSource = interactionSource,
        ) {
            Row(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier.size(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    leadingContent()
                }
                AnimatedVisibility(
                    visible = drawerOpen,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Spacer(Modifier.width(10.dp))
                        ProvideTextStyle(MaterialTheme.typography.titleMedium) {
                            content()
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NavigationDrawerScope.NavDrawerListItem(
    page: DrawerPage,
    selectedScreen: DrawerPage?,
    initialFocus: FocusRequester,
    composeUiConfig: ComposeUiConfig,
    drawerOpen: Boolean,
    onClick: () -> Unit,
    onVisible: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    isInitialFocusTarget: Boolean = selectedScreen == page,
) {
    val tokens = LocalAppDesignTokens.current
    val isSelected = selectedScreen == page
    val selectedAccent =
        if (tokens.navActiveStyle == NavActiveIndicatorStyle.PILL_GLASS) {
            MaterialTheme.colorScheme.onSurface
        } else {
            tokens.accent
        }

    CompactNavDrawerItem(
        modifier =
            modifier
                .ifElse(
                    isInitialFocusTarget,
                    Modifier.focusRequester(initialFocus),
                ).isElementVisible { onVisible(it) }
                .playSoundOnFocus(composeUiConfig.playSoundOnFocus),
        selected = isSelected && drawerOpen,
        drawerOpen = drawerOpen,
        showLeftAccentBar = isSelected && tokens.navActiveStyle == NavActiveIndicatorStyle.LEFT_ACCENT_BAR,
        onClick = onClick,
        leadingContent = {
            when (page) {
                DrawerPage.SettingPage -> {
                    Icon(
                        painter = painterResource(id = R.drawable.vector_settings),
                        contentDescription = null,
                        tint = if (isSelected) selectedAccent else LocalContentColor.current,
                    )
                }

                DrawerPage.UtilitiesPage -> {
                    Icon(
                        imageVector = Icons.Default.Build,
                        contentDescription = null,
                        tint = if (isSelected) selectedAccent else LocalContentColor.current,
                    )
                }

                DrawerPage.DiscoverPage -> {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = if (isSelected) selectedAccent else LocalContentColor.current,
                    )
                }

                DrawerPage.BrowsePage -> {
                    Icon(
                        imageVector = Icons.Default.Menu,
                        contentDescription = null,
                        tint = if (isSelected) selectedAccent else LocalContentColor.current,
                    )
                }

                else -> {
                    val color =
                        if (isSelected) {
                            selectedAccent
                        } else {
                            Color.Unspecified
                        }
                    Text(
                        stringResource(id = page.iconString),
                        fontFamily = FontAwesome,
                        textAlign = TextAlign.Center,
                        color = color,
                    )
                }
            }
        },
    ) {
        val textMod =
            Modifier.ifElse(
                isNotTvDevice,
                Modifier.clickable(onClick = onClick),
            )
        if (isSelected && drawerOpen && tokens.navActiveStyle == NavActiveIndicatorStyle.HATCHED_BAR) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(id = page.name),
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = textMod.weight(1f),
                )
                StashUiHatchedBar(
                    modifier = Modifier.width(18.dp).height(10.dp),
                    stripeColor = tokens.accent,
                )
            }
        } else {
            Text(
                text = stringResource(id = page.name),
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = textMod,
            )
        }
    }
}

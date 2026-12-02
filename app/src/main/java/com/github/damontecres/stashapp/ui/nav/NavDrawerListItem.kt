package com.github.damontecres.stashapp.ui.nav

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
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
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.NavigationDrawerItem
import androidx.tv.material3.NavigationDrawerScope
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
) {
    val tokens = LocalAppDesignTokens.current
    val isSelected = selectedScreen == page
    val selectedAccent =
        if (tokens.navActiveStyle == NavActiveIndicatorStyle.PILL_GLASS) {
            MaterialTheme.colorScheme.onSurface
        } else {
            tokens.accent
        }

    NavigationDrawerItem(
        modifier =
            modifier
                .ifElse(
                    isSelected,
                    Modifier.focusRequester(initialFocus),
                ).ifElse(
                    isSelected && tokens.navActiveStyle == NavActiveIndicatorStyle.PILL_GLASS && drawerOpen,
                    Modifier.background(
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(12.dp),
                    ),
                ).isElementVisible { onVisible(it) }
                .playSoundOnFocus(composeUiConfig.playSoundOnFocus),
        selected = isSelected && drawerOpen,
        onClick = onClick,
        leadingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isSelected && tokens.navActiveStyle == NavActiveIndicatorStyle.LEFT_ACCENT_BAR) {
                    Box(
                        modifier =
                            Modifier
                                .width(3.dp)
                                .height(20.dp)
                                .background(tokens.accent, RoundedCornerShape(2.dp)),
                    )
                    Spacer(Modifier.width(6.dp))
                }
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
                            modifier = Modifier.padding(top = 4.dp),
                            color = color,
                        )
                    }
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
                modifier = textMod,
            )
        }
    }
}

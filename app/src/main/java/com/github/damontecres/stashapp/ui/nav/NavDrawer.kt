package com.github.damontecres.stashapp.ui.nav

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.DrawerValue
import androidx.tv.material3.Icon
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.NavigationDrawer
import androidx.tv.material3.NavigationDrawerItem
import androidx.tv.material3.Text
import androidx.tv.material3.rememberDrawerState
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.navigation.Destination
import com.github.damontecres.stashapp.navigation.NavigationManagerCompose
import com.github.damontecres.stashapp.ui.ComposeUiConfig
import com.github.damontecres.stashapp.ui.LocalPlayerContext
import com.github.damontecres.stashapp.ui.PlayerContext
import com.github.damontecres.stashapp.ui.compat.isNotTvDevice
import com.github.damontecres.stashapp.ui.components.ItemOnClicker
import com.github.damontecres.stashapp.ui.components.LongClicker
import com.github.damontecres.stashapp.ui.enableMarquee
import com.github.damontecres.stashapp.ui.theme.LocalAppDesignTokens
import com.github.damontecres.stashapp.ui.theme.ThemeBrandMark
import com.github.damontecres.stashapp.ui.theme.themeAmbientBackground
import com.github.damontecres.stashapp.ui.tryRequestFocus
import com.github.damontecres.stashapp.ui.util.ifElse
import com.github.damontecres.stashapp.ui.util.playOnClickSound
import com.github.damontecres.stashapp.ui.util.playSoundOnFocus
import com.github.damontecres.stashapp.util.StashCoroutineExceptionHandler
import com.github.damontecres.stashapp.util.StashServer
import kotlinx.coroutines.launch

@Composable
fun NavDrawer(
    server: StashServer,
    navigationManager: NavigationManagerCompose,
    composeUiConfig: ComposeUiConfig,
    destination: Destination,
    selectedScreen: DrawerPage?,
    pages: List<DrawerPage>,
    itemOnClick: ItemOnClicker<Any>,
    longClicker: LongClicker<Any>,
    onSelectScreen: (DrawerPage) -> Unit,
    onChangeTheme: (String?) -> Unit,
    onSwitchServer: (StashServer) -> Unit,
    modifier: Modifier = Modifier,
    refreshTrigger: Int = 0,
    onRefresh: (() -> Unit)? = null,
) {
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val visiblePages = remember { mutableMapOf<DrawerPage, Boolean>() }
    val initialFocus = remember { FocusRequester() }

    // If the page is not currently visible, scroll the list so that it is
    LaunchedEffect(selectedScreen) {
        val selectedIndex = pages.indexOf(selectedScreen)
        if (selectedIndex >= 0 && visiblePages[selectedScreen] == false) {
            listState.animateScrollToItem(selectedIndex)
        }
    }

    val drawerFocusRequester = remember { FocusRequester() }
    BackHandler(enabled = (drawerState.currentValue == DrawerValue.Closed && destination == Destination.Main)) {
        drawerState.setValue(DrawerValue.Open)
        drawerFocusRequester.requestFocus()
    }

    val serverUrlInteractionSource = remember { MutableInteractionSource() }
    val serverFocused = serverUrlInteractionSource.collectIsFocusedAsState().value
    val tokens = LocalAppDesignTokens.current

    NavigationDrawer(
        modifier =
            modifier
                .focusRequester(drawerFocusRequester),
        drawerState = drawerState,
        drawerContent = {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(0.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
                modifier =
                    Modifier
                        .fillMaxHeight()
                        .background(tokens.drawerBackground)
                        .drawBehind {
                            drawLine(
                                color = tokens.drawerDivider,
                                start = Offset(size.width, 0f),
                                end = Offset(size.width, size.height),
                                strokeWidth = 1.dp.toPx(),
                            )
                        }.focusGroup()
                        .focusProperties {
                            onExit = {
                                val selectedIndex = pages.indexOf(selectedScreen)
                                if (selectedIndex >= 0 && selectedIndex !in listState.layoutInfo.visibleItemsInfo.map { it.index }) {
                                    scope.launch(StashCoroutineExceptionHandler()) {
                                        listState.animateScrollToItem(selectedIndex)
                                    }
                                }
                            }
                            onEnter = {
                                initialFocus.tryRequestFocus()
                            }
                        }
//                                    .focusRestorer(initialFocus)
                        .selectableGroup()
                        .ifElse(
                            isNotTvDevice,
                            Modifier.clickable(true) {
                                if (drawerState.currentValue == DrawerValue.Open) {
                                    drawerState.setValue(DrawerValue.Closed)
                                } else {
                                    drawerState.setValue(DrawerValue.Open)
                                }
                            },
                        ),
            ) {
                if (drawerState.currentValue == DrawerValue.Open) {
                    item {
                        ThemeBrandMark(
                            tokens = tokens,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        )
                    }
                }
                item {
                    val onClick = {
                        if (composeUiConfig.playSoundOnFocus) {
                            playOnClickSound(
                                context,
                            )
                        }
                        navigationManager.navigate(
                            Destination.ManageServers(
                                false,
                            ),
                        )
                    }
                    NavigationDrawerItem(
                        modifier =
                            Modifier
                                .playSoundOnFocus(composeUiConfig.playSoundOnFocus),
                        selected = false,
                        onClick = onClick,
                        leadingContent = {
                            Icon(
                                painterResource(id = R.drawable.stash_logo),
                                contentDescription = null,
                                tint = tokens.accent,
                            )
                        },
                        interactionSource = serverUrlInteractionSource,
                    ) {
                        Text(
                            modifier =
                                Modifier
                                    .enableMarquee(serverFocused)
                                    .ifElse(
                                        isNotTvDevice,
                                        Modifier.clickable(onClick = onClick),
                                    ),
                            text = server.url,
                            maxLines = 1,
                        )
                    }
                }
                if (onRefresh != null) {
                    item {
                        val refreshOnClick = {
                            if (composeUiConfig.playSoundOnFocus) {
                                playOnClickSound(context)
                            }
                            drawerState.setValue(DrawerValue.Closed)
                            Toast
                                .makeText(
                                    context,
                                    R.string.refreshing,
                                    Toast.LENGTH_SHORT,
                                ).show()
                            onRefresh.invoke()
                        }
                        NavigationDrawerItem(
                            modifier =
                                Modifier
                                    .playSoundOnFocus(composeUiConfig.playSoundOnFocus),
                            selected = false,
                            onClick = refreshOnClick,
                            leadingContent = {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = stringResource(R.string.refresh),
                                )
                            },
                        ) {
                            Text(
                                text = stringResource(R.string.refresh),
                                maxLines = 1,
                            )
                        }
                    }
                }
                items(
                    pages,
                    key = null,
                ) { page ->
                    NavDrawerListItem(
                        page = page,
                        selectedScreen = selectedScreen,
                        initialFocus = initialFocus,
                        composeUiConfig = composeUiConfig,
                        drawerOpen = drawerState.currentValue == DrawerValue.Open,
                        onClick = {
                            if (composeUiConfig.playSoundOnFocus) {
                                playOnClickSound(
                                    context,
                                )
                            }
                            drawerState.setValue(DrawerValue.Closed)
                            onSelectScreen(page)
                        },
                        onVisible = { visiblePages[page] = it },
                        modifier = Modifier,
                    )
                }
            }
        },
    ) {
        CompositionLocalProvider(
            LocalPlayerContext provides PlayerContext,
        ) {
            DestinationContent(
                navManager = navigationManager,
                server = server,
                destination = destination,
                composeUiConfig = composeUiConfig,
                itemOnClick = itemOnClick,
                longClicker = longClicker,
                onChangeTheme = onChangeTheme,
                onSwitchServer = onSwitchServer,
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                        .themeAmbientBackground(tokens),
                refreshTrigger = refreshTrigger,
            )
        }
    }
}

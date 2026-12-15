package com.github.damontecres.stashapp.ui.nav

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.data.DataType
import com.github.damontecres.stashapp.navigation.Destination
import com.github.damontecres.stashapp.navigation.NavigationManagerCompose
import com.github.damontecres.stashapp.ui.ComposeUiConfig
import com.github.damontecres.stashapp.ui.LocalPlayerContext
import com.github.damontecres.stashapp.ui.PlayerContext
import com.github.damontecres.stashapp.ui.compat.isNotTvDevice
import com.github.damontecres.stashapp.ui.components.CountBadge
import com.github.damontecres.stashapp.ui.components.ItemOnClicker
import com.github.damontecres.stashapp.ui.components.LongClicker
import com.github.damontecres.stashapp.ui.enableMarquee
import com.github.damontecres.stashapp.ui.theme.LocalAppDesignTokens
import com.github.damontecres.stashapp.ui.theme.NavActiveIndicatorStyle
import com.github.damontecres.stashapp.ui.theme.SafeArea
import com.github.damontecres.stashapp.ui.theme.ThemeBrandMark
import com.github.damontecres.stashapp.ui.theme.themeAmbientBackground
import com.github.damontecres.stashapp.ui.tryRequestFocus
import com.github.damontecres.stashapp.ui.util.ifElse
import com.github.damontecres.stashapp.ui.util.playOnClickSound
import com.github.damontecres.stashapp.ui.util.playSoundOnFocus
import com.github.damontecres.stashapp.util.StashCoroutineExceptionHandler
import com.github.damontecres.stashapp.util.StashServer
import kotlinx.coroutines.launch
import kotlinx.coroutines.yield

internal fun drawerPageKey(page: DrawerPage): String =
    when (page) {
        DrawerPage.HomePage -> "page_home"
        DrawerPage.SearchPage -> "page_search"
        DrawerPage.SettingPage -> "page_settings"
        DrawerPage.UtilitiesPage -> "page_utilities"
        DrawerPage.DiscoverPage -> "page_discover"
        DrawerPage.BrowsePage -> "page_browse"
        DrawerPage.BandPage -> "page_bands"
        is DrawerPage.DataTypePage -> "page_type_${page.dataType.name}"
    }

internal fun resolveNavDrawerFocusTarget(
    pages: List<DrawerPage>,
    selectedScreen: DrawerPage? = null,
): DrawerPage? =
    when {
        // Land on the section the user is currently in, so focus and the selected highlight always match
        selectedScreen != null && selectedScreen in pages -> selectedScreen
        DrawerPage.HomePage in pages -> DrawerPage.HomePage
        else -> pages.firstOrNull()
    }

/**
 * The rail insets its items by [SafeArea.horizontal] so no focusable entry sits inside the 5%
 * left overscan band; the widths below include that inset plus the visible item width.
 */
internal val NAV_DRAWER_COLLAPSED_WIDTH = SafeArea.horizontal + COMPACT_NAV_DRAWER_ITEM_WIDTH
internal val NAV_DRAWER_EXPANDED_WIDTH = SafeArea.horizontal + 168.dp

internal enum class DrawerValue {
    Open,
    Closed,
}

internal fun resolveNavDrawerWidth(drawerValue: DrawerValue): Dp =
    if (drawerValue == DrawerValue.Open) {
        NAV_DRAWER_EXPANDED_WIDTH
    } else {
        NAV_DRAWER_COLLAPSED_WIDTH
    }

/**
 * Destinations that paint full-bleed hero art behind their content and therefore apply the
 * [SafeArea] insets to their own text/controls instead of getting a container-level inset.
 */
internal fun destinationDrawsOwnSafeArea(destination: Destination): Boolean =
    destination == Destination.Main ||
        (destination is Destination.Item && destination.dataType == DataType.SCENE)

/**
 * Container-level overscan inset for content next to the nav drawer. The drawer rail pads its
 * items by [SafeArea.horizontal] and therefore already provides the start inset.
 */
internal fun resolveDestinationSafeAreaPadding(destination: Destination): PaddingValues =
    if (destinationDrawsOwnSafeArea(destination)) {
        PaddingValues(0.dp)
    } else {
        PaddingValues(
            start = 0.dp,
            end = SafeArea.horizontal,
            top = SafeArea.vertical,
            bottom = SafeArea.vertical,
        )
    }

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
    unreadSuggestionCount: Int = 0,
    onOpenSuggestions: (() -> Unit)? = null,
) {
    var drawerValue by remember { mutableStateOf(DrawerValue.Closed) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val visiblePages = remember { mutableMapOf<DrawerPage, Boolean>() }
    val initialFocus = remember { FocusRequester() }
    val defaultFocusPage = remember(pages, selectedScreen) { resolveNavDrawerFocusTarget(pages, selectedScreen) }
    val suggestionsAreInitialTarget = destination is Destination.Suggestions && onOpenSuggestions != null
    val nonSettingsPages = remember(pages) { pages.filterNot { it == DrawerPage.SettingPage } }
    val settingsPages = remember(pages) { pages.filter { it == DrawerPage.SettingPage } }

    // If the active entry (including Suggestions) is off-screen, scroll it into view so onEnter can focus it
    LaunchedEffect(selectedScreen, suggestionsAreInitialTarget, nonSettingsPages, settingsPages) {
        val targetIdx =
            if (suggestionsAreInitialTarget) {
                nonSettingsPages.size
            } else {
                nonSettingsPages.indexOf(selectedScreen).takeIf { it >= 0 }
                    ?: settingsPages.indexOf(selectedScreen).takeIf { it >= 0 }?.let {
                        nonSettingsPages.size + (if (onOpenSuggestions != null) 1 else 0) + it
                    } ?: -1
            }
        if (targetIdx >= 0 && targetIdx !in listState.layoutInfo.visibleItemsInfo.map { it.index }) {
            listState.animateScrollToItem(targetIdx)
        }
    }

    var prevDrawerValue by remember { mutableStateOf(drawerValue) }
    LaunchedEffect(drawerValue) {
        val nowOpen = drawerValue == DrawerValue.Open
        if (nowOpen && prevDrawerValue != DrawerValue.Open) {
            val headerOffset = 1 // Brand header shown when drawer is open
            val targetIdx =
                if (suggestionsAreInitialTarget) {
                    nonSettingsPages.size
                } else {
                    val baseIdx =
                        nonSettingsPages.indexOf(defaultFocusPage).takeIf { it >= 0 }
                            ?: settingsPages.indexOf(defaultFocusPage).takeIf { it >= 0 }?.let {
                                nonSettingsPages.size + (if (onOpenSuggestions != null) 1 else 0) + it
                            } ?: -1
                    baseIdx
                }
            if (targetIdx >= 0) {
                val listIdx = targetIdx + headerOffset
                if (listIdx !in listState.layoutInfo.visibleItemsInfo.map { it.index }) {
                    listState.scrollToItem(listIdx)
                }
            }
            yield()
            initialFocus.tryRequestFocus()
        }
        prevDrawerValue = drawerValue
    }

    val drawerFocusRequester = remember { FocusRequester() }
    BackHandler(enabled = (drawerValue == DrawerValue.Closed && destination == Destination.Main)) {
        drawerValue = DrawerValue.Open
        scope.launch {
            yield()
            initialFocus.tryRequestFocus()
        }
    }

    val tokens = LocalAppDesignTokens.current
    val drawerWidth by animateDpAsState(
        targetValue = resolveNavDrawerWidth(drawerValue),
        label = "NavDrawerWidth",
    )

    Row(
        modifier =
            modifier
                .fillMaxSize()
                .focusRequester(drawerFocusRequester),
    ) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(vertical = 6.dp),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier =
                Modifier
                    .fillMaxHeight()
                    .width(drawerWidth)
                    .clipToBounds()
                    .background(tokens.drawerBackground)
                    .drawBehind {
                        drawLine(
                            color = tokens.drawerDivider,
                            start = Offset(size.width, 0f),
                            end = Offset(size.width, size.height),
                            strokeWidth = 1.dp.toPx(),
                        )
                    }
                    // Background and divider stay full-height; the items' viewport is inset so the
                    // first/last entries (Search, Settings) stay inside the vertical overscan-safe area
                    // and every entry starts outside the left 5% overscan band
                    .padding(
                        start = SafeArea.horizontal,
                        top = SafeArea.vertical,
                        bottom = SafeArea.vertical,
                    )
                    .onFocusChanged { focusState ->
                        drawerValue = if (focusState.hasFocus) DrawerValue.Open else DrawerValue.Closed
                    }
                    .focusGroup()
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
                    .selectableGroup()
                    .ifElse(
                        isNotTvDevice,
                        Modifier.clickable(true) {
                            drawerValue =
                                if (drawerValue == DrawerValue.Open) {
                                    DrawerValue.Closed
                                } else {
                                    DrawerValue.Open
                                }
                        },
                    ),
        ) {
            val drawerOpen = drawerValue == DrawerValue.Open
            if (drawerOpen) {
                item(key = "drawer_brand") {
                    ThemeBrandMark(
                        tokens = tokens,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }
            items(
                nonSettingsPages,
                key = { page -> drawerPageKey(page) },
            ) { page ->
                NavDrawerListItem(
                    page = page,
                    selectedScreen = selectedScreen,
                    initialFocus = initialFocus,
                    composeUiConfig = composeUiConfig,
                    drawerOpen = drawerValue == DrawerValue.Open,
                    onClick = {
                        if (composeUiConfig.playSoundOnFocus) {
                            playOnClickSound(
                                context,
                            )
                        }
                        drawerValue = DrawerValue.Closed
                        onSelectScreen(page)
                    },
                    onVisible = { visiblePages[page] = it },
                    modifier = Modifier,
                    isInitialFocusTarget = !suggestionsAreInitialTarget && (page == defaultFocusPage),
                )
            }
            if (onOpenSuggestions != null) {
                // Not a configurable sidebar tab: suggestions are a local inbox, so this entry is
                // placed right above Settings without touching interfacePreferences.sidebarTabsList
                item(key = "drawer_suggestions") {
                    val suggestionsSelected = drawerOpen && destination is Destination.Suggestions
                    CompactNavDrawerItem(
                        modifier =
                            Modifier
                                .then(if (suggestionsAreInitialTarget) Modifier.focusRequester(initialFocus) else Modifier)
                                .playSoundOnFocus(composeUiConfig.playSoundOnFocus),
                        selected = suggestionsSelected,
                        drawerOpen = drawerOpen,
                        showLeftAccentBar = suggestionsSelected && tokens.navActiveStyle == NavActiveIndicatorStyle.LEFT_ACCENT_BAR,
                        onClick = {
                            if (composeUiConfig.playSoundOnFocus) {
                                playOnClickSound(context)
                            }
                            drawerValue = DrawerValue.Closed
                            onOpenSuggestions.invoke()
                        },
                        leadingContent = {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Email,
                                    contentDescription = null,
                                    tint =
                                        if (destination is Destination.Suggestions) {
                                            tokens.accent
                                        } else {
                                            LocalContentColor.current
                                        },
                                )
                                // Collapsed rail: a dot on the icon still signals unread suggestions
                                if (!drawerOpen && unreadSuggestionCount > 0) {
                                    Box(
                                        modifier =
                                            Modifier
                                                .align(Alignment.TopEnd)
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(tokens.accent),
                                    )
                                }
                            }
                        },
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = stringResource(R.string.suggestions),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (unreadSuggestionCount > 0) {
                                CountBadge(
                                    text = unreadSuggestionCount.toString(),
                                    highlighted = true,
                                )
                            }
                        }
                    }
                }
            }
            items(
                settingsPages,
                key = { page -> drawerPageKey(page) },
            ) { page ->
                NavDrawerListItem(
                    page = page,
                    selectedScreen = selectedScreen,
                    initialFocus = initialFocus,
                    composeUiConfig = composeUiConfig,
                    drawerOpen = drawerValue == DrawerValue.Open,
                    onClick = {
                        if (composeUiConfig.playSoundOnFocus) {
                            playOnClickSound(
                                context,
                            )
                        }
                        drawerValue = DrawerValue.Closed
                        onSelectScreen(page)
                    },
                    onVisible = { visiblePages[page] = it },
                    modifier = Modifier,
                    isInitialFocusTarget = !suggestionsAreInitialTarget && (page == defaultFocusPage),
                )
            }
            if (onRefresh != null) {
                item(key = "drawer_refresh") {
                    val refreshOnClick = {
                        if (composeUiConfig.playSoundOnFocus) {
                            playOnClickSound(context)
                        }
                        drawerValue = DrawerValue.Closed
                        Toast
                            .makeText(
                                context,
                                R.string.refreshing,
                                Toast.LENGTH_SHORT,
                            ).show()
                        onRefresh.invoke()
                    }
                    CompactNavDrawerItem(
                        modifier = Modifier.playSoundOnFocus(composeUiConfig.playSoundOnFocus),
                        selected = false,
                        drawerOpen = drawerOpen,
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
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
        Box(
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxHeight(),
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
                            .themeAmbientBackground(tokens)
                            // Background stays full-bleed, content is inset to the overscan-safe area
                            .padding(resolveDestinationSafeAreaPadding(destination)),
                    refreshTrigger = refreshTrigger,
                )
            }
        }
    }
}

package com.github.damontecres.stashapp.ui.nav

import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.DialogProperties
import com.github.damontecres.stashapp.PreferenceScreenOption
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.StashApplication
import com.github.damontecres.stashapp.api.fragment.FullSceneData
import com.github.damontecres.stashapp.api.fragment.ImageData
import com.github.damontecres.stashapp.api.fragment.SlimSceneData
import com.github.damontecres.stashapp.api.fragment.StashData
import com.github.damontecres.stashapp.data.DataType
import com.github.damontecres.stashapp.navigation.Destination
import com.github.damontecres.stashapp.navigation.FilterAndPosition
import com.github.damontecres.stashapp.navigation.NavigationManagerCompose
import com.github.damontecres.stashapp.proto.StashPreferences
import com.github.damontecres.stashapp.suppliers.FilterArgs
import com.github.damontecres.stashapp.ui.ComposeUiConfig
import com.github.damontecres.stashapp.ui.LocalMusicEventsMode
import com.github.damontecres.stashapp.ui.NavDrawerFragment.Companion.TAG
import com.github.damontecres.stashapp.ui.compat.isTvDevice
import com.github.damontecres.stashapp.ui.components.DefaultLongClicker
import com.github.damontecres.stashapp.ui.components.DialogPopup
import com.github.damontecres.stashapp.ui.components.ItemOnClicker
import com.github.damontecres.stashapp.ui.components.LastActionOrigin
import com.github.damontecres.stashapp.ui.components.LocalLastActionOrigin
import com.github.damontecres.stashapp.ui.components.MarkerDurationDialog
import com.github.damontecres.stashapp.ui.components.SceneTaggerDialog
import com.github.damontecres.stashapp.ui.components.ShareSceneDialog
import com.github.damontecres.stashapp.ui.components.filter.InputTextAction
import com.github.damontecres.stashapp.ui.components.filter.InputTextDialog
import com.github.damontecres.stashapp.ui.pages.DialogParams
import com.github.damontecres.stashapp.ui.pages.SearchForDialog
import com.github.damontecres.stashapp.util.BandTags
import com.github.damontecres.stashapp.util.QueryEngine
import com.github.damontecres.stashapp.util.RightClickPickerRequest
import com.github.damontecres.stashapp.util.SceneWatchStateStore
import com.github.damontecres.stashapp.util.StashServer
import dev.olshevski.navigation.reimagined.NavController
import dev.olshevski.navigation.reimagined.NavHost
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

/**
 * Shows the actual compose content of the application
 *
 * This is a Navigation Drawer and its content or a full screen destination
 */
@Composable
fun ApplicationContent(
    server: StashServer,
    preferences: StashPreferences,
    navigationManager: NavigationManagerCompose,
    navController: NavController<Destination>,
    onChangeTheme: (String?) -> Unit,
    onSwitchServer: (StashServer) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var composeUiConfig by remember(server, preferences) {
        mutableStateOf(
            ComposeUiConfig.fromStashServer(
                preferences,
                server,
            ),
        )
    }

    val scrollToNextPage = preferences.interfacePreferences.scrollNextViewAll

    // Unread badge on the rail for the local title-suggestion inbox. The inbox is a
    // Music & Events (GigVault) feature, so it is hidden for regular libraries.
    val suggestionsEnabled = composeUiConfig.musicEventsMode
    val titleSuggestionsDao = remember { StashApplication.getDatabase().titleSuggestionsDao() }
    val unreadTitleSuggestions by
        remember(server.url, suggestionsEnabled) {
            if (suggestionsEnabled) {
                titleSuggestionsDao.observeUnreadCount(server.url)
            } else {
                flowOf(0)
            }
        }.collectAsState(initial = 0)

    val itemOnClick =
        ItemOnClicker { item: Any, filterAndPosition ->
            when (item) {
                is FilterArgs -> {
                    navigationManager.navigate(
                        Destination.Filter(
                            item,
                            scrollToNextPage,
                        ),
                    )
                }

                is ImageData -> {
                    val (filter, position) = filterAndPosition!!
                    navigationManager.navigate(
                        Destination.Slideshow(
                            filter,
                            position,
                            false,
                        ),
                    )
                }

                is StashData -> {
                    navigationManager.navigate(
                        Destination.fromStashData(item),
                    )
                }

                else -> {
                    Toast
                        .makeText(
                            context,
                            "Unknown item. This is probably a bug",
                            Toast.LENGTH_SHORT,
                        ).show()
                    Log.e(TAG, "Unknown item type: ${item::class.qualifiedName}")
                }
            }
        }

    var refreshTrigger by remember { mutableIntStateOf(0) }
    LaunchedEffect(server) {
        SceneWatchStateStore.clearAll()
    }
    var dialogParams by remember { mutableStateOf<DialogParams?>(null) }
    var rightClickPicker by remember { mutableStateOf<RightClickPickerRequest?>(null) }
    var textInputAction by remember { mutableStateOf<InputTextAction?>(null) }
    var taggerScene by remember { mutableStateOf<FullSceneData?>(null) }
    var shareScene by remember { mutableStateOf<SlimSceneData?>(null) }
    var showMarkerDialog by remember { mutableStateOf<FilterAndPosition?>(null) }
    val scope = rememberCoroutineScope()
    val lastActionOrigin = remember { LastActionOrigin() }
    val longClicker =
        remember(server) {
            DefaultLongClicker(
                navigationManager,
                itemOnClick,
                server.serverPreferences.alwaysStartFromBeginning,
                markerPlayAllOnClick = { showMarkerDialog = it },
                server = server,
                scope = scope,
                onSceneMutated = { refreshTrigger++ },
                onOpenPicker = { rightClickPicker = it },
                onOpenTextInput = { textInputAction = it },
                onOpenSceneTagger = { taggerScene = it },
                onShareScene = { shareScene = it },
                isOnHomeScreen = {
                    navController.backstack.entries.lastOrNull()?.destination == Destination.Main
                },
            ) { dialogParams = it }
        }

    val pages =
        remember(
            preferences.interfacePreferences,
            server.serverPreferences,
            composeUiConfig.musicEventsMode,
            server.serverPreferences.bandTagName,
        ) {
            resolveSidebarDrawerPages(
                savedKeys = preferences.interfacePreferences.sidebarTabsList,
                customized = preferences.interfacePreferences.sidebarTabsCustomized,
                showDataType = { server.serverPreferences.showMenuItem(it) },
            ).let { list ->
                // Music & Events mode: Bands sits right after Artists even if the sidebar was customised earlier
                val artists = DrawerPage.DataTypePage(DataType.PERFORMER)
                if (composeUiConfig.musicEventsMode &&
                    server.serverPreferences.bandTagName.isNotBlank() &&
                    DrawerPage.BandPage !in list &&
                    artists in list
                ) {
                    list.toMutableList().apply { add(indexOf(artists) + 1, DrawerPage.BandPage) }
                } else {
                    list
                }
            }.filter { page ->
                when (page) {
                    // Discover is a stash-box adult content browser, so it is not shown in music/events mode
                    DrawerPage.DiscoverPage -> !composeUiConfig.musicEventsMode
                    // Bands is an opt-in music/events page, only shown while a band tag is configured
                    DrawerPage.BandPage ->
                        composeUiConfig.musicEventsMode &&
                            server.serverPreferences.bandTagName.isNotBlank()
                    else -> true
                }
            }
        }
    val defaultSelection: DrawerPage = DrawerPage.HomePage
    var selectedScreen by rememberSaveable { mutableStateOf<DrawerPage?>(defaultSelection) }
    val bandsPageTitle = stringResource(R.string.music_bands)

    // TODO Using AnimatedNavHost breaks the grid focus restoration
//    AnimatedNavHost(
//        controller = navController,
//        transitionSpec = DestinationTransitionSpec(),
//        modifier = modifier,
//    ) { destination ->
    CompositionLocalProvider(
        LocalLastActionOrigin provides lastActionOrigin,
        LocalMusicEventsMode provides composeUiConfig.musicEventsMode,
    ) {
        NavHost(
            controller = navController,
            modifier = modifier,
        ) { destination ->
            LaunchedEffect(Unit) {
                // Refresh server preferences on each page change
                navigationManager.serverViewModel.updateServerPreferences()
                composeUiConfig = ComposeUiConfig.fromStashServer(preferences, server)

                navigationManager.previousDestination = destination
                navigationManager.serverViewModel.setCurrentDestination(destination)
            }
            val fullScreen = if (isTvDevice) destination.fullScreen else destination.fullScreenTouch

            if (fullScreen) {
                DestinationContent(
                    navManager = navigationManager,
                    server = server,
                    destination = destination,
                    composeUiConfig = composeUiConfig,
                    itemOnClick = itemOnClick,
                    longClicker = longClicker,
                    onChangeTheme = onChangeTheme,
                    onSwitchServer = onSwitchServer,
                    modifier = Modifier.fillMaxSize(),
                    onUpdateTitle = null,
                    refreshTrigger = refreshTrigger,
                )
            } else {
                // Highlight on the nav drawer as user navigates around the app
                selectedScreen =
                    when (destination) {
                        Destination.Main -> {
                            DrawerPage.HomePage
                        }

                        Destination.Search -> {
                            DrawerPage.SearchPage
                        }

                        Destination.Utilities -> {
                            pages.firstOrNull { it == DrawerPage.UtilitiesPage }
                                ?: pages.firstOrNull { it == DrawerPage.BrowsePage }
                        }

                        is Destination.ManageServers -> {
                            pages.firstOrNull { it == DrawerPage.SettingPage }
                                ?: pages.firstOrNull { it == DrawerPage.BrowsePage }
                        }

                        Destination.Discover -> {
                            DrawerPage.DiscoverPage
                        }

                        Destination.Browse -> {
                            DrawerPage.BrowsePage
                        }

                        Destination.SettingsPin,
                        is Destination.Settings,
                        -> {
                            DrawerPage.SettingPage
                        }

                        is Destination.Item -> {
                            pages.firstOrNull {
                                it is DrawerPage.DataTypePage && it.dataType == destination.dataType
                            } ?: pages.firstOrNull { it == DrawerPage.BrowsePage }
                        }

                        is Destination.MarkerDetails -> {
                            pages.firstOrNull {
                                it is DrawerPage.DataTypePage && it.dataType == DataType.MARKER
                            } ?: pages.firstOrNull { it == DrawerPage.BrowsePage }
                        }

                        is Destination.Filter -> {
                            if (destination.filterArgs.name == bandsPageTitle && DrawerPage.BandPage in pages) {
                                DrawerPage.BandPage
                            } else {
                                pages.firstOrNull {
                                    it is DrawerPage.DataTypePage &&
                                        it.dataType == destination.filterArgs.dataType
                                } ?: pages.firstOrNull { it == DrawerPage.BrowsePage }
                            }
                        }

                        else -> {
                            null
                        }
                    }

                val onSelectScreen: (DrawerPage) -> Unit = { page: DrawerPage ->
                    val refreshMain =
                        selectedScreen == DrawerPage.HomePage && page == DrawerPage.HomePage
                    Log.v(
                        TAG,
                        "Navigating to $page",
                    )
                    selectedScreen = page
                    if (refreshMain) {
                        navigationManager.goToMain()
                    } else if (page == DrawerPage.DataTypePage(DataType.PERFORMER) &&
                        composeUiConfig.musicEventsMode &&
                        server.serverPreferences.bandTagName.isNotBlank()
                    ) {
                        // Artists = solo artists and individual musicians, so bands are left out (they have their own page)
                        val artistsTitle = context.getString(R.string.music_performers)
                        val bandTagName = server.serverPreferences.bandTagName
                        scope.launch {
                            val filterArgs =
                                try {
                                    BandTags.artistsFilter(QueryEngine(server), bandTagName, artistsTitle)
                                } catch (ex: Exception) {
                                    Log.e(TAG, "Error resolving band tag '$bandTagName'", ex)
                                    null
                                } ?: server.serverPreferences.getDefaultFilter(DataType.PERFORMER)
                            navigationManager.navigateFromNavDrawer(Destination.Filter(filterArgs))
                        }
                    } else if (page is DrawerPage.BandPage) {
                        // The band tag has to be resolved before the filter page can be opened
                        val bandsTitle = context.getString(R.string.music_bands)
                        val bandTagName = server.serverPreferences.bandTagName
                        scope.launch {
                            val filterArgs =
                                try {
                                    BandTags.performersFilter(
                                        QueryEngine(server),
                                        bandTagName,
                                        bandsTitle,
                                    )
                                } catch (ex: Exception) {
                                    Log.e(TAG, "Error resolving band tag '$bandTagName'", ex)
                                    null
                                }
                            if (filterArgs != null) {
                                navigationManager.navigateFromNavDrawer(Destination.Filter(filterArgs))
                            } else {
                                Toast
                                    .makeText(
                                        context,
                                        context.getString(R.string.music_band_tag_missing, bandTagName),
                                        Toast.LENGTH_LONG,
                                    ).show()
                            }
                        }
                    } else {
                        val pageDest =
                            when (page) {
                                DrawerPage.HomePage -> {
                                    Destination.Main
                                }

                                DrawerPage.SearchPage -> {
                                    Destination.Search
                                }

                                DrawerPage.UtilitiesPage -> {
                                    Destination.Utilities
                                }

                                DrawerPage.DiscoverPage -> {
                                    Destination.Discover
                                }

                                DrawerPage.BrowsePage -> {
                                    Destination.Browse
                                }

                                DrawerPage.SettingPage -> {
                                    if (composeUiConfig.readOnlyModeDisabled) {
                                        Destination.Settings(
                                            PreferenceScreenOption.BASIC,
                                        )
                                    } else {
                                        Destination.SettingsPin
                                    }
                                }

                                is DrawerPage.DataTypePage -> {
                                    Destination.Filter(
                                        server.serverPreferences.getDefaultFilter(
                                            page.dataType,
                                        ),
                                    )
                                }

                                DrawerPage.BandPage -> null
                            }
                        pageDest?.let { navigationManager.navigateFromNavDrawer(it) }
                    }
                }

                if (isTvDevice) {
                    NavDrawer(
                        server = server,
                        navigationManager = navigationManager,
                        composeUiConfig = composeUiConfig,
                        destination = destination,
                        selectedScreen = selectedScreen,
                        pages = pages,
                        itemOnClick = itemOnClick,
                        longClicker = longClicker,
                        onSelectScreen = onSelectScreen,
                        onChangeTheme = onChangeTheme,
                        onSwitchServer = onSwitchServer,
                        modifier = Modifier,
                        refreshTrigger = refreshTrigger,
                        onRefresh = {
                            SceneWatchStateStore.clearAll()
                            refreshTrigger++
                        },
                        unreadSuggestionCount = if (suggestionsEnabled) unreadTitleSuggestions else 0,
                        onOpenSuggestions =
                            if (suggestionsEnabled) {
                                { navigationManager.navigate(Destination.Suggestions) }
                            } else {
                                null
                            },
                    )
                } else {
                    NavScaffold(
                        server = server,
                        navigationManager = navigationManager,
                        composeUiConfig = composeUiConfig,
                        destination = destination,
                        selectedScreen = selectedScreen,
                        pages = pages,
                        itemOnClick = itemOnClick,
                        longClicker = longClicker,
                        onSelectScreen = onSelectScreen,
                        onChangeTheme = onChangeTheme,
                        onSwitchServer = onSwitchServer,
                        modifier = Modifier,
                        refreshTrigger = refreshTrigger,
                        onRefresh = {
                            SceneWatchStateStore.clearAll()
                            refreshTrigger++
                        },
                        unreadSuggestionCount = if (suggestionsEnabled) unreadTitleSuggestions else 0,
                        onOpenSuggestions =
                            if (suggestionsEnabled) {
                                { navigationManager.navigate(Destination.Suggestions) }
                            } else {
                                null
                            },
                    )
                }
            }
            shareScene?.let { scene ->
                ShareSceneDialog(
                    serverUrl = server.url,
                    sceneId = scene.id,
                    sceneTitle = scene.title ?: scene.id,
                    onDismissRequest = {
                        shareScene = null
                        // R1: return focus to the card that opened the actions
                        lastActionOrigin.restoreFocus(scope)
                    },
                )
            }
            dialogParams?.let { params ->
                DialogPopup(
                    showDialog = true,
                    title = params.title,
                    dialogItems = params.items,
                    onDismissRequest = {
                        dialogParams = null
                        // R1: return focus to the card that opened the actions
                        lastActionOrigin.restoreFocus(scope)
                    },
                    dismissOnClick = true,
                    waitToLoad = true,
                    properties = DialogProperties(),
                )
            }
            rightClickPicker?.let { req ->
                SearchForDialog(
                    show = true,
                    dataType = req.dataType,
                    dialogTitle = req.title,
                    allowCreate = req.allowCreate,
                    onItemClick = { picked ->
                        rightClickPicker = null
                        req.onSelected(picked)
                    },
                    onDismissRequest = { rightClickPicker = null },
                    uiConfig = composeUiConfig,
                )
            }
            textInputAction?.let { action ->
                InputTextDialog(
                    onDismissRequest = { textInputAction = null },
                    action = action,
                )
            }
            taggerScene?.let { sceneToTag ->
                SceneTaggerDialog(
                    server = server,
                    scene = sceneToTag,
                    onDismissRequest = { taggerScene = null },
                    onApplied = { refreshTrigger++ },
                )
            }
            if (showMarkerDialog != null) {
                MarkerDurationDialog(
                    onDismissRequest = { showMarkerDialog = null },
                    onClick = {
                        showMarkerDialog?.let { filterAndPosition ->
                            val dest =
                                Destination.Playlist(
                                    filterAndPosition.filter,
                                    filterAndPosition.position,
                                    it,
                                )
                            navigationManager.navigate(dest)
                        }
                        showMarkerDialog = null
                    },
                )
            }
        }
    }
}

package com.github.damontecres.stashapp.ui.nav

import android.annotation.SuppressLint
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.viewinterop.AndroidView
import androidx.preference.PreferenceManager
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.data.DataType
import com.github.damontecres.stashapp.navigation.Destination
import com.github.damontecres.stashapp.navigation.NavigationManagerCompose
import com.github.damontecres.stashapp.ui.ComposeUiConfig
import com.github.damontecres.stashapp.ui.components.ItemOnClicker
import com.github.damontecres.stashapp.ui.components.LongClicker
import com.github.damontecres.stashapp.ui.components.filter.CreateFilterScreen
import com.github.damontecres.stashapp.ui.components.server.ManageServers
import com.github.damontecres.stashapp.ui.pages.BrowsePage
import com.github.damontecres.stashapp.ui.pages.ChooseThemePage
import com.github.damontecres.stashapp.ui.pages.CustomiseHomePage
import com.github.damontecres.stashapp.ui.pages.DebugPage
import com.github.damontecres.stashapp.ui.pages.DiscoverPage
import com.github.damontecres.stashapp.ui.pages.FilterPage
import com.github.damontecres.stashapp.ui.pages.GalleryPage
import com.github.damontecres.stashapp.ui.pages.GroupPage
import com.github.damontecres.stashapp.ui.pages.ImagePage
import com.github.damontecres.stashapp.ui.pages.MainPage
import com.github.damontecres.stashapp.ui.pages.MarkerPage
import com.github.damontecres.stashapp.ui.pages.MarkerTimestampPage
import com.github.damontecres.stashapp.PreferenceScreenOption
import com.github.damontecres.stashapp.ui.pages.PerformerPage
import com.github.damontecres.stashapp.ui.pages.PinEntryPage
import com.github.damontecres.stashapp.ui.pages.PlaybackPage
import com.github.damontecres.stashapp.ui.pages.PlaylistPlaybackPage
import com.github.damontecres.stashapp.ui.pages.SceneDetailsPage
import com.github.damontecres.stashapp.ui.pages.SearchPage
import com.github.damontecres.stashapp.ui.pages.SettingsPage
import com.github.damontecres.stashapp.ui.pages.StudioPage
import com.github.damontecres.stashapp.ui.pages.SuggestionsPage
import com.github.damontecres.stashapp.ui.pages.TagPage
import com.github.damontecres.stashapp.ui.pages.UpdateAppPage
import com.github.damontecres.stashapp.ui.pages.UtilitiesPage
import com.github.damontecres.stashapp.util.StashServer
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/**
 * Composable function to display the content of a destination independent of full screen/nav drawer/scaffold
 */
@Composable
fun DestinationContent(
    navManager: NavigationManagerCompose,
    server: StashServer,
    destination: Destination,
    composeUiConfig: ComposeUiConfig,
    itemOnClick: ItemOnClicker<Any>,
    longClicker: LongClicker<Any>,
    onChangeTheme: (String?) -> Unit,
    onSwitchServer: (StashServer) -> Unit,
    modifier: Modifier = Modifier,
    onUpdateTitle: ((AnnotatedString) -> Unit)? = null,
    refreshTrigger: Int = 0,
) {
    when (destination) {
        is Destination.Pin -> {
            throw UnsupportedOperationException("Destination.Pin")
        }

        //                    PinEntryPage(
//                        pinPreference = R.string.pref_key_pin_code,
//                        title = stringResource(R.string.enter_pin),
//                        onCorrectPin = {
//                            if (navigationManager.controller.backstack.entries.size > 1) {
//                                navigationManager.goBack()
//                            } else {
//                                navigationManager.goToMain()
//                            }
//                        },
//                        preventBack = true,
//                        modifier = Modifier.fillMaxSize(),
//                    )

        is Destination.SettingsPin -> {
            val context = LocalContext.current
            val requiredPin =
                PreferenceManager
                    .getDefaultSharedPreferences(context)
                    .getString(stringResource(R.string.pref_key_read_only_mode_pin), "")
                    .orEmpty()
            PinEntryPage(
                requiredPin = requiredPin,
                title = stringResource(R.string.enter_settings_pin),
                onCorrectPin = {
                    navManager.goBack()
                    navManager.navigate(Destination.Settings(PreferenceScreenOption.BASIC))
                },
                preventBack = false,
                uiConfig = composeUiConfig,
                modifier = Modifier.fillMaxSize(),
            )
        }

        is Destination.UpdateApp -> {
            UpdateAppPage(
                composeUiConfig = composeUiConfig,
                navigationManager = navManager,
                modifier = modifier,
            )
        }

        is Destination.Settings -> {
            SettingsPage(
                server = server,
                navigationManager = navManager,
                preferenceScreenOption = destination.screenOption,
                uiConfig = composeUiConfig,
                onUpdateTitle = onUpdateTitle,
                modifier = modifier,
            )
        }

        is Destination.ManageServers -> {
            ManageServers(
                currentServer = server,
                onSwitchServer = onSwitchServer,
                onUpdateTitle = onUpdateTitle,
                modifier = modifier,
            )
        }

        is Destination.Playback -> {
            PlaybackPage(
                server = server,
                sceneId = destination.sceneId,
                startPosition = destination.position,
                playbackMode = destination.mode,
                uiConfig = composeUiConfig,
                itemOnClick = itemOnClick,
                modifier = modifier,
            )
        }

        is Destination.Playlist -> {
            PlaylistPlaybackPage(
                server = server,
                uiConfig = composeUiConfig,
                filterArgs = destination.filterArgs,
                startIndex = destination.position,
                clipDuration = destination.duration?.milliseconds ?: 30.seconds,
                itemOnClick = itemOnClick,
                modifier = modifier,
            )
        }

        is Destination.Slideshow -> {
            ImagePage(
                server = server,
                navigationManager = navManager,
                filter = destination.filterArgs,
                startPosition = destination.position,
                startSlideshow = destination.automatic,
                itemOnClick = itemOnClick,
                longClicker = longClicker,
                uiConfig = composeUiConfig,
                modifier = modifier,
            )
        }

        Destination.ChooseTheme -> {
            ChooseThemePage(
                server = server,
                navigationManager = navManager,
                uiConfig = composeUiConfig,
                onChooseTheme = onChangeTheme,
                modifier = modifier,
            )
        }

        Destination.CustomiseHome -> {
            CustomiseHomePage(
                server = server,
                navigationManager = navManager,
                uiConfig = composeUiConfig,
                modifier = modifier,
            )
        }

        is Destination.CreateFilter -> {
            CreateFilterScreen(
                uiConfig = composeUiConfig,
                dataType = destination.dataType,
                initialFilter = destination.startingFilter,
                navigationManager = navManager,
                onUpdateTitle = onUpdateTitle,
                modifier = modifier,
            )
        }

        is Destination.UpdateMarker -> {
            MarkerTimestampPage(
                server = server,
                navigationManager = navManager,
                uiConfig = composeUiConfig,
                markerId = destination.markerId,
                modifier = Modifier.fillMaxSize(),
            )
        }

        is Destination.Debug -> {
            DebugPage(
                server = server,
                uiConfig = composeUiConfig,
                modifier = Modifier.fillMaxSize(),
            )
        }

        Destination.Utilities -> {
            UtilitiesPage(
                server = server,
                uiConfig = composeUiConfig,
                modifier = modifier,
                onUpdateTitle = onUpdateTitle,
            )
        }

        Destination.Discover -> {
            DiscoverPage(
                server = server,
                navigationManager = navManager,
                modifier = modifier,
                onUpdateTitle = onUpdateTitle,
            )
        }

        Destination.Browse -> {
            BrowsePage(
                server = server,
                navigationManager = navManager,
                uiConfig = composeUiConfig,
                modifier = modifier,
                onUpdateTitle = onUpdateTitle,
            )
        }

        Destination.Suggestions -> {
            SuggestionsPage(
                server = server,
                modifier = modifier,
                onUpdateTitle = onUpdateTitle,
            )
        }

        is Destination.WebPreview -> {
            WebPreviewPage(
                url = destination.url,
                onBack = { navManager.goBack() },
                modifier = modifier,
            )
        }

        Destination.Main -> {
            MainPage(
                server = server,
                uiConfig = composeUiConfig,
                itemOnClick = itemOnClick,
                longClicker = longClicker,
                modifier = modifier,
                refreshTrigger = refreshTrigger,
                onOpenUpdate = { release -> navManager.navigate(Destination.UpdateApp(release)) },
            )
        }

        is Destination.Filter -> {
            FilterPage(
                server = server,
                navigationManager = navManager,
                initialFilter = destination.filterArgs,
                scrollToNextPage = destination.scrollToNextPage,
                itemOnClick = itemOnClick,
                longClicker = longClicker,
                uiConfig = composeUiConfig,
                onUpdateTitle = onUpdateTitle,
                modifier = modifier,
                refreshTrigger = refreshTrigger,
            )
        }

        is Destination.Search -> {
            SearchPage(
                server = server,
                navigationManager = navManager,
                uiConfig = composeUiConfig,
                itemOnClick = itemOnClick,
                longClicker = longClicker,
                modifier = modifier,
            )
        }

        is Destination.MarkerDetails -> {
            MarkerPage(
                server = server,
                uiConfig = composeUiConfig,
                markerId = destination.markerId,
                itemOnClick = itemOnClick,
                onUpdateTitle = onUpdateTitle,
            )
        }

        is Destination.Item -> {
            when (destination.dataType) {
                DataType.SCENE -> {
                    SceneDetailsPage(
                        modifier = modifier,
                        server = server,
                        navigationManager = navManager,
                        sceneId = destination.id,
                        itemOnClick = itemOnClick,
                        uiConfig = composeUiConfig,
                        playOnClick = { position, mode ->
                            navManager.navigate(
                                Destination.Playback(
                                    destination.id,
                                    position,
                                    mode,
                                ),
                            )
                        },
                        onUpdateTitle = onUpdateTitle,
                        refreshTrigger = refreshTrigger,
                    )
                }

                DataType.PERFORMER -> {
                    PerformerPage(
                        modifier = modifier,
                        server = server,
                        id = destination.id,
                        itemOnClick = itemOnClick,
                        longClicker = longClicker,
                        uiConfig = composeUiConfig,
                        onUpdateTitle = onUpdateTitle,
                    )
                }

                DataType.TAG -> {
                    TagPage(
                        modifier = modifier,
                        server = server,
                        id = destination.id,
                        includeSubTags = false,
                        itemOnClick = itemOnClick,
                        longClicker = longClicker,
                        uiConfig = composeUiConfig,
                        onUpdateTitle = onUpdateTitle,
                    )
                }

                DataType.STUDIO -> {
                    StudioPage(
                        modifier = modifier,
                        server = server,
                        id = destination.id,
                        includeSubStudios = false,
                        itemOnClick = itemOnClick,
                        longClicker = longClicker,
                        uiConfig = composeUiConfig,
                        onUpdateTitle = onUpdateTitle,
                    )
                }

                DataType.GALLERY -> {
                    GalleryPage(
                        modifier = modifier,
                        server = server,
                        id = destination.id,
                        itemOnClick = itemOnClick,
                        longClicker = longClicker,
                        uiConfig = composeUiConfig,
                        onUpdateTitle = onUpdateTitle,
                    )
                }

                DataType.GROUP -> {
                    GroupPage(
                        modifier = modifier,
                        server = server,
                        id = destination.id,
                        includeSubGroups = composeUiConfig.musicEventsMode,
                        itemOnClick = itemOnClick,
                        longClicker = longClicker,
                        uiConfig = composeUiConfig,
                        onUpdateTitle = onUpdateTitle,
                    )
                }

                DataType.MARKER -> {
                    MarkerPage(
                        server = server,
                        uiConfig = composeUiConfig,
                        markerId = destination.id,
                        itemOnClick = itemOnClick,
                        onUpdateTitle = onUpdateTitle,
                    )
                }

                DataType.IMAGE -> {
                    throw IllegalArgumentException("Image not supported in Destination.Item")
                }
            }
        }

        else -> {
            FragmentView(navManager, destination, modifier)
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun WebPreviewPage(
    url: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    BackHandler {
        val wv = webViewRef
        if (wv != null && wv.canGoBack()) {
            wv.goBack()
        } else {
            onBack()
        }
    }

    AndroidView(
        modifier = modifier.fillMaxSize(),
        factory = { ctx ->
            WebView(ctx).apply {
                layoutParams =
                    ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.mediaPlaybackRequiresUserGesture = false
                settings.useWideViewPort = true
                settings.loadWithOverviewMode = true
                isFocusable = true
                isFocusableInTouchMode = true
                webViewClient = WebViewClient()
                webChromeClient = WebChromeClient()
                loadUrl(url)
                webViewRef = this
            }
        },
        update = { wv ->
            webViewRef = wv
        },
    )
}

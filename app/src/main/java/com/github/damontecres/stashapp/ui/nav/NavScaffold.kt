package com.github.damontecres.stashapp.ui.nav

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.MaterialTheme
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.data.DataType
import com.github.damontecres.stashapp.navigation.Destination
import com.github.damontecres.stashapp.navigation.NavigationManagerCompose
import com.github.damontecres.stashapp.ui.ComposeUiConfig
import com.github.damontecres.stashapp.ui.FontAwesome
import com.github.damontecres.stashapp.ui.components.CountBadge
import com.github.damontecres.stashapp.ui.components.ItemOnClicker
import com.github.damontecres.stashapp.ui.components.LongClicker
import com.github.damontecres.stashapp.ui.drawerPageName
import com.github.damontecres.stashapp.ui.util.ScreenSize
import com.github.damontecres.stashapp.ui.util.screenSize
import com.github.damontecres.stashapp.util.StashServer

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun NavScaffold(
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
    var expanded by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf<AnnotatedString?>(null) }

//    Log.v("WindowSize", "screenSize=${screenSize()}")

    val titleStyle =
        when (screenSize()) {
            ScreenSize.COMPACT -> androidx.compose.material3.MaterialTheme.typography.headlineSmall
            ScreenSize.MEDIUM -> androidx.compose.material3.MaterialTheme.typography.headlineMedium
            ScreenSize.EXPANDED -> androidx.compose.material3.MaterialTheme.typography.headlineLarge
        }

    Scaffold(
        modifier = modifier,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    val title =
                        when (selectedScreen) {
                            is DrawerPage.HomePage,
                            is DrawerPage.SearchPage,
                            is DrawerPage.DiscoverPage,
                            -> AnnotatedString(drawerPageName(selectedScreen))

                            else -> title
                        }
                    title?.let {
                        val updatedTitle =
                            if (destination is Destination.Item && destination.dataType == DataType.PERFORMER) {
                                // TODO hack to adjust font sizes
                                val newStyles =
                                    if (title.spanStyles.size == 2) {
                                        listOf(
                                            title.spanStyles[0].let {
                                                it.copy(item = it.item.copy(fontSize = titleStyle.fontSize))
                                            },
                                            title.spanStyles[1].let {
                                                it.copy(item = it.item.copy(fontSize = titleStyle.fontSize * .75f))
                                            },
                                        )
                                    } else if (title.spanStyles.size == 1) {
                                        listOf(
                                            title.spanStyles[0].let {
                                                it.copy(item = it.item.copy(fontSize = titleStyle.fontSize))
                                            },
                                        )
                                    } else {
                                        listOf()
                                    }

                                AnnotatedString(title.text, newStyles, title.paragraphStyles)
                            } else {
                                it
                            }
                        Text(
                            text = updatedTitle,
                            style = titleStyle,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = {
                        if (selectedScreen != DrawerPage.HomePage) {
                            navigationManager.goBack()
                        } else {
                            navigationManager.goToMain()
                        }
                    }) {
                        Icon(
                            imageVector =
                                if (selectedScreen != DrawerPage.HomePage) {
                                    Icons.AutoMirrored.Filled.ArrowBack
                                } else {
                                    Icons.Default.Home
                                },
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                },
                actions = {
                    if (onOpenSuggestions != null) {
                        IconButton(onClick = onOpenSuggestions) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Email,
                                    contentDescription = stringResource(R.string.suggestions),
                                    modifier = Modifier.size(24.dp),
                                )
                                if (unreadSuggestionCount > 0) {
                                    CountBadge(
                                        text = unreadSuggestionCount.toString(),
                                        highlighted = true,
                                        modifier = Modifier.align(Alignment.TopEnd),
                                    )
                                }
                            }
                        }
                    }
                    if (onRefresh != null) {
                        IconButton(onClick = onRefresh) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = stringResource(R.string.refresh),
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                    IconButton(onClick = {
                        navigationManager.navigate(
                            Destination.ManageServers(false),
                        )
                    }) {
                        Icon(
                            imageVector = Icons.Filled.AccountCircle,
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    IconButton(onClick = { expanded = true }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.List,
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    NavDropdownMenu(
                        expanded = expanded,
                        pages = pages,
                        onDismissRequest = { expanded = false },
                        onClick = {
                            expanded = false
                            onSelectScreen.invoke(it)
                        },
                        selectedScreen = selectedScreen,
                        modifier = Modifier,
                    )
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier =
                Modifier
                    .padding(innerPadding)
                    .background(androidx.compose.material3.MaterialTheme.colorScheme.background),
            verticalArrangement = Arrangement.spacedBy(16.dp),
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
                        .fillMaxSize(),
                onUpdateTitle = { title = it },
                refreshTrigger = refreshTrigger,
            )
        }
    }
}

@Composable
fun NavDropdownMenu(
    selectedScreen: DrawerPage?,
    expanded: Boolean,
    pages: List<DrawerPage>,
    onDismissRequest: () -> Unit,
    onClick: (DrawerPage) -> Unit,
    modifier: Modifier = Modifier,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier,
    ) {
        pages.forEach { page ->
            DropdownMenuItem(
                text = { Text(drawerPageName(page)) },
                leadingIcon = {
                    when (page) {
                        is DrawerPage.SettingPage -> {
                            Icon(
                                painter = painterResource(id = R.drawable.vector_settings),
                                contentDescription = null,
                            )
                        }

                        is DrawerPage.UtilitiesPage -> {
                            Icon(
                                imageVector = Icons.Default.Build,
                                contentDescription = null,
                            )
                        }

                        is DrawerPage.DiscoverPage -> {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = null,
                            )
                        }

                        is DrawerPage.BrowsePage -> {
                            Icon(
                                imageVector = Icons.Default.Menu,
                                contentDescription = null,
                            )
                        }

                        else -> {
                            val color =
                                if (selectedScreen == page) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    Color.Unspecified
                                }
                            Text(
                                text = stringResource(page.iconString),
                                fontFamily = FontAwesome,
                                fontSize = 24.sp,
                                color = color,
                            )
                        }
                    }
                },
                onClick = { onClick.invoke(page) },
            )
        }
    }
}

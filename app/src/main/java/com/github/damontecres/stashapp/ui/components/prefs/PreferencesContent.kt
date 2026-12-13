package com.github.damontecres.stashapp.ui.components.prefs

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.edit
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.preference.PreferenceManager
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Surface
import androidx.compose.ui.semantics.Role
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme

import androidx.compose.material3.Text
import androidx.compose.material3.surfaceColorAtElevation
import com.github.damontecres.stashapp.PreferenceScreenOption
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.RootActivity
import com.github.damontecres.stashapp.api.fragment.StashJob
import com.github.damontecres.stashapp.navigation.Destination
import com.github.damontecres.stashapp.navigation.NavigationManager
import com.github.damontecres.stashapp.proto.StashPreferences
import com.github.damontecres.stashapp.ui.ComposeUiConfig
import com.github.damontecres.stashapp.ui.Material3AppTheme
import com.github.damontecres.stashapp.ui.compat.Button
import com.github.damontecres.stashapp.ui.compat.FilterChipButton
import com.github.damontecres.stashapp.ui.compat.isTvDevice
import com.github.damontecres.stashapp.ui.components.BasicDialog
import com.github.damontecres.stashapp.ui.components.HomeLayoutPickerDialog
import com.github.damontecres.stashapp.ui.components.normalizeServerFrontPageRows
import com.github.damontecres.stashapp.ui.components.playback.ExternalPlayerSettingsDialog
import com.github.damontecres.stashapp.ui.components.screensaver.ChooseScreensaverFilterDialog
import com.github.damontecres.stashapp.ui.components.screensaver.ScreensaverFilterPresets
import com.github.damontecres.stashapp.ui.components.screensaver.ScreensaverPreviewDialog
import com.github.damontecres.stashapp.ui.components.screensaver.loadScreensaverSummary
import com.github.damontecres.stashapp.playback.ExternalPlayerPrefsStore
import com.github.damontecres.stashapp.ui.theme.LocalAppDesignTokens
import com.github.damontecres.stashapp.ui.tryRequestFocus
import com.github.damontecres.stashapp.ui.util.ifElse
import com.github.damontecres.stashapp.ui.util.playOnClickSound
import com.github.damontecres.stashapp.ui.util.playSoundOnFocus
import com.github.damontecres.stashapp.util.HomeLayoutCodec
import com.github.damontecres.stashapp.util.HomeLayoutStore
import com.github.damontecres.stashapp.util.Release
import com.github.damontecres.stashapp.util.StashCoroutineExceptionHandler
import com.github.damontecres.stashapp.util.StashServer
import com.github.damontecres.stashapp.util.UpdateChecker
import com.github.damontecres.stashapp.util.isNotNullOrBlank
import com.github.damontecres.stashapp.util.preferences
import com.github.damontecres.stashapp.util.updateInterfacePreferences
import com.mikepenz.markdown.m3.Markdown
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

val basicPreferences =
    listOf(
        PreferenceGroup(
            R.string.app_name_long,
            listOf(
                StashPreference.CurrentServer,
                StashPreference.ManageServers,
            ),
        ),
        PreferenceGroup(
            R.string.basic_interface,
            listOf(
                StashPreference.PinCode,
                StashPreference.ReadOnlyMode,
                StashPreference.CardSize,
                StashPreference.HomeCardSize,
                StashPreference.PlayVideoPreviews,
                StashPreference.SidebarTabs,
                StashPreference.MoreUiSettings,
            ),
        ),
        PreferenceGroup(
            R.string.playback,
            listOf(
                StashPreference.SkipForward,
                StashPreference.SkipBack,
                StashPreference.FinishedBehavior,
            ),
        ),
        PreferenceGroup(
            R.string.stashapp_config_categories_about,
            listOf(
                StashPreference.InstalledVersion,
                StashPreference.Changelog,
                StashPreference.Update,
            ),
        ),
        PreferenceGroup(
            R.string.advanced_settings,
            listOf(
                StashPreference.SendLogs,
                StashPreference.AdvancedSettings,
            ),
        ),
    )

val uiPreferences =
    listOf(
        PreferenceGroup(
            R.string.advanced_ui,
            listOf(
                StashPreference.AutoSubmitPin,
                StashPreference.RememberTab,
                StashPreference.VideoPreviewDelay,
                StashPreference.SlideshowDuration,
                StashPreference.SlideshowImageClipDelay,
                StashPreference.ScrollViewAll,
                StashPreference.ScrollTopOnBack,
                StashPreference.ShowGridFooter,
                StashPreference.ShowCardRating,
                StashPreference.ShowInteractiveHeatmaps,
                StashPreference.ShowContinueWatchingRow,
                StashPreference.HomeLayout,
                StashPreference.PageRemoteButtons,
                StashPreference.PlayCardAudio,
                StashPreference.PlaySceneDetailsPreview,
            ),
        ),
        PreferenceGroup(
            R.string.new_ui,
            listOf(
                StashPreference.UseNewUI,
                StashPreference.GridJumpButtons,
                StashPreference.ShowProgressSkipping,
                StashPreference.MovementSound,
                StashPreference.UpDownNextPrevious,
                StashPreference.CaptionsOnByDefault,
                StashPreference.ThemeStylePref,
                StashPreference.ChooseTheme,
            ),
        ),
        PreferenceGroup(
            R.string.show_hide_tabs,
            listOf(StashPreference.SidebarTabs) + StashPreference.TabPrefs,
        ),
    )

val advancedPreferences =
    listOf(
        PreferenceGroup(
            R.string.playback,
            listOf(
                StashPreference.SavePlayHistory,
                StashPreference.DPadSkipping,
                StashPreference.DPadSkipIndicator,
                StashPreference.MediaKeysSkipMarkers,
                StashPreference.MobileTouchGestures,
                StashPreference.ControllerTimeout,
                StashPreference.StartPlaybackMuted,
                StashPreference.PlaybackStreamChoice,
                StashPreference.TranscodeAboveResolution,
            ),
        ),
        PreferenceGroup(
            R.string.advanced_playback,
            listOf(
                StashPreference.PlaybackBackendPref,
                StashPreference.ExternalPlayer,
                StashPreference.PlaybackDebugInfo,
                StashPreference.PlaybackDebugLogging,
                StashPreference.PlaybackStreamingClient,
                StashPreference.DirectPlayVideo,
                StashPreference.DirectPlayAudio,
                StashPreference.DirectPlayFormat,
            ),
        ),
        PreferenceGroup(
            R.string.mpv_settings,
            listOf(
                StashPreference.MpvHardwareDecoding,
                StashPreference.MpvGpuNext,
            ),
        ),
        PreferenceGroup(
            R.string.screensaver,
            listOf(
                StashPreference.ScreensaverEnable,
                StashPreference.ScreensaverFilter,
                StashPreference.StartScreensaver,
            ),
        ),
        PreferenceGroup(
            R.string.effects_filters,
            listOf(
                StashPreference.VideoFilter,
                StashPreference.PersistVideoFilter,
            ),
        ),
        PreferenceGroup(
            R.string.stashapp_actions_search,
            listOf(
                StashPreference.SearchResults,
                StashPreference.SearchDelay,
            ),
        ),
        PreferenceGroup(
            R.string.stashapp_config_tasks_job_queue,
            listOf(
                StashPreference.TriggerScan,
                StashPreference.TriggerGenerate,
            ),
        ),
        PreferenceGroup(
            R.string.cache,
            listOf(
                StashPreference.NetworkCache,
                StashPreference.ImageDiskCache,
                StashPreference.CacheInvalidation,
                StashPreference.CacheLogging,
                StashPreference.CacheClear,
            ),
        ),
        PreferenceGroup(
            R.string.stashapp_config_categories_about,
            listOf(
                StashPreference.AutoCheckForUpdates,
                StashPreference.UpdateUrl,
                StashPreference.OssLicenseInfo,
            ),
        ),
        PreferenceGroup(
            R.string.advanced_settings,
            listOf(
                StashPreference.CrashReporting,
                StashPreference.LogErrorsToServer,
                StashPreference.ExperimentalFeatures,
                StashPreference.TrustCertificates,
                StashPreference.NetworkTimeout,
                StashPreference.ImageThreads,
                StashPreference.MigratePreferences,
            ),
        ),
    )

@Composable
fun PreferencesContent(
    server: StashServer,
    navigationManager: NavigationManager,
    uiConfig: ComposeUiConfig,
    preferenceScreenOption: PreferenceScreenOption,
    modifier: Modifier = Modifier,
    onUpdateTitle: ((AnnotatedString) -> Unit)? = null,
    viewModel: PreferencesViewModel = viewModel(),
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tokens = LocalAppDesignTokens.current
    var preferences by remember { mutableStateOf(uiConfig.preferences) }
    val sharedPrefs = remember { PreferenceManager.getDefaultSharedPreferences(context) }

    LaunchedEffect(Unit) {
        context.preferences.data.collect {
            preferences = it
        }
    }

    val movementSounds = preferences.interfacePreferences.playMovementSounds
    val installedVersion = remember { UpdateChecker.getInstalledVersion(context) }
    var updateVersion by remember { mutableStateOf<Release?>(null) }
    val updateAvailable =
        remember(updateVersion) { updateVersion?.version?.isGreaterThan(installedVersion) == true }

    if (preferences.updatePreferences.checkForUpdates) {
        LaunchedEffect(Unit) {
            updateVersion =
                UpdateChecker.getLatestRelease(context, preferences.updatePreferences.updateUrl)
        }
    }

    var selectedCategoryId by rememberSaveable(preferenceScreenOption) {
        mutableStateOf(initialSettingsCategoryFor(preferenceScreenOption))
    }
    val activeCategory =
        remember(selectedCategoryId) {
            settingsCategories.firstOrNull { it.id == selectedCategoryId } ?: settingsCategories.first()
        }
    val totalSettingsCount = remember { settingsCategories.sumOf { it.settingCount } }

    LaunchedEffect(server) {
        HomeLayoutStore.selectServer(server)
        viewModel.init(context, server)
    }
    LaunchedEffect(selectedCategoryId) {
        if (activeCategory.showsCacheUsage) {
            viewModel.updateCacheUsage(context)
        }
    }
    val screenTitle = stringResource(R.string.stashapp_settings)
    LaunchedEffect(screenTitle) {
        onUpdateTitle?.invoke(AnnotatedString(screenTitle))
    }

    val jobQueue by viewModel.runningJobs.observeAsState(listOf())
    val cacheUsage by viewModel.cacheUsage.observeAsState(CacheUsage(0, 0, 0, 0))

    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        visible = true
    }

    var showScreensaverFilterDialog by remember { mutableStateOf(false) }
    var showScreensaverPreview by remember { mutableStateOf(false) }
    var showExternalPlayerDialog by remember { mutableStateOf(false) }
    var showChangelogDialog by remember { mutableStateOf(false) }
    var showSidebarTabsDialog by remember { mutableStateOf(false) }
    var showHomeLayoutDialog by remember { mutableStateOf(false) }
    val homeLayoutState by HomeLayoutStore.state.collectAsState()
    val activeHomeLayoutId =
        HomeLayoutCodec.resolveActiveLayoutId(
            homeLayoutState,
            preferences.interfacePreferences.stashUiDefaultHomeOrDefault,
        )
    val activeHomeLayoutSummary =
        HomeLayoutStore.layoutDisplayName(
            layoutId = activeHomeLayoutId,
            serverLabel = stringResource(R.string.home_layout_server),
            stashUiLabel = stringResource(R.string.home_layout_stash_ui),
        )
    var externalPlayerSummary by remember(context) {
        mutableStateOf(ExternalPlayerPrefsStore.formatSummary(context))
    }
    var screensaverFilterSummary by remember(server) {
        mutableStateOf(ScreensaverFilterPresets.LABEL_RANDOM_IMAGES)
    }
    LaunchedEffect(server) {
        screensaverFilterSummary =
            withContext(Dispatchers.IO) {
                loadScreensaverSummary(context, server)
            }
    }

    val paneListState = rememberLazyListState()
    LaunchedEffect(selectedCategoryId) {
        paneListState.scrollToItem(0)
    }

    val railFocusRequesters =
        remember {
            SettingsCategoryId.entries.associateWith { FocusRequester() }
        }
    val paneFirstItemFocusRequester = remember { FocusRequester() }
    var paneHasFocus by remember { mutableStateOf(false) }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(180, easing = FastOutSlowInEasing)),
        exit = fadeOut(animationSpec = tween(160, easing = FastOutSlowInEasing)),
        modifier = modifier.fillMaxSize(),
    ) {
        if (isTvDevice) {
            LaunchedEffect(Unit) {
                railFocusRequesters[selectedCategoryId]?.tryRequestFocus()
            }
            BackHandler(enabled = paneHasFocus) {
                railFocusRequesters[selectedCategoryId]?.tryRequestFocus()
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp, vertical = 16.dp),
            ) {
                // Left Category Rail (~30%)
                val railShape = RoundedCornerShape(tokens.cardCornerRadius)
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier =
                        Modifier
                            .weight(0.30f)
                            .fillMaxHeight()
                            .clip(railShape)
                            .background(tokens.cardContainer, railShape)
                            .border(1.dp, tokens.subtleBorder, railShape)
                            .padding(14.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    ) {
                        Text(
                            text = screenTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        SettingsCountBadge(
                            text = stringResource(R.string.settings_total_items_count, totalSettingsCount),
                            highlighted = false,
                        )
                    }
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(tokens.subtleBorder),
                    )
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = PaddingValues(vertical = 2.dp),
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    ) {
                        itemsIndexed(
                            items = settingsCategories,
                            key = { _, cat -> cat.id.name },
                        ) { _, category ->
                            val isSelected = category.id == activeCategory.id
                            SettingsCategoryRailItem(
                                category = category,
                                selected = isSelected,
                                movementSounds = movementSounds,
                                context = context,
                                focusRequester = railFocusRequesters.getValue(category.id),
                                rightTargetFocus = paneFirstItemFocusRequester,
                                onFocused = {
                                    if (selectedCategoryId != category.id) {
                                        selectedCategoryId = category.id
                                    }
                                },
                                onActivate = {
                                    selectedCategoryId = category.id
                                    paneFirstItemFocusRequester.tryRequestFocus()
                                },
                            )
                        }
                    }
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(tokens.subtleBorder),
                    )
                    Button(
                        onClick = {
                            if (movementSounds) playOnClickSound(context)
                            navigationManager.navigate(Destination.Utilities)
                        },
                        modifier = Modifier.fillMaxWidth().playSoundOnFocus(movementSounds),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Build,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.utilities_and_scan),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                // Right Options Panel (~70%)
                val paneShape = RoundedCornerShape(tokens.cardCornerRadius)
                Column(
                    modifier =
                        Modifier
                            .weight(0.70f)
                            .fillMaxHeight()
                            .clip(paneShape)
                            .background(MaterialTheme.colorScheme.surfaceColorAtElevation(2.dp), paneShape)
                            .border(1.dp, tokens.subtleBorder, paneShape)
                            .onFocusChanged { paneHasFocus = it.hasFocus },
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 14.dp),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.weight(1f).padding(end = 12.dp),
                        ) {
                            Text(
                                text = stringResource(activeCategory.titleRes),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = stringResource(activeCategory.descriptionRes),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        SettingsCountBadge(
                            text = stringResource(R.string.settings_items_count, activeCategory.settingCount),
                            highlighted = true,
                        )
                    }
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(tokens.subtleBorder),
                    )

                    LazyColumn(
                        state = paneListState,
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    ) {
                        settingsOptionsItems(
                            category = activeCategory,
                            server = server,
                            navigationManager = navigationManager,
                            preferences = preferences,
                            sharedPrefs = sharedPrefs,
                            context = context,
                            scope = scope,
                            movementSounds = movementSounds,
                            installedVersion = installedVersion,
                            updateVersion = updateVersion,
                            updateAvailable = updateAvailable,
                            jobQueue = jobQueue,
                            cacheUsage = cacheUsage,
                            onPreferencesUpdated = { preferences = it },
                            onUpdateVersionFetched = { updateVersion = it },
                            onCacheClear = { viewModel.updateCacheUsage(context) },
                            onShowScreensaverFilter = { showScreensaverFilterDialog = true },
                            screensaverFilterSummary = screensaverFilterSummary,
                            onStartScreensaver = { showScreensaverPreview = true },
                            onShowExternalPlayer = { showExternalPlayerDialog = true },
                            externalPlayerSummary = externalPlayerSummary,
                            onShowChangelog = { showChangelogDialog = true },
                            onShowSidebarTabs = { showSidebarTabsDialog = true },
                            onShowHomeLayout = { showHomeLayoutDialog = true },
                            homeLayoutSummary = activeHomeLayoutSummary,
                            firstItemFocusRequester = paneFirstItemFocusRequester,
                            leftRailFocusRequester = railFocusRequesters.getValue(activeCategory.id),
                        )
                    }

                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(tokens.subtleBorder),
                    )
                    Text(
                        text = stringResource(R.string.settings_dpad_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                    )
                }
            }
        } else {
            // Non-TV / Touch Responsive Layout
            Column(
                modifier = Modifier.fillMaxSize(),
            ) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    itemsIndexed(
                        items = settingsCategories,
                        key = { _, cat -> cat.id.name },
                    ) { _, category ->
                        FilterChipButton(
                            label = "${stringResource(category.titleRes)} (${category.settingCount})",
                            selected = category.id == activeCategory.id,
                            onClick = { selectedCategoryId = category.id },
                        )
                    }
                    item(key = "mobile_utilities") {
                        FilterChipButton(
                            label = stringResource(R.string.utilities_and_scan),
                            selected = false,
                            onClick = { navigationManager.navigate(Destination.Utilities) },
                        )
                    }
                }
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(tokens.subtleBorder),
                )
                LazyColumn(
                    state = paneListState,
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                ) {
                    item(key = "mobile_cat_desc") {
                        Text(
                            text = stringResource(activeCategory.descriptionRes),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 4.dp),
                        )
                    }
                    settingsOptionsItems(
                        category = activeCategory,
                        server = server,
                        navigationManager = navigationManager,
                        preferences = preferences,
                        sharedPrefs = sharedPrefs,
                        context = context,
                        scope = scope,
                        movementSounds = movementSounds,
                        installedVersion = installedVersion,
                        updateVersion = updateVersion,
                        updateAvailable = updateAvailable,
                        jobQueue = jobQueue,
                        cacheUsage = cacheUsage,
                        onPreferencesUpdated = { preferences = it },
                        onUpdateVersionFetched = { updateVersion = it },
                        onCacheClear = { viewModel.updateCacheUsage(context) },
                        onShowScreensaverFilter = { showScreensaverFilterDialog = true },
                        screensaverFilterSummary = screensaverFilterSummary,
                        onStartScreensaver = { showScreensaverPreview = true },
                        onShowExternalPlayer = { showExternalPlayerDialog = true },
                        externalPlayerSummary = externalPlayerSummary,
                        onShowChangelog = { showChangelogDialog = true },
                        onShowSidebarTabs = { showSidebarTabsDialog = true },
                        onShowHomeLayout = { showHomeLayoutDialog = true },
                        homeLayoutSummary = activeHomeLayoutSummary,
                        firstItemFocusRequester = null,
                        leftRailFocusRequester = null,
                    )
                }
            }
        }

        if (showScreensaverFilterDialog) {
            ChooseScreensaverFilterDialog(
                uiConfig = uiConfig,
                onDismissRequest = { showScreensaverFilterDialog = false },
                onFilterChanged = { screensaverFilterSummary = it },
                onStartScreensaver = {
                    showScreensaverFilterDialog = false
                    showScreensaverPreview = true
                },
            )
        }
        if (showScreensaverPreview) {
            ScreensaverPreviewDialog(
                server = server,
                slideIntervalMs = preferences.interfacePreferences.slideShowIntervalMs,
                activeLabel = screensaverFilterSummary,
                onDismissRequest = { showScreensaverPreview = false },
            )
        }
        if (showExternalPlayerDialog) {
            ExternalPlayerSettingsDialog(
                onDismissRequest = { showExternalPlayerDialog = false },
                onSaved = { externalPlayerSummary = it },
            )
        }
        if (showChangelogDialog) {
            ChangelogDialog(
                onDismissRequest = { showChangelogDialog = false },
            )
        }
        if (showSidebarTabsDialog) {
            SidebarTabsDialog(
                savedKeys = preferences.interfacePreferences.sidebarTabsList,
                customized = preferences.interfacePreferences.sidebarTabsCustomized,
                onSave = { newKeys ->
                    scope.launch(StashCoroutineExceptionHandler()) {
                        preferences =
                            context.preferences.updateData { prefs ->
                                prefs.updateInterfacePreferences {
                                    clearSidebarTabs()
                                    addAllSidebarTabs(newKeys)
                                    sidebarTabsCustomized = true
                                }
                            }
                        showSidebarTabsDialog = false
                    }
                },
                onDismissRequest = { showSidebarTabsDialog = false },
            )
        }
        HomeLayoutPickerDialog(
            show = showHomeLayoutDialog,
            server = server,
            legacyStashUiDefaultHome = preferences.interfacePreferences.stashUiDefaultHomeOrDefault,
            serverFrontPageRows = normalizeServerFrontPageRows(server.serverPreferences.uiConfiguration),
            onDismissRequest = { showHomeLayoutDialog = false },
            canWriteServer = uiConfig.readOnlyModeDisabled,
            onOpenCustomise = {
                showHomeLayoutDialog = false
                navigationManager.navigate(Destination.CustomiseHome)
            },
        )
    }
}

@Composable
private fun SettingsCountBadge(
    text: String,
    highlighted: Boolean,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalAppDesignTokens.current
    val bg =
        if (highlighted) {
            tokens.accentMuted
        } else {
            MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp)
        }
    val fg =
        if (highlighted) {
            MaterialTheme.colorScheme.onSurface
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        }
    val borderColor =
        if (highlighted) {
            tokens.accent.copy(alpha = 0.55f)
        } else {
            tokens.subtleBorder
        }
    Box(
        modifier =
            modifier
                .clip(RoundedCornerShape(999.dp))
                .background(bg)
                .border(1.dp, borderColor, RoundedCornerShape(999.dp))
                .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.SemiBold,
            color = fg,
        )
    }
}

@Composable
private fun SettingsCategoryRailItem(
    category: SettingsCategorySpec,
    selected: Boolean,
    movementSounds: Boolean,
    context: Context,
    focusRequester: FocusRequester,
    rightTargetFocus: FocusRequester,
    onFocused: () -> Unit,
    onActivate: () -> Unit,
) {
    val tokens = LocalAppDesignTokens.current
    val itemShape = RoundedCornerShape(tokens.buttonCornerRadius)
    var isFocused by remember { mutableStateOf(false) }
    val containerColor =
        when {
            isFocused -> MaterialTheme.colorScheme.surfaceColorAtElevation(4.dp)
            selected -> tokens.accentMuted
            else -> Color.Transparent
        }
    val contentColor =
        if (isFocused || selected) {
            MaterialTheme.colorScheme.onSurface
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        }
    val borderStroke =
        when {
            isFocused -> BorderStroke(tokens.focusBorderWidth, tokens.focusBorder)
            selected -> BorderStroke(1.dp, tokens.accent.copy(alpha = 0.45f))
            else -> BorderStroke(1.dp, Color.Transparent)
        }
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Surface(
            shape = itemShape,
            color = containerColor,
            contentColor = contentColor,
            border = borderStroke,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
                    .focusProperties { right = rightTargetFocus }
                    .onFocusChanged {
                        isFocused = it.isFocused
                        if (it.isFocused) {
                            if (movementSounds) playOnClickSound(context)
                            onFocused()
                        }
                    }.selectable(
                        selected = selected,
                        onClick = onActivate,
                        role = Role.Tab,
                    ).onPreviewKeyEvent { event ->
                        if (event.type == KeyEventType.KeyDown && event.key == Key.DirectionRight) {
                            rightTargetFocus.tryRequestFocus()
                            true
                        } else {
                            false
                        }
                    },
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Box(
                    modifier =
                        Modifier
                            .width(3.dp)
                            .height(20.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (selected) tokens.accent else Color.Transparent),
                )
                Text(
                    text = stringResource(category.titleRes),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = category.settingCount.toString(),
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Suppress("UNCHECKED_CAST")
private fun LazyListScope.settingsOptionsItems(
    category: SettingsCategorySpec,
    server: StashServer,
    navigationManager: NavigationManager,
    preferences: StashPreferences,
    sharedPrefs: SharedPreferences,
    context: Context,
    scope: CoroutineScope,
    movementSounds: Boolean,
    installedVersion: com.github.damontecres.stashapp.util.Version,
    updateVersion: Release?,
    updateAvailable: Boolean,
    jobQueue: List<StashJob>,
    cacheUsage: CacheUsage,
    onPreferencesUpdated: (StashPreferences) -> Unit,
    onUpdateVersionFetched: (Release?) -> Unit,
    onCacheClear: () -> Unit,
    onShowScreensaverFilter: () -> Unit,
    screensaverFilterSummary: String,
    onStartScreensaver: () -> Unit,
    onShowExternalPlayer: () -> Unit,
    externalPlayerSummary: String,
    onShowChangelog: () -> Unit,
    onShowSidebarTabs: () -> Unit,
    onShowHomeLayout: () -> Unit,
    homeLayoutSummary: String,
    firstItemFocusRequester: FocusRequester?,
    leftRailFocusRequester: FocusRequester?,
) {
    val showUpdateBanner =
        updateAvailable &&
            (category.id == SettingsCategoryId.SERVER || category.id == SettingsCategoryId.ABOUT)

    if (showUpdateBanner) {
        item(key = "update_available_banner") {
            ClickPreference(
                title = stringResource(R.string.install_update),
                onClick = {
                    if (movementSounds) playOnClickSound(context)
                    updateVersion?.let {
                        navigationManager.navigate(Destination.UpdateApp(it))
                    }
                },
                summary = updateVersion?.version?.toString(),
                modifier =
                    Modifier
                        .ifElse(firstItemFocusRequester != null, Modifier.focusRequester(firstItemFocusRequester!!))
                        .ifElse(leftRailFocusRequester != null, Modifier.focusProperties { left = leftRailFocusRequester!! })
                        .playSoundOnFocus(movementSounds),
            )
        }
    }

    category.groups.forEachIndexed { groupIndex, group ->
        item(key = "hdr:${category.id.name}:$groupIndex:${group.title}") {
            Text(
                text = stringResource(group.title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = LocalAppDesignTokens.current.accent,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(
                            top = if (groupIndex == 0 && !showUpdateBanner) 2.dp else 12.dp,
                            bottom = 2.dp,
                            start = 4.dp,
                        ),
            )
        }

        group.preferences.forEachIndexed { prefIndex, rawPref ->
            val pref = rawPref as StashPreference<Any>
            val isFirstFocusable = !showUpdateBanner && groupIndex == 0 && prefIndex == 0
            val allowLeftToRail = leftRailFocusRequester != null && pref !is StashSliderPreference
            val itemModifier =
                Modifier
                    .ifElse(
                        isFirstFocusable && firstItemFocusRequester != null,
                        Modifier.focusRequester(firstItemFocusRequester!!),
                    ).ifElse(
                        allowLeftToRail,
                        Modifier.focusProperties { left = leftRailFocusRequester!! },
                    )

            item(key = "pref:${category.id.name}:$groupIndex:$prefIndex:${pref.title}") {
                val interactionSource = remember { MutableInteractionSource() }
                val focused by interactionSource.collectIsFocusedAsState()
                LaunchedEffect(focused) {
                    if (focused && movementSounds) {
                        playOnClickSound(context)
                    }
                }

                when (pref) {
                    StashPreference.InstalledVersion -> {
                        var clickCount by remember { mutableIntStateOf(0) }
                        ClickPreference(
                            title = stringResource(R.string.stashapp_package_manager_installed_version),
                            onClick = {
                                if (movementSounds) playOnClickSound(context)
                                if (clickCount++ >= 2) {
                                    clickCount = 0
                                    navigationManager.navigate(Destination.Debug)
                                }
                            },
                            summary = installedVersion.toString(),
                            interactionSource = interactionSource,
                            modifier = itemModifier,
                        )
                    }

                    StashPreference.SidebarTabs -> {
                        ClickPreference(
                            title = stringResource(R.string.sidebar_tabs),
                            summary = stringResource(R.string.sidebar_tabs_summary),
                            onClick = {
                                if (movementSounds) playOnClickSound(context)
                                onShowSidebarTabs()
                            },
                            interactionSource = interactionSource,
                            modifier = itemModifier,
                        )
                    }

                    StashPreference.HomeLayout -> {
                        ClickPreference(
                            title = stringResource(R.string.home_layout_title),
                            summary = homeLayoutSummary,
                            onClick = {
                                if (movementSounds) playOnClickSound(context)
                                onShowHomeLayout()
                            },
                            interactionSource = interactionSource,
                            modifier = itemModifier,
                        )
                    }

                    StashPreference.Changelog -> {
                        ClickPreference(
                            title = stringResource(R.string.changelog),
                            summary = stringResource(R.string.changelog_summary),
                            onClick = {
                                if (movementSounds) playOnClickSound(context)
                                onShowChangelog()
                            },
                            interactionSource = interactionSource,
                            modifier = itemModifier,
                        )
                    }

                    StashPreference.Update -> {
                        ClickPreference(
                            title =
                                if (updateVersion != null && updateAvailable) {
                                    stringResource(R.string.install_update)
                                } else if (!preferences.updatePreferences.checkForUpdates && updateVersion == null) {
                                    stringResource(R.string.stashapp_package_manager_check_for_updates)
                                } else {
                                    stringResource(R.string.no_update_available)
                                },
                            onClick = {
                                if (movementSounds) playOnClickSound(context)
                                if (updateVersion != null && updateAvailable) {
                                    updateVersion.let {
                                        navigationManager.navigate(Destination.UpdateApp(it))
                                    }
                                } else {
                                    scope.launch(StashCoroutineExceptionHandler(autoToast = true)) {
                                        onUpdateVersionFetched(
                                            UpdateChecker.getLatestRelease(
                                                context,
                                                preferences.updatePreferences.updateUrl,
                                            ),
                                        )
                                    }
                                }
                            },
                            onLongClick = {
                                if (movementSounds) playOnClickSound(context)
                                updateVersion?.let {
                                    navigationManager.navigate(Destination.UpdateApp(it))
                                }
                            },
                            summary = if (updateAvailable) updateVersion?.version?.toString() else null,
                            interactionSource = interactionSource,
                            modifier = itemModifier,
                        )
                    }

                    StashPreference.ScreensaverFilter -> {
                        ClickPreference(
                            title = stringResource(pref.title),
                            summary = screensaverFilterSummary,
                            onClick = onShowScreensaverFilter,
                            interactionSource = interactionSource,
                            modifier = itemModifier,
                        )
                    }

                    StashPreference.StartScreensaver -> {
                        ClickPreference(
                            title = stringResource(pref.title),
                            summary = "$screensaverFilterSummary · ${stringResource(R.string.screensaver_start_summary)}",
                            onClick = {
                                if (movementSounds) playOnClickSound(context)
                                onStartScreensaver()
                            },
                            interactionSource = interactionSource,
                            modifier = itemModifier,
                        )
                    }

                    StashPreference.ExternalPlayer -> {
                        ClickPreference(
                            title = stringResource(pref.title),
                            summary = externalPlayerSummary,
                            onClick = {
                                if (movementSounds) playOnClickSound(context)
                                onShowExternalPlayer()
                            },
                            interactionSource = interactionSource,
                            modifier = itemModifier,
                        )
                    }

                    StashPreference.MusicEventsMode -> {
                        // Stored in this server's preferences, not the global preferences proto
                        var musicEventsMode by remember(server) {
                            mutableStateOf(server.serverPreferences.musicEventsMode)
                        }
                        SwitchPreference(
                            title = stringResource(pref.title),
                            value = musicEventsMode,
                            summary = pref.summary(context, musicEventsMode),
                            onClick = {
                                if (movementSounds) playOnClickSound(context)
                                musicEventsMode = !musicEventsMode
                                server.serverPreferences.setMusicEventsMode(musicEventsMode)
                            },
                            interactionSource = interactionSource,
                            modifier = itemModifier,
                        )
                    }

                    StashPreference.BandTag -> {
                        // Stored in this server's preferences, not the global preferences proto
                        var bandTagName by remember(server) {
                            mutableStateOf(server.serverPreferences.bandTagName)
                        }
                        ComposablePreference(
                            server = server,
                            navigationManager = navigationManager,
                            preference = pref,
                            value = bandTagName,
                            onValueChange = { newValue ->
                                bandTagName = newValue.toString().trim()
                                server.serverPreferences.setBandTagName(bandTagName)
                            },
                            cacheUsage = cacheUsage,
                            onCacheClear = onCacheClear,
                            interactionSource = interactionSource,
                            modifier = itemModifier,
                        )
                    }

                    else -> {
                        val value = pref.getter.invoke(preferences)
                        ComposablePreference(
                            server = server,
                            navigationManager = navigationManager,
                            preference = pref,
                            value = value,
                            onValueChange = { newValue ->
                                val validation = pref.validate(newValue)
                                when (validation) {
                                    is PreferenceValidation.Invalid -> {
                                        Toast
                                            .makeText(
                                                context,
                                                validation.message,
                                                Toast.LENGTH_SHORT,
                                            ).show()
                                    }

                                    PreferenceValidation.Valid -> {
                                        scope.launch(StashCoroutineExceptionHandler()) {
                                            val updatedPrefs =
                                                context.preferences.updateData { prefs ->
                                                    pref.setter(prefs, newValue)
                                                }
                                            onPreferencesUpdated(updatedPrefs)
                                            sharedPrefs.edit {
                                                pref.prefSetter(context, this, newValue)
                                                if (pref == StashPreference.ReadOnlyMode) {
                                                    putBoolean(
                                                        context.getString(R.string.pref_key_read_only_mode),
                                                        newValue.toString().isNotNullOrBlank(),
                                                    )
                                                }
                                            }
                                            if (pref == StashPreference.UseNewUI && newValue is Boolean && !newValue) {
                                                context.startActivity(
                                                    Intent(
                                                        context,
                                                        RootActivity::class.java,
                                                    ).setFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
                                                )
                                            }
                                        }
                                    }
                                }
                            },
                            onCacheClear = onCacheClear,
                            cacheUsage = cacheUsage,
                            interactionSource = interactionSource,
                            modifier = itemModifier,
                        )
                    }
                }
            }
        }

        if (category.showsJobQueue && group.title == R.string.stashapp_config_tasks_job_queue) {
            if (jobQueue.isEmpty()) {
                item(key = "job_queue_empty") {
                    Text(
                        text = stringResource(R.string.stashapp_config_tasks_empty_queue),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
                    )
                }
            } else {
                item(key = "job_queue_items") {
                    Spacer(Modifier.height(6.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        jobQueue.forEach { job ->
                            JobDisplay(job, Modifier.padding(horizontal = 8.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChangelogDialog(onDismissRequest: () -> Unit) {
    val context = LocalContext.current
    val tokens = LocalAppDesignTokens.current
    val changelogText =
        remember {
            runCatching {
                context.assets
                    .open("CHANGELOG.md")
                    .bufferedReader()
                    .use { it.readText() }
            }.getOrDefault("No changelog available.")
        }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val scrollInteractionSource = remember { MutableInteractionSource() }
    val scrollFocused by scrollInteractionSource.collectIsFocusedAsState()
    val scrollFocusRequester = remember { FocusRequester() }
    val closeFocusRequester = remember { FocusRequester() }
    val scrollSurface =
        if (scrollFocused) {
            MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp)
        } else {
            MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp)
        }
    val scrollShape = RoundedCornerShape(12.dp)

    LaunchedEffect(Unit) {
        scrollFocusRequester.tryRequestFocus()
    }

    BasicDialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        elevation = 8.dp,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier =
                Modifier
                    .fillMaxWidth(0.75f)
                    .fillMaxHeight(0.8f)
                    .padding(20.dp),
        ) {
            Text(
                text = stringResource(R.string.changelog),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(scrollSurface, shape = scrollShape)
                        .border(
                            width = if (scrollFocused) tokens.focusBorderWidth else 1.dp,
                            color = if (scrollFocused) tokens.focusBorder else tokens.subtleBorder,
                            shape = scrollShape,
                        ).onPreviewKeyEvent {
                            if (it.type != KeyEventType.KeyDown) {
                                return@onPreviewKeyEvent false
                            }
                            when (it.key) {
                                Key.DirectionDown -> {
                                    if (listState.canScrollForward) {
                                        scope.launch(StashCoroutineExceptionHandler()) {
                                            listState.scrollBy(120f)
                                        }
                                    } else {
                                        closeFocusRequester.tryRequestFocus()
                                    }
                                    true
                                }

                                Key.DirectionUp -> {
                                    if (listState.canScrollBackward) {
                                        scope.launch(StashCoroutineExceptionHandler()) {
                                            listState.scrollBy(-120f)
                                        }
                                    }
                                    true
                                }

                                Key.DirectionLeft, Key.DirectionRight -> {
                                    closeFocusRequester.tryRequestFocus()
                                    true
                                }

                                else -> false
                            }
                        }.focusRequester(scrollFocusRequester)
                        .focusProperties {
                            down = closeFocusRequester
                            left = closeFocusRequester
                            right = closeFocusRequester
                        }.focusable(interactionSource = scrollInteractionSource),
            ) {
                item {
                    Material3AppTheme {
                        Markdown(changelogText)
                    }
                }
            }
            Button(
                onClick = onDismissRequest,
                modifier =
                    Modifier
                        .focusRequester(closeFocusRequester)
                        .focusProperties { up = scrollFocusRequester },
            ) {
                Text(text = stringResource(R.string.close))
            }
        }
    }
}

fun getPinPreferenceKey(pref: StashPreference<*>) =
    when (pref) {
        StashPreference.PinCode -> R.string.pref_key_pin_code
        StashPreference.ReadOnlyMode -> R.string.pref_key_read_only_mode_pin
        else -> throw IllegalStateException("Unknown preference type: $pref")
    }

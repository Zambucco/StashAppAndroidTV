package com.github.damontecres.stashapp.ui.components.prefs

import androidx.annotation.StringRes
import com.github.damontecres.stashapp.PreferenceScreenOption
import com.github.damontecres.stashapp.R

enum class SettingsCategoryId {
    SERVER,
    APPEARANCE,
    NAVIGATION,
    PLAYBACK,
    STREAMING,
    SLIDESHOW,
    STORAGE,
    ABOUT,
}

data class SettingsCategorySpec(
    val id: SettingsCategoryId,
    @param:StringRes val titleRes: Int,
    @param:StringRes val descriptionRes: Int,
    val groups: List<PreferenceGroup>,
    val showsJobQueue: Boolean = false,
    val showsCacheUsage: Boolean = false,
) {
    val settingCount: Int
        get() = groups.sumOf { it.preferences.size }
}

val settingsCategories: List<SettingsCategorySpec> =
    listOf(
        SettingsCategorySpec(
            id = SettingsCategoryId.SERVER,
            titleRes = R.string.settings_cat_server,
            descriptionRes = R.string.settings_cat_server_desc,
            showsJobQueue = true,
            groups =
                listOf(
                    PreferenceGroup(
                        R.string.app_name_long,
                        listOf(
                            StashPreference.CurrentServer,
                            StashPreference.ManageServers,
                            StashPreference.TrustCertificates,
                            StashPreference.NetworkTimeout,
                        ),
                    ),
                    PreferenceGroup(
                        R.string.settings_sub_library_mode,
                        listOf(
                            StashPreference.MusicEventsMode,
                            StashPreference.BandTag,
                        ),
                    ),
                    PreferenceGroup(
                        R.string.settings_sub_pin_access,
                        listOf(
                            StashPreference.PinCode,
                            StashPreference.AutoSubmitPin,
                            StashPreference.ReadOnlyMode,
                        ),
                    ),
                    PreferenceGroup(
                        R.string.stashapp_config_tasks_job_queue,
                        listOf(
                            StashPreference.TriggerScan,
                            StashPreference.TriggerGenerate,
                        ),
                    ),
                ),
        ),
        SettingsCategorySpec(
            id = SettingsCategoryId.APPEARANCE,
            titleRes = R.string.settings_cat_appearance,
            descriptionRes = R.string.settings_cat_appearance_desc,
            groups =
                listOf(
                    PreferenceGroup(
                        R.string.settings_sub_theme_audio,
                        listOf(
                            StashPreference.ChooseTheme,
                            StashPreference.ThemeStylePref,
                            StashPreference.MovementSound,
                        ),
                    ),
                    PreferenceGroup(
                        R.string.settings_sub_cards_previews,
                        listOf(
                            StashPreference.CardSize,
                            StashPreference.HomeCardSize,
                            StashPreference.ShowContinueWatchingRow,
                            StashPreference.HomeLayout,
                            StashPreference.ShowCardRating,
                            StashPreference.ShowInteractiveHeatmaps,
                            StashPreference.PlayVideoPreviews,
                            StashPreference.VideoPreviewDelay,
                            StashPreference.PlayCardAudio,
                            StashPreference.PlaySceneDetailsPreview,
                        ),
                    ),
                    PreferenceGroup(
                        R.string.settings_sub_legacy_fallback,
                        listOf(
                            StashPreference.UseNewUI,
                        ),
                    ),
                ),
        ),
        SettingsCategorySpec(
            id = SettingsCategoryId.NAVIGATION,
            titleRes = R.string.settings_cat_navigation,
            descriptionRes = R.string.settings_cat_navigation_desc,
            groups =
                listOf(
                    PreferenceGroup(
                        R.string.settings_sub_tabs,
                        listOf(
                            StashPreference.SidebarTabs,
                            StashPreference.RememberTab,
                        ) + StashPreference.TabPrefs,
                    ),
                    PreferenceGroup(
                        R.string.settings_sub_grid_remote,
                        listOf(
                            StashPreference.GridJumpButtons,
                            StashPreference.ShowGridFooter,
                            StashPreference.ScrollViewAll,
                            StashPreference.ScrollTopOnBack,
                            StashPreference.PageRemoteButtons,
                        ),
                    ),
                    PreferenceGroup(
                        R.string.stashapp_actions_search,
                        listOf(
                            StashPreference.SearchResults,
                            StashPreference.SearchDelay,
                        ),
                    ),
                ),
        ),
        SettingsCategorySpec(
            id = SettingsCategoryId.PLAYBACK,
            titleRes = R.string.settings_cat_playback,
            descriptionRes = R.string.settings_cat_playback_desc,
            groups =
                listOf(
                    PreferenceGroup(
                        R.string.settings_sub_skipping_remote,
                        listOf(
                            StashPreference.SkipForward,
                            StashPreference.SkipBack,
                            StashPreference.DPadSkipping,
                            StashPreference.DPadSkipIndicator,
                            StashPreference.ShowProgressSkipping,
                            StashPreference.UpDownNextPrevious,
                            StashPreference.MediaKeysSkipMarkers,
                            StashPreference.ControllerTimeout,
                            StashPreference.MobileTouchGestures,
                        ),
                    ),
                    PreferenceGroup(
                        R.string.settings_sub_session_audio,
                        listOf(
                            StashPreference.FinishedBehavior,
                            StashPreference.SavePlayHistory,
                            StashPreference.StartPlaybackMuted,
                            StashPreference.CaptionsOnByDefault,
                        ),
                    ),
                    PreferenceGroup(
                        R.string.effects_filters,
                        listOf(
                            StashPreference.VideoFilter,
                            StashPreference.PersistVideoFilter,
                        ),
                    ),
                ),
        ),
        SettingsCategorySpec(
            id = SettingsCategoryId.STREAMING,
            titleRes = R.string.settings_cat_streaming,
            descriptionRes = R.string.settings_cat_streaming_desc,
            groups =
                listOf(
                    PreferenceGroup(
                        R.string.settings_sub_engine_routing,
                        listOf(
                            StashPreference.PlaybackBackendPref,
                            StashPreference.ExternalPlayer,
                            StashPreference.PlaybackStreamChoice,
                            StashPreference.TranscodeAboveResolution,
                            StashPreference.PlaybackStreamingClient,
                        ),
                    ),
                    PreferenceGroup(
                        R.string.settings_sub_direct_play,
                        listOf(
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
                        R.string.settings_sub_playback_diagnostics,
                        listOf(
                            StashPreference.PlaybackDebugInfo,
                            StashPreference.PlaybackDebugLogging,
                        ),
                    ),
                ),
        ),
        SettingsCategorySpec(
            id = SettingsCategoryId.SLIDESHOW,
            titleRes = R.string.settings_cat_slideshow,
            descriptionRes = R.string.settings_cat_slideshow_desc,
            groups =
                listOf(
                    PreferenceGroup(
                        R.string.settings_sub_slideshow,
                        listOf(
                            StashPreference.SlideshowDuration,
                            StashPreference.SlideshowImageClipDelay,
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
                ),
        ),
        SettingsCategorySpec(
            id = SettingsCategoryId.STORAGE,
            titleRes = R.string.settings_cat_storage,
            descriptionRes = R.string.settings_cat_storage_desc,
            showsCacheUsage = true,
            groups =
                listOf(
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
                        R.string.settings_sub_performance,
                        listOf(
                            StashPreference.ImageThreads,
                        ),
                    ),
                ),
        ),
        SettingsCategorySpec(
            id = SettingsCategoryId.ABOUT,
            titleRes = R.string.settings_cat_about,
            descriptionRes = R.string.settings_cat_about_desc,
            groups =
                listOf(
                    PreferenceGroup(
                        R.string.settings_sub_updates_version,
                        listOf(
                            StashPreference.InstalledVersion,
                            StashPreference.Update,
                            StashPreference.Changelog,
                            StashPreference.AutoCheckForUpdates,
                            StashPreference.UpdateUrl,
                        ),
                    ),
                    PreferenceGroup(
                        R.string.settings_sub_diagnostics_legal,
                        listOf(
                            StashPreference.SendLogs,
                            StashPreference.CrashReporting,
                            StashPreference.LogErrorsToServer,
                            StashPreference.ExperimentalFeatures,
                            StashPreference.MigratePreferences,
                            StashPreference.OssLicenseInfo,
                        ),
                    ),
                ),
        ),
    )

fun initialSettingsCategoryFor(option: PreferenceScreenOption): SettingsCategoryId =
    when (option) {
        PreferenceScreenOption.BASIC -> SettingsCategoryId.SERVER
        PreferenceScreenOption.USER_INTERFACE -> SettingsCategoryId.APPEARANCE
        PreferenceScreenOption.ADVANCED -> SettingsCategoryId.STREAMING
    }

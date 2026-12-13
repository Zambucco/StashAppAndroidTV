package com.github.damontecres.stashapp.ui

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.res.stringResource
import com.github.damontecres.stashapp.data.DataType
import com.github.damontecres.stashapp.ui.nav.DrawerPage

/**
 * Whether the current server is presented as a music & events library (see
 * [com.github.damontecres.stashapp.util.ServerPreferences.musicEventsMode]).
 *
 * This is provided once, near the root of the compose UI, so that labels can be resolved in one place instead of
 * threading the flag through every composable. Defaults to `false` so previews and tests are unaffected.
 */
val LocalMusicEventsMode = compositionLocalOf { false }

/**
 * The singular name of [dataType], honoring [LocalMusicEventsMode]
 */
@Composable
fun dataTypeName(dataType: DataType): String = stringResource(dataType.nameRes(LocalMusicEventsMode.current))

/**
 * The plural name of [dataType], honoring [LocalMusicEventsMode]
 */
@Composable
fun dataTypePluralName(dataType: DataType): String =
    stringResource(dataType.pluralNameRes(LocalMusicEventsMode.current))

/**
 * The singular name of [dataType] for a non-composable [context]
 */
fun dataTypeName(
    dataType: DataType,
    context: Context,
    musicEventsMode: Boolean,
): String = context.getString(dataType.nameRes(musicEventsMode))

/**
 * The plural name of [dataType] for a non-composable [context]
 */
fun dataTypePluralName(
    dataType: DataType,
    context: Context,
    musicEventsMode: Boolean,
): String = context.getString(dataType.pluralNameRes(musicEventsMode))

/**
 * The string for [defaultRes], or [musicEventsRes] when [LocalMusicEventsMode] is on
 */
@Composable
fun musicAwareString(
    @StringRes defaultRes: Int,
    @StringRes musicEventsRes: Int,
): String = stringResource(if (LocalMusicEventsMode.current) musicEventsRes else defaultRes)

/**
 * The display name of [page], honoring [LocalMusicEventsMode]
 */
@Composable
fun drawerPageName(page: DrawerPage): String = stringResource(page.displayName(LocalMusicEventsMode.current))

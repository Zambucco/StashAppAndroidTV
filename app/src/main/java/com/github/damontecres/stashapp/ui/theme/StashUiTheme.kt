package com.github.damontecres.stashapp.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import com.github.damontecres.stashapp.ui.AppColorScheme
import com.github.damontecres.stashapp.ui.ColorSchemeSet

object StashUiColors {
    val Bg = Color(0xFF230F1F)
    val Bg2 = Color(0xFF34172E)
    val Bg3 = Color(0xFF4A2342)
    val Base = Color(0xFF1A0A17)
    val Line = Color(0xFF45203D)
    val Paper = Color(0xFFFBEFF4)
    val Text2 = Color(0xFFDEC6D6)
    val Faint = Color(0xFFA9839E)
    val Pink = Color(0xFFFF3E8A)
    val Pink2 = Color(0xFFFF6EA8)
    val PinkDeep = Color(0xFF7A1D4A)
    val Shine = Color(0xFF8FE3FF)
    val Violet = Color(0xFFB48CFF)
    val Ok = Color(0xFF5EE39A)
    val OkBg = Color(0xCC1B5E3A)
    val Danger = Color(0xFFFF5A5A)
}

const val STASH_UI_THEME_NAME = "stashui"
const val STASH_UI_MIDNIGHT_THEME_NAME = "stashui-midnight"
const val STASH_UI_OLED_THEME_NAME = "stashui-oled"
const val STASH_UI_FOREST_THEME_NAME = "stashui-forest"
const val STASH_UI_EMBER_THEME_NAME = "stashui-ember"
const val STASH_UI_OCEAN_THEME_NAME = "stashui-ocean"
const val STASH_UI_VIOLET_THEME_NAME = "stashui-violet"
const val STASH_UI_CLASSIC_THEME_NAME = "stashui-classic"
const val APPLE_TV_THEME_NAME = "appletv"
const val PLEX_THEME_NAME = "plex"
const val NETFLIX_THEME_NAME = "netflix"
const val PRIME_VIDEO_THEME_NAME = "prime"
const val DISNEY_PLUS_THEME_NAME = "disney"
const val YOUTUBE_THEME_NAME = "youtube"
const val JELLYFIN_THEME_NAME = "jellyfin"
const val GIGVAULT_STAGE_THEME_NAME = "gigvault-stage"
const val CLASSIC_THEME_NAME = "classic"

fun isDefaultThemeName(themeName: String?): Boolean =
    themeName.isNullOrBlank() ||
        themeName.equals("default", ignoreCase = true)

fun isStashUiThemeName(themeName: String?): Boolean =
    themeName.equals(STASH_UI_THEME_NAME, ignoreCase = true)

val stashUiDarkScheme =
    darkColorScheme(
        primary = StashUiColors.Pink,
        onPrimary = StashUiColors.Base,
        primaryContainer = StashUiColors.PinkDeep,
        onPrimaryContainer = StashUiColors.Paper,
        inversePrimary = StashUiColors.Pink2,
        secondary = StashUiColors.Pink2,
        onSecondary = StashUiColors.Base,
        secondaryContainer = StashUiColors.Bg2,
        onSecondaryContainer = StashUiColors.Paper,
        tertiary = StashUiColors.Violet,
        onTertiary = StashUiColors.Base,
        tertiaryContainer = StashUiColors.Bg3,
        onTertiaryContainer = StashUiColors.Paper,
        background = StashUiColors.Bg,
        onBackground = StashUiColors.Paper,
        surface = StashUiColors.Bg2,
        onSurface = StashUiColors.Paper,
        surfaceVariant = StashUiColors.Bg3,
        onSurfaceVariant = StashUiColors.Text2,
        surfaceTint = StashUiColors.Pink,
        inverseSurface = StashUiColors.Paper,
        inverseOnSurface = StashUiColors.Bg,
        error = StashUiColors.Danger,
        onError = StashUiColors.Base,
        errorContainer = Color(0xFF5C1524),
        onErrorContainer = StashUiColors.Paper,
        outline = StashUiColors.Line,
        outlineVariant = StashUiColors.Line,
        scrim = Color(0xFF0E050C),
        surfaceDim = StashUiColors.Base,
        surfaceBright = StashUiColors.Bg3,
        surfaceContainerLowest = StashUiColors.Base,
        surfaceContainerLow = StashUiColors.Bg,
        surfaceContainer = StashUiColors.Bg2,
        surfaceContainerHigh = StashUiColors.Bg3,
        surfaceContainerHighest = Color(0xFF5A2C51),
    )

val stashUiLightScheme =
    lightColorScheme(
        primary = StashUiColors.Pink,
        onPrimary = StashUiColors.Paper,
        primaryContainer = Color(0xFFFFD8E8),
        onPrimaryContainer = StashUiColors.Bg,
        inversePrimary = StashUiColors.Pink2,
        secondary = StashUiColors.PinkDeep,
        onSecondary = StashUiColors.Paper,
        secondaryContainer = Color(0xFFF3DCE7),
        onSecondaryContainer = StashUiColors.Bg,
        tertiary = StashUiColors.Violet,
        onTertiary = StashUiColors.Base,
        tertiaryContainer = Color(0xFFEBDDFF),
        onTertiaryContainer = StashUiColors.Bg,
        background = StashUiColors.Paper,
        onBackground = StashUiColors.Bg,
        surface = Color(0xFFF6E4ED),
        onSurface = StashUiColors.Bg,
        surfaceVariant = Color(0xFFEBD2DF),
        onSurfaceVariant = StashUiColors.Bg2,
        surfaceTint = StashUiColors.Pink,
        inverseSurface = StashUiColors.Bg,
        inverseOnSurface = StashUiColors.Paper,
        error = StashUiColors.Danger,
        onError = StashUiColors.Paper,
        errorContainer = Color(0xFFFFDAD8),
        onErrorContainer = Color(0xFF410002),
        outline = Color(0xFF9C728E),
        outlineVariant = Color(0xFFD0AEC1),
        scrim = Color(0xFF0E050C),
        surfaceDim = Color(0xFFE6CEDB),
        surfaceBright = StashUiColors.Paper,
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFFAF0F5),
        surfaceContainer = Color(0xFFF5E6EE),
        surfaceContainerHigh = Color(0xFFEEDBE5),
        surfaceContainerHighest = Color(0xFFE6CFD9),
    )

val stashUiColorSchemeSet =
    ColorSchemeSet(
        description = "Stash UI — Plum",
        seed = StashUiColors.Pink,
        border = StashUiColors.Shine,
        light = AppColorScheme(stashUiLightScheme, StashUiColors.Pink, stashUiPlumLightTokens),
        dark = AppColorScheme(stashUiDarkScheme, StashUiColors.Shine, stashUiPlumDarkTokens),
    )

val LocalIsStashUiTheme = compositionLocalOf { true }

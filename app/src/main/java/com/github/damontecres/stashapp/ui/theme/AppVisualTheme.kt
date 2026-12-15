package com.github.damontecres.stashapp.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.github.damontecres.stashapp.ui.AppColorScheme
import com.github.damontecres.stashapp.ui.ColorSchemeSet

enum class ThemeCategory(
    val label: String,
) {
    DYNAMIC("Material You"),
    STASH_UI("Stash UI themes"),
    STREAMING("Streaming & media themes"),
}

enum class ThemePreset(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val category: ThemeCategory,
) {
    MATERIAL_YOU_DYNAMIC(
        id = DYNAMIC_MONET_THEME_NAME,
        displayName = "Material You — Dynamic",
        subtitle = "Wallpaper-extracted Monet color scheme (Android 12+)",
        category = ThemeCategory.DYNAMIC,
    ),
    STASH_UI_MIDNIGHT(
        id = STASH_UI_MIDNIGHT_THEME_NAME,
        displayName = "Stash UI — Midnight",
        subtitle = "Deep Stash UI midnight blue, electric blue accent & halftone craft",
        category = ThemeCategory.STASH_UI,
    ),
    STASH_UI_PLUM(
        id = STASH_UI_THEME_NAME,
        displayName = "Stash UI — Plum",
        subtitle = "Deep plum surfaces, electric pink accent & halftone craft",
        category = ThemeCategory.STASH_UI,
    ),
    STASH_UI_OLED_BLACK(
        id = STASH_UI_OLED_THEME_NAME,
        displayName = "Stash UI — OLED Black",
        subtitle = "True OLED black surfaces, electric pink accent & halftone craft",
        category = ThemeCategory.STASH_UI,
    ),
    STASH_UI_FOREST(
        id = STASH_UI_FOREST_THEME_NAME,
        displayName = "Stash UI — Forest",
        subtitle = "Deep pine surfaces, vibrant emerald accent & halftone craft",
        category = ThemeCategory.STASH_UI,
    ),
    STASH_UI_EMBER(
        id = STASH_UI_EMBER_THEME_NAME,
        displayName = "Stash UI — Ember",
        subtitle = "Warm roasted charcoal, glowing ember orange accent & halftone craft",
        category = ThemeCategory.STASH_UI,
    ),
    STASH_UI_OCEAN(
        id = STASH_UI_OCEAN_THEME_NAME,
        displayName = "Stash UI — Ocean",
        subtitle = "Deep abyssal teal, luminous cyan accent & halftone craft",
        category = ThemeCategory.STASH_UI,
    ),
    STASH_UI_VIOLET(
        id = STASH_UI_VIOLET_THEME_NAME,
        displayName = "Stash UI — Violet",
        subtitle = "Deep twilight indigo, luminous violet accent & halftone craft",
        category = ThemeCategory.STASH_UI,
    ),
    STASH_UI_CLASSIC(
        id = STASH_UI_CLASSIC_THEME_NAME,
        displayName = "Stash UI — Classic Stash",
        subtitle = "Iconic Stash slate blue surfaces, Blueprint azure accent & halftone craft",
        category = ThemeCategory.STASH_UI,
    ),
    NETFLIX(
        id = NETFLIX_THEME_NAME,
        displayName = "Netflix",
        subtitle = "Pure cinema charcoal, bold crimson accent & crisp white focus ring",
        category = ThemeCategory.STREAMING,
    ),
    PRIME_VIDEO(
        id = PRIME_VIDEO_THEME_NAME,
        displayName = "Prime Video",
        subtitle = "Deep midnight slate, Prime ice blue accent & glass pill navigation",
        category = ThemeCategory.STREAMING,
    ),
    APPLE_TV(
        id = APPLE_TV_THEME_NAME,
        displayName = "Apple TV+",
        subtitle = "Obsidian glass surfaces, generous radius & crisp white focus ring",
        category = ThemeCategory.STREAMING,
    ),
    DISNEY_PLUS(
        id = DISNEY_PLUS_THEME_NAME,
        displayName = "Disney+",
        subtitle = "Starfield navy, luminous royal-blue glow & sleek rounded cards",
        category = ThemeCategory.STREAMING,
    ),
    PLEX(
        id = PLEX_THEME_NAME,
        displayName = "Plex Cinema",
        subtitle = "Warm graphite dark, signature amber gold accent & cinema spotlight",
        category = ThemeCategory.STREAMING,
    ),
    YOUTUBE(
        id = YOUTUBE_THEME_NAME,
        displayName = "YouTube",
        subtitle = "Matte dark studio gray, signature red accent & clean TV framing",
        category = ThemeCategory.STREAMING,
    ),
    JELLYFIN(
        id = JELLYFIN_THEME_NAME,
        displayName = "Jellyfin",
        subtitle = "Media-server charcoal with signature Jellyfin cyan & violet accents",
        category = ThemeCategory.STREAMING,
    ),
    GIGVAULT_STAGE(
        id = GIGVAULT_STAGE_THEME_NAME,
        displayName = "GigVault — Stage Light",
        subtitle = "Obsidian concert stage, glowing amber accent & crisp focus ring",
        category = ThemeCategory.STREAMING,
    ),
    CLASSIC(
        id = CLASSIC_THEME_NAME,
        displayName = "Classic Default",
        subtitle = "Clean Material TV blue palette",
        category = ThemeCategory.STREAMING,
    ),
}

enum class ThemeMotif {
    STASH_HALFTONE,
    APPLE_GLASS,
    PLEX_SPOTLIGHT,
    CLEAN,
}

enum class NavActiveIndicatorStyle {
    HATCHED_BAR,
    PILL_GLASS,
    LEFT_ACCENT_BAR,
    DEFAULT,
}

data class AppDesignTokens(
    val preset: ThemePreset,
    val isDark: Boolean,
    val motif: ThemeMotif,
    val navActiveStyle: NavActiveIndicatorStyle,
    val drawerBackground: Color,
    val drawerDivider: Color,
    val cardContainer: Color,
    val cardBorderUnfocused: Color,
    val focusBorder: Color,
    val focusBorderWidth: Dp,
    val focusGlow: Color,
    val focusGlowElevation: Dp,
    val focusScale: Float,
    val cardCornerRadius: Dp,
    val buttonCornerRadius: Dp,
    val dialogCornerRadius: Dp,
    val accent: Color,
    val onAccent: Color,
    val accentMuted: Color,
    val ambientTint: Color,
    val watchedBg: Color,
    val watchedInk: Color,
    val unwatchedBg: Color,
    val unwatchedInk: Color,
    val favoriteTint: Color,
    val ratingStarTint: Color,
    val progressTrack: Color,
    val progressFill: Color,
    val elevatedSurface: Color,
    val subtleBorder: Color,
)

data class BuiltInThemeDefinition(
    val preset: ThemePreset,
    val colorSchemeSet: ColorSchemeSet,
    val swatchColors: List<Color>,
)

// --- Stash UI — Plum ---

val stashUiPlumDarkTokens =
    AppDesignTokens(
        preset = ThemePreset.STASH_UI_PLUM,
        isDark = true,
        motif = ThemeMotif.STASH_HALFTONE,
        navActiveStyle = NavActiveIndicatorStyle.HATCHED_BAR,
        drawerBackground = StashUiColors.Base,
        drawerDivider = StashUiColors.Line,
        cardContainer = StashUiColors.Bg2,
        cardBorderUnfocused = StashUiColors.Line.copy(alpha = 0.7f),
        focusBorder = StashUiColors.Shine,
        focusBorderWidth = 2.dp,
        focusGlow = StashUiColors.Shine.copy(alpha = 0.28f),
        focusGlowElevation = 10.dp,
        focusScale = 1.04f,
        cardCornerRadius = 6.dp,
        buttonCornerRadius = 6.dp,
        dialogCornerRadius = 14.dp,
        accent = StashUiColors.Pink,
        onAccent = StashUiColors.Base,
        accentMuted = StashUiColors.PinkDeep,
        ambientTint = StashUiColors.Pink,
        watchedBg = StashUiColors.OkBg,
        watchedInk = StashUiColors.Ok,
        unwatchedBg = Color(0x884A2342),
        unwatchedInk = Color(0xFFF3DCE7),
        favoriteTint = StashUiColors.Pink,
        ratingStarTint = Color(0xFFFFD166),
        progressTrack = Color(0x55FFFFFF),
        progressFill = StashUiColors.Pink,
        elevatedSurface = StashUiColors.Bg2,
        subtleBorder = StashUiColors.Line,
    )

val stashUiPlumLightTokens =
    AppDesignTokens(
        preset = ThemePreset.STASH_UI_PLUM,
        isDark = false,
        motif = ThemeMotif.STASH_HALFTONE,
        navActiveStyle = NavActiveIndicatorStyle.HATCHED_BAR,
        drawerBackground = Color(0xFFF5E6EE),
        drawerDivider = Color(0xFFD0AEC1),
        cardContainer = Color(0xFFF6E4ED),
        cardBorderUnfocused = Color(0xFFD0AEC1),
        focusBorder = StashUiColors.Pink,
        focusBorderWidth = 2.dp,
        focusGlow = StashUiColors.Pink.copy(alpha = 0.22f),
        focusGlowElevation = 8.dp,
        focusScale = 1.04f,
        cardCornerRadius = 6.dp,
        buttonCornerRadius = 6.dp,
        dialogCornerRadius = 14.dp,
        accent = StashUiColors.Pink,
        onAccent = StashUiColors.Paper,
        accentMuted = Color(0xFFFFD8E8),
        ambientTint = StashUiColors.Pink,
        watchedBg = Color(0xFF1B5E3A),
        watchedInk = Color(0xFFE6FFF0),
        unwatchedBg = Color(0xFFDCC3D1),
        unwatchedInk = StashUiColors.Bg,
        favoriteTint = StashUiColors.Pink,
        ratingStarTint = Color(0xFFB45309),
        progressTrack = Color(0x33230F1F),
        progressFill = StashUiColors.Pink,
        elevatedSurface = Color(0xFFFAF0F5),
        subtleBorder = Color(0xFFD0AEC1),
    )

// --- Stash UI — Midnight ---

object StashMidnightColors {
    val Base = Color(0xFF0A0F1B)
    val Bg = Color(0xFF0F1626)
    val Bg2 = Color(0xFF18233A)
    val Bg3 = Color(0xFF26375A)
    val Bg4 = Color(0xFF314773)
    val Line = Color(0xFF26375A)
    val Paper = Color(0xFFEEF3FF)
    val Muted = Color(0xFFB9C6E4)
    val Faint = Color(0xFF7C8DB5)
    val Cyan = Color(0xFF4F9DFF)
    val Cyan2 = Color(0xFF7DB8FF)
    val CyanBright = Color(0xFFAED3FF)
    val CyanDeep = Color(0xFF1A3A6B)
    val Indigo = Color(0xFF818CF8)
    val Ok = Color(0xFF5EE39A)
    val OkBg = Color(0xCC14532D)
    val Danger = Color(0xFFFF5A5A)
}

val stashUiMidnightDarkScheme =
    darkColorScheme(
        primary = StashMidnightColors.Cyan,
        onPrimary = StashMidnightColors.Base,
        primaryContainer = StashMidnightColors.CyanDeep,
        onPrimaryContainer = StashMidnightColors.Paper,
        inversePrimary = StashMidnightColors.Cyan2,
        secondary = StashMidnightColors.Cyan2,
        onSecondary = StashMidnightColors.Base,
        secondaryContainer = StashMidnightColors.Bg2,
        onSecondaryContainer = StashMidnightColors.Paper,
        tertiary = StashMidnightColors.Indigo,
        onTertiary = StashMidnightColors.Base,
        tertiaryContainer = StashMidnightColors.Bg3,
        onTertiaryContainer = StashMidnightColors.Paper,
        background = StashMidnightColors.Bg,
        onBackground = StashMidnightColors.Paper,
        surface = StashMidnightColors.Bg2,
        onSurface = StashMidnightColors.Paper,
        surfaceVariant = StashMidnightColors.Bg3,
        onSurfaceVariant = StashMidnightColors.Muted,
        surfaceTint = StashMidnightColors.Cyan,
        inverseSurface = StashMidnightColors.Paper,
        inverseOnSurface = StashMidnightColors.Bg,
        error = StashMidnightColors.Danger,
        onError = StashMidnightColors.Base,
        errorContainer = Color(0xFF5F1824),
        onErrorContainer = StashMidnightColors.Paper,
        outline = StashMidnightColors.Line,
        outlineVariant = StashMidnightColors.Line,
        scrim = Color(0xFF05080D),
        surfaceDim = StashMidnightColors.Base,
        surfaceBright = StashMidnightColors.Bg3,
        surfaceContainerLowest = StashMidnightColors.Base,
        surfaceContainerLow = StashMidnightColors.Bg,
        surfaceContainer = StashMidnightColors.Bg2,
        surfaceContainerHigh = StashMidnightColors.Bg3,
        surfaceContainerHighest = StashMidnightColors.Bg4,
    )

val stashUiMidnightLightScheme =
    lightColorScheme(
        primary = Color(0xFF0284C7),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFD6EEFF),
        onPrimaryContainer = Color(0xFF082F49),
        inversePrimary = StashMidnightColors.Cyan,
        secondary = Color(0xFF0369A1),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFE9EFF7),
        onSecondaryContainer = Color(0xFF0F172A),
        tertiary = Color(0xFF6D28D9),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFEDE9FE),
        onTertiaryContainer = Color(0xFF2E1065),
        background = Color(0xFFF4F7FB),
        onBackground = Color(0xFF0F172A),
        surface = Color(0xFFE9EFF7),
        onSurface = Color(0xFF0F172A),
        surfaceVariant = Color(0xFFDCE5F2),
        onSurfaceVariant = Color(0xFF334155),
        surfaceTint = Color(0xFF0284C7),
        inverseSurface = Color(0xFF0F172A),
        inverseOnSurface = Color(0xFFF4F7FB),
        error = Color(0xFFDC2626),
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFFFEE2E2),
        onErrorContainer = Color(0xFF450A0A),
        outline = Color(0xFF94A3B8),
        outlineVariant = Color(0xFFCBD5E1),
        scrim = Color(0xFF05080D),
        surfaceDim = Color(0xFFD5DFEC),
        surfaceBright = Color(0xFFFFFFFF),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF8FAFC),
        surfaceContainer = Color(0xFFE9EFF7),
        surfaceContainerHigh = Color(0xFFE2E8F0),
        surfaceContainerHighest = Color(0xFFD8E1ED),
    )

val stashUiMidnightDarkTokens =
    AppDesignTokens(
        preset = ThemePreset.STASH_UI_MIDNIGHT,
        isDark = true,
        motif = ThemeMotif.STASH_HALFTONE,
        navActiveStyle = NavActiveIndicatorStyle.HATCHED_BAR,
        drawerBackground = StashMidnightColors.Base,
        drawerDivider = StashMidnightColors.Line,
        cardContainer = StashMidnightColors.Bg2,
        cardBorderUnfocused = StashMidnightColors.Line,
        focusBorder = StashMidnightColors.CyanBright,
        focusBorderWidth = 2.dp,
        focusGlow = StashMidnightColors.Cyan.copy(alpha = 0.28f),
        focusGlowElevation = 10.dp,
        focusScale = 1.04f,
        cardCornerRadius = 6.dp,
        buttonCornerRadius = 6.dp,
        dialogCornerRadius = 14.dp,
        accent = StashMidnightColors.Cyan,
        onAccent = StashMidnightColors.Base,
        accentMuted = StashMidnightColors.CyanDeep,
        ambientTint = StashMidnightColors.Cyan,
        watchedBg = StashMidnightColors.OkBg,
        watchedInk = StashMidnightColors.Ok,
        unwatchedBg = Color(0x99232E42),
        unwatchedInk = StashMidnightColors.Paper,
        favoriteTint = Color(0xFFFF5E8A),
        ratingStarTint = Color(0xFFFBBF24),
        progressTrack = Color(0x55FFFFFF),
        progressFill = StashMidnightColors.Cyan,
        elevatedSurface = StashMidnightColors.Bg2,
        subtleBorder = StashMidnightColors.Line,
    )

val stashUiMidnightLightTokens =
    AppDesignTokens(
        preset = ThemePreset.STASH_UI_MIDNIGHT,
        isDark = false,
        motif = ThemeMotif.STASH_HALFTONE,
        navActiveStyle = NavActiveIndicatorStyle.HATCHED_BAR,
        drawerBackground = Color(0xFFE9EFF7),
        drawerDivider = Color(0xFFCBD5E1),
        cardContainer = Color(0xFFE9EFF7),
        cardBorderUnfocused = Color(0xFFCBD5E1),
        focusBorder = Color(0xFF0284C7),
        focusBorderWidth = 2.dp,
        focusGlow = Color(0x330284C7),
        focusGlowElevation = 8.dp,
        focusScale = 1.04f,
        cardCornerRadius = 6.dp,
        buttonCornerRadius = 6.dp,
        dialogCornerRadius = 14.dp,
        accent = Color(0xFF0284C7),
        onAccent = Color(0xFFFFFFFF),
        accentMuted = Color(0xFFD6EEFF),
        ambientTint = Color(0xFF0284C7),
        watchedBg = Color(0xFF15803D),
        watchedInk = Color(0xFFF0FDF4),
        unwatchedBg = Color(0xFFDCE5F2),
        unwatchedInk = Color(0xFF0F172A),
        favoriteTint = Color(0xFFE11D48),
        ratingStarTint = Color(0xFFB45309),
        progressTrack = Color(0x330F172A),
        progressFill = Color(0xFF0284C7),
        elevatedSurface = Color(0xFFFFFFFF),
        subtleBorder = Color(0xFFCBD5E1),
    )

val stashUiMidnightColorSchemeSet =
    ColorSchemeSet(
        description = ThemePreset.STASH_UI_MIDNIGHT.displayName,
        seed = StashMidnightColors.Cyan,
        border = StashMidnightColors.CyanBright,
        light = AppColorScheme(stashUiMidnightLightScheme, StashMidnightColors.Cyan, stashUiMidnightLightTokens),
        dark = AppColorScheme(stashUiMidnightDarkScheme, StashMidnightColors.CyanBright, stashUiMidnightDarkTokens),
    )

// --- Stash UI — Forest ---

object StashForestColors {
    val Base = Color(0xFF0A140F)
    val Bg = Color(0xFF0F1D17)
    val Bg2 = Color(0xFF172A21)
    val Bg3 = Color(0xFF24402F)
    val Bg4 = Color(0xFF2E523D)
    val Line = Color(0xFF24402F)
    val Paper = Color(0xFFEEF7F1)
    val Muted = Color(0xFFBCD6C6)
    val Faint = Color(0xFF7FA08C)
    val Accent = Color(0xFF4ADE80)
    val Accent2 = Color(0xFF86EFAC)
    val AccentBright = Color(0xFFBBF7D0)
    val AccentDeep = Color(0xFF14532D)
    val Ok = Color(0xFFA3E635)
    val OkBg = Color(0xCC1E4620)
    val Danger = Color(0xFFFF5A5A)
}

val stashUiForestDarkScheme =
    darkColorScheme(
        primary = StashForestColors.Accent,
        onPrimary = StashForestColors.Base,
        primaryContainer = StashForestColors.AccentDeep,
        onPrimaryContainer = StashForestColors.Paper,
        inversePrimary = StashForestColors.Accent2,
        secondary = StashForestColors.Accent2,
        onSecondary = StashForestColors.Base,
        secondaryContainer = StashForestColors.Bg2,
        onSecondaryContainer = StashForestColors.Paper,
        tertiary = StashForestColors.Ok,
        onTertiary = StashForestColors.Base,
        tertiaryContainer = StashForestColors.Bg3,
        onTertiaryContainer = StashForestColors.Paper,
        background = StashForestColors.Bg,
        onBackground = StashForestColors.Paper,
        surface = StashForestColors.Bg2,
        onSurface = StashForestColors.Paper,
        surfaceVariant = StashForestColors.Bg3,
        onSurfaceVariant = StashForestColors.Muted,
        surfaceTint = StashForestColors.Accent,
        inverseSurface = StashForestColors.Paper,
        inverseOnSurface = StashForestColors.Bg,
        error = StashForestColors.Danger,
        onError = StashForestColors.Base,
        errorContainer = Color(0xFF5F1824),
        onErrorContainer = StashForestColors.Paper,
        outline = StashForestColors.Line,
        outlineVariant = StashForestColors.Line,
        scrim = Color(0xFF040A07),
        surfaceDim = StashForestColors.Base,
        surfaceBright = StashForestColors.Bg3,
        surfaceContainerLowest = StashForestColors.Base,
        surfaceContainerLow = StashForestColors.Bg,
        surfaceContainer = StashForestColors.Bg2,
        surfaceContainerHigh = StashForestColors.Bg3,
        surfaceContainerHighest = StashForestColors.Bg4,
    )

val stashUiForestLightScheme =
    lightColorScheme(
        primary = Color(0xFF15803D),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFDCFCE7),
        onPrimaryContainer = Color(0xFF052E16),
        inversePrimary = StashForestColors.Accent,
        secondary = Color(0xFF166534),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFE9F5ED),
        onSecondaryContainer = Color(0xFF0A1F13),
        tertiary = Color(0xFF4D7C0F),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFECFCCB),
        onTertiaryContainer = Color(0xFF1A2E05),
        background = Color(0xFFF4FAF6),
        onBackground = Color(0xFF0A1F13),
        surface = Color(0xFFE9F5ED),
        onSurface = Color(0xFF0A1F13),
        surfaceVariant = Color(0xFFD7EBDD),
        onSurfaceVariant = Color(0xFF284635),
        surfaceTint = Color(0xFF15803D),
        inverseSurface = Color(0xFF0A1F13),
        inverseOnSurface = Color(0xFFF4FAF6),
        error = Color(0xFFDC2626),
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFFFEE2E2),
        onErrorContainer = Color(0xFF450A0A),
        outline = Color(0xFF7FA08C),
        outlineVariant = Color(0xFFBDD7C7),
        scrim = Color(0xFF040A07),
        surfaceDim = Color(0xFFD4E7DA),
        surfaceBright = Color(0xFFFFFFFF),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF7FBF8),
        surfaceContainer = Color(0xFFE9F5ED),
        surfaceContainerHigh = Color(0xFFE0EFE5),
        surfaceContainerHighest = Color(0xFFD6E7DC),
    )

val stashUiForestDarkTokens =
    AppDesignTokens(
        preset = ThemePreset.STASH_UI_FOREST,
        isDark = true,
        motif = ThemeMotif.STASH_HALFTONE,
        navActiveStyle = NavActiveIndicatorStyle.HATCHED_BAR,
        drawerBackground = StashForestColors.Base,
        drawerDivider = StashForestColors.Line,
        cardContainer = StashForestColors.Bg2,
        cardBorderUnfocused = StashForestColors.Line,
        focusBorder = StashForestColors.AccentBright,
        focusBorderWidth = 2.dp,
        focusGlow = StashForestColors.Accent.copy(alpha = 0.28f),
        focusGlowElevation = 10.dp,
        focusScale = 1.04f,
        cardCornerRadius = 6.dp,
        buttonCornerRadius = 6.dp,
        dialogCornerRadius = 14.dp,
        accent = StashForestColors.Accent,
        onAccent = StashForestColors.Base,
        accentMuted = StashForestColors.AccentDeep,
        ambientTint = StashForestColors.Accent,
        watchedBg = StashForestColors.OkBg,
        watchedInk = StashForestColors.Ok,
        unwatchedBg = Color(0x9924402F),
        unwatchedInk = StashForestColors.Paper,
        favoriteTint = Color(0xFFFF5E8A),
        ratingStarTint = Color(0xFFFBBF24),
        progressTrack = Color(0x55FFFFFF),
        progressFill = StashForestColors.Accent,
        elevatedSurface = StashForestColors.Bg2,
        subtleBorder = StashForestColors.Line,
    )

val stashUiForestLightTokens =
    AppDesignTokens(
        preset = ThemePreset.STASH_UI_FOREST,
        isDark = false,
        motif = ThemeMotif.STASH_HALFTONE,
        navActiveStyle = NavActiveIndicatorStyle.HATCHED_BAR,
        drawerBackground = Color(0xFFE9F5ED),
        drawerDivider = Color(0xFFBDD7C7),
        cardContainer = Color(0xFFE9F5ED),
        cardBorderUnfocused = Color(0xFFBDD7C7),
        focusBorder = Color(0xFF15803D),
        focusBorderWidth = 2.dp,
        focusGlow = Color(0x3315803D),
        focusGlowElevation = 8.dp,
        focusScale = 1.04f,
        cardCornerRadius = 6.dp,
        buttonCornerRadius = 6.dp,
        dialogCornerRadius = 14.dp,
        accent = Color(0xFF15803D),
        onAccent = Color(0xFFFFFFFF),
        accentMuted = Color(0xFFDCFCE7),
        ambientTint = Color(0xFF15803D),
        watchedBg = Color(0xFF15803D),
        watchedInk = Color(0xFFF0FDF4),
        unwatchedBg = Color(0xFFD7EBDD),
        unwatchedInk = Color(0xFF0A1F13),
        favoriteTint = Color(0xFFE11D48),
        ratingStarTint = Color(0xFFB45309),
        progressTrack = Color(0x330A1F13),
        progressFill = Color(0xFF15803D),
        elevatedSurface = Color(0xFFFFFFFF),
        subtleBorder = Color(0xFFBDD7C7),
    )

val stashUiForestColorSchemeSet =
    ColorSchemeSet(
        description = ThemePreset.STASH_UI_FOREST.displayName,
        seed = StashForestColors.Accent,
        border = StashForestColors.AccentBright,
        light = AppColorScheme(stashUiForestLightScheme, StashForestColors.Accent, stashUiForestLightTokens),
        dark = AppColorScheme(stashUiForestDarkScheme, StashForestColors.AccentBright, stashUiForestDarkTokens),
    )

// --- Stash UI — Ocean ---

object StashOceanColors {
    val Base = Color(0xFF071417)
    val Bg = Color(0xFF0B1C20)
    val Bg2 = Color(0xFF12292F)
    val Bg3 = Color(0xFF1D3F47)
    val Bg4 = Color(0xFF27545F)
    val Line = Color(0xFF1D3F47)
    val Paper = Color(0xFFECFBFD)
    val Muted = Color(0xFFB5D9DF)
    val Faint = Color(0xFF74A3AB)
    val Accent = Color(0xFF22D3EE)
    val Accent2 = Color(0xFF67E8F9)
    val AccentBright = Color(0xFFA5F3FC)
    val AccentDeep = Color(0xFF134E5E)
    val Ok = Color(0xFF5EE39A)
    val OkBg = Color(0xCC14532D)
    val Danger = Color(0xFFFF5A5A)
}

val stashUiOceanDarkScheme =
    darkColorScheme(
        primary = StashOceanColors.Accent,
        onPrimary = StashOceanColors.Base,
        primaryContainer = StashOceanColors.AccentDeep,
        onPrimaryContainer = StashOceanColors.Paper,
        inversePrimary = StashOceanColors.Accent2,
        secondary = StashOceanColors.Accent2,
        onSecondary = StashOceanColors.Base,
        secondaryContainer = StashOceanColors.Bg2,
        onSecondaryContainer = StashOceanColors.Paper,
        tertiary = StashOceanColors.Ok,
        onTertiary = StashOceanColors.Base,
        tertiaryContainer = StashOceanColors.Bg3,
        onTertiaryContainer = StashOceanColors.Paper,
        background = StashOceanColors.Bg,
        onBackground = StashOceanColors.Paper,
        surface = StashOceanColors.Bg2,
        onSurface = StashOceanColors.Paper,
        surfaceVariant = StashOceanColors.Bg3,
        onSurfaceVariant = StashOceanColors.Muted,
        surfaceTint = StashOceanColors.Accent,
        inverseSurface = StashOceanColors.Paper,
        inverseOnSurface = StashOceanColors.Bg,
        error = StashOceanColors.Danger,
        onError = StashOceanColors.Base,
        errorContainer = Color(0xFF5F1824),
        onErrorContainer = StashOceanColors.Paper,
        outline = StashOceanColors.Line,
        outlineVariant = StashOceanColors.Line,
        scrim = Color(0xFF030A0C),
        surfaceDim = StashOceanColors.Base,
        surfaceBright = StashOceanColors.Bg3,
        surfaceContainerLowest = StashOceanColors.Base,
        surfaceContainerLow = StashOceanColors.Bg,
        surfaceContainer = StashOceanColors.Bg2,
        surfaceContainerHigh = StashOceanColors.Bg3,
        surfaceContainerHighest = StashOceanColors.Bg4,
    )

val stashUiOceanLightScheme =
    lightColorScheme(
        primary = Color(0xFF0891B2),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFCFFAFE),
        onPrimaryContainer = Color(0xFF083344),
        inversePrimary = StashOceanColors.Accent,
        secondary = Color(0xFF0E7490),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFE7F6F9),
        onSecondaryContainer = Color(0xFF08242B),
        tertiary = Color(0xFF059669),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFD1FAE5),
        onTertiaryContainer = Color(0xFF022C22),
        background = Color(0xFFF2FAFC),
        onBackground = Color(0xFF08242B),
        surface = Color(0xFFE7F6F9),
        onSurface = Color(0xFF08242B),
        surfaceVariant = Color(0xFFD3ECF1),
        onSurfaceVariant = Color(0xFF214851),
        surfaceTint = Color(0xFF0891B2),
        inverseSurface = Color(0xFF08242B),
        inverseOnSurface = Color(0xFFF2FAFC),
        error = Color(0xFFDC2626),
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFFFEE2E2),
        onErrorContainer = Color(0xFF450A0A),
        outline = Color(0xFF74A3AB),
        outlineVariant = Color(0xFFB5D9DF),
        scrim = Color(0xFF030A0C),
        surfaceDim = Color(0xFFCFE6EB),
        surfaceBright = Color(0xFFFFFFFF),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF6FCFD),
        surfaceContainer = Color(0xFFE7F6F9),
        surfaceContainerHigh = Color(0xFFDCF0F4),
        surfaceContainerHighest = Color(0xFFD0E8ED),
    )

val stashUiOceanDarkTokens =
    AppDesignTokens(
        preset = ThemePreset.STASH_UI_OCEAN,
        isDark = true,
        motif = ThemeMotif.STASH_HALFTONE,
        navActiveStyle = NavActiveIndicatorStyle.HATCHED_BAR,
        drawerBackground = StashOceanColors.Base,
        drawerDivider = StashOceanColors.Line,
        cardContainer = StashOceanColors.Bg2,
        cardBorderUnfocused = StashOceanColors.Line,
        focusBorder = StashOceanColors.AccentBright,
        focusBorderWidth = 2.dp,
        focusGlow = StashOceanColors.Accent.copy(alpha = 0.28f),
        focusGlowElevation = 10.dp,
        focusScale = 1.04f,
        cardCornerRadius = 6.dp,
        buttonCornerRadius = 6.dp,
        dialogCornerRadius = 14.dp,
        accent = StashOceanColors.Accent,
        onAccent = StashOceanColors.Base,
        accentMuted = StashOceanColors.AccentDeep,
        ambientTint = StashOceanColors.Accent,
        watchedBg = StashOceanColors.OkBg,
        watchedInk = StashOceanColors.Ok,
        unwatchedBg = Color(0x991D3F47),
        unwatchedInk = StashOceanColors.Paper,
        favoriteTint = Color(0xFFFF5E8A),
        ratingStarTint = Color(0xFFFBBF24),
        progressTrack = Color(0x55FFFFFF),
        progressFill = StashOceanColors.Accent,
        elevatedSurface = StashOceanColors.Bg2,
        subtleBorder = StashOceanColors.Line,
    )

val stashUiOceanLightTokens =
    AppDesignTokens(
        preset = ThemePreset.STASH_UI_OCEAN,
        isDark = false,
        motif = ThemeMotif.STASH_HALFTONE,
        navActiveStyle = NavActiveIndicatorStyle.HATCHED_BAR,
        drawerBackground = Color(0xFFE7F6F9),
        drawerDivider = Color(0xFFB5D9DF),
        cardContainer = Color(0xFFE7F6F9),
        cardBorderUnfocused = Color(0xFFB5D9DF),
        focusBorder = Color(0xFF0891B2),
        focusBorderWidth = 2.dp,
        focusGlow = Color(0x330891B2),
        focusGlowElevation = 8.dp,
        focusScale = 1.04f,
        cardCornerRadius = 6.dp,
        buttonCornerRadius = 6.dp,
        dialogCornerRadius = 14.dp,
        accent = Color(0xFF0891B2),
        onAccent = Color(0xFFFFFFFF),
        accentMuted = Color(0xFFCFFAFE),
        ambientTint = Color(0xFF0891B2),
        watchedBg = Color(0xFF15803D),
        watchedInk = Color(0xFFF0FDF4),
        unwatchedBg = Color(0xFFD3ECF1),
        unwatchedInk = Color(0xFF08242B),
        favoriteTint = Color(0xFFE11D48),
        ratingStarTint = Color(0xFFB45309),
        progressTrack = Color(0x3308242B),
        progressFill = Color(0xFF0891B2),
        elevatedSurface = Color(0xFFFFFFFF),
        subtleBorder = Color(0xFFB5D9DF),
    )

val stashUiOceanColorSchemeSet =
    ColorSchemeSet(
        description = ThemePreset.STASH_UI_OCEAN.displayName,
        seed = StashOceanColors.Accent,
        border = StashOceanColors.AccentBright,
        light = AppColorScheme(stashUiOceanLightScheme, StashOceanColors.Accent, stashUiOceanLightTokens),
        dark = AppColorScheme(stashUiOceanDarkScheme, StashOceanColors.AccentBright, stashUiOceanDarkTokens),
    )

private data class StashUiPaletteSpec(
    val preset: ThemePreset,
    val base: Color,
    val bg: Color,
    val bg2: Color,
    val bg3: Color,
    val bg4: Color,
    val line: Color,
    val paper: Color,
    val muted: Color,
    val accent: Color,
    val accent2: Color,
    val accentBright: Color,
    val accentDeep: Color,
    val onAccentDark: Color,
    val ok: Color,
    val okBg: Color,
    val danger: Color,
    val scrim: Color,
    val lightPrimary: Color,
    val lightSecondary: Color,
    val lightTertiary: Color,
    val lightTertiaryContainer: Color,
    val lightOnTertiaryContainer: Color,
    val lightPrimaryContainer: Color,
    val lightOnPrimaryContainer: Color,
    val lightBackground: Color,
    val lightOnBackground: Color,
    val lightSurface: Color,
    val lightSurfaceVariant: Color,
    val lightOnSurfaceVariant: Color,
    val lightSurfaceDim: Color,
    val lightSurfaceContainerLow: Color,
    val lightSurfaceContainerHigh: Color,
    val lightSurfaceContainerHighest: Color,
    val lightOutline: Color,
    val lightOutlineVariant: Color,
)

private fun buildStashUiColorSchemeSet(spec: StashUiPaletteSpec): ColorSchemeSet {
    val darkScheme =
        darkColorScheme(
            primary = spec.accent,
            onPrimary = spec.onAccentDark,
            primaryContainer = spec.accentDeep,
            onPrimaryContainer = spec.paper,
            inversePrimary = spec.accent2,
            secondary = spec.accent2,
            onSecondary = spec.onAccentDark,
            secondaryContainer = spec.bg2,
            onSecondaryContainer = spec.paper,
            tertiary = spec.ok,
            onTertiary = spec.base,
            tertiaryContainer = spec.bg3,
            onTertiaryContainer = spec.paper,
            background = spec.bg,
            onBackground = spec.paper,
            surface = spec.bg2,
            onSurface = spec.paper,
            surfaceVariant = spec.bg3,
            onSurfaceVariant = spec.muted,
            surfaceTint = spec.accent,
            inverseSurface = spec.paper,
            inverseOnSurface = spec.bg,
            error = spec.danger,
            onError = spec.base,
            errorContainer = Color(0xFF5F1824),
            onErrorContainer = spec.paper,
            outline = spec.line,
            outlineVariant = spec.line,
            scrim = spec.scrim,
            surfaceDim = spec.base,
            surfaceBright = spec.bg3,
            surfaceContainerLowest = spec.base,
            surfaceContainerLow = spec.bg,
            surfaceContainer = spec.bg2,
            surfaceContainerHigh = spec.bg3,
            surfaceContainerHighest = spec.bg4,
        )

    val lightScheme =
        lightColorScheme(
            primary = spec.lightPrimary,
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = spec.lightPrimaryContainer,
            onPrimaryContainer = spec.lightOnPrimaryContainer,
            inversePrimary = spec.accent,
            secondary = spec.lightSecondary,
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = spec.lightSurface,
            onSecondaryContainer = spec.lightOnBackground,
            tertiary = spec.lightTertiary,
            onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = spec.lightTertiaryContainer,
            onTertiaryContainer = spec.lightOnTertiaryContainer,
            background = spec.lightBackground,
            onBackground = spec.lightOnBackground,
            surface = spec.lightSurface,
            onSurface = spec.lightOnBackground,
            surfaceVariant = spec.lightSurfaceVariant,
            onSurfaceVariant = spec.lightOnSurfaceVariant,
            surfaceTint = spec.lightPrimary,
            inverseSurface = spec.lightOnBackground,
            inverseOnSurface = spec.lightBackground,
            error = Color(0xFFDC2626),
            onError = Color(0xFFFFFFFF),
            errorContainer = Color(0xFFFEE2E2),
            onErrorContainer = Color(0xFF450A0A),
            outline = spec.lightOutline,
            outlineVariant = spec.lightOutlineVariant,
            scrim = spec.scrim,
            surfaceDim = spec.lightSurfaceDim,
            surfaceBright = Color(0xFFFFFFFF),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = spec.lightSurfaceContainerLow,
            surfaceContainer = spec.lightSurface,
            surfaceContainerHigh = spec.lightSurfaceContainerHigh,
            surfaceContainerHighest = spec.lightSurfaceContainerHighest,
        )

    val darkTokens =
        AppDesignTokens(
            preset = spec.preset,
            isDark = true,
            motif = ThemeMotif.STASH_HALFTONE,
            navActiveStyle = NavActiveIndicatorStyle.HATCHED_BAR,
            drawerBackground = spec.base,
            drawerDivider = spec.line,
            cardContainer = spec.bg2,
            cardBorderUnfocused = spec.line,
            focusBorder = spec.accentBright,
            focusBorderWidth = 2.dp,
            focusGlow = spec.accent.copy(alpha = 0.28f),
            focusGlowElevation = 10.dp,
            focusScale = 1.04f,
            cardCornerRadius = 6.dp,
            buttonCornerRadius = 6.dp,
            dialogCornerRadius = 14.dp,
            accent = spec.accent,
            onAccent = spec.onAccentDark,
            accentMuted = spec.accentDeep,
            ambientTint = spec.accent,
            watchedBg = spec.okBg,
            watchedInk = spec.ok,
            unwatchedBg = spec.bg3.copy(alpha = 0.6f),
            unwatchedInk = spec.paper,
            favoriteTint = Color(0xFFFF5E8A),
            ratingStarTint = Color(0xFFFBBF24),
            progressTrack = Color(0x55FFFFFF),
            progressFill = spec.accent,
            elevatedSurface = spec.bg2,
            subtleBorder = spec.line,
        )

    val lightTokens =
        AppDesignTokens(
            preset = spec.preset,
            isDark = false,
            motif = ThemeMotif.STASH_HALFTONE,
            navActiveStyle = NavActiveIndicatorStyle.HATCHED_BAR,
            drawerBackground = spec.lightSurface,
            drawerDivider = spec.lightOutlineVariant,
            cardContainer = spec.lightSurface,
            cardBorderUnfocused = spec.lightOutlineVariant,
            focusBorder = spec.lightPrimary,
            focusBorderWidth = 2.dp,
            focusGlow = spec.lightPrimary.copy(alpha = 0.2f),
            focusGlowElevation = 8.dp,
            focusScale = 1.04f,
            cardCornerRadius = 6.dp,
            buttonCornerRadius = 6.dp,
            dialogCornerRadius = 14.dp,
            accent = spec.lightPrimary,
            onAccent = Color(0xFFFFFFFF),
            accentMuted = spec.lightPrimaryContainer,
            ambientTint = spec.lightPrimary,
            watchedBg = Color(0xFF15803D),
            watchedInk = Color(0xFFF0FDF4),
            unwatchedBg = spec.lightSurfaceVariant,
            unwatchedInk = spec.lightOnBackground,
            favoriteTint = Color(0xFFE11D48),
            ratingStarTint = Color(0xFFB45309),
            progressTrack = spec.lightOnBackground.copy(alpha = 0.2f),
            progressFill = spec.lightPrimary,
            elevatedSurface = Color(0xFFFFFFFF),
            subtleBorder = spec.lightOutlineVariant,
        )

    return ColorSchemeSet(
        description = spec.preset.displayName,
        seed = spec.accent,
        border = spec.accentBright,
        light = AppColorScheme(lightScheme, spec.accent, lightTokens),
        dark = AppColorScheme(darkScheme, spec.accentBright, darkTokens),
    )
}

// --- Stash UI — OLED Black ---

object StashOledColors {
    val Base = Color(0xFF000000)
    val Bg = Color(0xFF000000)
    val Bg2 = Color(0xFF111111)
    val Bg3 = Color(0xFF262626)
    val Bg4 = Color(0xFF333333)
    val Line = Color(0xFF262626)
    val Paper = Color(0xFFF5F5F5)
    val Muted = Color(0xFFC4C4C4)
    val Faint = Color(0xFF8A8A8A)
    val Accent = Color(0xFFFF3E8A)
    val Accent2 = Color(0xFFFF6EA8)
    val AccentBright = Color(0xFFFF9EC4)
    val AccentDeep = Color(0xFF6B1539)
    val Ok = Color(0xFF5EE39A)
    val OkBg = Color(0xCC14532D)
    val Danger = Color(0xFFFF5A5A)
}

val stashUiOledColorSchemeSet =
    buildStashUiColorSchemeSet(
        StashUiPaletteSpec(
            preset = ThemePreset.STASH_UI_OLED_BLACK,
            base = StashOledColors.Base,
            bg = StashOledColors.Bg,
            bg2 = StashOledColors.Bg2,
            bg3 = StashOledColors.Bg3,
            bg4 = StashOledColors.Bg4,
            line = StashOledColors.Line,
            paper = StashOledColors.Paper,
            muted = StashOledColors.Muted,
            accent = StashOledColors.Accent,
            accent2 = StashOledColors.Accent2,
            accentBright = StashOledColors.AccentBright,
            accentDeep = StashOledColors.AccentDeep,
            onAccentDark = Color(0xFF000000),
            ok = StashOledColors.Ok,
            okBg = StashOledColors.OkBg,
            danger = StashOledColors.Danger,
            scrim = Color(0xFF000000),
            lightPrimary = Color(0xFFD61F69),
            lightSecondary = Color(0xFF9F1239),
            lightTertiary = Color(0xFF059669),
            lightTertiaryContainer = Color(0xFFD1FAE5),
            lightOnTertiaryContainer = Color(0xFF022C22),
            lightPrimaryContainer = Color(0xFFFFDCEB),
            lightOnPrimaryContainer = Color(0xFF4A0723),
            lightBackground = Color(0xFFF8F8F9),
            lightOnBackground = Color(0xFF111114),
            lightSurface = Color(0xFFEEEEF1),
            lightSurfaceVariant = Color(0xFFE2E2E7),
            lightOnSurfaceVariant = Color(0xFF3A3A44),
            lightSurfaceDim = Color(0xFFDCDCE2),
            lightSurfaceContainerLow = Color(0xFFFCFCFD),
            lightSurfaceContainerHigh = Color(0xFFE6E6EB),
            lightSurfaceContainerHighest = Color(0xFFDDDDE4),
            lightOutline = Color(0xFF8A8A94),
            lightOutlineVariant = Color(0xFFD1D1D8),
        ),
    )

// --- Stash UI — Ember ---

object StashEmberColors {
    val Base = Color(0xFF170D08)
    val Bg = Color(0xFF1F130D)
    val Bg2 = Color(0xFF2E1B12)
    val Bg3 = Color(0xFF47291A)
    val Bg4 = Color(0xFF5A3522)
    val Line = Color(0xFF412618)
    val Paper = Color(0xFFFFF3EA)
    val Muted = Color(0xFFE0C3AD)
    val Faint = Color(0xFFA8836B)
    val Accent = Color(0xFFFF7A2E)
    val Accent2 = Color(0xFFFFA26B)
    val AccentBright = Color(0xFFFFC19A)
    val AccentDeep = Color(0xFF6E2E0C)
    val Ok = Color(0xFF5EE39A)
    val OkBg = Color(0xCC14532D)
    val Danger = Color(0xFFFF5A5A)
}

val stashUiEmberColorSchemeSet =
    buildStashUiColorSchemeSet(
        StashUiPaletteSpec(
            preset = ThemePreset.STASH_UI_EMBER,
            base = StashEmberColors.Base,
            bg = StashEmberColors.Bg,
            bg2 = StashEmberColors.Bg2,
            bg3 = StashEmberColors.Bg3,
            bg4 = StashEmberColors.Bg4,
            line = StashEmberColors.Line,
            paper = StashEmberColors.Paper,
            muted = StashEmberColors.Muted,
            accent = StashEmberColors.Accent,
            accent2 = StashEmberColors.Accent2,
            accentBright = StashEmberColors.AccentBright,
            accentDeep = StashEmberColors.AccentDeep,
            onAccentDark = StashEmberColors.Base,
            ok = StashEmberColors.Ok,
            okBg = StashEmberColors.OkBg,
            danger = StashEmberColors.Danger,
            scrim = Color(0xFF0A0503),
            lightPrimary = Color(0xFFEA580C),
            lightSecondary = Color(0xFFC2410C),
            lightTertiary = Color(0xFF059669),
            lightTertiaryContainer = Color(0xFFD1FAE5),
            lightOnTertiaryContainer = Color(0xFF022C22),
            lightPrimaryContainer = Color(0xFFFFE4D3),
            lightOnPrimaryContainer = Color(0xFF4A1B04),
            lightBackground = Color(0xFFFDF6F0),
            lightOnBackground = Color(0xFF26140B),
            lightSurface = Color(0xFFF7EAE0),
            lightSurfaceVariant = Color(0xFFEEDAC9),
            lightOnSurfaceVariant = Color(0xFF543524),
            lightSurfaceDim = Color(0xFFE7D0BE),
            lightSurfaceContainerLow = Color(0xFFFFFAF6),
            lightSurfaceContainerHigh = Color(0xFFF1E0D2),
            lightSurfaceContainerHighest = Color(0xFFEAD4C3),
            lightOutline = Color(0xFFA8836B),
            lightOutlineVariant = Color(0xFFDCC0AA),
        ),
    )

// --- Stash UI — Violet ---

object StashVioletColors {
    val Base = Color(0xFF0F0B1F)
    val Bg = Color(0xFF16112A)
    val Bg2 = Color(0xFF221A3D)
    val Bg3 = Color(0xFF35295C)
    val Bg4 = Color(0xFF433572)
    val Line = Color(0xFF302554)
    val Paper = Color(0xFFF3EFFF)
    val Muted = Color(0xFFCBC0EC)
    val Faint = Color(0xFF8F82B8)
    val Accent = Color(0xFFA78BFA)
    val Accent2 = Color(0xFFC4B5FD)
    val AccentBright = Color(0xFFDDD6FE)
    val AccentDeep = Color(0xFF3B2475)
    val Ok = Color(0xFF5EE39A)
    val OkBg = Color(0xCC14532D)
    val Danger = Color(0xFFFF5A5A)
}

val stashUiVioletColorSchemeSet =
    buildStashUiColorSchemeSet(
        StashUiPaletteSpec(
            preset = ThemePreset.STASH_UI_VIOLET,
            base = StashVioletColors.Base,
            bg = StashVioletColors.Bg,
            bg2 = StashVioletColors.Bg2,
            bg3 = StashVioletColors.Bg3,
            bg4 = StashVioletColors.Bg4,
            line = StashVioletColors.Line,
            paper = StashVioletColors.Paper,
            muted = StashVioletColors.Muted,
            accent = StashVioletColors.Accent,
            accent2 = StashVioletColors.Accent2,
            accentBright = StashVioletColors.AccentBright,
            accentDeep = StashVioletColors.AccentDeep,
            onAccentDark = StashVioletColors.Base,
            ok = StashVioletColors.Ok,
            okBg = StashVioletColors.OkBg,
            danger = StashVioletColors.Danger,
            scrim = Color(0xFF070510),
            lightPrimary = Color(0xFF7C3AED),
            lightSecondary = Color(0xFF6D28D9),
            lightTertiary = Color(0xFF059669),
            lightTertiaryContainer = Color(0xFFD1FAE5),
            lightOnTertiaryContainer = Color(0xFF022C22),
            lightPrimaryContainer = Color(0xFFEDE9FE),
            lightOnPrimaryContainer = Color(0xFF2E1065),
            lightBackground = Color(0xFFF7F5FF),
            lightOnBackground = Color(0xFF1B1333),
            lightSurface = Color(0xFFEEEAFC),
            lightSurfaceVariant = Color(0xFFE0D8F7),
            lightOnSurfaceVariant = Color(0xFF423466),
            lightSurfaceDim = Color(0xFFD7CEF0),
            lightSurfaceContainerLow = Color(0xFFFAF9FF),
            lightSurfaceContainerHigh = Color(0xFFE5DFF8),
            lightSurfaceContainerHighest = Color(0xFFDBD2F4),
            lightOutline = Color(0xFF8F82B8),
            lightOutlineVariant = Color(0xFFCBBEEB),
        ),
    )

// --- Stash UI — Classic Stash ---

object StashClassicUiColors {
    val Base = Color(0xFF182026)
    val Bg = Color(0xFF202B33)
    val Bg2 = Color(0xFF293742)
    val Bg3 = Color(0xFF394B59)
    val Bg4 = Color(0xFF485D6E)
    val Line = Color(0xFF354653)
    val Paper = Color(0xFFF5F8FA)
    val Muted = Color(0xFFBFCCD6)
    val Faint = Color(0xFF8A9BA8)
    val Accent = Color(0xFF137CBD)
    val Accent2 = Color(0xFF48AFF0)
    val AccentBright = Color(0xFF7CC6F7)
    val AccentDeep = Color(0xFF0E4970)
    val Ok = Color(0xFF5EE39A)
    val OkBg = Color(0xCC14532D)
    val Danger = Color(0xFFFF5A5A)
}

val stashUiClassicColorSchemeSet =
    buildStashUiColorSchemeSet(
        StashUiPaletteSpec(
            preset = ThemePreset.STASH_UI_CLASSIC,
            base = StashClassicUiColors.Base,
            bg = StashClassicUiColors.Bg,
            bg2 = StashClassicUiColors.Bg2,
            bg3 = StashClassicUiColors.Bg3,
            bg4 = StashClassicUiColors.Bg4,
            line = StashClassicUiColors.Line,
            paper = StashClassicUiColors.Paper,
            muted = StashClassicUiColors.Muted,
            accent = StashClassicUiColors.Accent,
            accent2 = StashClassicUiColors.Accent2,
            accentBright = StashClassicUiColors.AccentBright,
            accentDeep = StashClassicUiColors.AccentDeep,
            onAccentDark = StashClassicUiColors.Paper,
            ok = StashClassicUiColors.Ok,
            okBg = StashClassicUiColors.OkBg,
            danger = StashClassicUiColors.Danger,
            scrim = Color(0xFF0C1114),
            lightPrimary = Color(0xFF137CBD),
            lightSecondary = Color(0xFF106BA3),
            lightTertiary = Color(0xFF0D8050),
            lightTertiaryContainer = Color(0xFFD1FAE5),
            lightOnTertiaryContainer = Color(0xFF022C22),
            lightPrimaryContainer = Color(0xFFD6ECFA),
            lightOnPrimaryContainer = Color(0xFF0A3A5A),
            lightBackground = Color(0xFFF5F8FA),
            lightOnBackground = Color(0xFF182026),
            lightSurface = Color(0xFFEBF1F5),
            lightSurfaceVariant = Color(0xFFD8E1E8),
            lightOnSurfaceVariant = Color(0xFF394B59),
            lightSurfaceDim = Color(0xFFCED9E0),
            lightSurfaceContainerLow = Color(0xFFFAFCFD),
            lightSurfaceContainerHigh = Color(0xFFE1E8ED),
            lightSurfaceContainerHighest = Color(0xFFD8E1E8),
            lightOutline = Color(0xFF8A9BA8),
            lightOutlineVariant = Color(0xFFBFCCD6),
        ),
    )

// --- Apple TV+ ---

object AppleTvColors {
    val Obsidian = Color(0xFF0A0A0C)
    val Drawer = Color(0xFF121215)
    val Surface = Color(0xFF1A1A1E)
    val SurfaceElevated = Color(0xFF26262B)
    val SurfaceHighest = Color(0xFF323238)
    val Hairline = Color(0x26FFFFFF)
    val Ink = Color(0xFFF5F5F7)
    val Muted = Color(0xFFA1A1A6)
    val Blue = Color(0xFF0A84FF)
    val BlueContainer = Color(0xFF0D3461)
    val BlueInk = Color(0xFFD6EAFF)
    val Teal = Color(0xFF64D2FF)
    val Green = Color(0xFF30D158)
    val GreenBg = Color(0xCC164A27)
    val Red = Color(0xFFFF453A)
}

val appleTvDarkScheme =
    darkColorScheme(
        primary = AppleTvColors.Blue,
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = AppleTvColors.BlueContainer,
        onPrimaryContainer = AppleTvColors.BlueInk,
        inversePrimary = Color(0xFF66B2FF),
        secondary = AppleTvColors.Ink,
        onSecondary = AppleTvColors.Obsidian,
        secondaryContainer = AppleTvColors.Surface,
        onSecondaryContainer = AppleTvColors.Ink,
        tertiary = AppleTvColors.Teal,
        onTertiary = AppleTvColors.Obsidian,
        tertiaryContainer = AppleTvColors.SurfaceElevated,
        onTertiaryContainer = AppleTvColors.Ink,
        background = AppleTvColors.Obsidian,
        onBackground = AppleTvColors.Ink,
        surface = AppleTvColors.Surface,
        onSurface = AppleTvColors.Ink,
        surfaceVariant = AppleTvColors.SurfaceElevated,
        onSurfaceVariant = AppleTvColors.Muted,
        surfaceTint = Color.Transparent,
        inverseSurface = AppleTvColors.Ink,
        inverseOnSurface = AppleTvColors.Obsidian,
        error = AppleTvColors.Red,
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFF5A1614),
        onErrorContainer = Color(0xFFFFD6D4),
        outline = AppleTvColors.Hairline,
        outlineVariant = Color(0x18FFFFFF),
        scrim = Color(0xFF000000),
        surfaceDim = AppleTvColors.Obsidian,
        surfaceBright = AppleTvColors.SurfaceElevated,
        surfaceContainerLowest = AppleTvColors.Obsidian,
        surfaceContainerLow = AppleTvColors.Drawer,
        surfaceContainer = AppleTvColors.Surface,
        surfaceContainerHigh = AppleTvColors.SurfaceElevated,
        surfaceContainerHighest = AppleTvColors.SurfaceHighest,
    )

val appleTvLightScheme =
    lightColorScheme(
        primary = Color(0xFF0071E3),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFDCEBFF),
        onPrimaryContainer = Color(0xFF002A57),
        inversePrimary = Color(0xFF66B2FF),
        secondary = Color(0xFF1D1D1F),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFFFFFFF),
        onSecondaryContainer = Color(0xFF1D1D1F),
        tertiary = Color(0xFF0A84FF),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFE5E5EA),
        onTertiaryContainer = Color(0xFF1D1D1F),
        background = Color(0xFFF5F5F7),
        onBackground = Color(0xFF1D1D1F),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF1D1D1F),
        surfaceVariant = Color(0xFFE8E8ED),
        onSurfaceVariant = Color(0xFF515154),
        surfaceTint = Color.Transparent,
        inverseSurface = Color(0xFF1D1D1F),
        inverseOnSurface = Color(0xFFF5F5F7),
        error = Color(0xFFD70015),
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFFFFDAD8),
        onErrorContainer = Color(0xFF410002),
        outline = Color(0x26000000),
        outlineVariant = Color(0x18000000),
        scrim = Color(0xFF000000),
        surfaceDim = Color(0xFFE5E5EA),
        surfaceBright = Color(0xFFFFFFFF),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFFAFAFC),
        surfaceContainer = Color(0xFFF5F5F7),
        surfaceContainerHigh = Color(0xFFE8E8ED),
        surfaceContainerHighest = Color(0xFFDCDCE2),
    )

val appleTvDarkTokens =
    AppDesignTokens(
        preset = ThemePreset.APPLE_TV,
        isDark = true,
        motif = ThemeMotif.APPLE_GLASS,
        navActiveStyle = NavActiveIndicatorStyle.PILL_GLASS,
        drawerBackground = AppleTvColors.Drawer,
        drawerDivider = Color(0x1AFFFFFF),
        cardContainer = AppleTvColors.Surface,
        cardBorderUnfocused = Color(0x1EFFFFFF),
        focusBorder = Color(0xFFFFFFFF),
        focusBorderWidth = 2.5.dp,
        focusGlow = Color(0x3DFFFFFF),
        focusGlowElevation = 14.dp,
        focusScale = 1.05f,
        cardCornerRadius = 14.dp,
        buttonCornerRadius = 12.dp,
        dialogCornerRadius = 22.dp,
        accent = AppleTvColors.Blue,
        onAccent = Color(0xFFFFFFFF),
        accentMuted = AppleTvColors.BlueContainer,
        ambientTint = Color(0xFFFFFFFF),
        watchedBg = AppleTvColors.GreenBg,
        watchedInk = AppleTvColors.Green,
        unwatchedBg = Color(0x22FFFFFF),
        unwatchedInk = AppleTvColors.Ink,
        favoriteTint = Color(0xFFFF375F),
        ratingStarTint = Color(0xFFFFD60A),
        progressTrack = Color(0x4DFFFFFF),
        progressFill = AppleTvColors.Ink,
        elevatedSurface = AppleTvColors.SurfaceElevated,
        subtleBorder = AppleTvColors.Hairline,
    )

val appleTvLightTokens =
    AppDesignTokens(
        preset = ThemePreset.APPLE_TV,
        isDark = false,
        motif = ThemeMotif.APPLE_GLASS,
        navActiveStyle = NavActiveIndicatorStyle.PILL_GLASS,
        drawerBackground = Color(0xFFEEEEF2),
        drawerDivider = Color(0x1F000000),
        cardContainer = Color(0xFFFFFFFF),
        cardBorderUnfocused = Color(0x1F000000),
        focusBorder = Color(0xFF1D1D1F),
        focusBorderWidth = 2.5.dp,
        focusGlow = Color(0x28000000),
        focusGlowElevation = 12.dp,
        focusScale = 1.05f,
        cardCornerRadius = 14.dp,
        buttonCornerRadius = 12.dp,
        dialogCornerRadius = 22.dp,
        accent = Color(0xFF0071E3),
        onAccent = Color(0xFFFFFFFF),
        accentMuted = Color(0xFFDCEBFF),
        ambientTint = Color(0xFF0071E3),
        watchedBg = Color(0xFF1E7E34),
        watchedInk = Color(0xFFFFFFFF),
        unwatchedBg = Color(0x1A000000),
        unwatchedInk = Color(0xFF1D1D1F),
        favoriteTint = Color(0xFFFF2D55),
        ratingStarTint = Color(0xFFB45309),
        progressTrack = Color(0x33000000),
        progressFill = Color(0xFF0071E3),
        elevatedSurface = Color(0xFFFFFFFF),
        subtleBorder = Color(0x22000000),
    )

val appleTvColorSchemeSet =
    ColorSchemeSet(
        description = ThemePreset.APPLE_TV.displayName,
        seed = AppleTvColors.Blue,
        border = Color(0xFFFFFFFF),
        light = AppColorScheme(appleTvLightScheme, Color(0xFF1D1D1F), appleTvLightTokens),
        dark = AppColorScheme(appleTvDarkScheme, Color(0xFFFFFFFF), appleTvDarkTokens),
    )

// --- Plex Cinema ---

object PlexColors {
    val Drawer = Color(0xFF0E0F12)
    val Graphite = Color(0xFF141517)
    val Card = Color(0xFF1F2126)
    val Elevated = Color(0xFF2B2E35)
    val Highest = Color(0xFF363A43)
    val Divider = Color(0xFF2E3138)
    val Gold = Color(0xFFE5A00D)
    val GoldBright = Color(0xFFF5B82E)
    val GoldContainer = Color(0xFF3D2D0A)
    val GoldInk = Color(0xFFFFD573)
    val Ink = Color(0xFFF3F4F6)
    val Muted = Color(0xFFA0A6B2)
    val Ok = Color(0xFF4ADE80)
    val OkBg = Color(0xCC164A27)
    val Red = Color(0xFFEF4444)
}

val plexDarkScheme =
    darkColorScheme(
        primary = PlexColors.Gold,
        onPrimary = PlexColors.Graphite,
        primaryContainer = PlexColors.GoldContainer,
        onPrimaryContainer = PlexColors.GoldInk,
        inversePrimary = PlexColors.GoldBright,
        secondary = PlexColors.GoldBright,
        onSecondary = PlexColors.Graphite,
        secondaryContainer = PlexColors.Card,
        onSecondaryContainer = PlexColors.Ink,
        tertiary = PlexColors.Gold,
        onTertiary = PlexColors.Graphite,
        tertiaryContainer = PlexColors.Elevated,
        onTertiaryContainer = PlexColors.Ink,
        background = PlexColors.Graphite,
        onBackground = PlexColors.Ink,
        surface = PlexColors.Card,
        onSurface = PlexColors.Ink,
        surfaceVariant = PlexColors.Elevated,
        onSurfaceVariant = PlexColors.Muted,
        surfaceTint = PlexColors.Gold,
        inverseSurface = PlexColors.Ink,
        inverseOnSurface = PlexColors.Graphite,
        error = PlexColors.Red,
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFF5F1A1A),
        onErrorContainer = Color(0xFFFEE2E2),
        outline = PlexColors.Divider,
        outlineVariant = Color(0xFF25282E),
        scrim = Color(0xFF07080A),
        surfaceDim = PlexColors.Drawer,
        surfaceBright = PlexColors.Elevated,
        surfaceContainerLowest = PlexColors.Drawer,
        surfaceContainerLow = PlexColors.Graphite,
        surfaceContainer = PlexColors.Card,
        surfaceContainerHigh = PlexColors.Elevated,
        surfaceContainerHighest = PlexColors.Highest,
    )

val plexLightScheme =
    lightColorScheme(
        primary = Color(0xFFC68400),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFFFECC2),
        onPrimaryContainer = Color(0xFF3A2500),
        inversePrimary = PlexColors.Gold,
        secondary = Color(0xFF8C5D00),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFFFFFFF),
        onSecondaryContainer = Color(0xFF1A1B1E),
        tertiary = Color(0xFFC68400),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFEDEAE4),
        onTertiaryContainer = Color(0xFF1A1B1E),
        background = Color(0xFFF6F5F2),
        onBackground = Color(0xFF1A1B1E),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF1A1B1E),
        surfaceVariant = Color(0xFFE9E6DF),
        onSurfaceVariant = Color(0xFF52565E),
        surfaceTint = Color(0xFFC68400),
        inverseSurface = Color(0xFF1A1B1E),
        inverseOnSurface = Color(0xFFF6F5F2),
        error = Color(0xFFDC2626),
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFFFEE2E2),
        onErrorContainer = Color(0xFF450A0A),
        outline = Color(0xFFBEB9AF),
        outlineVariant = Color(0xFFDCD8D0),
        scrim = Color(0xFF07080A),
        surfaceDim = Color(0xFFE6E2DA),
        surfaceBright = Color(0xFFFFFFFF),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFFAF9F7),
        surfaceContainer = Color(0xFFF6F5F2),
        surfaceContainerHigh = Color(0xFFEAE7E1),
        surfaceContainerHighest = Color(0xFFE0DDD5),
    )

val plexDarkTokens =
    AppDesignTokens(
        preset = ThemePreset.PLEX,
        isDark = true,
        motif = ThemeMotif.PLEX_SPOTLIGHT,
        navActiveStyle = NavActiveIndicatorStyle.LEFT_ACCENT_BAR,
        drawerBackground = PlexColors.Drawer,
        drawerDivider = PlexColors.Divider,
        cardContainer = PlexColors.Card,
        cardBorderUnfocused = Color(0xFF2B2E35),
        focusBorder = PlexColors.GoldBright,
        focusBorderWidth = 2.dp,
        focusGlow = PlexColors.Gold.copy(alpha = 0.32f),
        focusGlowElevation = 12.dp,
        focusScale = 1.04f,
        cardCornerRadius = 8.dp,
        buttonCornerRadius = 8.dp,
        dialogCornerRadius = 16.dp,
        accent = PlexColors.Gold,
        onAccent = PlexColors.Graphite,
        accentMuted = PlexColors.GoldContainer,
        ambientTint = PlexColors.Gold,
        watchedBg = PlexColors.OkBg,
        watchedInk = PlexColors.Ok,
        unwatchedBg = Color(0xAA2B2E35),
        unwatchedInk = PlexColors.Ink,
        favoriteTint = Color(0xFFFF5A5F),
        ratingStarTint = PlexColors.GoldBright,
        progressTrack = Color(0x4DFFFFFF),
        progressFill = PlexColors.Gold,
        elevatedSurface = PlexColors.Card,
        subtleBorder = PlexColors.Divider,
    )

val plexLightTokens =
    AppDesignTokens(
        preset = ThemePreset.PLEX,
        isDark = false,
        motif = ThemeMotif.PLEX_SPOTLIGHT,
        navActiveStyle = NavActiveIndicatorStyle.LEFT_ACCENT_BAR,
        drawerBackground = Color(0xFFEFECE6),
        drawerDivider = Color(0xFFDCD8D0),
        cardContainer = Color(0xFFFFFFFF),
        cardBorderUnfocused = Color(0xFFDCD8D0),
        focusBorder = Color(0xFFC68400),
        focusBorderWidth = 2.dp,
        focusGlow = Color(0x33C68400),
        focusGlowElevation = 10.dp,
        focusScale = 1.04f,
        cardCornerRadius = 8.dp,
        buttonCornerRadius = 8.dp,
        dialogCornerRadius = 16.dp,
        accent = Color(0xFFC68400),
        onAccent = Color(0xFFFFFFFF),
        accentMuted = Color(0xFFFFECC2),
        ambientTint = Color(0xFFC68400),
        watchedBg = Color(0xFF15803D),
        watchedInk = Color(0xFFFFFFFF),
        unwatchedBg = Color(0xFFE9E6DF),
        unwatchedInk = Color(0xFF1A1B1E),
        favoriteTint = Color(0xFFE11D48),
        ratingStarTint = Color(0xFFB45309),
        progressTrack = Color(0x331A1B1E),
        progressFill = Color(0xFFC68400),
        elevatedSurface = Color(0xFFFFFFFF),
        subtleBorder = Color(0xFFDCD8D0),
    )

val plexColorSchemeSet =
    ColorSchemeSet(
        description = ThemePreset.PLEX.displayName,
        seed = PlexColors.Gold,
        border = PlexColors.GoldBright,
        light = AppColorScheme(plexLightScheme, PlexColors.Gold, plexLightTokens),
        dark = AppColorScheme(plexDarkScheme, PlexColors.GoldBright, plexDarkTokens),
    )

private data class StreamingPaletteSpec(
    val preset: ThemePreset,
    val motif: ThemeMotif,
    val navActiveStyle: NavActiveIndicatorStyle,
    val base: Color,
    val bg: Color,
    val bg2: Color,
    val bg3: Color,
    val bg4: Color,
    val line: Color,
    val ink: Color,
    val muted: Color,
    val accent: Color,
    val accent2: Color,
    val accentDeep: Color,
    val onAccent: Color,
    val focusBorder: Color,
    val focusBorderWidth: Dp,
    val focusGlow: Color,
    val focusGlowElevation: Dp = 12.dp,
    val focusScale: Float,
    val cardCornerRadius: Dp,
    val buttonCornerRadius: Dp,
    val dialogCornerRadius: Dp,
    val ambientTint: Color? = null,
    val ratingStarTint: Color = Color(0xFFFBBF24),
    val favoriteTint: Color = Color(0xFFFF4D6D),
    val errorDark: Color = Color(0xFFFF453A),
    val lightBg: Color,
    val lightSurface: Color,
    val lightSurfaceVariant: Color,
    val lightOnBg: Color,
    val lightOnSurfaceVariant: Color,
    val lightPrimary: Color,
    val lightSecondary: Color,
    val lightPrimaryContainer: Color,
    val lightOnPrimaryContainer: Color,
    val lightOutline: Color,
    val lightOutlineVariant: Color,
)

private fun buildStreamingColorSchemeSet(spec: StreamingPaletteSpec): ColorSchemeSet {
    val darkScheme =
        darkColorScheme(
            primary = spec.accent,
            onPrimary = spec.onAccent,
            primaryContainer = spec.accentDeep,
            onPrimaryContainer = spec.ink,
            inversePrimary = spec.accent2,
            secondary = spec.accent2,
            onSecondary = spec.onAccent,
            secondaryContainer = spec.bg2,
            onSecondaryContainer = spec.ink,
            tertiary = spec.accent2,
            onTertiary = spec.onAccent,
            tertiaryContainer = spec.bg3,
            onTertiaryContainer = spec.ink,
            background = spec.bg,
            onBackground = spec.ink,
            surface = spec.bg2,
            onSurface = spec.ink,
            surfaceVariant = spec.bg3,
            onSurfaceVariant = spec.muted,
            surfaceTint = if (spec.motif == ThemeMotif.APPLE_GLASS) Color.Transparent else spec.accent,
            inverseSurface = spec.ink,
            inverseOnSurface = spec.bg,
            error = spec.errorDark,
            onError = Color(0xFFFFFFFF),
            errorContainer = Color(0xFF5A1614),
            onErrorContainer = Color(0xFFFFD6D4),
            outline = spec.line,
            outlineVariant = spec.line.copy(alpha = 0.7f),
            scrim = Color(0xFF000000),
            surfaceDim = spec.base,
            surfaceBright = spec.bg3,
            surfaceContainerLowest = spec.base,
            surfaceContainerLow = spec.bg,
            surfaceContainer = spec.bg2,
            surfaceContainerHigh = spec.bg3,
            surfaceContainerHighest = spec.bg4,
        )

    val lightScheme =
        lightColorScheme(
            primary = spec.lightPrimary,
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = spec.lightPrimaryContainer,
            onPrimaryContainer = spec.lightOnPrimaryContainer,
            inversePrimary = spec.accent,
            secondary = spec.lightSecondary,
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = spec.lightSurface,
            onSecondaryContainer = spec.lightOnBg,
            tertiary = spec.lightPrimary,
            onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = spec.lightSurfaceVariant,
            onTertiaryContainer = spec.lightOnBg,
            background = spec.lightBg,
            onBackground = spec.lightOnBg,
            surface = spec.lightSurface,
            onSurface = spec.lightOnBg,
            surfaceVariant = spec.lightSurfaceVariant,
            onSurfaceVariant = spec.lightOnSurfaceVariant,
            surfaceTint = if (spec.motif == ThemeMotif.APPLE_GLASS) Color.Transparent else spec.lightPrimary,
            inverseSurface = spec.lightOnBg,
            inverseOnSurface = spec.lightBg,
            error = Color(0xFFDC2626),
            onError = Color(0xFFFFFFFF),
            errorContainer = Color(0xFFFEE2E2),
            onErrorContainer = Color(0xFF450A0A),
            outline = spec.lightOutline,
            outlineVariant = spec.lightOutlineVariant,
            scrim = Color(0xFF000000),
            surfaceDim = spec.lightSurfaceVariant,
            surfaceBright = Color(0xFFFFFFFF),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = spec.lightBg,
            surfaceContainer = spec.lightSurface,
            surfaceContainerHigh = spec.lightSurfaceVariant,
            surfaceContainerHighest = spec.lightOutlineVariant,
        )

    val darkTokens =
        AppDesignTokens(
            preset = spec.preset,
            isDark = true,
            motif = spec.motif,
            navActiveStyle = spec.navActiveStyle,
            drawerBackground = spec.base,
            drawerDivider = spec.line,
            cardContainer = spec.bg2,
            cardBorderUnfocused = spec.line,
            focusBorder = spec.focusBorder,
            focusBorderWidth = spec.focusBorderWidth,
            focusGlow = spec.focusGlow,
            focusGlowElevation = spec.focusGlowElevation,
            focusScale = spec.focusScale,
            cardCornerRadius = spec.cardCornerRadius,
            buttonCornerRadius = spec.buttonCornerRadius,
            dialogCornerRadius = spec.dialogCornerRadius,
            accent = spec.accent,
            onAccent = spec.onAccent,
            accentMuted = spec.accentDeep,
            ambientTint = spec.ambientTint ?: spec.accent,
            watchedBg = Color(0xCC164A27),
            watchedInk = Color(0xFF4ADE80),
            unwatchedBg = spec.bg3.copy(alpha = 0.72f),
            unwatchedInk = spec.ink,
            favoriteTint = spec.favoriteTint,
            ratingStarTint = spec.ratingStarTint,
            progressTrack = Color(0x4DFFFFFF),
            progressFill = spec.accent,
            elevatedSurface = spec.bg2,
            subtleBorder = spec.line,
        )

    val lightTokens =
        AppDesignTokens(
            preset = spec.preset,
            isDark = false,
            motif = spec.motif,
            navActiveStyle = spec.navActiveStyle,
            drawerBackground = spec.lightSurfaceVariant,
            drawerDivider = spec.lightOutlineVariant,
            cardContainer = spec.lightSurface,
            cardBorderUnfocused = spec.lightOutlineVariant,
            focusBorder = spec.lightPrimary,
            focusBorderWidth = spec.focusBorderWidth,
            focusGlow = spec.lightPrimary.copy(alpha = 0.25f),
            focusGlowElevation = 10.dp,
            focusScale = spec.focusScale,
            cardCornerRadius = spec.cardCornerRadius,
            buttonCornerRadius = spec.buttonCornerRadius,
            dialogCornerRadius = spec.dialogCornerRadius,
            accent = spec.lightPrimary,
            onAccent = Color(0xFFFFFFFF),
            accentMuted = spec.lightPrimaryContainer,
            ambientTint = spec.lightPrimary,
            watchedBg = Color(0xFF15803D),
            watchedInk = Color(0xFFFFFFFF),
            unwatchedBg = spec.lightSurfaceVariant,
            unwatchedInk = spec.lightOnBg,
            favoriteTint = Color(0xFFE11D48),
            ratingStarTint = Color(0xFFB45309),
            progressTrack = spec.lightOnBg.copy(alpha = 0.2f),
            progressFill = spec.lightPrimary,
            elevatedSurface = Color(0xFFFFFFFF),
            subtleBorder = spec.lightOutlineVariant,
        )

    return ColorSchemeSet(
        description = spec.preset.displayName,
        seed = spec.accent,
        border = spec.focusBorder,
        light = AppColorScheme(lightScheme, spec.lightPrimary, lightTokens),
        dark = AppColorScheme(darkScheme, spec.focusBorder, darkTokens),
    )
}

// --- Netflix ---

object NetflixColors {
    val Base = Color(0xFF0B0B0B)
    val Bg = Color(0xFF141414)
    val Bg2 = Color(0xFF1D1D1D)
    val Bg3 = Color(0xFF2A2A2A)
    val Bg4 = Color(0xFF383838)
    val Line = Color(0xFF2E2E2E)
    val Ink = Color(0xFFFFFFFF)
    val Muted = Color(0xFFB3B3B3)
    val Accent = Color(0xFFE50914)
    val Accent2 = Color(0xFFFF3D47)
    val AccentDeep = Color(0xFF5C080D)
}

val netflixColorSchemeSet =
    buildStreamingColorSchemeSet(
        StreamingPaletteSpec(
            preset = ThemePreset.NETFLIX,
            motif = ThemeMotif.PLEX_SPOTLIGHT,
            navActiveStyle = NavActiveIndicatorStyle.LEFT_ACCENT_BAR,
            base = NetflixColors.Base,
            bg = NetflixColors.Bg,
            bg2 = NetflixColors.Bg2,
            bg3 = NetflixColors.Bg3,
            bg4 = NetflixColors.Bg4,
            line = NetflixColors.Line,
            ink = NetflixColors.Ink,
            muted = NetflixColors.Muted,
            accent = NetflixColors.Accent,
            accent2 = NetflixColors.Accent2,
            accentDeep = NetflixColors.AccentDeep,
            onAccent = Color(0xFFFFFFFF),
            focusBorder = Color(0xFFFFFFFF),
            focusBorderWidth = 2.5.dp,
            focusGlow = Color(0x44E50914),
            focusScale = 1.05f,
            cardCornerRadius = 6.dp,
            buttonCornerRadius = 6.dp,
            dialogCornerRadius = 14.dp,
            lightBg = Color(0xFFF7F7F7),
            lightSurface = Color(0xFFFFFFFF),
            lightSurfaceVariant = Color(0xFFEAEAEA),
            lightOnBg = Color(0xFF141414),
            lightOnSurfaceVariant = Color(0xFF525252),
            lightPrimary = Color(0xFFC80812),
            lightSecondary = Color(0xFF99060E),
            lightPrimaryContainer = Color(0xFFFFDAD9),
            lightOnPrimaryContainer = Color(0xFF410002),
            lightOutline = Color(0xFFBDBDBD),
            lightOutlineVariant = Color(0xFFDADADA),
        ),
    )

// --- Prime Video ---

object PrimeVideoColors {
    val Base = Color(0xFF0A1016)
    val Bg = Color(0xFF0F171E)
    val Bg2 = Color(0xFF1A242F)
    val Bg3 = Color(0xFF243342)
    val Bg4 = Color(0xFF304356)
    val Line = Color(0xFF293A4A)
    val Ink = Color(0xFFF2F6FA)
    val Muted = Color(0xFF9FB4C7)
    val Accent = Color(0xFF00A8E1)
    val Accent2 = Color(0xFF4DC9F6)
    val AccentDeep = Color(0xFF09455E)
}

val primeVideoColorSchemeSet =
    buildStreamingColorSchemeSet(
        StreamingPaletteSpec(
            preset = ThemePreset.PRIME_VIDEO,
            motif = ThemeMotif.APPLE_GLASS,
            navActiveStyle = NavActiveIndicatorStyle.PILL_GLASS,
            base = PrimeVideoColors.Base,
            bg = PrimeVideoColors.Bg,
            bg2 = PrimeVideoColors.Bg2,
            bg3 = PrimeVideoColors.Bg3,
            bg4 = PrimeVideoColors.Bg4,
            line = PrimeVideoColors.Line,
            ink = PrimeVideoColors.Ink,
            muted = PrimeVideoColors.Muted,
            accent = PrimeVideoColors.Accent,
            accent2 = PrimeVideoColors.Accent2,
            accentDeep = PrimeVideoColors.AccentDeep,
            onAccent = Color(0xFF06131C),
            focusBorder = Color(0xFFFFFFFF),
            focusBorderWidth = 2.5.dp,
            focusGlow = Color(0x4700A8E1),
            focusScale = 1.04f,
            cardCornerRadius = 10.dp,
            buttonCornerRadius = 10.dp,
            dialogCornerRadius = 18.dp,
            lightBg = Color(0xFFF2F7FA),
            lightSurface = Color(0xFFFFFFFF),
            lightSurfaceVariant = Color(0xFFDDEAF2),
            lightOnBg = Color(0xFF0F171E),
            lightOnSurfaceVariant = Color(0xFF3B5166),
            lightPrimary = Color(0xFF007EB9),
            lightSecondary = Color(0xFF005E8C),
            lightPrimaryContainer = Color(0xFFD4F1FF),
            lightOnPrimaryContainer = Color(0xFF002B42),
            lightOutline = Color(0xFF9CB4C7),
            lightOutlineVariant = Color(0xFFCBDCE8),
        ),
    )

// --- Disney+ ---

object DisneyPlusColors {
    val Base = Color(0xFF040714)
    val Bg = Color(0xFF090D1A)
    val Bg2 = Color(0xFF1A1D29)
    val Bg3 = Color(0xFF252A3C)
    val Bg4 = Color(0xFF323952)
    val Line = Color(0xFF2B3147)
    val Ink = Color(0xFFF9F9F9)
    val Muted = Color(0xFFB0B8CC)
    val Accent = Color(0xFF0063E5)
    val Accent2 = Color(0xFF38A1FF)
    val AccentDeep = Color(0xFF0A2E66)
}

val disneyPlusColorSchemeSet =
    buildStreamingColorSchemeSet(
        StreamingPaletteSpec(
            preset = ThemePreset.DISNEY_PLUS,
            motif = ThemeMotif.APPLE_GLASS,
            navActiveStyle = NavActiveIndicatorStyle.PILL_GLASS,
            base = DisneyPlusColors.Base,
            bg = DisneyPlusColors.Bg,
            bg2 = DisneyPlusColors.Bg2,
            bg3 = DisneyPlusColors.Bg3,
            bg4 = DisneyPlusColors.Bg4,
            line = DisneyPlusColors.Line,
            ink = DisneyPlusColors.Ink,
            muted = DisneyPlusColors.Muted,
            accent = DisneyPlusColors.Accent,
            accent2 = DisneyPlusColors.Accent2,
            accentDeep = DisneyPlusColors.AccentDeep,
            onAccent = Color(0xFFFFFFFF),
            focusBorder = Color(0xFFF9F9F9),
            focusBorderWidth = 2.5.dp,
            focusGlow = Color(0x550063E5),
            focusScale = 1.05f,
            cardCornerRadius = 12.dp,
            buttonCornerRadius = 10.dp,
            dialogCornerRadius = 20.dp,
            ambientTint = DisneyPlusColors.Accent2,
            lightBg = Color(0xFFF3F6FC),
            lightSurface = Color(0xFFFFFFFF),
            lightSurfaceVariant = Color(0xFFE1E8F5),
            lightOnBg = Color(0xFF090D1A),
            lightOnSurfaceVariant = Color(0xFF3D4763),
            lightPrimary = Color(0xFF0055C4),
            lightSecondary = Color(0xFF003F94),
            lightPrimaryContainer = Color(0xFFD6E6FF),
            lightOnPrimaryContainer = Color(0xFF001C47),
            lightOutline = Color(0xFF9EAAC4),
            lightOutlineVariant = Color(0xFFCDE0FA),
        ),
    )

// --- YouTube ---

object YouTubeColors {
    val Base = Color(0xFF0A0A0A)
    val Bg = Color(0xFF0F0F0F)
    val Bg2 = Color(0xFF212121)
    val Bg3 = Color(0xFF2E2E2E)
    val Bg4 = Color(0xFF3D3D3D)
    val Line = Color(0xFF333333)
    val Ink = Color(0xFFF1F1F1)
    val Muted = Color(0xFFAAAAAA)
    val Accent = Color(0xFFFF0033)
    val Accent2 = Color(0xFFFF4D6D)
    val AccentDeep = Color(0xFF5C0A1B)
}

val youTubeColorSchemeSet =
    buildStreamingColorSchemeSet(
        StreamingPaletteSpec(
            preset = ThemePreset.YOUTUBE,
            motif = ThemeMotif.CLEAN,
            navActiveStyle = NavActiveIndicatorStyle.LEFT_ACCENT_BAR,
            base = YouTubeColors.Base,
            bg = YouTubeColors.Bg,
            bg2 = YouTubeColors.Bg2,
            bg3 = YouTubeColors.Bg3,
            bg4 = YouTubeColors.Bg4,
            line = YouTubeColors.Line,
            ink = YouTubeColors.Ink,
            muted = YouTubeColors.Muted,
            accent = YouTubeColors.Accent,
            accent2 = YouTubeColors.Accent2,
            accentDeep = YouTubeColors.AccentDeep,
            onAccent = Color(0xFFFFFFFF),
            focusBorder = Color(0xFFF1F1F1),
            focusBorderWidth = 2.5.dp,
            focusGlow = Color(0x3DFF0033),
            focusScale = 1.04f,
            cardCornerRadius = 12.dp,
            buttonCornerRadius = 10.dp,
            dialogCornerRadius = 16.dp,
            lightBg = Color(0xFFF9F9F9),
            lightSurface = Color(0xFFFFFFFF),
            lightSurfaceVariant = Color(0xFFEAEAEA),
            lightOnBg = Color(0xFF0F0F0F),
            lightOnSurfaceVariant = Color(0xFF555555),
            lightPrimary = Color(0xFFCC0000),
            lightSecondary = Color(0xFF990000),
            lightPrimaryContainer = Color(0xFFFFDAD9),
            lightOnPrimaryContainer = Color(0xFF410002),
            lightOutline = Color(0xFFBBBBBB),
            lightOutlineVariant = Color(0xFFDCDCDC),
        ),
    )

// --- Jellyfin ---

object JellyfinColors {
    val Base = Color(0xFF0B0B0F)
    val Bg = Color(0xFF101016)
    val Bg2 = Color(0xFF1C1C24)
    val Bg3 = Color(0xFF282834)
    val Bg4 = Color(0xFF363646)
    val Line = Color(0xFF2E2E3D)
    val Ink = Color(0xFFF3F4F8)
    val Muted = Color(0xFFB0B3C6)
    val Accent = Color(0xFF00A4DC)
    val Accent2 = Color(0xFFAA5CC3)
    val AccentDeep = Color(0xFF0B465E)
}

val jellyfinColorSchemeSet =
    buildStreamingColorSchemeSet(
        StreamingPaletteSpec(
            preset = ThemePreset.JELLYFIN,
            motif = ThemeMotif.PLEX_SPOTLIGHT,
            navActiveStyle = NavActiveIndicatorStyle.LEFT_ACCENT_BAR,
            base = JellyfinColors.Base,
            bg = JellyfinColors.Bg,
            bg2 = JellyfinColors.Bg2,
            bg3 = JellyfinColors.Bg3,
            bg4 = JellyfinColors.Bg4,
            line = JellyfinColors.Line,
            ink = JellyfinColors.Ink,
            muted = JellyfinColors.Muted,
            accent = JellyfinColors.Accent,
            accent2 = JellyfinColors.Accent2,
            accentDeep = JellyfinColors.AccentDeep,
            onAccent = Color(0xFF06141C),
            focusBorder = Color(0xFF5CD6FF),
            focusBorderWidth = 2.dp,
            focusGlow = Color(0x47AA5CC3),
            focusScale = 1.04f,
            cardCornerRadius = 8.dp,
            buttonCornerRadius = 8.dp,
            dialogCornerRadius = 16.dp,
            lightBg = Color(0xFFF4F6FA),
            lightSurface = Color(0xFFFFFFFF),
            lightSurfaceVariant = Color(0xFFE3E7F0),
            lightOnBg = Color(0xFF101016),
            lightOnSurfaceVariant = Color(0xFF474A5E),
            lightPrimary = Color(0xFF007EA8),
            lightSecondary = Color(0xFF833D9E),
            lightPrimaryContainer = Color(0xFFD4F1FC),
            lightOnPrimaryContainer = Color(0xFF002B3D),
            lightOutline = Color(0xFFA8AEC2),
            lightOutlineVariant = Color(0xFFD2D7E5),
        ),
    )

// --- GigVault Stage Light ---

object GigVaultStageColors {
    val Base = Color(0xFF07090E)
    val Bg = Color(0xFF090B10)
    val Bg2 = Color(0xFF121723)
    val Bg3 = Color(0xFF192030)
    val Bg4 = Color(0xFF212A3E)
    val Line = Color(0xFF232C3F)
    val Ink = Color(0xFFF5F7FB)
    val Muted = Color(0xFF9AA6BA)
    val Accent = Color(0xFFF59E0B)
    val Accent2 = Color(0xFFFBBF24)
    val AccentDeep = Color(0xFF3F2808)
}

val gigVaultStageColorSchemeSet =
    buildStreamingColorSchemeSet(
        StreamingPaletteSpec(
            preset = ThemePreset.GIGVAULT_STAGE,
            motif = ThemeMotif.PLEX_SPOTLIGHT,
            navActiveStyle = NavActiveIndicatorStyle.LEFT_ACCENT_BAR,
            base = GigVaultStageColors.Base,
            bg = GigVaultStageColors.Bg,
            bg2 = GigVaultStageColors.Bg2,
            bg3 = GigVaultStageColors.Bg3,
            bg4 = GigVaultStageColors.Bg4,
            line = GigVaultStageColors.Line,
            ink = GigVaultStageColors.Ink,
            muted = GigVaultStageColors.Muted,
            accent = GigVaultStageColors.Accent,
            accent2 = GigVaultStageColors.Accent2,
            accentDeep = GigVaultStageColors.AccentDeep,
            onAccent = Color(0xFF090B10),
            focusBorder = Color(0xFFFFFFFF),
            focusBorderWidth = 2.dp,
            focusGlow = Color(0x59F59E0B),
            focusScale = 1.045f,
            cardCornerRadius = 12.dp,
            buttonCornerRadius = 10.dp,
            dialogCornerRadius = 20.dp,
            lightBg = Color(0xFFF8F9FC),
            lightSurface = Color(0xFFFFFFFF),
            lightSurfaceVariant = Color(0xFFE9EDF5),
            lightOnBg = Color(0xFF090B10),
            lightOnSurfaceVariant = Color(0xFF475569),
            lightPrimary = Color(0xFFD97706),
            lightSecondary = Color(0xFFB45309),
            lightPrimaryContainer = Color(0xFFFEF3C7),
            lightOnPrimaryContainer = Color(0xFF451A03),
            lightOutline = Color(0xFF94A3B8),
            lightOutlineVariant = Color(0xFFCBD5E1),
        ),
    )

fun defaultDesignTokens(
    colorScheme: ColorScheme,
    border: Color?,
    preset: ThemePreset = ThemePreset.CLASSIC,
): AppDesignTokens {
    val isDark = colorScheme.background.luminance() < 0.5f
    val focusColor = border ?: colorScheme.inversePrimary
    return AppDesignTokens(
        preset = preset,
        isDark = isDark,
        motif = ThemeMotif.CLEAN,
        navActiveStyle = NavActiveIndicatorStyle.DEFAULT,
        drawerBackground = colorScheme.surfaceContainerLowest,
        drawerDivider = colorScheme.outlineVariant,
        cardContainer = colorScheme.secondaryContainer,
        cardBorderUnfocused = colorScheme.outlineVariant.copy(alpha = 0.65f),
        focusBorder = focusColor,
        focusBorderWidth = 2.dp,
        focusGlow = focusColor.copy(alpha = 0.25f),
        focusGlowElevation = 10.dp,
        focusScale = 1.04f,
        cardCornerRadius = 10.dp,
        buttonCornerRadius = 10.dp,
        dialogCornerRadius = 18.dp,
        accent = colorScheme.primary,
        onAccent = colorScheme.onPrimary,
        accentMuted = colorScheme.primaryContainer,
        ambientTint = colorScheme.primary,
        watchedBg = if (isDark) Color(0xCC1B5E3A) else Color(0xFF1E7E34),
        watchedInk = if (isDark) Color(0xFF69F0AE) else Color(0xFFFFFFFF),
        unwatchedBg = colorScheme.surfaceVariant.copy(alpha = 0.85f),
        unwatchedInk = colorScheme.onSurfaceVariant,
        favoriteTint = Color(0xFFFF5252),
        ratingStarTint = if (isDark) Color(0xFFFFD54F) else Color(0xFFB45309),
        progressTrack = if (isDark) Color(0x4DFFFFFF) else Color(0x33000000),
        progressFill = colorScheme.primary,
        elevatedSurface = colorScheme.surfaceContainerHigh,
        subtleBorder = colorScheme.outlineVariant,
    )
}

fun builtInThemePresets(): List<BuiltInThemeDefinition> =
    listOf(
        BuiltInThemeDefinition(
            preset = ThemePreset.STASH_UI_MIDNIGHT,
            colorSchemeSet = stashUiMidnightColorSchemeSet,
            swatchColors = listOf(StashMidnightColors.Bg, StashMidnightColors.Cyan, StashMidnightColors.Indigo),
        ),
        BuiltInThemeDefinition(
            preset = ThemePreset.STASH_UI_PLUM,
            colorSchemeSet = stashUiColorSchemeSet,
            swatchColors = listOf(StashUiColors.Bg, StashUiColors.Pink, StashUiColors.Shine),
        ),
        BuiltInThemeDefinition(
            preset = ThemePreset.STASH_UI_OLED_BLACK,
            colorSchemeSet = stashUiOledColorSchemeSet,
            swatchColors = listOf(StashOledColors.Bg, StashOledColors.Accent, StashOledColors.Ok),
        ),
        BuiltInThemeDefinition(
            preset = ThemePreset.STASH_UI_FOREST,
            colorSchemeSet = stashUiForestColorSchemeSet,
            swatchColors = listOf(StashForestColors.Bg, StashForestColors.Accent, StashForestColors.Ok),
        ),
        BuiltInThemeDefinition(
            preset = ThemePreset.STASH_UI_EMBER,
            colorSchemeSet = stashUiEmberColorSchemeSet,
            swatchColors = listOf(StashEmberColors.Bg, StashEmberColors.Accent, StashEmberColors.AccentBright),
        ),
        BuiltInThemeDefinition(
            preset = ThemePreset.STASH_UI_OCEAN,
            colorSchemeSet = stashUiOceanColorSchemeSet,
            swatchColors = listOf(StashOceanColors.Bg, StashOceanColors.Accent, StashOceanColors.Ok),
        ),
        BuiltInThemeDefinition(
            preset = ThemePreset.STASH_UI_VIOLET,
            colorSchemeSet = stashUiVioletColorSchemeSet,
            swatchColors = listOf(StashVioletColors.Bg, StashVioletColors.Accent, StashVioletColors.AccentBright),
        ),
        BuiltInThemeDefinition(
            preset = ThemePreset.STASH_UI_CLASSIC,
            colorSchemeSet = stashUiClassicColorSchemeSet,
            swatchColors = listOf(StashClassicUiColors.Bg, StashClassicUiColors.Accent, StashClassicUiColors.Accent2),
        ),
        BuiltInThemeDefinition(
            preset = ThemePreset.NETFLIX,
            colorSchemeSet = netflixColorSchemeSet,
            swatchColors = listOf(NetflixColors.Bg, NetflixColors.Accent, Color(0xFFFFFFFF)),
        ),
        BuiltInThemeDefinition(
            preset = ThemePreset.PRIME_VIDEO,
            colorSchemeSet = primeVideoColorSchemeSet,
            swatchColors = listOf(PrimeVideoColors.Bg, PrimeVideoColors.Accent, Color(0xFFFFFFFF)),
        ),
        BuiltInThemeDefinition(
            preset = ThemePreset.APPLE_TV,
            colorSchemeSet = appleTvColorSchemeSet,
            swatchColors = listOf(AppleTvColors.Obsidian, Color(0xFFFFFFFF), AppleTvColors.Blue),
        ),
        BuiltInThemeDefinition(
            preset = ThemePreset.DISNEY_PLUS,
            colorSchemeSet = disneyPlusColorSchemeSet,
            swatchColors = listOf(DisneyPlusColors.Bg, DisneyPlusColors.Accent, DisneyPlusColors.Accent2),
        ),
        BuiltInThemeDefinition(
            preset = ThemePreset.PLEX,
            colorSchemeSet = plexColorSchemeSet,
            swatchColors = listOf(PlexColors.Graphite, PlexColors.Gold, PlexColors.GoldBright),
        ),
        BuiltInThemeDefinition(
            preset = ThemePreset.YOUTUBE,
            colorSchemeSet = youTubeColorSchemeSet,
            swatchColors = listOf(YouTubeColors.Bg, YouTubeColors.Accent, Color(0xFFF1F1F1)),
        ),
        BuiltInThemeDefinition(
            preset = ThemePreset.JELLYFIN,
            colorSchemeSet = jellyfinColorSchemeSet,
            swatchColors = listOf(JellyfinColors.Bg, JellyfinColors.Accent, JellyfinColors.Accent2),
        ),
        BuiltInThemeDefinition(
            preset = ThemePreset.GIGVAULT_STAGE,
            colorSchemeSet = gigVaultStageColorSchemeSet,
            swatchColors = listOf(GigVaultStageColors.Bg, GigVaultStageColors.Accent, GigVaultStageColors.Accent2),
        ),
        BuiltInThemeDefinition(
            preset = ThemePreset.CLASSIC,
            colorSchemeSet = com.github.damontecres.stashapp.ui.defaultColorSchemeSet,
            swatchColors = listOf(backgroundDark, primaryDark, inversePrimaryDark),
        ),
    )

fun resolveEffectiveThemeName(
    savedThemeName: String?,
    musicEventsMode: Boolean,
): String? =
    if (musicEventsMode && isDefaultThemeName(savedThemeName)) {
        GIGVAULT_STAGE_THEME_NAME
    } else {
        savedThemeName
    }

fun resolveBuiltInTheme(themeName: String?): BuiltInThemeDefinition? {
    val all = builtInThemePresets()
    if (isDefaultThemeName(themeName)) {
        return all.first { it.preset == ThemePreset.STASH_UI_MIDNIGHT }
    }
    return all.firstOrNull { it.preset.id.equals(themeName, ignoreCase = true) }
}

val LocalAppDesignTokens = compositionLocalOf { stashUiMidnightDarkTokens }

/**
 * Overscan-safe area for 10-foot layouts: 5% of a 960x540 dp TV screen.
 *
 * Interactive and text content must stay at least [horizontal] from the left/right edges and
 * [vertical] from the top/bottom edges. Full-bleed backgrounds and hero art may extend past it.
 * The nav drawer rail pads its items by [horizontal], so the rail already provides the left inset
 * for drawer pages (content next to it needs no extra start padding).
 * Mirrored for legacy View layouts by `@dimen/safe_area_horizontal` / `@dimen/safe_area_vertical`.
 */
object SafeArea {
    val horizontal: Dp = 48.dp
    val vertical: Dp = 27.dp
}

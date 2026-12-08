package com.github.damontecres.stashapp.ui.theme

import android.content.Context
import android.os.Build
import android.util.Log
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import com.github.damontecres.stashapp.ui.AppColorScheme
import com.github.damontecres.stashapp.ui.ColorSchemeSet

private const val TAG = "DynamicColor"

const val DYNAMIC_MONET_THEME_NAME = "material_you_dynamic"

fun isDynamicThemeName(themeName: String?): Boolean =
    themeName.equals(DYNAMIC_MONET_THEME_NAME, ignoreCase = true)

/**
 * Extracts a Material You (Monet) dynamic [ColorScheme] from the system wallpaper on API 31+ (Android 12+).
 * Returns `null` on older Android versions or if dynamic color extraction fails.
 */
fun dynamicColorScheme(
    context: Context,
    isDark: Boolean,
): ColorScheme? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
    return try {
        if (isDark) {
            dynamicDarkColorScheme(context)
        } else {
            dynamicLightColorScheme(context)
        }
    } catch (e: Exception) {
        Log.w(TAG, "Failed to extract dynamic color scheme", e)
        null
    }
}

/**
 * Builds a [ColorSchemeSet] backed by Material You (Monet) dynamic colors on API 31+.
 * Returns `null` on older Android versions or if dynamic color extraction fails.
 */
fun dynamicColorSchemeSet(context: Context): ColorSchemeSet? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
    val light = dynamicColorScheme(context, isDark = false) ?: return null
    val dark = dynamicColorScheme(context, isDark = true) ?: return null
    return ColorSchemeSet(
        description = "Material You (Dynamic)",
        seed = dark.primary,
        border = dark.inversePrimary,
        light = AppColorScheme(light, light.inversePrimary),
        dark = AppColorScheme(dark, dark.inversePrimary),
    )
}

fun dynamicThemeDefinition(context: Context): BuiltInThemeDefinition? {
    val schemeSet = dynamicColorSchemeSet(context) ?: return null
    val dark = schemeSet.dark.colorScheme
    return BuiltInThemeDefinition(
        preset = ThemePreset.MATERIAL_YOU_DYNAMIC,
        colorSchemeSet = schemeSet,
        swatchColors =
            listOf(
                dark.background,
                dark.primary,
                dark.secondary,
                dark.tertiary,
            ),
    )
}

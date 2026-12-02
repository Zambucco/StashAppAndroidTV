package com.github.damontecres.stashapp.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.github.damontecres.stashapp.R
import androidx.compose.material3.Typography as M3Typography
import androidx.tv.material3.Typography as TvTypography

const val TABULAR_NUMS = "tnum"

private val BaseSans =
    FontFamily(
        Font(R.font.barlow_semi_condensed_regular, FontWeight.Normal),
        Font(R.font.barlow_semi_condensed_medium, FontWeight.Medium),
        Font(R.font.barlow_semi_condensed_semibold, FontWeight.SemiBold),
        Font(R.font.barlow_semi_condensed_bold, FontWeight.Bold),
        Font(R.font.barlow_semi_condensed_bold, FontWeight.ExtraBold),
    )

private val DisplayLargeStyle =
    TextStyle(
        fontFamily = BaseSans,
        fontWeight = FontWeight.Bold,
        fontSize = 48.sp,
        lineHeight = 52.sp,
        letterSpacing = (-1.0).sp,
    )

private val DisplayMediumStyle =
    TextStyle(
        fontFamily = BaseSans,
        fontWeight = FontWeight.Bold,
        fontSize = 36.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.8).sp,
    )

private val DisplaySmallStyle =
    TextStyle(
        fontFamily = BaseSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.5).sp,
    )

private val HeadlineLargeStyle =
    TextStyle(
        fontFamily = BaseSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 26.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.5).sp,
    )

private val HeadlineMediumStyle =
    TextStyle(
        fontFamily = BaseSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.3).sp,
    )

private val HeadlineSmallStyle =
    TextStyle(
        fontFamily = BaseSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.2).sp,
    )

// Disciplined 3-size body scale across page bodies:
// 20.sp (section headings) -> 15.sp (card titles / primary labels) -> 13.sp / 12.sp (body & compact metadata)
private val TitleLargeStyle =
    TextStyle(
        fontFamily = BaseSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.2).sp,
    )

private val TitleMediumStyle =
    TextStyle(
        fontFamily = BaseSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp,
    )

private val TitleSmallStyle =
    TextStyle(
        fontFamily = BaseSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.1.sp,
    )

private val BodyLargeStyle =
    TextStyle(
        fontFamily = BaseSans,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.sp,
    )

private val BodyMediumStyle =
    TextStyle(
        fontFamily = BaseSans,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp,
        letterSpacing = 0.1.sp,
    )

private val BodySmallStyle =
    TextStyle(
        fontFamily = BaseSans,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.15.sp,
    )

private val LabelLargeStyle =
    TextStyle(
        fontFamily = BaseSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.1.sp,
        fontFeatureSettings = TABULAR_NUMS,
    )

private val LabelMediumStyle =
    TextStyle(
        fontFamily = BaseSans,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.15.sp,
        fontFeatureSettings = TABULAR_NUMS,
    )

private val LabelSmallStyle =
    TextStyle(
        fontFamily = BaseSans,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.2.sp,
        fontFeatureSettings = TABULAR_NUMS,
    )

val AppTvTypography =
    TvTypography(
        displayLarge = DisplayLargeStyle,
        displayMedium = DisplayMediumStyle,
        displaySmall = DisplaySmallStyle,
        headlineLarge = HeadlineLargeStyle,
        headlineMedium = HeadlineMediumStyle,
        headlineSmall = HeadlineSmallStyle,
        titleLarge = TitleLargeStyle,
        titleMedium = TitleMediumStyle,
        titleSmall = TitleSmallStyle,
        bodyLarge = BodyLargeStyle,
        bodyMedium = BodyMediumStyle,
        bodySmall = BodySmallStyle,
        labelLarge = LabelLargeStyle,
        labelMedium = LabelMediumStyle,
        labelSmall = LabelSmallStyle,
    )

val AppM3Typography =
    M3Typography(
        displayLarge = DisplayLargeStyle,
        displayMedium = DisplayMediumStyle,
        displaySmall = DisplaySmallStyle,
        headlineLarge = HeadlineLargeStyle,
        headlineMedium = HeadlineMediumStyle,
        headlineSmall = HeadlineSmallStyle,
        titleLarge = TitleLargeStyle,
        titleMedium = TitleMediumStyle,
        titleSmall = TitleSmallStyle,
        bodyLarge = BodyLargeStyle,
        bodyMedium = BodyMediumStyle,
        bodySmall = BodySmallStyle,
        labelLarge = LabelLargeStyle,
        labelMedium = LabelMediumStyle,
        labelSmall = LabelSmallStyle,
    )

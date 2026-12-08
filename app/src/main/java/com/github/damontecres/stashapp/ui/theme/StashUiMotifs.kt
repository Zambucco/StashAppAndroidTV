package com.github.damontecres.stashapp.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import kotlin.math.hypot
import kotlin.math.tan

fun Modifier.themeAmbientBackground(tokens: AppDesignTokens): Modifier =
    when (tokens.motif) {
        ThemeMotif.STASH_HALFTONE -> {
            drawBehind {
                val spacing = 12.dp.toPx()
                val radius = 1.3.dp.toPx()
                val startX = size.width * 0.35f
                val endY = size.height * 0.55f
                val maxDist = hypot(size.width - startX, endY).coerceAtLeast(1f)
                var y = spacing * 0.5f
                while (y <= endY) {
                    var x = startX
                    while (x <= size.width) {
                        val dist = hypot(size.width - x, y)
                        val falloff = (1f - (dist / maxDist)).coerceIn(0f, 1f)
                        if (falloff > 0.02f) {
                            drawCircle(
                                color = tokens.ambientTint.copy(alpha = 0.14f * falloff * falloff),
                                radius = radius,
                                center = Offset(x, y),
                            )
                        }
                        x += spacing
                    }
                    y += spacing
                }
            }
        }

        ThemeMotif.APPLE_GLASS -> {
            drawBehind {
                drawRect(
                    brush =
                        Brush.radialGradient(
                            colors =
                                listOf(
                                    tokens.ambientTint.copy(alpha = if (tokens.isDark) 0.06f else 0.04f),
                                    Color.Transparent,
                                ),
                            center = Offset(size.width * 0.5f, 0f),
                            radius = size.maxDimension * 0.75f,
                        ),
                )
            }
        }

        ThemeMotif.PLEX_SPOTLIGHT -> {
            drawBehind {
                drawRect(
                    brush =
                        Brush.radialGradient(
                            colors =
                                listOf(
                                    tokens.ambientTint.copy(alpha = if (tokens.isDark) 0.11f else 0.07f),
                                    Color.Transparent,
                                ),
                            center = Offset(size.width * 0.88f, size.height * 0.08f),
                            radius = size.maxDimension * 0.7f,
                        ),
                )
            }
        }

        ThemeMotif.CLEAN -> this
    }

fun Modifier.stashUiHalftoneBackground(enabled: Boolean): Modifier =
    if (!enabled) {
        this
    } else {
        themeAmbientBackground(stashUiMidnightDarkTokens)
    }

@Composable
fun StashUiHatchedBar(
    modifier: Modifier = Modifier,
    stripeColor: Color = LocalAppDesignTokens.current.accent,
) {
    Canvas(modifier = modifier) {
        clipRect {
            val strokeWidth = 2.dp.toPx()
            val step = 5.dp.toPx()
            val dx = size.height / tan(Math.toRadians(60.0)).toFloat()
            var x = -dx - step
            while (x <= size.width + dx + step) {
                drawLine(
                    color = stripeColor,
                    start = Offset(x, size.height),
                    end = Offset(x + dx, 0f),
                    strokeWidth = strokeWidth,
                )
                x += step
            }
        }
    }
}

@Composable
fun StashUiBrandMark(
    modifier: Modifier = Modifier,
    accentColor: Color = LocalAppDesignTokens.current.accent,
    textColor: Color = MaterialTheme.colorScheme.onBackground,
) {
    Box(
        modifier =
            modifier.graphicsLayer {
                rotationZ = -6f
            },
    ) {
        StashUiHatchedBar(
            modifier =
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(top = 8.dp, start = 12.dp)
                    .width(72.dp)
                    .height(14.dp),
            stripeColor = accentColor,
        )
        Text(
            text = "STASH",
            color = textColor,
            fontSize = 24.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.8.sp,
            modifier = Modifier.padding(end = 6.dp, bottom = 3.dp),
        )
    }
}

@Composable
fun ThemeBrandMark(
    tokens: AppDesignTokens,
    modifier: Modifier = Modifier,
) {
    when (tokens.preset) {
        ThemePreset.MATERIAL_YOU_DYNAMIC,
        ThemePreset.STASH_UI_PLUM,
        ThemePreset.STASH_UI_MIDNIGHT,
        ThemePreset.STASH_UI_OLED_BLACK,
        ThemePreset.STASH_UI_FOREST,
        ThemePreset.STASH_UI_EMBER,
        ThemePreset.STASH_UI_OCEAN,
        ThemePreset.STASH_UI_VIOLET,
        ThemePreset.STASH_UI_CLASSIC,
        -> {
            StashUiBrandMark(
                modifier = modifier,
                accentColor = tokens.accent,
                textColor = MaterialTheme.colorScheme.onBackground,
            )
        }

        ThemePreset.APPLE_TV -> {
            Row(
                modifier = modifier,
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier =
                        Modifier
                            .background(
                                color = tokens.accent.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(7.dp),
                            ).padding(horizontal = 7.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = "TV",
                        color = tokens.accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.4.sp,
                    )
                }
                Text(
                    text = "Stash",
                    color = MaterialTheme.colorScheme.onBackground,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.6).sp,
                )
            }
        }

        ThemePreset.PLEX -> {
            Row(
                modifier = modifier,
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier =
                        Modifier
                            .width(4.dp)
                            .height(20.dp)
                            .background(tokens.accent, RoundedCornerShape(2.dp)),
                )
                Text(
                    text = "STASH",
                    color = MaterialTheme.colorScheme.onBackground,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.8.sp,
                )
            }
        }

        ThemePreset.NETFLIX -> {
            Row(
                modifier = modifier,
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier =
                        Modifier
                            .width(5.dp)
                            .height(22.dp)
                            .background(tokens.accent, RoundedCornerShape(2.dp)),
                )
                Text(
                    text = "STASH",
                    color = MaterialTheme.colorScheme.onBackground,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.6.sp,
                )
            }
        }

        ThemePreset.PRIME_VIDEO -> {
            Row(
                modifier = modifier,
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier =
                        Modifier
                            .background(
                                color = tokens.accent.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(7.dp),
                            ).padding(horizontal = 7.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = "prime",
                        color = tokens.accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.3.sp,
                    )
                }
                Text(
                    text = "Stash",
                    color = MaterialTheme.colorScheme.onBackground,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.4).sp,
                )
            }
        }

        ThemePreset.DISNEY_PLUS -> {
            Row(
                modifier = modifier,
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "STASH",
                    color = MaterialTheme.colorScheme.onBackground,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.9.sp,
                )
                Text(
                    text = "+",
                    color = tokens.accent,
                    fontSize = 23.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
            }
        }

        ThemePreset.YOUTUBE -> {
            Row(
                modifier = modifier,
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier =
                        Modifier
                            .background(
                                color = tokens.accent,
                                shape = RoundedCornerShape(6.dp),
                            ).padding(horizontal = 7.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = "▶",
                        color = tokens.onAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text(
                    text = "Stash",
                    color = MaterialTheme.colorScheme.onBackground,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp,
                )
            }
        }

        ThemePreset.JELLYFIN -> {
            Row(
                modifier = modifier,
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Box(
                        modifier =
                            Modifier
                                .width(7.dp)
                                .height(16.dp)
                                .background(Color(0xFFAA5CC3), RoundedCornerShape(4.dp)),
                    )
                    Box(
                        modifier =
                            Modifier
                                .width(7.dp)
                                .height(16.dp)
                                .background(tokens.accent, RoundedCornerShape(4.dp)),
                    )
                }
                Text(
                    text = "STASH",
                    color = MaterialTheme.colorScheme.onBackground,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.7.sp,
                )
            }
        }

        ThemePreset.CLASSIC -> {
            Text(
                text = "Stash",
                color = MaterialTheme.colorScheme.onBackground,
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.4).sp,
                modifier = modifier,
            )
        }
    }
}

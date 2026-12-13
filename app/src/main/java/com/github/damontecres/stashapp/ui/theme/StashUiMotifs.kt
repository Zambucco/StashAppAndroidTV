package com.github.damontecres.stashapp.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.clip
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
    // Each edition shows its own logo + name (Stashoid / GigVault), whatever theme is chosen
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        androidx.compose.foundation.Image(
            painter = androidx.compose.ui.res.painterResource(com.github.damontecres.stashapp.R.drawable.brand_logo),
            contentDescription = null,
            modifier =
                Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(6.dp)),
        )
        Text(
            text = androidx.compose.ui.res.stringResource(com.github.damontecres.stashapp.R.string.app_name),
            color = MaterialTheme.colorScheme.onBackground,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

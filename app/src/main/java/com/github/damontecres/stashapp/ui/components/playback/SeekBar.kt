package com.github.damontecres.stashapp.ui.components.playback

/*
 * Modified from https://github.com/android/tv-samples
 *
 * Copyright 2023 Google LLC
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import coil3.compose.AsyncImage
import com.github.damontecres.stashapp.ui.theme.LocalAppDesignTokens
import com.github.damontecres.stashapp.ui.util.handleDPadKeyEvents

@Composable
fun SeekBarImpl(
    progress: Float,
    bufferedProgress: Float,
    duration: Long,
    onSeek: (seekProgress: Float) -> Unit,
    controllerViewState: ControllerViewState,
    modifier: Modifier = Modifier,
    intervals: Int = 10,
    previewImageUrl: String? = null,
    aspectRatio: Float = 16f / 9,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    markers: List<BasicMarker> = emptyList(),
    heatmapUrl: String? = null,
    onSnapMarker: (BasicMarker?) -> Unit = {},
    /** Active A-B loop as fractions of the duration, drawn as a translucent band with an "A–B" label (G12) */
    loopRange: Pair<Float, Float>? = null,
) {
    val isFocused by interactionSource.collectIsFocusedAsState()
    val tokens = LocalAppDesignTokens.current
    val color = tokens.progressFill
    val animatedIndicatorHeight by animateDpAsState(
        targetValue = 6.dp.times((if (isFocused) 2f else 1f)),
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
    )
    var hasSeeked by remember { mutableStateOf(false) }
    var seekProgress by remember { mutableFloatStateOf(progress) }
    val progressToUse = if (isFocused && hasSeeked) seekProgress else progress
    LaunchedEffect(isFocused) {
        if (!isFocused) {
            hasSeeked = false
            onSnapMarker(null)
        }
    }

    // Precomputed once per marker list/duration so drawing many markers does not allocate per frame
    val fractions = remember(markers, duration) { markerFractions(markers, duration) }
    val fractionColors = remember(fractions) { fractions.map { Color(it.color) } }

    val offset = 1f / intervals

    // Move by one interval, then snap to a nearby marker start in the direction of travel
    val stepTo: (Float, Boolean) -> Unit = { target, forward ->
        val (newProgress, snapped) = seekStepWithSnap(progressToUse, target, forward, duration, markers)
        seekProgress = newProgress
        hasSeeked = true
        onSnapMarker(snapped)
        onSeek(seekProgress)
    }

    val handleSeekEventModifier =
        Modifier.handleDPadKeyEvents(
            onCenter = {
                controllerViewState.pulseControls()
                onSeek(seekProgress)
            },
            onLeft = {
                controllerViewState.pulseControls()
                stepTo(progressToUse - offset, false)
            },
            onRight = {
                controllerViewState.pulseControls()
                stepTo(progressToUse + offset, true)
            },
        )

    Column(
        modifier = Modifier,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (loopRange != null) {
            // Not focusable: a small "A–B" pill above the start of the loop band
            Text(
                text = "A–B",
                color = Color.Black,
                style = MaterialTheme.typography.labelSmall,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .layout { measurable, constraints ->
                            val placeable = measurable.measure(constraints.copy(minWidth = 0))
                            layout(constraints.maxWidth, placeable.height) {
                                val x =
                                    (constraints.maxWidth * loopRange.first).toInt()
                                        .coerceIn(0, (constraints.maxWidth - placeable.width).coerceAtLeast(0))
                                placeable.placeRelative(x, 0)
                            }
                        }.padding(start = 4.dp)
                        .background(LoopBandColor, RoundedCornerShape(4.dp))
                        .padding(horizontal = 4.dp),
            )
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (heatmapUrl != null) {
                // Interactive (funscript) heatmap band behind the track, not focusable
                AsyncImage(
                    model = heatmapUrl,
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    alpha = 0.6f,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp)
                            .height(animatedIndicatorHeight + 4.dp),
                )
            }
            Canvas(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(animatedIndicatorHeight)
                        .padding(horizontal = 4.dp)
                        .then(handleSeekEventModifier)
                        .focusable(interactionSource = interactionSource),
                onDraw = {
                    val yOffset = size.height.div(2)
                    drawLine(
                        color = color.copy(alpha = 0.15f),
                        start = Offset(x = 0f, y = yOffset),
                        end = Offset(x = size.width, y = yOffset),
                        strokeWidth = size.height,
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        color = color.copy(alpha = 0.50f),
                        start = Offset(x = 0f, y = yOffset),
                        end =
                            Offset(
                                x = size.width.times(bufferedProgress),
                                y = yOffset,
                            ),
                        strokeWidth = size.height,
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        color = color,
                        start = Offset(x = 0f, y = yOffset),
                        end =
                            Offset(
//                        x = size.width.times(if (isSelected) seekProgress else progress),
                                x = size.width.times(progressToUse),
                                y = yOffset,
                            ),
                        strokeWidth = size.height,
                        cap = StrokeCap.Round,
                    )
                    if (loopRange != null) {
                        drawLine(
                            color = LoopBandColor.copy(alpha = 0.55f),
                            start = Offset(x = size.width * loopRange.first, y = yOffset),
                            end = Offset(x = size.width * loopRange.second, y = yOffset),
                            strokeWidth = size.height * 2,
                        )
                    }
                    if (fractions.isNotEmpty()) {
                        val tickWidth = 2.dp.toPx()
                        val bandHeight = 3.dp.toPx()
                        val bandY = size.height - bandHeight / 2
                        fractions.forEachIndexed { index, f ->
                            val markerColor = fractionColors[index]
                            val x = size.width * f.start
                            if (f.end != null) {
                                // Range band along the bottom edge of the track
                                drawLine(
                                    color = markerColor.copy(alpha = 0.8f),
                                    start = Offset(x = x, y = bandY),
                                    end = Offset(x = size.width * f.end, y = bandY),
                                    strokeWidth = bandHeight,
                                )
                            }
                            drawLine(
                                color = markerColor,
                                start = Offset(x = x, y = 0f),
                                end = Offset(x = x, y = size.height),
                                strokeWidth = tickWidth,
                            )
                        }
                    }
                    drawCircle(
                        color = Color.White,
                        radius = size.height + 2,
                        center = Offset(x = size.width.times(progressToUse), y = yOffset),
                    )
                },
            )
        }
    }
}

/** Colour of the A-B loop band and its label on the seek bar */
private val LoopBandColor = Color(0xFFFFC107)

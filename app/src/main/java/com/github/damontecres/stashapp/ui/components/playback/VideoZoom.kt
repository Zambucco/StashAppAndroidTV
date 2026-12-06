package com.github.damontecres.stashapp.ui.components.playback

import android.view.KeyEvent as NativeKeyEvent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onSizeChanged

private const val MIN_ZOOM = 1f
private const val MAX_ZOOM = 4f
private const val ZOOM_STEP = 0.5f
private const val ENTER_ZOOM = 2f
private const val PAN_STEP_FRACTION = 0.08f

/**
 * D-pad driven zoom & pan for the video player, similar to the image viewer.
 *
 * While [active]: arrows pan, OK zooms in, holding OK zooms out, Back exits.
 */
@Stable
class VideoZoomState {
    var active by mutableStateOf(false)
        private set
    var zoom by mutableFloatStateOf(MIN_ZOOM)
        private set
    var panX by mutableFloatStateOf(0f)
        private set
    var panY by mutableFloatStateOf(0f)
        private set

    private var containerWidth = 0f
    private var containerHeight = 0f
    private var enterLongPressHandled = false

    fun setContainerSize(
        width: Int,
        height: Int,
    ) {
        containerWidth = width.toFloat()
        containerHeight = height.toFloat()
        clampPan()
    }

    fun enter() {
        active = true
        zoom = ENTER_ZOOM
        panX = 0f
        panY = 0f
    }

    fun exit() {
        active = false
        zoom = MIN_ZOOM
        panX = 0f
        panY = 0f
        enterLongPressHandled = false
    }

    fun zoomIn() {
        zoom = (zoom + ZOOM_STEP).coerceAtMost(MAX_ZOOM)
        clampPan()
    }

    fun zoomOut() {
        zoom = (zoom - ZOOM_STEP).coerceAtLeast(MIN_ZOOM)
        clampPan()
    }

    /** Positive [dxFraction] reveals more of the right side of the video. */
    fun pan(
        dxFraction: Float,
        dyFraction: Float,
    ) {
        panX -= dxFraction * containerWidth
        panY -= dyFraction * containerHeight
        clampPan()
    }

    private fun clampPan() {
        val maxX = containerWidth * (zoom - 1f) / 2f
        val maxY = containerHeight * (zoom - 1f) / 2f
        panX = panX.coerceIn(-maxX, maxX)
        panY = panY.coerceIn(-maxY, maxY)
    }

    /** Returns true if the event was consumed by zoom mode. */
    fun onKeyEvent(event: KeyEvent): Boolean {
        if (!active) return false
        val isDown = event.type == KeyEventType.KeyDown
        val isUp = event.type == KeyEventType.KeyUp
        when (event.key) {
            Key.DirectionLeft, Key.DirectionRight, Key.DirectionUp, Key.DirectionDown -> {
                if (isDown) {
                    when (event.key) {
                        Key.DirectionLeft -> pan(-PAN_STEP_FRACTION, 0f)
                        Key.DirectionRight -> pan(PAN_STEP_FRACTION, 0f)
                        Key.DirectionUp -> pan(0f, -PAN_STEP_FRACTION)
                        else -> pan(0f, PAN_STEP_FRACTION)
                    }
                }
                return true
            }

            Key.Enter, Key.DirectionCenter, Key.NumPadEnter -> {
                if (isDown) {
                    if (event.nativeKeyEvent.repeatCount == 0) {
                        enterLongPressHandled = false
                    } else if (!enterLongPressHandled && event.nativeKeyEvent.repeatCount >= 2) {
                        enterLongPressHandled = true
                        zoomOut()
                    }
                } else if (isUp) {
                    if (!enterLongPressHandled) zoomIn()
                    enterLongPressHandled = false
                }
                return true
            }

            Key.Back -> {
                if (isUp) exit()
                return true
            }

            else -> {
                // Escape key on keyboards behaves like Back
                if (event.nativeKeyEvent.keyCode == NativeKeyEvent.KEYCODE_ESCAPE) {
                    if (isUp) exit()
                    return true
                }
                return false
            }
        }
    }
}

@Composable
fun rememberVideoZoomState(): VideoZoomState = remember { VideoZoomState() }

/** Applies the (animated) zoom & pan from [state] to the video surface. */
@Composable
fun Modifier.videoZoom(state: VideoZoomState): Modifier {
    val zoom by animateFloatAsState(state.zoom, label = "video_zoom")
    val panX by animateFloatAsState(state.panX, label = "video_panX")
    val panY by animateFloatAsState(state.panY, label = "video_panY")
    return this
        // Measure the unscaled video surface so panning never moves past the picture's edges
        .onSizeChanged { state.setContainerSize(it.width, it.height) }
        .graphicsLayer {
            scaleX = zoom
            scaleY = zoom
            translationX = panX
            translationY = panY
        }
}

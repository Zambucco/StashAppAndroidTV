package com.github.damontecres.stashapp.ui.components.playback

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.key

fun isDirectionalDpad(event: KeyEvent): Boolean =
    event.key == Key.DirectionUp ||
        event.key == Key.DirectionDown ||
        event.key == Key.DirectionLeft ||
        event.key == Key.DirectionRight ||
        event.key == Key.DirectionUpRight ||
        event.key == Key.DirectionUpLeft ||
        event.key == Key.DirectionDownRight ||
        event.key == Key.DirectionDownLeft

fun isDpad(event: KeyEvent): Boolean = event.key == Key.DirectionCenter || isDirectionalDpad(event)

fun isEnterKey(event: KeyEvent) = event.key == Key.DirectionCenter || event.key == Key.Enter || event.key == Key.NumPadEnter

fun isMedia(event: KeyEvent): Boolean =
    event.key == Key.MediaPlay ||
        event.key == Key.MediaPause ||
        event.key == Key.MediaPlayPause ||
        event.key == Key.MediaFastForward ||
        event.key == Key.MediaSkipForward ||
        event.key == Key.MediaRewind ||
        event.key == Key.MediaSkipBackward ||
        event.key == Key.MediaNext ||
        event.key == Key.MediaPrevious

/** Channel/Page keys used by the player to jump between scene markers */
fun isMarkerChannelKey(event: KeyEvent): Boolean =
    event.key == Key.ChannelUp ||
        event.key == Key.ChannelDown ||
        event.key == Key.PageUp ||
        event.key == Key.PageDown

/** Returns 0-9 for number row or numpad digit keys, otherwise null */
fun digitKeyValue(event: KeyEvent): Int? = digitKeyValue(event.key)

fun digitKeyValue(key: Key): Int? =
    when (key) {
        Key.Zero, Key.NumPad0 -> 0
        Key.One, Key.NumPad1 -> 1
        Key.Two, Key.NumPad2 -> 2
        Key.Three, Key.NumPad3 -> 3
        Key.Four, Key.NumPad4 -> 4
        Key.Five, Key.NumPad5 -> 5
        Key.Six, Key.NumPad6 -> 6
        Key.Seven, Key.NumPad7 -> 7
        Key.Eight, Key.NumPad8 -> 8
        Key.Nine, Key.NumPad9 -> 9
        else -> null
    }

fun isBackwardButton(event: KeyEvent): Boolean =
    event.key == Key.PageUp ||
        event.key == Key.ChannelUp ||
        event.key == Key.MediaPrevious ||
        event.key == Key.MediaRewind ||
        event.key == Key.MediaSkipBackward

fun isForwardButton(event: KeyEvent): Boolean =
    event.key == Key.PageDown ||
        event.key == Key.ChannelDown ||
        event.key == Key.MediaNext ||
        event.key == Key.MediaFastForward ||
        event.key == Key.MediaSkipForward

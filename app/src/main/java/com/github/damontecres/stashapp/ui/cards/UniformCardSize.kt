package com.github.damontecres.stashapp.ui.cards

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.github.damontecres.stashapp.presenters.PerformerPresenter
import com.github.damontecres.stashapp.ui.LocalMusicEventsMode

/**
 * In Music & Events mode (GigVault) every non-video card (artists, venues, festivals, genres, galleries) uses one
 * uniform square shape, because band/venue/festival logos tend to be square. Performance
 * (scene) and track (marker) cards keep their video shape. Outside music mode the original sizes are kept.
 */
@Composable
fun uniformCardImageSize(
    defaultWidth: Dp,
    defaultHeight: Dp,
): Pair<Dp, Dp> =
    if (LocalMusicEventsMode.current) {
        val width = MUSIC_CARD_IMAGE_WIDTH
        width to width
    } else {
        defaultWidth to defaultHeight
    }

val MUSIC_CARD_IMAGE_WIDTH: Dp = (PerformerPresenter.CARD_WIDTH / 2).dp

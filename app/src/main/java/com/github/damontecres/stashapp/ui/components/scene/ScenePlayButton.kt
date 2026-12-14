package com.github.damontecres.stashapp.ui.components.scene

import androidx.annotation.StringRes
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.FocusState
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.playback.PlaybackMode
import com.github.damontecres.stashapp.ui.PreviewTheme
import com.github.damontecres.stashapp.ui.compat.Button
import com.github.damontecres.stashapp.ui.compat.PrimaryActionButton

/** Smaller pills than the Material default so the header row stays compact on TV */
private val PillHeight = 34.dp
private val CompactPillPadding = androidx.compose.foundation.layout.PaddingValues(start = 10.dp, top = 4.dp, end = 14.dp, bottom = 4.dp)

@Composable
fun PlayButtons(
    sfwMode: Boolean,
    resumePosition: Long,
    oCount: Int,
    playOnClick: (position: Long, mode: PlaybackMode) -> Unit,
    editOnClick: () -> Unit,
    moreOnClick: () -> Unit,
    oCounterOnClick: () -> Unit,
    oCounterOnLongClick: () -> Unit,
    buttonOnFocusChanged: (FocusState) -> Unit,
    focusRequester: FocusRequester,
    alwaysStartFromBeginning: Boolean,
    showEditButton: Boolean,
    modifier: Modifier = Modifier,
    markerCount: Int = 0,
    markersOnClick: (() -> Unit)? = null,
    externalPlayerLabel: String? = null,
    externalPlayOnClick: (() -> Unit)? = null,
    externalPlayOnLongClick: (() -> Unit)? = null,
    isFavourite: Boolean = false,
    onToggleFavourite: (() -> Unit)? = null,
    isWatched: Boolean = false,
    onToggleWatched: (() -> Unit)? = null,
    previewLabel: String? = null,
    previewOnClick: (() -> Unit)? = null,
) {
    val scrollState = rememberScrollState()
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            modifier
                .horizontalScroll(scrollState)
                .padding(6.dp)
                .focusGroup(),
    ) {
        val showResume = resumePosition > 0 && !alwaysStartFromBeginning
        PlayButton(
            title = if (showResume) R.string.resume else R.string.play_scene,
            resume = if (showResume) resumePosition else 0L,
            icon = Icons.Default.PlayArrow,
            mode = PlaybackMode.Choose,
            playOnClick = playOnClick,
            modifier =
                Modifier
                    .height(PillHeight).onFocusChanged(buttonOnFocusChanged)
                    .focusRequester(focusRequester),
            isPrimary = false,
        )
        if (showResume) {
            PlayButton(
                title = R.string.restart,
                resume = 0L,
                icon = Icons.Default.Refresh,
                mode = PlaybackMode.Choose,
                playOnClick = playOnClick,
                modifier = Modifier.height(PillHeight).onFocusChanged(buttonOnFocusChanged),
                isPrimary = false,
            )
        }
        // 1-click Favourite toggle
        if (showEditButton && onToggleFavourite != null) {
            Button(
                onClick = onToggleFavourite,
                modifier = Modifier.height(PillHeight).onFocusChanged(buttonOnFocusChanged),
                contentPadding = CompactPillPadding,
            ) {
                Icon(
                    imageVector = if (isFavourite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.size(6.dp))
                Text(
                    text =
                        if (isFavourite) {
                            "Favourited"
                        } else {
                            "Favourite"
                        },
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
        // 1-click Watched toggle
        if (showEditButton && onToggleWatched != null) {
            Button(
                onClick = onToggleWatched,
                modifier = Modifier.height(PillHeight).onFocusChanged(buttonOnFocusChanged),
                contentPadding = CompactPillPadding,
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.size(6.dp))
                Text(
                    text =
                        if (isWatched) {
                            "Watched"
                        } else {
                            stringResource(R.string.mark_watched)
                        },
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }

        // Preview / Cover fullscreen button
        if (previewOnClick != null) {
            Button(
                onClick = previewOnClick,
                modifier = Modifier.height(PillHeight).onFocusChanged(buttonOnFocusChanged),
                contentPadding = CompactPillPadding,
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.size(6.dp))
                Text(
                    text = previewLabel ?: "Preview",
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }

        // More button (opens 2-column action sheet with Restart, Markers, O-Count, Edit, Upscale, Subtitles)
        Button(
            onClick = moreOnClick,
            onLongClick = {},
            modifier =
                Modifier
                    .height(PillHeight).onFocusChanged(buttonOnFocusChanged),
            contentPadding = CompactPillPadding,
        ) {
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.size(6.dp))
            Text(
                text = stringResource(R.string.more),
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Composable
fun PlayButton(
    @StringRes title: Int,
    resume: Long,
    icon: ImageVector,
    mode: PlaybackMode,
    playOnClick: (position: Long, mode: PlaybackMode) -> Unit,
    modifier: Modifier = Modifier,
    isPrimary: Boolean = false,
) {
    if (isPrimary) {
        PrimaryActionButton(
            onClick = { playOnClick.invoke(resume, mode) },
            modifier = modifier,
            contentPadding = CompactPillPadding,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.size(6.dp))
            Text(
                text = stringResource(title),
                style = MaterialTheme.typography.labelLarge,
            )
        }
    } else {
        Button(
            onClick = { playOnClick.invoke(resume, mode) },
            modifier = modifier,
            contentPadding = CompactPillPadding,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.size(6.dp))
            Text(
                text = stringResource(title),
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Preview(widthDp = 800)
@Composable
private fun PlayButtonsPreview() {
    PreviewTheme {
        PlayButtons(
            resumePosition = 1000L,
            oCount = 10,
            playOnClick = { _, _ -> },
            editOnClick = {},
            moreOnClick = { },
            oCounterOnClick = { },
            oCounterOnLongClick = {},
            buttonOnFocusChanged = {},
            focusRequester = remember { FocusRequester() },
            alwaysStartFromBeginning = false,
            showEditButton = true,
            sfwMode = false,
            modifier = Modifier,
        )
    }
}

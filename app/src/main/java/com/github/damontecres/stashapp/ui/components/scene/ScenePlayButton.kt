package com.github.damontecres.stashapp.ui.components.scene

import androidx.annotation.StringRes
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.FocusState
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.playback.PlaybackMode
import com.github.damontecres.stashapp.ui.PreviewTheme
import com.github.damontecres.stashapp.ui.compat.Button
import com.github.damontecres.stashapp.ui.compat.PrimaryActionButton

@OptIn(ExperimentalComposeUiApi::class)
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
) {
    val firstFocus = remember { FocusRequester() }
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(6.dp),
        modifier =
            modifier
                .focusGroup()
                .focusRestorer(firstFocus),
    ) {
        val showResume = resumePosition > 0 && !alwaysStartFromBeginning
        item(key = "primary_play") {
            PlayButton(
                title = if (showResume) R.string.resume else R.string.play_scene,
                resume = if (showResume) resumePosition else 0L,
                icon = Icons.Default.PlayArrow,
                mode = PlaybackMode.Choose,
                playOnClick = playOnClick,
                modifier =
                    Modifier
                        .onFocusChanged(buttonOnFocusChanged)
                        .focusRequester(firstFocus)
                        .focusRequester(focusRequester),
                isPrimary = false,
            )
        }
        if (showResume) {
            item(key = "restart") {
                PlayButton(
                    title = R.string.restart,
                    resume = 0L,
                    icon = Icons.Default.Refresh,
                    mode = PlaybackMode.Choose,
                    playOnClick = playOnClick,
                    modifier = Modifier.onFocusChanged(buttonOnFocusChanged),
                    isPrimary = false,
                )
            }
        }
        // 1-click Favourite toggle
        if (showEditButton && onToggleFavourite != null) {
            item(key = "hero_favourite") {
                Button(
                    onClick = onToggleFavourite,
                    modifier = Modifier.onFocusChanged(buttonOnFocusChanged),
                    contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                ) {
                    Icon(
                        imageVector = if (isFavourite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = null,
                    )
                    Spacer(Modifier.size(8.dp))
                    Text(
                        text =
                            if (isFavourite) {
                                "Favourited"
                            } else {
                                "Favourite"
                            },
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
            }
        }
        // 1-click Watched toggle
        if (showEditButton && onToggleWatched != null) {
            item(key = "hero_watched") {
                Button(
                    onClick = onToggleWatched,
                    modifier = Modifier.onFocusChanged(buttonOnFocusChanged),
                    contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                    )
                    Spacer(Modifier.size(8.dp))
                    Text(
                        text =
                            if (isWatched) {
                                "Watched"
                            } else {
                                stringResource(R.string.mark_watched)
                            },
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
            }
        }

        // More button (opens 2-column action sheet with Restart, Markers, O-Count, Edit, Upscale, Subtitles)
        item(key = "more") {
            Button(
                onClick = moreOnClick,
                onLongClick = {},
                modifier =
                    Modifier
                        .onFocusChanged(buttonOnFocusChanged),
                contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
            ) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = null,
                )
                Spacer(Modifier.size(8.dp))
                Text(
                    text = stringResource(R.string.more),
                    style = MaterialTheme.typography.titleSmall,
                )
            }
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
            contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
            )
            Spacer(Modifier.size(8.dp))
            Text(
                text = stringResource(title),
                style = MaterialTheme.typography.titleSmall,
            )
        }
    } else {
        Button(
            onClick = { playOnClick.invoke(resume, mode) },
            modifier = modifier,
            contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
            )
            Spacer(Modifier.size(8.dp))
            Text(
                text = stringResource(title),
                style = MaterialTheme.typography.titleSmall,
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

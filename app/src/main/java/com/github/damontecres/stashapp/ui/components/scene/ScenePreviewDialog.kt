package com.github.damontecres.stashapp.ui.components.scene

import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.compose.PlayerSurface
import androidx.media3.ui.compose.SURFACE_TYPE_TEXTURE_VIEW
import androidx.media3.ui.compose.modifiers.resizeWithContentScale
import androidx.media3.ui.compose.state.rememberPresentationState
import coil3.compose.AsyncImage
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.ui.ComposeUiConfig
import com.github.damontecres.stashapp.ui.LocalPlayerContext
import com.github.damontecres.stashapp.playback.maybeMuteAudio
import com.github.damontecres.stashapp.ui.compat.Button
import com.github.damontecres.stashapp.ui.compat.FilterChipButton
import com.github.damontecres.stashapp.ui.compat.PrimaryActionButton
import com.github.damontecres.stashapp.ui.tryRequestFocus
import com.github.damontecres.stashapp.util.StashServer

private enum class SceneMediaViewerMode {
    PREVIEW,
    COVER,
}

@OptIn(UnstableApi::class)
@Composable
fun ScenePreviewDialog(
    server: StashServer,
    uiConfig: ComposeUiConfig,
    title: String,
    previewUrl: String?,
    coverUrl: String?,
    onPlayScene: () -> Unit,
    onDismissRequest: () -> Unit,
) {
    val context = LocalContext.current
    val hasPreview = !previewUrl.isNullOrBlank()
    val hasCover = !coverUrl.isNullOrBlank()
    var mode by remember(previewUrl, coverUrl) {
        mutableStateOf(
            if (hasPreview) SceneMediaViewerMode.PREVIEW else SceneMediaViewerMode.COVER,
        )
    }
    val initialFocus = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        initialFocus.tryRequestFocus()
    }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(Color.Black),
        ) {
            if (mode == SceneMediaViewerMode.PREVIEW && !previewUrl.isNullOrBlank()) {
                val player = LocalPlayerContext.current.player(context, server)
                LaunchedEffect(player, previewUrl) {
                    maybeMuteAudio(uiConfig.preferences, true, player)
                    player.repeatMode = Player.REPEAT_MODE_ONE
                    val mediaItem =
                        MediaItem
                            .Builder()
                            .setUri(previewUrl.toUri())
                            .setMimeType(MimeTypes.VIDEO_MP4)
                            .build()
                    player.setMediaItem(mediaItem, C.TIME_UNSET)
                    player.playWhenReady = true
                    player.prepare()
                }
                LifecycleStartEffect(player, previewUrl) {
                    onStopOrDispose {
                        if (player.currentMediaItem?.localConfiguration?.uri?.toString() == previewUrl) {
                            player.stop()
                        }
                    }
                }
                DisposableEffect(player, previewUrl) {
                    onDispose {
                        if (player.currentMediaItem?.localConfiguration?.uri?.toString() == previewUrl) {
                            player.stop()
                        }
                    }
                }
                val presentationState = rememberPresentationState(player)
                val scaledModifier =
                    Modifier
                        .fillMaxSize()
                        .resizeWithContentScale(ContentScale.Fit, presentationState.videoSizeDp)

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    PlayerSurface(
                        player = player,
                        surfaceType = SURFACE_TYPE_TEXTURE_VIEW,
                        modifier = scaledModifier,
                    )
                    if (presentationState.coverSurface && !coverUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = coverUrl,
                            contentDescription = title,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            } else if (!coverUrl.isNullOrBlank()) {
                AsyncImage(
                    model = coverUrl,
                    contentDescription = title,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier =
                    Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Black.copy(alpha = 0.78f), Color.Transparent),
                            ),
                        ).padding(horizontal = 24.dp, vertical = 16.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (hasPreview) {
                    FilterChipButton(
                        label = "Preview",
                        selected = mode == SceneMediaViewerMode.PREVIEW,
                        onClick = { mode = SceneMediaViewerMode.PREVIEW },
                        modifier = Modifier.focusRequester(initialFocus),
                    )
                }
                if (hasCover) {
                    FilterChipButton(
                        label = "Cover",
                        selected = mode == SceneMediaViewerMode.COVER,
                        onClick = { mode = SceneMediaViewerMode.COVER },
                        modifier = if (!hasPreview) Modifier.focusRequester(initialFocus) else Modifier,
                    )
                }
                Spacer(Modifier.padding(horizontal = 2.dp))
                PrimaryActionButton(
                    onClick = {
                        onDismissRequest()
                        onPlayScene()
                    },
                ) {
                    Text(text = stringResource(R.string.play_scene), maxLines = 1, softWrap = false)
                }
                Button(onClick = onDismissRequest) {
                    Text(text = stringResource(R.string.close), maxLines = 1, softWrap = false)
                }
            }
        }
    }
}

package com.github.damontecres.stashapp.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.ui.compat.Button
import com.github.damontecres.stashapp.ui.tryRequestFocus
import com.github.damontecres.stashapp.util.SceneInvite
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val ShareQrSize = 200.dp

/**
 * Shows a scannable QR code, the Stash web link and the local invite code of a scene so it can be
 * shared with a friend.
 *
 * Nothing is transmitted: the link points at the configured Stash server and the invite code is
 * derived locally by [SceneInvite]. No browser is launched.
 *
 * The Close button has initial focus, so the dialog is a single D-pad stop.
 */
@Composable
fun ShareSceneDialog(
    serverUrl: String,
    sceneId: String,
    sceneTitle: String,
    onDismissRequest: () -> Unit,
) {
    val url = remember(serverUrl, sceneId) { SceneInvite.sceneWebUrl(serverUrl, sceneId) }
    val inviteCode = remember(serverUrl, sceneId) { SceneInvite.inviteCode(serverUrl, sceneId) }
    val bitmap by produceState<ImageBitmap?>(null, url) {
        value =
            withContext(Dispatchers.Default) {
                runCatching { encodeQrMatrix(url).toImageBitmap() }.getOrNull()
            }
    }
    val closeFocusRequester = remember { FocusRequester() }
    BasicDialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        elevation = 8.dp,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier =
                Modifier
                    .widthIn(max = 900.dp)
                    .padding(24.dp),
        ) {
            Text(
                text = stringResource(R.string.share_scene),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = sceneTitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            // The QR bitmap already contains the white quiet zone; the white background covers loading
            Box(
                modifier =
                    Modifier
                        .size(ShareQrSize)
                        .background(Color.White),
            ) {
                bitmap?.let {
                    Image(
                        bitmap = it,
                        contentDescription = url,
                        contentScale = ContentScale.Fit,
                        filterQuality = FilterQuality.None,
                        modifier = Modifier.size(ShareQrSize),
                    )
                }
            }
            Text(
                text = stringResource(R.string.share_scene_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Text(
                text = url,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.share_invite_code, inviteCode),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(R.string.share_invite_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Button(
                onClick = onDismissRequest,
                modifier = Modifier.focusRequester(closeFocusRequester),
            ) {
                Text(text = stringResource(R.string.close))
            }
        }
    }
    LaunchedEffect(Unit) {
        closeFocusRequester.tryRequestFocus()
    }
}

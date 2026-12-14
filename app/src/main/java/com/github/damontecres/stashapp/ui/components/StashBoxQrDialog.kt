package com.github.damontecres.stashapp.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.ui.compat.Button
import com.github.damontecres.stashapp.ui.tryRequestFocus
import com.github.damontecres.stashapp.util.DiscoverUtils
import com.github.damontecres.stashapp.util.PerformerStashLink
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.common.BitMatrix
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The web page of a performer on a stash-box: the endpoint without a trailing `/graphql` plus `/performers/<stashId>`
 */
fun stashBoxPerformerUrl(
    endpoint: String,
    stashId: String,
): String = DiscoverUtils.buildPerformerWebUrl(endpoint, stashId)

/**
 * Encodes [text] as a minimal QR code (one pixel per module) with a 4-module quiet zone
 */
fun encodeQrMatrix(text: String): BitMatrix =
    QRCodeWriter().encode(
        text,
        BarcodeFormat.QR_CODE,
        0,
        0,
        mapOf(
            EncodeHintType.MARGIN to 4,
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
        ),
    )

internal fun BitMatrix.toImageBitmap(): ImageBitmap {
    val w = width
    val h = height
    val pixels = IntArray(w * h)
    for (y in 0 until h) {
        val offset = y * w
        for (x in 0 until w) {
            pixels[offset + x] = if (get(x, y)) android.graphics.Color.BLACK else android.graphics.Color.WHITE
        }
    }
    return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888).asImageBitmap()
}

private val QrSize = 220.dp

/**
 * Shows a scannable QR code and the URL of the performer's page for each stash-box link. No browser is launched.
 *
 * The Close button has initial focus; the QR cards are focusable only so that Left/Right can scroll between them.
 */
@Composable
fun StashBoxQrDialog(
    links: List<PerformerStashLink>,
    onDismissRequest: () -> Unit,
) {
    val closeFocusRequester = remember { FocusRequester() }
    BasicDialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        elevation = 8.dp,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier =
                Modifier
                    .widthIn(max = 900.dp)
                    .padding(24.dp),
        ) {
            Text(
                text = stringResource(R.string.to_stashdb),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(R.string.to_stashdb_scan_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
            ) {
                items(links, key = { "${it.endpoint}|${it.stashId}" }) { link ->
                    StashBoxQrCard(link)
                }
            }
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

@Composable
private fun StashBoxQrCard(
    link: PerformerStashLink,
    modifier: Modifier = Modifier,
) {
    val url = remember(link) { stashBoxPerformerUrl(link.endpoint, link.stashId) }
    val bitmap by produceState<ImageBitmap?>(null, url) {
        value =
            withContext(Dispatchers.Default) {
                runCatching { encodeQrMatrix(url).toImageBitmap() }.getOrNull()
            }
    }
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier =
            modifier
                .width(QrSize + 24.dp)
                .border(
                    width = 2.dp,
                    color = if (focused) MaterialTheme.colorScheme.primary else Color.Transparent,
                    shape = RoundedCornerShape(8.dp),
                ).focusable(interactionSource = interactionSource)
                .padding(10.dp),
    ) {
        Text(
            text = link.boxName,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        // The QR bitmap already contains the white quiet zone; the white background covers loading
        Box(
            modifier =
                Modifier
                    .size(QrSize)
                    .background(Color.White),
        ) {
            bitmap?.let {
                Image(
                    bitmap = it,
                    contentDescription = url,
                    contentScale = ContentScale.Fit,
                    filterQuality = FilterQuality.None,
                    modifier = Modifier.size(QrSize),
                )
            }
        }
        Text(
            text = url,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

package com.github.damontecres.stashapp.ui.components.screensaver

import android.util.Log
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import coil3.imageLoader
import coil3.request.ImageRequest
import com.apollographql.apollo.api.Query
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.api.fragment.ImageData
import com.github.damontecres.stashapp.api.fragment.StashData
import com.github.damontecres.stashapp.suppliers.DataSupplierFactory
import com.github.damontecres.stashapp.suppliers.StashPagingSource
import com.github.damontecres.stashapp.ui.compat.Button
import com.github.damontecres.stashapp.ui.components.CircularProgress
import com.github.damontecres.stashapp.ui.tryRequestFocus
import com.github.damontecres.stashapp.util.ComposePager
import com.github.damontecres.stashapp.util.QueryEngine
import com.github.damontecres.stashapp.util.StashServer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.time.Duration.Companion.milliseconds

private const val TAG = "ScreensaverPreview"

object ScreensaverPreviewUtils {
    const val MIN_INTERVAL_MS = 3_000L
    const val DEFAULT_INTERVAL_MS = 5_000L

    fun resolvePreviewIntervalMs(configuredMs: Long): Long =
        if (configuredMs <= 0L) {
            DEFAULT_INTERVAL_MS
        } else {
            configuredMs.coerceAtLeast(MIN_INTERVAL_MS)
        }

    fun nextIndex(
        current: Int,
        totalCount: Int,
    ): Int {
        if (totalCount <= 0) return 0
        val normalized = ((current % totalCount) + totalCount) % totalCount
        return (normalized + 1) % totalCount
    }

    fun prevIndex(
        current: Int,
        totalCount: Int,
    ): Int {
        if (totalCount <= 0) return 0
        val normalized = ((current % totalCount) + totalCount) % totalCount
        return (normalized - 1 + totalCount) % totalCount
    }
}

@Composable
fun ScreensaverPreviewDialog(
    server: StashServer,
    slideIntervalMs: Long,
    activeLabel: String,
    onDismissRequest: () -> Unit,
) {
    val context = LocalContext.current
    val pagerScope = rememberCoroutineScope()
    val rootFocusRequester = remember { FocusRequester() }
    val closeFocusRequester = remember { FocusRequester() }

    val intervalMs = remember(slideIntervalMs) { ScreensaverPreviewUtils.resolvePreviewIntervalMs(slideIntervalMs) }
    var pager by remember { mutableStateOf<ComposePager<StashData>?>(null) }
    var totalCount by remember { mutableIntStateOf(-1) }
    var currentIndex by remember { mutableIntStateOf(0) }
    var currentImage by remember { mutableStateOf<ImageData?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var isEmpty by remember { mutableStateOf(false) }
    var showOverlayHint by remember { mutableStateOf(true) }
    var timerResetNonce by remember { mutableIntStateOf(0) }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties =
            DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false,
            ),
    ) {
        BackHandler(onBack = onDismissRequest)

        val dialogView = LocalView.current
        DisposableEffect(dialogView) {
            val window = (dialogView.parent as? DialogWindowProvider)?.window
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            onDispose {
                window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }

        LaunchedEffect(Unit) {
            rootFocusRequester.tryRequestFocus()
            delay(4_000L)
            showOverlayHint = false
        }

        LaunchedEffect(server) {
            isLoading = true
            isEmpty = false
            currentImage = null
            currentIndex = 0
            try {
                val filter =
                    withContext(Dispatchers.IO) {
                        resolveActiveScreensaverFilter(context, server)
                    }
                val dataSupplier =
                    DataSupplierFactory(server.version).create<Query.Data, StashData, Query.Data>(filter)
                val pagingSource =
                    StashPagingSource<Query.Data, StashData, StashData, Query.Data>(
                        QueryEngine(server),
                        dataSupplier = dataSupplier,
                    )
                val createdPager =
                    ComposePager(
                        filter = filter,
                        source = pagingSource,
                        scope = pagerScope,
                        pageSize = 25,
                        cacheSize = 2,
                    )
                withContext(Dispatchers.IO) {
                    createdPager.init()
                }
                pager = createdPager
                totalCount = createdPager.size
                if (createdPager.size <= 0) {
                    isEmpty = true
                    isLoading = false
                }
            } catch (ex: Exception) {
                Log.w(TAG, "Error initializing screensaver preview", ex)
                isEmpty = true
                isLoading = false
            }
        }

        LaunchedEffect(pager, currentIndex, totalCount) {
            val activePager = pager ?: return@LaunchedEffect
            if (totalCount <= 0) return@LaunchedEffect
            try {
                val nextImage =
                    withContext(Dispatchers.IO) {
                        activePager.getBlocking(currentIndex) as? ImageData
                    }
                if (nextImage != null) {
                    val url = nextImage.paths.image
                    if (!url.isNullOrBlank()) {
                        context.imageLoader
                            .enqueue(
                                ImageRequest
                                    .Builder(context)
                                    .data(url)
                                    .build(),
                            ).job
                            .await()
                    }
                    currentImage = nextImage
                }
                isLoading = false
            } catch (ex: Exception) {
                Log.w(TAG, "Failed loading screensaver image index=$currentIndex", ex)
                isLoading = false
            }
        }

        LaunchedEffect(totalCount, currentImage, timerResetNonce, intervalMs) {
            if (totalCount <= 1 || currentImage == null) return@LaunchedEffect
            delay(intervalMs)
            if (isActive) {
                currentIndex = ScreensaverPreviewUtils.nextIndex(currentIndex, totalCount)
            }
        }

        LaunchedEffect(isEmpty) {
            if (isEmpty) {
                closeFocusRequester.tryRequestFocus()
            }
        }

        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .focusRequester(rootFocusRequester)
                    .focusable()
                    .onPreviewKeyEvent { keyEvent ->
                        if (keyEvent.type == KeyEventType.KeyDown) {
                            when (keyEvent.key) {
                                Key.DirectionRight -> {
                                    if (totalCount > 1) {
                                        currentIndex = ScreensaverPreviewUtils.nextIndex(currentIndex, totalCount)
                                        timerResetNonce++
                                    }
                                    true
                                }

                                Key.DirectionLeft -> {
                                    if (totalCount > 1) {
                                        currentIndex = ScreensaverPreviewUtils.prevIndex(currentIndex, totalCount)
                                        timerResetNonce++
                                    }
                                    true
                                }

                                else -> false
                            }
                        } else if (keyEvent.type == KeyEventType.KeyUp) {
                            when (keyEvent.key) {
                                Key.Back, Key.Escape, Key.DirectionCenter, Key.Enter -> {
                                    onDismissRequest()
                                    true
                                }

                                else -> false
                            }
                        } else {
                            false
                        }
                    },
        ) {
            when {
                isEmpty -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier =
                            Modifier
                                .align(Alignment.Center)
                                .padding(24.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.screensaver_no_images),
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                        )
                        Button(
                            onClick = onDismissRequest,
                            modifier = Modifier.focusRequester(closeFocusRequester),
                        ) {
                            Text(text = stringResource(R.string.close))
                        }
                    }
                }

                currentImage != null -> {
                    ScreensaverContent(
                        imageData = currentImage,
                        duration = intervalMs.milliseconds,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                isLoading -> {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        CircularProgress()
                    }
                }
            }

            AnimatedVisibility(
                visible = showOverlayHint && !isEmpty,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier =
                    Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 28.dp),
            ) {
                val countPart = if (totalCount > 0) " · ${currentIndex + 1} / $totalCount" else ""
                Box(
                    modifier =
                        Modifier
                            .background(
                                color = Color.Black.copy(alpha = 0.68f),
                                shape = RoundedCornerShape(999.dp),
                            ).padding(horizontal = 18.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = "$activeLabel$countPart · ←/→ Skip · Back to exit",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.92f),
                    )
                }
            }
        }
    }
}

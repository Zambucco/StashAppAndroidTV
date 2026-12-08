package com.github.damontecres.stashapp.util

import android.service.dreams.DreamService
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import androidx.compose.material3.Text
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.disk.directory
import coil3.imageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.ImageRequest
import okhttp3.Call
import com.apollographql.apollo.api.Query
import com.github.damontecres.stashapp.api.fragment.ImageData
import com.github.damontecres.stashapp.api.fragment.StashData
import com.github.damontecres.stashapp.suppliers.DataSupplierFactory
import com.github.damontecres.stashapp.suppliers.StashPagingSource
import com.github.damontecres.stashapp.ui.AppTheme
import com.github.damontecres.stashapp.ui.components.screensaver.ScreensaverContent
import com.github.damontecres.stashapp.ui.components.screensaver.ScreensaverPreviewUtils
import com.github.damontecres.stashapp.ui.components.screensaver.resolveActiveScreensaverFilter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class StashDreamService :
    DreamService(),
    SavedStateRegistryOwner {
    private val lifecycleRegistry = LifecycleRegistry(this)

    private val savedStateRegistryController =
        SavedStateRegistryController.create(this).apply {
            performAttach()
        }

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val savedStateRegistry: SavedStateRegistry get() = savedStateRegistryController.savedStateRegistry

    /** Image currently on screen (null until the first one has loaded). */
    private val currentImage = mutableStateOf<ImageData?>(null)

    /** Status text shown when there is no image to display yet. */
    private val statusMessage = mutableStateOf<String?>("Loading…")

    /** Per-image display time, from the slideshow interval preference (clamped like the preview dialog). */
    private val slideIntervalMs = mutableStateOf(ScreensaverPreviewUtils.DEFAULT_INTERVAL_MS)

    private var slideshowJob: Job? = null
    private var intervalJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.currentState = Lifecycle.State.CREATED
        ensureAuthenticatedImageLoader()
    }

    /**
     * The app UI normally installs Coil's singleton ImageLoader (with the server's ApiKey header) in CoilConfig.
     * When the system starts the screensaver in a fresh process the UI never runs, so without this every image
     * request is unauthenticated and the server answers with a login redirect instead of the image.
     * setSafe() is a no-op if the UI already installed its loader in this process.
     */
    private fun ensureAuthenticatedImageLoader() {
        SingletonImageLoader.setSafe { ctx ->
            ImageLoader
                .Builder(ctx)
                .diskCache(
                    DiskCache
                        .Builder()
                        .directory(ctx.cacheDir.resolve("coil3_image_cache"))
                        .maxSizeBytes(100L * 1024 * 1024)
                        .build(),
                ).components {
                    add(
                        OkHttpNetworkFetcherFactory(
                            callFactory = {
                                Call.Factory { request ->
                                    StashServer.requireCurrentServer().okHttpClient.newCall(request)
                                }
                            },
                        ),
                    )
                }.build()
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isFullscreen = true
        isInteractive = false
        isScreenBright = true

        setContentView(
            ComposeView(this).apply {
                setViewTreeLifecycleOwner(this@StashDreamService)
                setViewTreeSavedStateRegistryOwner(this@StashDreamService)
                setContent {
                    AppTheme {
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxSize()
                                    .background(Color.Black),
                        ) {
                            val image by currentImage
                            val message by statusMessage
                            val intervalMs by slideIntervalMs
                            ScreensaverContent(
                                imageData = image,
                                duration = intervalMs.milliseconds,
                                modifier = Modifier.fillMaxSize(),
                            )
                            if (image == null && message != null) {
                                Text(
                                    text = message!!,
                                    color = Color.White.copy(alpha = .6f),
                                    fontSize = 18.sp,
                                    modifier =
                                        Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(32.dp),
                                )
                            }
                        }
                    }
                }
            },
        )
    }

    override fun onDreamingStarted() {
        super.onDreamingStarted()
        lifecycleRegistry.currentState = Lifecycle.State.STARTED
        if (intervalJob?.isActive != true) {
            intervalJob = lifecycleScope.launch { observeSlideInterval() }
        }
        if (slideshowJob?.isActive != true) {
            slideshowJob = lifecycleScope.launch { runSlideshow() }
        }
    }

    override fun onDreamingStopped() {
        super.onDreamingStopped()
        slideshowJob?.cancel()
        slideshowJob = null
        intervalJob?.cancel()
        intervalJob = null
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        slideshowJob?.cancel()
        slideshowJob = null
        intervalJob?.cancel()
        intervalJob = null
        lifecycleRegistry.currentState = Lifecycle.State.DESTROYED
    }

    /**
     * Loads the screensaver image filter and cycles through matching images forever.
     * Any failure (server not ready, network, empty results) is shown on screen and retried,
     * so the screensaver never crashes or gets stuck on a black screen.
     */
    private suspend fun runSlideshow() {
        while (currentCoroutineContextIsActive()) {
            try {
                val server =
                    try {
                        // Loads the configured server from preferences if the app UI hasn't run in this process
                        StashServer.requireCurrentServer()
                    } catch (ex: QueryEngine.StashNotConfiguredException) {
                        null
                    }
                if (server == null) {
                    showStatus("No Stash server configured")
                    delay(30.seconds)
                    continue
                }
                val filter = resolveActiveScreensaverFilter(this, server)
                val dataSupplier =
                    DataSupplierFactory(server.version).create<Query.Data, StashData, Query.Data>(filter)
                val pagingSource =
                    StashPagingSource<Query.Data, StashData, StashData, Query.Data>(
                        QueryEngine(server),
                        dataSupplier = dataSupplier,
                    )
                val pager =
                    ComposePager(
                        filter = filter,
                        source = pagingSource,
                        scope = lifecycleScope,
                        pageSize = 25,
                        cacheSize = 2,
                    )
                withContext(Dispatchers.IO) { pager.init() }
                Log.v(TAG, "Got ${pager.size} images")
                if (pager.size <= 0) {
                    showStatus("No images matched the screensaver filter")
                    delay(60.seconds)
                    continue
                }

                var index = 0
                var consecutiveFailures = 0
                while (consecutiveFailures < 5) {
                    val imageData =
                        try {
                            val item = withContext(Dispatchers.IO) { pager.getBlocking(index) }
                            if (item !is ImageData) Log.w(TAG, "Item $index is ${item?.javaClass?.name}")
                            item as? ImageData
                        } catch (ex: CancellationException) {
                            throw ex
                        } catch (ex: Exception) {
                            Log.w(TAG, "Error fetching image $index", ex)
                            null
                        }
                    val loaded = imageData != null && preload(imageData)
                    if (loaded) {
                        consecutiveFailures = 0
                        currentImage.value = imageData
                        statusMessage.value = null
                        delay(slideIntervalMs.value.milliseconds)
                    } else {
                        consecutiveFailures++
                        delay(5.seconds)
                    }
                    index = (index + 1) % pager.size
                }
                // Too many failures in a row: rebuild the pager (server may have restarted)
                showStatus("Reconnecting to Stash…")
            } catch (ex: CancellationException) {
                throw ex
            } catch (ex: Exception) {
                Log.e(TAG, "Screensaver error, retrying", ex)
                showStatus("Can't reach Stash server, retrying…")
                delay(15.seconds)
            }
        }
    }

    /** Keeps [slideIntervalMs] in sync with the slideshow interval preference while dreaming. */
    private suspend fun observeSlideInterval() {
        preferences.data
            .map { ScreensaverPreviewUtils.resolvePreviewIntervalMs(it.interfacePreferences.slideShowIntervalMs) }
            .distinctUntilChanged()
            .catch { ex -> Log.w(TAG, "Error reading slideshow interval", ex) }
            .collect {
                Log.v(TAG, "Slide interval: ${it}ms")
                slideIntervalMs.value = it
            }
    }

    /** Fetches the image into Coil's cache so it cross-fades in fully loaded. */
    private suspend fun preload(imageData: ImageData): Boolean =
        try {
            val result =
                imageLoader
                    .enqueue(
                        ImageRequest
                            .Builder(this)
                            .data(imageData.paths.image)
                            .build(),
                    ).job
                    .await()
            if (result is coil3.request.ErrorResult) {
                Log.w(TAG, "Image load failed for ${imageData.paths.image}", result.throwable)
            }
            result.image != null
        } catch (ex: CancellationException) {
            throw ex
        } catch (ex: Exception) {
            Log.w(TAG, "Failed to load image ${imageData.id}", ex)
            false
        }

    private fun showStatus(message: String) {
        Log.w(TAG, message)
        // Keep showing the last good image if we have one; only show text on an empty screen
        statusMessage.value = message
    }

    private suspend fun currentCoroutineContextIsActive(): Boolean = kotlinx.coroutines.currentCoroutineContext().isActive

    companion object {
        private const val TAG = "StashDreamService"
    }
}

package com.github.damontecres.stashapp.playback

import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import com.github.damontecres.stashapp.data.Scene
import com.github.damontecres.stashapp.util.MutationEngine
import com.github.damontecres.stashapp.util.StashCoroutineExceptionHandler
import com.github.damontecres.stashapp.util.StashServer
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.Timer
import java.util.TimerTask
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import kotlin.time.Duration.Companion.seconds

object PlaybackCompletionPolicy {
    fun shouldIncrementPlayCount(
        reachedEnd: Boolean,
        totalPlayDurationMs: Long,
        sceneDurationSec: Double?,
        minimumPlayPercent: Int,
        alreadyIncremented: Boolean,
    ): Boolean {
        if (alreadyIncremented) return false
        if (reachedEnd) return true
        if (sceneDurationSec == null || sceneDurationSec <= 0.0) return false
        val totalPlayPercent = ((totalPlayDurationMs / 1000.0) / sceneDurationSec) * 100.0
        return totalPlayPercent >= minimumPlayPercent
    }

    fun shouldClearResumeOnSave(
        reachedEnd: Boolean,
        positionMs: Long,
        sceneDurationSec: Double?,
        maxPlayPercent: Int = 98,
    ): Boolean {
        if (reachedEnd) return true
        if (sceneDurationSec == null || sceneDurationSec <= 0.0) return false
        val playedPercent = ((positionMs / 1000.0) / sceneDurationSec) * 100.0
        return playedPercent >= maxPlayPercent
    }
}

/**
 * Listens to playback and periodically saves playback activity to the server
 */
@OptIn(UnstableApi::class)
class TrackActivityPlaybackListener(
    private val server: StashServer,
    dispatcher: CoroutineDispatcher = Dispatchers.Main,
    val scene: Scene,
    private val getCurrentPosition: () -> Long,
) : Player.Listener {
    private val mutationEngine = MutationEngine(server)
    private val activityScope = CoroutineScope(SupervisorJob() + dispatcher)
    private val saveMutex = Mutex()
    private val task: TimerTask
    private val minimumPlayPercent = server.serverPreferences.minimumPlayPercent
    private val maxPlayPercent: Int = 98

    private var totalPlayDurationMilliseconds = AtomicLong(0)
    private var currentDurationMilliseconds = AtomicLong(0)
    private var isPlaying = AtomicBoolean(false)
    private var incrementedPlayCount = AtomicBoolean(false)
    private var hasCompleted = AtomicBoolean(false)

    init {
        val saveActivityInterval = 10.seconds.inWholeMilliseconds
        val delay = 1.seconds.inWholeMilliseconds
        // Every x seconds, check if the video is playing
        task =
            object : TimerTask() {
                private var timestamp = System.currentTimeMillis()

                override fun run() {
                    try {
                        val now = System.currentTimeMillis()
                        if (isPlaying.get()) {
                            val diffTime = now - timestamp
                            // If it is playing, add the interval to currently tracked duration
                            val current = currentDurationMilliseconds.addAndGet(diffTime)
                            // TODO currentDuration.getAndUpdate would be better, but requires API 24+
                            if (current >= saveActivityInterval) {
                                // If the accumulated currently tracked duration > threshold, reset it and save activity
                                currentDurationMilliseconds.set(0)
                                totalPlayDurationMilliseconds.addAndGet(current)
                                saveSceneActivity(-1L, current)
                            }
                        }
                        timestamp = now
                    } catch (ex: Exception) {
                        Log.w(TAG, "Exception during track activity timer", ex)
                    }
                }
            }
        Log.d(TAG, "Scheduling for ${delay}ms")
        TIMER.schedule(task, delay, delay)
    }

    fun release() {
        Log.v(TAG, "release for scene=${scene.id}")
        task.cancel()
        TIMER.purge()
    }

    fun release(position: Long) {
        Log.v(TAG, "release: scene=${scene.id}, position=$position")
        release()
        if (!hasCompleted.get() && position >= 0) {
            saveSceneActivity(position, currentDurationMilliseconds.getAndSet(0), reachedEnd = false)
        }
    }

    fun markCompleted(markTerminal: Boolean = true) {
        if (markTerminal && hasCompleted.getAndSet(true)) {
            return
        }
        val diff = currentDurationMilliseconds.getAndSet(0)
        totalPlayDurationMilliseconds.addAndGet(diff)
        saveSceneActivity(
            position = scene.durationPosition ?: 0L,
            duration = diff,
            reachedEnd = true,
        )
    }

    override fun onIsPlayingChanged(isPlaying: Boolean) {
        this.isPlaying.set(isPlaying)
        if (!isPlaying && !hasCompleted.get()) {
            val diff = currentDurationMilliseconds.getAndSet(0)
            if (diff > 0) {
                totalPlayDurationMilliseconds.addAndGet(diff)
                saveSceneActivity(-1L, diff, reachedEnd = false)
            }
        }
    }

    override fun onPlaybackStateChanged(playbackState: Int) {
        if (playbackState == Player.STATE_ENDED) {
            Log.i(TAG, "Scene ${scene.id} reached STATE_ENDED; marking watched")
            markCompleted(markTerminal = true)
        }
    }

    override fun onPositionDiscontinuity(
        oldPosition: Player.PositionInfo,
        newPosition: Player.PositionInfo,
        reason: Int,
    ) {
        if (reason == Player.DISCONTINUITY_REASON_AUTO_TRANSITION &&
            oldPosition.mediaItemIndex == newPosition.mediaItemIndex &&
            oldPosition.positionMs > 0L
        ) {
            Log.i(TAG, "Scene ${scene.id} looped via REPEAT_MODE_ONE; marking watched")
            markCompleted(markTerminal = false)
        }
    }

    private fun saveSceneActivity(
        position: Long,
        duration: Long,
        reachedEnd: Boolean = false,
    ) {
        activityScope.launch(StashCoroutineExceptionHandler()) {
            // Read player position on the caller's dispatcher (Dispatchers.Main) before IO work.
            val calcPosition =
                if (position >= 0L) {
                    position
                } else {
                    runCatching { getCurrentPosition() }.getOrDefault(-1L)
                }
            val sceneDuration = scene.duration
            val totalDuration = totalPlayDurationMilliseconds.get()
            withContext(Dispatchers.IO) {
                saveMutex.withLock {
                    if (!reachedEnd && hasCompleted.get()) {
                        return@withLock
                    }
                    Log.v(
                        TAG,
                        "saveSceneActivity: scene=${scene.id}, position=$position, duration=$duration, " +
                            "calcPosition=$calcPosition, totalDuration=$totalDuration, reachedEnd=$reachedEnd",
                    )
                    val clearResume =
                        PlaybackCompletionPolicy.shouldClearResumeOnSave(
                            reachedEnd = reachedEnd,
                            positionMs = calcPosition.coerceAtLeast(0L),
                            sceneDurationSec = sceneDuration,
                            maxPlayPercent = maxPlayPercent,
                        )
                    if (clearResume) {
                        if (duration > 0L) {
                            mutationEngine.saveSceneActivity(scene.id, 0L, duration)
                        }
                        mutationEngine.resetSceneActivity(
                            sceneId = scene.id,
                            resetResume = true,
                            resetDuration = false,
                        )
                    } else if (calcPosition >= 0L) {
                        mutationEngine.saveSceneActivity(scene.id, calcPosition, duration)
                    }
                    if (PlaybackCompletionPolicy.shouldIncrementPlayCount(
                            reachedEnd = reachedEnd,
                            totalPlayDurationMs = totalDuration,
                            sceneDurationSec = sceneDuration,
                            minimumPlayPercent = minimumPlayPercent,
                            alreadyIncremented = incrementedPlayCount.get(),
                        )
                    ) {
                        val shouldIncrement = !incrementedPlayCount.getAndSet(true)
                        if (shouldIncrement) {
                            val count = mutationEngine.incrementPlayCount(scene.id)
                            Log.i(TAG, "Marked scene ${scene.id} watched (play_count=$count, reachedEnd=$reachedEnd)")
                        }
                    }
                }
            }
        }
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as TrackActivityPlaybackListener

        if (server != other.server) return false
        if (scene != other.scene) return false

        return true
    }

    override fun hashCode(): Int {
        var result = server.hashCode()
        result = 31 * result + scene.hashCode()
        return result
    }

    companion object {
        private const val TAG = "TrackActivityPlaybackListener"

        private val TIMER by lazy { Timer("$TAG-timer", true) }
    }
}

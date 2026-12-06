package com.github.damontecres.stashapp.util

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.atomic.AtomicLong

/**
 * Ephemeral in-memory overlay of scene watch state (play count & resume position) populated
 * whenever playback activity or watched-status mutations succeed, so cards and detail views
 * reflect changes immediately without waiting for paged queries or full grid reloads.
 */
data class SceneWatchOverlay(
    val playCount: Int? = null,
    val resumeTime: Double? = null,
    val hasResumeOverride: Boolean = false,
    val version: Long = 0L,
)

object SceneWatchStateStore {
    private val versionCounter = AtomicLong(0L)
    private val _overrides = MutableStateFlow<Map<String, SceneWatchOverlay>>(emptyMap())
    val overrides: StateFlow<Map<String, SceneWatchOverlay>> = _overrides.asStateFlow()

    fun get(sceneId: String): SceneWatchOverlay? = _overrides.value[sceneId]

    fun recordPlayCount(
        sceneId: String,
        playCount: Int,
    ) {
        val nextVersion = versionCounter.incrementAndGet()
        _overrides.update { current ->
            val prev = current[sceneId] ?: SceneWatchOverlay()
            current + (sceneId to prev.copy(playCount = playCount, version = nextVersion))
        }
    }

    fun recordResumeCleared(sceneId: String) {
        val nextVersion = versionCounter.incrementAndGet()
        _overrides.update { current ->
            val prev = current[sceneId] ?: SceneWatchOverlay()
            current + (sceneId to prev.copy(resumeTime = null, hasResumeOverride = true, version = nextVersion))
        }
    }

    fun recordProgress(
        sceneId: String,
        resumeTimeSec: Double,
    ) {
        val nextVersion = versionCounter.incrementAndGet()
        _overrides.update { current ->
            val prev = current[sceneId] ?: SceneWatchOverlay()
            current + (
                sceneId to
                    prev.copy(
                        resumeTime = resumeTimeSec.takeIf { it > 0.0 },
                        hasResumeOverride = true,
                        version = nextVersion,
                    )
            )
        }
    }

    fun clearAll() {
        _overrides.value = emptyMap()
    }

    fun resolvePlayCount(
        basePlayCount: Int?,
        overlay: SceneWatchOverlay?,
    ): Int? = overlay?.playCount ?: basePlayCount

    fun resolveResumeTime(
        baseResumeTime: Double?,
        overlay: SceneWatchOverlay?,
    ): Double? = if (overlay?.hasResumeOverride == true) overlay.resumeTime else baseResumeTime
}

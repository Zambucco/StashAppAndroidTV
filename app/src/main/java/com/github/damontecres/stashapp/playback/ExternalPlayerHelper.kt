package com.github.damontecres.stashapp.playback

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Log
import androidx.core.content.edit
import com.github.damontecres.stashapp.data.Scene
import com.github.damontecres.stashapp.proto.Resolution
import com.github.damontecres.stashapp.proto.StreamChoice
import com.github.damontecres.stashapp.ui.ComposeUiConfig
import com.github.damontecres.stashapp.util.MutationEngine
import com.github.damontecres.stashapp.util.StashServer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.URI
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

private const val TAG = "ExternalPlayerHelper"

enum class ExternalPlayerMode(
    val prefValue: String,
    val label: String,
    val description: String,
) {
    OFF(
        prefValue = "off",
        label = "Off (Built-in player)",
        description = "Always use Stashoid's built-in ExoPlayer / MPV",
    ),
    FOUR_K_ONLY(
        prefValue = "4k_only",
        label = "4K & higher only (≥2160p)",
        description = "Use external player automatically for 4K/UHD scenes; built-in for 1080p & below",
    ),
    ALWAYS(
        prefValue = "always",
        label = "Always use external player",
        description = "Open all scenes in the chosen external player",
    ),
    ;

    companion object {
        fun fromPrefValue(value: String?): ExternalPlayerMode =
            entries.firstOrNull { it.prefValue.equals(value, ignoreCase = true) } ?: OFF
    }
}

data class InstalledVideoPlayer(
    val packageName: String,
    val activityName: String,
    val label: String,
)

data class ExternalPlayerConfig(
    val mode: ExternalPlayerMode,
    val preferredPackage: String,
)

data class ExternalPlaybackResult(
    val resumePositionMs: Long?,
    val completed: Boolean,
)

data class ExternalStreamSelection(
    val url: String,
    val isTranscoded: Boolean,
    val label: String,
)

/**
 * Pure routing, URL construction, player prioritization, and result-parsing helpers for external video players.
 */
object ExternalPlayerRouting {
    const val JUST_PLAYER_PACKAGE = "com.brouken.player"
    const val VLC_PACKAGE = "org.videolan.vlc"
    const val FOUR_K_MIN_HEIGHT = 2160
    const val FOUR_K_MIN_WIDTH = 3840

    private val EXOPLAYER_STRICT_PACKAGES = setOf(JUST_PLAYER_PACKAGE)

    fun requiresStrictMediaCodecFallback(packageName: String?): Boolean =
        packageName in EXOPLAYER_STRICT_PACKAGES

    val EXCLUDED_PACKAGES =
        setOf(
            "com.android.tv.frameworkpackagestubs",
        )

    private val KNOWN_PLAYER_PRIORITY =
        listOf(
            JUST_PLAYER_PACKAGE,
            VLC_PACKAGE,
            "org.courville.nova",
            "net.gtvbox.videoplayer",
            "is.xyz.mpv",
            "org.xbmc.kodi",
            "com.mxtech.videoplayer.pro",
            "com.mxtech.videoplayer.ad",
        )

    fun is4KOrHigher(
        width: Int?,
        height: Int?,
    ): Boolean = (height ?: 0) >= FOUR_K_MIN_HEIGHT || (width ?: 0) >= FOUR_K_MIN_WIDTH

    fun shouldUseExternalPlayer(
        mode: ExternalPlayerMode,
        width: Int?,
        height: Int?,
    ): Boolean =
        when (mode) {
            ExternalPlayerMode.OFF -> false
            ExternalPlayerMode.FOUR_K_ONLY -> is4KOrHigher(width, height)
            ExternalPlayerMode.ALWAYS -> true
        }

    fun buildExternalStreamUrl(
        rawUrl: String,
        serverUrl: String,
        apiKey: String?,
    ): String {
        val trimmedRaw = rawUrl.trim()
        val resolved =
            if (trimmedRaw.startsWith("/")) {
                val origin = extractOrigin(serverUrl)
                if (origin.isNotEmpty()) "$origin$trimmedRaw" else trimmedRaw
            } else {
                trimmedRaw
            }

        val cleanedKey = apiKey?.trim().orEmpty()
        if (cleanedKey.isEmpty()) return resolved

        val qIndex = resolved.indexOf('?')
        val query = if (qIndex >= 0) resolved.substring(qIndex + 1) else ""
        val hasApiKeyParam =
            query
                .split('&')
                .any { param ->
                    val name = param.substringBefore('=').trim()
                    name.equals("apikey", ignoreCase = true)
                }
        if (hasApiKeyParam) return resolved

        val encodedKey = URLEncoder.encode(cleanedKey, StandardCharsets.UTF_8.name())
        val separator = if (qIndex >= 0) if (query.isEmpty()) "" else "&" else "?"
        return "$resolved${separator}apikey=$encodedKey"
    }

    private fun extractOrigin(serverUrl: String): String {
        val trimmed = serverUrl.trim().trimEnd('/')
        if (trimmed.isEmpty()) return ""
        return try {
            val uri = URI(trimmed)
            val scheme = uri.scheme ?: return trimmed
            val authority = uri.rawAuthority ?: return trimmed
            "$scheme://$authority"
        } catch (_: Exception) {
            trimmed
        }
    }

    fun prioritizePlayers(
        players: List<InstalledVideoPlayer>,
        selfPackage: String,
    ): List<InstalledVideoPlayer> =
        players
            .asSequence()
            .filter { it.packageName.isNotBlank() }
            .filter { it.packageName != selfPackage && it.packageName !in EXCLUDED_PACKAGES }
            .distinctBy { it.packageName }
            .sortedWith(
                compareBy<InstalledVideoPlayer> { player ->
                    val idx = KNOWN_PLAYER_PRIORITY.indexOf(player.packageName)
                    if (idx >= 0) idx else KNOWN_PLAYER_PRIORITY.size
                }.thenBy { it.label.lowercase() },
            ).toList()

    private fun extractMillis(value: Any?): Long? =
        when (value) {
            is Long -> value
            is Int -> value.toLong()
            else -> null
        }

    fun parseResumeResult(
        positionValue: Any?,
        endBy: String?,
        extraPositionValue: Any? = null,
        extraDurationValue: Any? = null,
        durationValue: Any? = null,
        sceneDurationMs: Long? = null,
        isResultOk: Boolean = false,
    ): ExternalPlaybackResult {
        if (endBy.equals("playback_completion", ignoreCase = true)) {
            return ExternalPlaybackResult(resumePositionMs = 0L, completed = true)
        }
        val durMs =
            extractMillis(durationValue)?.takeIf { it > 0L }
                ?: extractMillis(extraDurationValue)?.takeIf { it > 0L }
                ?: sceneDurationMs?.takeIf { it > 0L }
        val extraPosMs = extractMillis(extraPositionValue)
        if (extraPosMs == -1L && (isResultOk || durMs != null)) {
            return ExternalPlaybackResult(resumePositionMs = 0L, completed = true)
        }
        val posMs = extractMillis(positionValue) ?: extraPosMs
        return if (posMs != null && posMs >= 0L) {
            val reachedNearEnd =
                durMs != null &&
                    durMs > 0L &&
                    (
                        (durMs > 30_000L && posMs >= durMs - 10_000L) ||
                            (posMs.toDouble() / durMs.toDouble()) >= 0.95
                    )
            if (reachedNearEnd) {
                ExternalPlaybackResult(resumePositionMs = 0L, completed = true)
            } else {
                ExternalPlaybackResult(resumePositionMs = posMs, completed = false)
            }
        } else {
            ExternalPlaybackResult(resumePositionMs = null, completed = false)
        }
    }

    fun resolveExternalStream(
        scene: Scene,
        decision: StreamDecision,
        preferredStreamChoice: StreamChoice,
        targetPackage: String? = null,
    ): ExternalStreamSelection? {
        val directFallback =
            scene.streamUrl?.takeIf { it.isNotBlank() }?.let {
                ExternalStreamSelection(url = it, isTranscoded = false, label = "Direct Stream")
            }
        if (!requiresStrictMediaCodecFallback(targetPackage) && directFallback != null) {
            return directFallback
        }
        return when (val d = decision.transcodeDecision) {
            TranscodeDecision.DirectPlay, TranscodeDecision.ForcedDirectPlay -> directFallback

            TranscodeDecision.Transcode, is TranscodeDecision.ForcedTranscode -> {
                val maxRes =
                    if (!decision.videoSupported && is4KOrHigher(scene.videoWidth, scene.videoHeight)) {
                        Resolution.RES_1080P
                    } else {
                        Resolution.UNSPECIFIED
                    }
                val preferredLabel =
                    when (d) {
                        is TranscodeDecision.ForcedTranscode -> d.streamLabel
                        else -> preferredStreamChoice.label
                    }
                val key = resolveTranscodeStreamKey(scene.streams, preferredLabel, maxRes)
                val url = key?.let { scene.streams[it] }?.takeIf { it.isNotBlank() }
                if (url != null) {
                    ExternalStreamSelection(url = url, isTranscoded = true, label = key)
                } else {
                    directFallback
                }
            }
        }
    }
}

object ExternalPlayerPrefsStore {
    private const val PREF_FILE = "external_player_prefs"
    private const val KEY_MODE = "mode"
    private const val KEY_PREFERRED_PACKAGE = "preferred_package"

    private fun prefs(context: Context) = context.getSharedPreferences(PREF_FILE, Context.MODE_PRIVATE)

    fun load(context: Context): ExternalPlayerConfig {
        val sp = prefs(context)
        val mode = ExternalPlayerMode.fromPrefValue(sp.getString(KEY_MODE, null))
        val preferredPackage =
            if (sp.contains(KEY_PREFERRED_PACKAGE)) {
                sp.getString(KEY_PREFERRED_PACKAGE, "") ?: ""
            } else {
                val installed = ExternalPlayerLauncher.discoverInstalledPlayers(context)
                if (installed.any { it.packageName == ExternalPlayerRouting.JUST_PLAYER_PACKAGE }) {
                    ExternalPlayerRouting.JUST_PLAYER_PACKAGE
                } else {
                    ""
                }
            }
        return ExternalPlayerConfig(mode = mode, preferredPackage = preferredPackage)
    }

    fun save(
        context: Context,
        config: ExternalPlayerConfig,
    ) {
        prefs(context).edit {
            putString(KEY_MODE, config.mode.prefValue)
            putString(KEY_PREFERRED_PACKAGE, config.preferredPackage)
        }
    }

    fun formatSummary(context: Context): String {
        val config = load(context)
        if (config.mode == ExternalPlayerMode.OFF) {
            return config.mode.label
        }
        val players = ExternalPlayerLauncher.discoverInstalledPlayers(context)
        val modeShort =
            when (config.mode) {
                ExternalPlayerMode.FOUR_K_ONLY -> "4K & higher"
                ExternalPlayerMode.ALWAYS -> "Always"
                ExternalPlayerMode.OFF -> config.mode.label
            }
        if (players.isEmpty()) {
            return "$modeShort → No external player installed"
        }
        val preferred =
            if (config.preferredPackage.isBlank()) {
                null
            } else {
                players.firstOrNull { it.packageName == config.preferredPackage }
            }
        val targetLabel = preferred?.label ?: "Ask every time"
        return "$modeShort → $targetLabel"
    }
}

object ExternalPlayerLauncher {
    private val activityScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Suppress("DEPRECATION")
    fun discoverInstalledPlayers(context: Context): List<InstalledVideoPlayer> {
        val pm = context.packageManager
        val probeIntent =
            Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(Uri.parse("http://example.com/video.mp4"), "video/*")
            }
        val resolved =
            try {
                pm
                    .queryIntentActivities(probeIntent, PackageManager.MATCH_DEFAULT_ONLY)
                    .ifEmpty { pm.queryIntentActivities(probeIntent, 0) }
            } catch (e: Exception) {
                Log.w(TAG, "Failed to query external video players", e)
                emptyList()
            }
        val mapped =
            resolved.mapNotNull { info ->
                val activity = info.activityInfo ?: return@mapNotNull null
                val pkg = activity.packageName ?: return@mapNotNull null
                val actName = activity.name ?: ""
                val label =
                    try {
                        info.loadLabel(pm).toString().ifBlank { pkg }
                    } catch (_: Exception) {
                        pkg
                    }
                InstalledVideoPlayer(
                    packageName = pkg,
                    activityName = actName,
                    label = label,
                )
            }
        return ExternalPlayerRouting.prioritizePlayers(mapped, context.packageName)
    }

    fun hasAnyExternalPlayer(context: Context): Boolean = discoverInstalledPlayers(context).isNotEmpty()

    fun resolvePreferredPlayer(
        context: Context,
        config: ExternalPlayerConfig,
        players: List<InstalledVideoPlayer> = discoverInstalledPlayers(context),
    ): InstalledVideoPlayer? {
        if (config.preferredPackage.isBlank()) return null
        return players.firstOrNull { it.packageName == config.preferredPackage }
    }

    fun buildViewIntent(
        streamUrl: String,
        title: String?,
        startPositionMs: Long,
        apiKey: String?,
        targetPlayer: InstalledVideoPlayer?,
    ): Intent =
        Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(Uri.parse(streamUrl), "video/*")
            if (!title.isNullOrBlank()) {
                putExtra("title", title)
            }
            if (targetPlayer?.packageName == ExternalPlayerRouting.VLC_PACKAGE) {
                putExtra("from_start", startPositionMs <= 0L)
                if (startPositionMs > 0L) {
                    putExtra("position", startPositionMs)
                }
            } else if (startPositionMs > 0L) {
                putExtra(
                    "position",
                    startPositionMs.coerceAtLeast(0L).coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
                )
            }
            putExtra("return_result", true)
            if (!apiKey.isNullOrBlank()) {
                putExtra("headers", arrayOf("ApiKey", apiKey.trim()))
            }
            if (targetPlayer != null) {
                if (targetPlayer.activityName.isNotBlank()) {
                    setClassName(targetPlayer.packageName, targetPlayer.activityName)
                } else {
                    setPackage(targetPlayer.packageName)
                }
            }
        }

    @Suppress("DEPRECATION")
    fun extractPlaybackResult(
        resultCode: Int,
        resultData: Intent?,
        sceneDurationMs: Long? = null,
    ): ExternalPlaybackResult {
        val extras = resultData?.extras
        val posValue = extras?.get("position")
        val durValue = extras?.get("duration")
        val extraPosValue = extras?.get("extra_position")
        val extraDurationValue = extras?.get("extra_duration")
        val endBy = resultData?.getStringExtra("end_by")
        val parsed =
            ExternalPlayerRouting.parseResumeResult(
                positionValue = posValue,
                endBy = endBy,
                extraPositionValue = extraPosValue,
                extraDurationValue = extraDurationValue,
                durationValue = durValue,
                sceneDurationMs = sceneDurationMs,
                isResultOk = resultCode == Activity.RESULT_OK,
            )
        Log.i(
            TAG,
            "extractPlaybackResult: resultCode=$resultCode, endBy=$endBy, pos=$posValue, dur=$durValue, " +
                "extraPos=$extraPosValue, extraDur=$extraDurationValue, sceneDurMs=$sceneDurationMs -> $parsed",
        )
        return parsed
    }

    fun recordPlaybackResult(
        server: StashServer,
        uiConfig: ComposeUiConfig,
        sceneId: String,
        startedAtMs: Long,
        resultCode: Int,
        resultData: Intent?,
        sceneDurationMs: Long? = null,
        onSaved: (() -> Unit)? = null,
    ) {
        if (!uiConfig.preferences.playbackPreferences.savePlayHistory) {
            onSaved?.invoke()
            return
        }
        val parsed = extractPlaybackResult(resultCode, resultData, sceneDurationMs)
        if (!parsed.completed && parsed.resumePositionMs == null) {
            onSaved?.invoke()
            return
        }
        val elapsedMs =
            if (startedAtMs > 0L) {
                (System.currentTimeMillis() - startedAtMs).coerceAtLeast(0L)
            } else {
                null
            }
        activityScope.launch {
            try {
                runCatching {
                    val mutationEngine = MutationEngine(server)
                    if (parsed.completed) {
                        if (elapsedMs != null && elapsedMs > 0L) {
                            mutationEngine.saveSceneActivity(
                                sceneId = sceneId,
                                position = 0L,
                                duration = elapsedMs,
                            )
                        }
                        val count = mutationEngine.incrementPlayCount(sceneId)
                        mutationEngine.resetSceneActivity(
                            sceneId = sceneId,
                            resetResume = true,
                            resetDuration = false,
                        )
                        Log.i(TAG, "External player completed scene $sceneId; marked watched (play_count=$count)")
                    } else {
                        mutationEngine.saveSceneActivity(
                            sceneId = sceneId,
                            position = parsed.resumePositionMs!!,
                            duration = elapsedMs,
                        )
                    }
                }.onFailure { err ->
                    Log.w(TAG, "Failed to save external player activity for $sceneId", err)
                }
            } finally {
                if (onSaved != null) {
                    withContext(Dispatchers.Main) {
                        onSaved()
                    }
                }
            }
        }
    }
}

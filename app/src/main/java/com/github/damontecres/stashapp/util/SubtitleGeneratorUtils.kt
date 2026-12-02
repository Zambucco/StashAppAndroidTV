package com.github.damontecres.stashapp.util

import android.content.Context
import android.util.Log
import android.widget.Toast
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.data.JobResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import kotlin.time.Duration.Companion.seconds

private const val TAG = "SubtitleGenerator"

const val SUBTITLE_GEN_PLUGIN_ID = "subtitleGen"
const val SUBTITLE_GEN_TASK_ENGLISH = "Generate English Subtitles"
const val SUBTITLE_GEN_TASK_TRANSCRIBE = "Transcribe Original Language"
const val SUBTITLE_GEN_MODE_TRANSLATE = "translate"
const val SUBTITLE_GEN_MODE_TRANSCRIBE = "transcribe"

private val subtitleJobScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
private val inFlightSubtitleSceneIds = ConcurrentHashMap.newKeySet<String>()

fun tryAcquireSubtitleJob(sceneId: String): Boolean = inFlightSubtitleSceneIds.add(sceneId)

fun releaseSubtitleJob(sceneId: String) {
    inFlightSubtitleSceneIds.remove(sceneId)
}

fun buildGenerateSubtitlesArgs(
    sceneId: String,
    mode: String = SUBTITLE_GEN_MODE_TRANSLATE,
): Map<String, Any> =
    mapOf(
        "scene_id" to sceneId,
        "mode" to mode,
    )

fun formatSubtitleJobProgress(
    progress: Double?,
    description: String?,
): String {
    val label = description?.takeIf { it.isNotBlank() } ?: "Generating subtitles"
    return if (progress != null) {
        val pct = (progress * 100).toInt().coerceIn(0, 100)
        "$label ($pct%)"
    } else {
        label
    }
}

fun launchGenerateSubtitles(
    context: Context,
    server: StashServer,
    sceneId: String,
    sceneTitle: String,
    mode: String = SUBTITLE_GEN_MODE_TRANSLATE,
    onSceneMutated: (() -> Unit)? = null,
) {
    val appContext = context.applicationContext
    val displayTitle = sceneTitle.ifBlank { sceneId }
    if (!tryAcquireSubtitleJob(sceneId)) {
        Toast
            .makeText(
                appContext,
                appContext.getString(R.string.generating_subtitles_already_running),
                Toast.LENGTH_SHORT,
            ).show()
        return
    }

    Toast
        .makeText(
            appContext,
            appContext.getString(R.string.generating_subtitles_started, displayTitle),
            Toast.LENGTH_LONG,
        ).show()

    val taskName =
        if (mode == SUBTITLE_GEN_MODE_TRANSCRIBE) {
            SUBTITLE_GEN_TASK_TRANSCRIBE
        } else {
            SUBTITLE_GEN_TASK_ENGLISH
        }

    subtitleJobScope.launch {
        try {
            val jobId =
                withContext(Dispatchers.IO) {
                    MutationEngine(server).runPluginTask(
                        pluginId = SUBTITLE_GEN_PLUGIN_ID,
                        taskName = taskName,
                        argsMap = buildGenerateSubtitlesArgs(sceneId, mode),
                    )
                }
            val result =
                withContext(Dispatchers.IO) {
                    QueryEngine(server).waitForJob(jobId, delay = 2.seconds)
                }
            when (result) {
                JobResult.Success, JobResult.NotFound -> {
                    Toast
                        .makeText(
                            appContext,
                            appContext.getString(R.string.generating_subtitles_done, displayTitle),
                            Toast.LENGTH_LONG,
                        ).show()
                    runCatching { onSceneMutated?.invoke() }
                }

                is JobResult.Failure -> {
                    val err = result.message?.takeIf { it.isNotBlank() } ?: "Unknown error"
                    Toast
                        .makeText(
                            appContext,
                            appContext.getString(R.string.generating_subtitles_failed, err),
                            Toast.LENGTH_LONG,
                        ).show()
                }
            }
        } catch (ex: Exception) {
            Log.e(TAG, "Failed generating subtitles for scene $sceneId", ex)
            val err = ex.localizedMessage ?: "Unknown error"
            Toast
                .makeText(
                    appContext,
                    appContext.getString(R.string.generating_subtitles_failed, err),
                    Toast.LENGTH_LONG,
                ).show()
        } finally {
            releaseSubtitleJob(sceneId)
        }
    }
}

package com.github.damontecres.stashapp.ui.components

import android.content.Context
import android.widget.Toast
import com.github.damontecres.stashapp.util.DiscoverScene
import com.github.damontecres.stashapp.util.WhisparrClient
import com.github.damontecres.stashapp.util.WhisparrConfig
import com.github.damontecres.stashapp.util.WhisparrSceneStatus
import com.github.damontecres.stashapp.util.WhisparrStatusCache
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/*
 * "Download queue" actions. The queue lives in Whisparr itself as unmonitored scenes without a file, so it is
 * visible (and actionable) both here and in Whisparr's web UI on the PC.
 */

/** Adds [scene] to Whisparr unmonitored and without searching, i.e. parks it for a later download. */
internal fun launchQueueScene(
    scope: CoroutineScope,
    context: Context,
    client: WhisparrClient,
    config: WhisparrConfig,
    scene: DiscoverScene,
    onDone: (success: Boolean) -> Unit = {},
) {
    scope.launch {
        val result = client.sendScene(config, scene, queueOnly = true)
        Toast.makeText(context, result.message, Toast.LENGTH_LONG).show()
        onDone(result.success)
    }
}

/**
 * Starts downloads for queued scenes: sets them monitored and triggers a Whisparr search.
 * [knownMovieIds] (lower-cased stash id -> Whisparr movie id) avoids per-scene lookups when available.
 */
internal fun launchStartDownloads(
    scope: CoroutineScope,
    context: Context,
    client: WhisparrClient,
    config: WhisparrConfig,
    stashIds: Collection<String>,
    knownMovieIds: Map<String, Int> = emptyMap(),
    onDone: (startedStashIds: Set<String>) -> Unit = {},
) {
    if (stashIds.isEmpty()) return
    scope.launch {
        val ids = resolveMovieIds(client, config, stashIds, knownMovieIds)
        if (ids.isEmpty()) {
            Toast.makeText(context, "Couldn't find these scenes in Whisparr", Toast.LENGTH_LONG).show()
            onDone(emptySet())
            return@launch
        }
        client
            .startDownloads(config, ids.values.distinct())
            .onSuccess {
                WhisparrStatusCache.markStatusesForce(config, ids.keys, WhisparrSceneStatus.MONITORED)
                val n = ids.size
                Toast
                    .makeText(context, "Downloading $n scene${if (n == 1) "" else "s"} — Whisparr is searching now", Toast.LENGTH_LONG)
                    .show()
                onDone(ids.keys)
            }.onFailure { err ->
                Toast.makeText(context, err.localizedMessage ?: "Failed starting downloads", Toast.LENGTH_LONG).show()
                onDone(emptySet())
            }
    }
}

/** Removes queued scenes from Whisparr (never deletes files). */
internal fun launchRemoveFromQueue(
    scope: CoroutineScope,
    context: Context,
    client: WhisparrClient,
    config: WhisparrConfig,
    stashIds: Collection<String>,
    knownMovieIds: Map<String, Int> = emptyMap(),
    onDone: (removedStashIds: Set<String>) -> Unit = {},
) {
    if (stashIds.isEmpty()) return
    scope.launch {
        val ids = resolveMovieIds(client, config, stashIds, knownMovieIds)
        if (ids.isEmpty()) {
            Toast.makeText(context, "Couldn't find these scenes in Whisparr", Toast.LENGTH_LONG).show()
            onDone(emptySet())
            return@launch
        }
        client
            .removeMovies(config, ids.values.distinct())
            .onSuccess { count ->
                WhisparrStatusCache.markStatusesForce(config, ids.keys, WhisparrSceneStatus.NOT_IN_WHISPARR)
                Toast
                    .makeText(context, "Removed $count scene${if (count == 1) "" else "s"} from the download queue", Toast.LENGTH_SHORT)
                    .show()
                onDone(ids.keys)
            }.onFailure { err ->
                Toast.makeText(context, err.localizedMessage ?: "Failed removing from queue", Toast.LENGTH_LONG).show()
                onDone(emptySet())
            }
    }
}

private suspend fun resolveMovieIds(
    client: WhisparrClient,
    config: WhisparrConfig,
    stashIds: Collection<String>,
    known: Map<String, Int>,
): Map<String, Int> {
    val wanted = stashIds.map { it.trim().lowercase() }.filter { it.isNotEmpty() }.distinct()
    val resolved = wanted.mapNotNull { id -> known[id]?.let { id to it } }.toMap().toMutableMap()
    val missing = wanted.filter { it !in resolved }
    if (missing.isNotEmpty()) {
        resolved += client.findMovieIds(config, missing)
    }
    return resolved
}

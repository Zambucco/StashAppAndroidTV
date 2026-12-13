package com.github.damontecres.stashapp.util

import android.content.Context
import android.util.Log
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.api.SceneStashIdsQuery
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive

/**
 * Result of asking Whisparr to grab a fresh copy of a local scene's file.
 */
data class SceneRedownloadResult(
    val success: Boolean,
    val message: String,
    /** True when Whisparr actually started a search/download. */
    val started: Boolean = false,
)

/**
 * Re-download the file of a local scene via Whisparr, e.g. after an upscale replaced the original
 * with something worse.
 *
 * Whisparr never downloads a scene it already has a file for, so replacing a bad file means
 * removing the Whisparr movie (with its file) and adding it back with an immediate search. The
 * previous root folder and quality profile are reused, and no import exclusion is written, so the
 * scene can come straight back. When Whisparr has no file (or no movie at all) only a search is
 * started.
 *
 * Stash itself is never modified here: the new file is picked up by a library scan once Whisparr
 * imports it.
 *
 * @param sceneId the local Stash scene id
 * @param deleteCurrentFile delete the file Whisparr currently has for the scene before searching
 *   (required when Whisparr still has the bad file)
 */
suspend fun redownloadSceneFromWhisparr(
    context: Context,
    server: StashServer,
    sceneId: String,
    deleteCurrentFile: Boolean,
): SceneRedownloadResult {
    val config =
        WhisparrPreferences.resolveConfig(context, server)
            ?: return failure(context.getString(R.string.rc_whisparr_not_configured))
    val queryEngine = QueryEngine(server)
    val scene =
        runCatching { queryEngine.getScene(sceneId) }.getOrElse { err ->
            Log.e(TAG, "Failed loading scene $sceneId", err)
            return failure(err.localizedMessage ?: context.getString(R.string.rc_scene_not_found))
        } ?: return failure(context.getString(R.string.rc_scene_not_found))

    val stashId =
        findSceneStashId(queryEngine, sceneId)
            ?: return failure(context.getString(R.string.rc_redownload_no_stashdb_link))
    val title = scene.title?.takeIf { it.isNotBlank() } ?: stashId
    val client = WhisparrClient()

    val movieId =
        runCatching { client.findMovieIds(config, listOf(stashId))[stashId.lowercase()] }
            .getOrElse { err ->
                Log.e(TAG, "Failed looking up $stashId in Whisparr", err)
                return failure(err.localizedMessage ?: context.getString(R.string.failed_update))
            }

    // Not in Whisparr (or Whisparr is unreachable): add it and let it search.
    if (movieId == null) {
        val added =
            client.reAddSceneAndSearch(
                config = config,
                stashId = stashId,
                title = title,
                dateIso = scene.date,
                rootFolderPath = config.defaultRootFolder,
                qualityProfileId = config.defaultProfileId,
            )
        return if (added.success) {
            SceneRedownloadResult(
                true,
                context.getString(R.string.rc_redownload_added, title),
                started = true,
            )
        } else {
            failure(added.message)
        }
    }

    val movie = client.getMovie(config, movieId)
    val hasFile = movie?.get("hasFile")?.jsonPrimitive?.booleanOrNull == true
    val movieTitle =
        movie?.get("title")?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: title
    val releaseDate =
        movie?.get("releaseDate")?.jsonPrimitive?.contentOrNull?.take(10) ?: scene.date
    val rootFolderPath = movie?.get("rootFolderPath")?.jsonPrimitive?.contentOrNull
    val qualityProfileId = movie?.get("qualityProfileId")?.jsonPrimitive?.intOrNull

    if (hasFile && !deleteCurrentFile) {
        return failure(context.getString(R.string.rc_redownload_has_file))
    }

    if (hasFile) {
        // Make sure Whisparr can still find the scene before deleting the only copy it has
        if (client.lookupScene(config, stashId) == null) {
            return failure(context.getString(R.string.rc_redownload_lookup_failed))
        }
        val deleted = client.deleteMovie(config, movieId, deleteFiles = true)
        deleted.exceptionOrNull()?.let { err ->
            Log.e(TAG, "Failed deleting Whisparr movie $movieId", err)
            return failure(
                context.getString(
                    R.string.rc_redownload_delete_failed,
                    err.localizedMessage ?: "unknown error",
                ),
            )
        }
        val reAdded =
            client.reAddSceneAndSearch(
                config = config,
                stashId = stashId,
                title = movieTitle,
                dateIso = releaseDate,
                rootFolderPath = rootFolderPath,
                qualityProfileId = qualityProfileId,
            )
        return if (reAdded.success) {
            SceneRedownloadResult(
                true,
                context.getString(R.string.rc_redownload_started, movieTitle),
                started = true,
            )
        } else {
            failure(context.getString(R.string.rc_redownload_readd_failed, reAdded.message))
        }
    }

    // Whisparr has the movie but no file: a plain search is enough.
    val searched = client.startDownloads(config, listOf(movieId))
    searched.exceptionOrNull()?.let { err ->
        Log.e(TAG, "Failed starting Whisparr search for movie $movieId", err)
        return failure(err.localizedMessage ?: context.getString(R.string.failed_update))
    }
    return SceneRedownloadResult(
        true,
        context.getString(R.string.rc_redownload_searching, movieTitle),
        started = true,
    )
}

/**
 * The stash-box id of a local scene, preferring StashDB (what Whisparr matches on).
 *
 * @return null when the scene is not linked to any stash-box
 */
internal suspend fun findSceneStashId(
    queryEngine: QueryEngine,
    sceneId: String,
): String? {
    val stashIds =
        runCatching {
            queryEngine.executeQuery(SceneStashIdsQuery(sceneId)).data?.findScene?.stash_ids.orEmpty()
        }.getOrElse { err ->
            Log.w(TAG, "Failed loading stash ids for scene $sceneId", err)
            emptyList()
        }.filter { it.stash_id.isNotBlank() }
    return stashIds.firstOrNull { it.endpoint.contains("stashdb", ignoreCase = true) }?.stash_id
        ?: stashIds.firstOrNull()?.stash_id
}

private fun failure(message: String) = SceneRedownloadResult(false, message)

private const val TAG = "SceneRedownload"

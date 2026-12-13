package com.github.damontecres.stashapp.util

import android.util.Log
import com.github.damontecres.stashapp.api.SceneStashIdsQuery

/**
 * Result of re-scraping a local scene from its Stash-Box (StashDB) entry.
 */
data class SceneRefreshResult(
    val success: Boolean,
    val message: String,
)

/**
 * Re-download/refresh the metadata & cover of a local scene from the Stash-Box that owns it.
 *
 * The scene keeps its file, playback progress and any user data, but its title, code, date,
 * details, director, studio, performers, tags, urls, Stash-Box link and cover image are refreshed
 * from the box. Scraping and applying reuses the same flow as the tagger
 * ([TaggerEngine.scrapeScene] + [TaggerEngine.applyScrapedScene]), so the remote cover is
 * downloaded again by the Stash server.
 *
 * @param sceneId the local Stash scene id
 * @param preferredEndpoint the Stash-Box endpoint to use first (e.g. the box being browsed in
 * Discover); the box owning the scene's stash-id is preferred over this
 * @param musicEventsMode when true, adult-focused search helpers are skipped
 */
suspend fun refreshSceneFromStashBox(
    server: StashServer,
    sceneId: String,
    preferredEndpoint: String? = null,
    musicEventsMode: Boolean = false,
): SceneRefreshResult {
    val queryEngine = QueryEngine(server)
    val scene =
        runCatching { queryEngine.getScene(sceneId) }.getOrElse { err ->
            Log.e(TAG, "Failed loading scene $sceneId", err)
            return SceneRefreshResult(false, err.localizedMessage ?: "Failed to load the scene")
        } ?: return SceneRefreshResult(false, "Scene not found in Stash")

    val taggerEngine = TaggerEngine(server)
    val boxes =
        runCatching { taggerEngine.listSceneSources(musicEventsMode) }
            .getOrElse { err ->
                Log.e(TAG, "Failed listing scene scrape sources", err)
                return SceneRefreshResult(
                    false,
                    TaggerUtils.formatScrapeError("StashDB", err.localizedMessage),
                )
            }.filter { it.isStashBox }
    if (boxes.isEmpty()) {
        return SceneRefreshResult(false, "No Stash-Box endpoint is configured in Stash")
    }

    val stashIds =
        runCatching {
            queryEngine.executeQuery(SceneStashIdsQuery(sceneId)).data?.findScene?.stash_ids.orEmpty()
        }.getOrElse { err ->
            Log.w(TAG, "Failed loading stash ids for scene $sceneId", err)
            emptyList()
        }

    // Prefer the box that owns this scene's stash-id, then the box the caller is looking at
    val source =
        boxes.firstOrNull { box -> stashIds.any { it.endpoint.matchesEndpoint(box.stashBoxEndpoint) } }
            ?: boxes.firstOrNull { box -> preferredEndpoint.matchesEndpoint(box.stashBoxEndpoint) }
            ?: boxes.first()
    val stashId =
        stashIds.firstOrNull { it.endpoint.matchesEndpoint(source.stashBoxEndpoint) }?.stash_id

    val results =
        runCatching {
            taggerEngine.scrapeScene(
                source = source,
                sceneId = sceneId,
                fallbackQuery = scene.title,
                sceneContext = scene.toScrapeContext(),
                musicEventsMode = musicEventsMode,
            )
        }.getOrElse { err ->
            Log.e(TAG, "Scrape failed for scene $sceneId from ${source.name}", err)
            return SceneRefreshResult(
                false,
                TaggerUtils.formatScrapeError(source.name, err.localizedMessage),
            )
        }

    // When the scene is already linked, only accept the exact same box scene. Otherwise the local
    // scene was matched by URL/fingerprint, so the fragment scrape result is the right one.
    val title = scene.title?.trim().orEmpty()
    val match =
        if (stashId.isNullOrBlank()) {
            // No link yet: an exact title match is safer than whatever the box returned first
            results.firstOrNull { title.isNotEmpty() && it.title?.trim().equals(title, ignoreCase = true) }
                ?: results.firstOrNull()
        } else {
            results.firstOrNull { it.remote_site_id?.equals(stashId, ignoreCase = true) == true }
        } ?: return SceneRefreshResult(
            false,
            "${source.name} no longer has this scene (it may have been merged or deleted there)",
        )

    runCatching {
        taggerEngine.applyScrapedScene(
            scene = scene,
            source = source,
            scraped = match,
            // Refreshing metadata should not flip the scene to "organized"
            options = SceneApplyOptions(markOrganized = false),
        )
    }.onFailure { err ->
        Log.e(TAG, "Failed applying scrape for scene $sceneId", err)
        return SceneRefreshResult(false, err.localizedMessage ?: "Failed to update the scene")
    }

    val matchTitle = match.title?.takeIf { it.isNotBlank() } ?: scene.title ?: sceneId
    return SceneRefreshResult(true, "Refreshed from ${source.name}: $matchTitle")
}

private fun String?.matchesEndpoint(other: String?): Boolean {
    if (this.isNullOrBlank() || other.isNullOrBlank()) return false
    return trim().equals(other.trim(), ignoreCase = true)
}

private const val TAG = "SceneRefresh"

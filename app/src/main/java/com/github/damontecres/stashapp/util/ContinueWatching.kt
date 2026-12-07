package com.github.damontecres.stashapp.util

import android.util.Log
import com.apollographql.apollo.api.Optional
import com.github.damontecres.stashapp.api.CountScenesQuery
import com.github.damontecres.stashapp.api.fragment.SlimSceneData
import com.github.damontecres.stashapp.api.type.CriterionModifier
import com.github.damontecres.stashapp.api.type.FindFilterType
import com.github.damontecres.stashapp.api.type.IntCriterionInput
import com.github.damontecres.stashapp.api.type.SceneFilterType
import com.github.damontecres.stashapp.api.type.SortDirectionEnum
import com.github.damontecres.stashapp.data.DataType
import com.github.damontecres.stashapp.data.SortAndDirection
import com.github.damontecres.stashapp.data.SortOption
import com.github.damontecres.stashapp.data.StashFindFilter
import com.github.damontecres.stashapp.suppliers.FilterArgs
import com.github.damontecres.stashapp.util.FrontPageParser.FrontPageRow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.util.concurrent.atomic.AtomicInteger

/**
 * Client-only "Continue Watching" home row: in-progress scenes (resume_time > 0), most recently
 * played first. Local to the device; it is never written to the server's frontPageContent or saved
 * filters.
 */
object ContinueWatching {
    fun sceneFilter(): SceneFilterType =
        SceneFilterType(
            resume_time =
                Optional.present(
                    IntCriterionInput(
                        value = 0,
                        modifier = CriterionModifier.GREATER_THAN,
                    ),
                ),
        )

    fun findFilter(): StashFindFilter = StashFindFilter(SortAndDirection(SortOption.LastPlayedAt, SortDirectionEnum.DESC))

    /**
     * The equivalent grid filter, also used for "View all"
     */
    fun filterArgs(name: String): FilterArgs =
        FilterArgs(
            dataType = DataType.SCENE,
            name = name,
            findFilter = findFilter(),
            objectFilter = sceneFilter(),
        )

    fun findFilterType(perPage: Int): FindFilterType = findFilter().toFindFilterType(page = 1, perPage = perPage)

    fun isContinueWatchingRow(row: FrontPageRow.Success): Boolean = row.filter == filterArgs(row.name)

    /**
     * Returns the row. When [data] is empty the row is still returned, so Home shows an empty
     * Continue Watching section (e.g. right after "Clear all"). Callers skip the row entirely when
     * the preference is off.
     */
    fun buildRow(
        name: String,
        data: List<SlimSceneData>,
    ): FrontPageRow.Success = FrontPageRow.Success(name = name, filter = filterArgs(name), data = data)

    /**
     * Number of scenes currently in Continue Watching (across all pages)
     */
    suspend fun countAll(queryEngine: QueryEngine): Int =
        queryEngine
            .executeQuery(CountScenesQuery(findFilterType(perPage = 1), sceneFilter(), null))
            .data
            ?.findScenes
            ?.count ?: 0

    /**
     * "Clear all": removes the resume point of every scene in Continue Watching. Play count and play
     * duration (history) are kept, so new playback adds scenes back normally.
     *
     * Repeatedly fetches the first page (cleared scenes drop out of the filter) until it is empty,
     * or a page clears nothing (avoids looping forever on persistent errors).
     *
     * @return the number of scenes cleared
     */
    suspend fun clearAll(
        queryEngine: QueryEngine,
        resetResume: suspend (sceneId: String) -> Boolean,
        pageSize: Int = 100,
        concurrency: Int = 4,
        onProgress: suspend (cleared: Int) -> Unit = {},
    ): Int {
        val cleared = AtomicInteger(0)
        val semaphore = Semaphore(concurrency)
        while (true) {
            currentCoroutineContext().ensureActive()
            val page =
                queryEngine.findScenes(
                    findFilter = findFilterType(pageSize),
                    sceneFilter = sceneFilter(),
                    useRandom = false,
                )
            if (page.isEmpty()) break
            val pageCleared = AtomicInteger(0)
            coroutineScope {
                page
                    .map { scene ->
                        async {
                            semaphore.withPermit {
                                val ok =
                                    try {
                                        resetResume(scene.id)
                                    } catch (ce: CancellationException) {
                                        throw ce
                                    } catch (ex: Exception) {
                                        Log.w(TAG, "Failed to clear resume for scene ${scene.id}", ex)
                                        false
                                    }
                                if (ok) {
                                    pageCleared.incrementAndGet()
                                    onProgress(cleared.incrementAndGet())
                                }
                            }
                        }
                    }.awaitAll()
            }
            if (pageCleared.get() == 0) break
        }
        return cleared.get()
    }

    private const val TAG = "ContinueWatching"

    /**
     * Places [newRow] at index 0 ahead of the server rows: replaces an existing Continue Watching row
     * in place (so row focus restoration keeps working), inserts it if absent, or removes it when
     * [newRow] is null.
     */
    fun applyRow(
        rows: List<FrontPageRow.Success>,
        newRow: FrontPageRow.Success?,
    ): List<FrontPageRow.Success> {
        val hasRow = rows.isNotEmpty() && isContinueWatchingRow(rows[0])
        return when {
            newRow == null && hasRow -> rows.drop(1)
            newRow != null && hasRow -> listOf(newRow) + rows.drop(1)
            newRow != null -> listOf(newRow) + rows
            else -> rows
        }
    }

    /**
     * Resume position in milliseconds, preferring the freshest local watch state overlay
     */
    fun resumePositionMs(scene: SlimSceneData): Long {
        val resumeTime =
            SceneWatchStateStore.resolveResumeTime(
                scene.resume_time,
                SceneWatchStateStore.get(scene.id),
            )
        return ((resumeTime ?: 0.0) * 1000).toLong().coerceAtLeast(0L)
    }
}

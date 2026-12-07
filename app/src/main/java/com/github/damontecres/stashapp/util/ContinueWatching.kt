package com.github.damontecres.stashapp.util

import android.util.Log
import com.apollographql.apollo.api.Optional
import com.github.damontecres.stashapp.api.CountScenesQuery
import com.github.damontecres.stashapp.api.fragment.SavedFilter
import com.github.damontecres.stashapp.api.fragment.SlimSceneData
import com.github.damontecres.stashapp.api.type.CriterionModifier
import com.github.damontecres.stashapp.api.type.FilterMode
import com.github.damontecres.stashapp.api.type.FindFilterType
import com.github.damontecres.stashapp.api.type.IntCriterionInput
import com.github.damontecres.stashapp.api.type.SaveFilterInput
import com.github.damontecres.stashapp.api.type.SceneFilterType
import com.github.damontecres.stashapp.api.type.SortDirectionEnum
import com.github.damontecres.stashapp.data.DataType
import com.github.damontecres.stashapp.data.SortAndDirection
import com.github.damontecres.stashapp.data.SortOption
import com.github.damontecres.stashapp.data.StashFindFilter
import com.github.damontecres.stashapp.filter.output.toMap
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

    fun buildSaveFilterInput(name: String): SaveFilterInput {
        val resumeCriterion = sceneFilter().resume_time.getOrNull()!!.toMap()
        return SaveFilterInput(
            mode = FilterMode.SCENES,
            name = name,
            find_filter =
                Optional.present(
                    FindFilterType(
                        sort = Optional.present(SortOption.LastPlayedAt.key),
                        direction = Optional.present(SortDirectionEnum.DESC),
                    ),
                ),
            object_filter =
                Optional.present(
                    mapOf("resume_time" to resumeCriterion),
                ),
        )
    }

    fun isContinueWatchingSavedFilter(filter: SavedFilter): Boolean {
        if (filter.mode != FilterMode.SCENES) return false
        val ff = filter.find_filter ?: return false
        if (ff.sort != SortOption.LastPlayedAt.key || ff.direction != SortDirectionEnum.DESC) {
            return false
        }
        val objectFilter = filter.object_filter as? Map<*, *> ?: return false
        val resumeCriterion = objectFilter["resume_time"] as? Map<*, *> ?: return false
        val modifier = resumeCriterion["modifier"]?.toString() ?: return false
        if (modifier != CriterionModifier.GREATER_THAN.rawValue) return false
        val rawValue = resumeCriterion["value"]
        val numericValue =
            when (rawValue) {
                is Map<*, *> -> rawValue["value"]
                else -> rawValue
            }
        val parsed =
            when (numericValue) {
                is Number -> numericValue.toDouble()
                is String -> numericValue.toDoubleOrNull()
                else -> null
            }
        return parsed == 0.0
    }

    fun isContinueWatchingRow(row: FrontPageRow.Success): Boolean =
        row.filter.dataType == DataType.SCENE &&
            row.filter.objectFilter == sceneFilter() &&
            row.filter.findFilter?.sortAndDirection == findFilter().sortAndDirection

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
     * Replaces an existing Continue Watching row in place (preserving its title/filter if it came
     * from a server saved filter), prepends [newRow] at index 0 if absent, or removes the existing
     * Continue Watching row when [newRow] is null.
     */
    fun applyRow(
        rows: List<FrontPageRow.Success>,
        newRow: FrontPageRow.Success?,
    ): List<FrontPageRow.Success> {
        val existingIndex = rows.indexOfFirst { isContinueWatchingRow(it) }
        return when {
            newRow == null && existingIndex >= 0 ->
                rows.filterIndexed { index, _ -> index != existingIndex }

            newRow != null && existingIndex >= 0 ->
                rows.mapIndexed { index, row ->
                    if (index == existingIndex) {
                        if (row.name == newRow.name && row.filter == newRow.filter) {
                            newRow
                        } else {
                            row.copy(data = newRow.data)
                        }
                    } else {
                        row
                    }
                }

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

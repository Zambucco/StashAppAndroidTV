package com.github.damontecres.stashapp.util

import com.apollographql.apollo.api.Optional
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
     * Returns the row, or null if there is nothing in progress (the row is skipped when empty)
     */
    fun buildRow(
        name: String,
        data: List<SlimSceneData>,
    ): FrontPageRow.Success? =
        if (data.isEmpty()) {
            null
        } else {
            FrontPageRow.Success(name = name, filter = filterArgs(name), data = data)
        }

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

package com.github.damontecres.stashapp.util

import com.apollographql.apollo.api.Optional
import com.github.damontecres.stashapp.api.fragment.SavedFilter
import com.github.damontecres.stashapp.api.type.FindFilterType
import com.github.damontecres.stashapp.api.type.SaveFilterInput

/**
 * Input to rename [saved]. saveFilter overwrites the whole record, so every other field is copied
 * unmodified from the server's SavedFilter (omitting a field would wipe it).
 */
fun buildRenameSaveFilterInput(
    saved: SavedFilter,
    newName: String,
): SaveFilterInput =
    SaveFilterInput(
        id = Optional.present(saved.id),
        mode = saved.mode,
        name = newName,
        find_filter =
            Optional.presentIfNotNull(
                saved.find_filter?.let { ff ->
                    FindFilterType(
                        q = Optional.presentIfNotNull(ff.q),
                        page = Optional.presentIfNotNull(ff.page),
                        per_page = Optional.presentIfNotNull(ff.per_page),
                        sort = Optional.presentIfNotNull(ff.sort),
                        direction = Optional.presentIfNotNull(ff.direction),
                    )
                },
            ),
        object_filter = Optional.presentIfNotNull(saved.object_filter),
        ui_options = Optional.presentIfNotNull(saved.ui_options),
    )

/**
 * Sort order of the saved filters list
 */
fun sortSavedFilters(filters: List<SavedFilter>): List<SavedFilter> = filters.sortedBy { it.name }

/**
 * After deleting [deletedId] from [sortedIds], the id to focus: the next entry, else the previous,
 * else null (focus the "Create filter" header instead).
 */
fun focusIdAfterDelete(
    sortedIds: List<String>,
    deletedId: String,
): String? {
    val index = sortedIds.indexOf(deletedId)
    if (index < 0) return null
    return when {
        index < sortedIds.lastIndex -> sortedIds[index + 1]
        index > 0 -> sortedIds[index - 1]
        else -> null
    }
}

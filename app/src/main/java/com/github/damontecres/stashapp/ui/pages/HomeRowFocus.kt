package com.github.damontecres.stashapp.ui.pages

import com.github.damontecres.stashapp.api.fragment.StashData
import com.github.damontecres.stashapp.util.ContinueWatching
import com.github.damontecres.stashapp.util.FrontPageParser

internal const val HOME_ROW_VIEW_ALL_KEY = "view_all"
internal const val HOME_ROW_CLEAR_ALL_KEY = "clear_all"
internal const val HOME_ROW_EMPTY_KEY = "empty"
internal const val CONTINUE_WATCHING_ROW_KEY = "continue_watching"

/**
 * Builds unique, stable keys with [base], appending an occurrence counter to duplicates
 */
private fun <T> uniqueKeys(
    items: List<T>,
    base: (Int, T) -> String,
): List<String> {
    val seen = mutableMapOf<String, Int>()
    return items.mapIndexed { index, item ->
        val key = base(index, item)
        val count = seen.getOrDefault(key, 0)
        seen[key] = count + 1
        if (count == 0) key else "$key#$count"
    }
}

/**
 * Stable keys for the home rows, so a row keeps its state and focus when the client-only
 * Continue Watching row is inserted or removed at the top
 */
internal fun homeRowKeys(rows: List<FrontPageParser.FrontPageRow.Success>): List<String> =
    uniqueKeys(rows) { _, row ->
        if (ContinueWatching.isContinueWatchingRow(row)) {
            CONTINUE_WATCHING_ROW_KEY
        } else {
            "${row.filter.dataType.name}:${row.name}"
        }
    }

/**
 * Stable keys for the items of a home row (by id when available)
 */
internal fun homeRowItemKeys(data: List<*>): List<String> =
    uniqueKeys(data) { index, item ->
        (item as? StashData)?.id?.let { "id:$it" } ?: "idx:$index"
    }

/**
 * The index to focus in a row after its [data] was replaced: the position of the previously
 * focused item ([focusedItemId]) if it is still present, otherwise [focusedIndex] clamped to the
 * row (index data.size is the "View all" card; [trailingCards] counts the cards after the items,
 * e.g. 2 when Continue Watching also shows "Clear all").
 */
internal fun remapFocusedIndex(
    data: List<*>,
    focusedIndex: Int,
    focusedItemId: String?,
    trailingCards: Int = 1,
): Int {
    if (focusedItemId != null) {
        val index = data.indexOfFirst { (it as? StashData)?.id == focusedItemId }
        if (index >= 0) return index
    }
    val last = if (data.isEmpty()) 0 else data.size + trailingCards - 1
    return focusedIndex.coerceIn(0, last.coerceAtLeast(0))
}

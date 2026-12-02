package com.github.damontecres.stashapp.util

import com.github.damontecres.stashapp.api.fragment.StashData
import com.github.damontecres.stashapp.data.DataType

data class RightClickPickerRequest(
    val dataType: DataType,
    val title: String,
    val allowCreate: Boolean = true,
    val onSelected: (StashData) -> Unit,
)

/**
 * Appends [newId] to [existingIds] preserving order if it is not already present.
 */
fun appendUniqueId(
    existingIds: Collection<String>,
    newId: String,
): List<String> =
    if (existingIds.contains(newId)) {
        existingIds.toList()
    } else {
        existingIds.toList() + newId
    }

enum class PerformerImageTargetAction {
    UPDATE_DIRECTLY,
    CHOOSE_FROM_ATTACHED,
    SEARCH_PERFORMER,
}

/**
 * Merges `(performerId, performerName)` pairs across sources, ignoring blank IDs and preserving first-seen order.
 */
fun mergeUniquePerformers(
    vararg sources: List<Pair<String, String>>,
): List<Pair<String, String>> =
    sources
        .asSequence()
        .flatten()
        .filter { (id, _) -> id.isNotBlank() }
        .distinctBy { it.first }
        .toList()

/**
 * Determines how "Update Performer Image" should proceed given the resolved performer candidates.
 */
fun resolvePerformerImageAction(
    candidates: List<Pair<String, String>>,
): PerformerImageTargetAction =
    when (candidates.size) {
        0 -> PerformerImageTargetAction.SEARCH_PERFORMER
        1 -> PerformerImageTargetAction.UPDATE_DIRECTLY
        else -> PerformerImageTargetAction.CHOOSE_FROM_ATTACHED
    }

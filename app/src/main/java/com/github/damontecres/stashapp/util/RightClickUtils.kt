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

package com.github.damontecres.stashapp.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.github.damontecres.stashapp.R

/**
 * Read-only "More info" section listing an item's custom fields as key/value rows.
 *
 * Use [com.github.damontecres.stashapp.util.customFieldEntries] to build [entries]. Adds nothing if [entries] is empty.
 *
 * Rows have no click action, but stay focusable (the [TableRowComposable] default) so D-pad Up/Down scrolls
 * through them one at a time.
 */
fun LazyListScope.moreInfoSection(
    entries: List<Pair<String, String>>,
    modifier: Modifier = Modifier,
) {
    if (entries.isEmpty()) return

    item(key = "more_info_title") {
        Text(
            text = stringResource(R.string.stashapp_custom_fields_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = modifier.padding(top = 12.dp, bottom = 4.dp),
        )
    }

    itemsIndexed(
        items = entries,
        // Index keeps keys unique even if two raw keys format to the same string
        key = { index, entry -> "more_info_${index}_${entry.first}" },
    ) { _, (key, value) ->
        TableRowComposable(
            row =
                TableRow(
                    key = { mod -> Text(text = "$key:", modifier = mod) },
                    value = { mod ->
                        Text(
                            text = value,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = mod,
                        )
                    },
                ),
            modifier = modifier,
        )
    }
}

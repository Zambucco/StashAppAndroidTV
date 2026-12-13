package com.github.damontecres.stashapp.ui.components

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.api.FindDuplicateScenesQuery
import com.github.damontecres.stashapp.ui.compat.Button
import com.github.damontecres.stashapp.ui.compat.FilterChipButton
import com.github.damontecres.stashapp.ui.theme.LocalAppDesignTokens
import com.github.damontecres.stashapp.ui.tryRequestFocus
import com.github.damontecres.stashapp.util.MutationEngine
import com.github.damontecres.stashapp.util.QueryEngine
import com.github.damontecres.stashapp.util.StashServer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private val DUPLICATE_DISTANCES =
    listOf(
        0 to "Exact (0)",
        4 to "Close (4)",
        8 to "Loose (8)",
    )

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DuplicateScenesDialog(
    server: StashServer,
    canDelete: Boolean,
    onOpenScene: (String) -> Unit,
    onDismissRequest: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tokens = LocalAppDesignTokens.current
    val firstFocus = remember { FocusRequester() }

    var distance by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var deletingSceneId by remember { mutableStateOf<String?>(null) }
    var confirmDeleteSceneId by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var groups by remember { mutableStateOf<List<List<FindDuplicateScenesQuery.FindDuplicateScene>>>(emptyList()) }

    fun loadDuplicates(dist: Int) {
        loading = true
        errorMessage = null
        confirmDeleteSceneId = null
        scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    QueryEngine(server).findDuplicateScenes(distance = dist)
                }
            }.onSuccess { result ->
                groups = result.filter { it.size > 1 }
                loading = false
            }.onFailure { err ->
                errorMessage = err.localizedMessage ?: "Failed to load duplicate scenes"
                loading = false
            }
        }
    }

    LaunchedEffect(server, distance) {
        loadDuplicates(distance)
    }

    LaunchedEffect(Unit) {
        firstFocus.tryRequestFocus()
    }

    BasicDialog(
        onDismissRequest = { if (deletingSceneId == null) onDismissRequest() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
        elevation = 8.dp,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier =
                Modifier
                    .fillMaxWidth(0.9f)
                    .fillMaxHeight(0.88f)
                    .padding(20.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.duplicates_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text =
                            if (loading) {
                                stringResource(R.string.duplicates_subtitle)
                            } else {
                                "${groups.size} duplicate group${if (groups.size == 1) "" else "s"} found"
                            },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Button(
                    onClick = onDismissRequest,
                    enabled = deletingSceneId == null,
                ) {
                    Text(text = stringResource(R.string.close))
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DUPLICATE_DISTANCES.forEachIndexed { idx, (distVal, label) ->
                    FilterChipButton(
                        label = label,
                        selected = distance == distVal,
                        onClick = { if (distance != distVal) distance = distVal },
                        modifier = if (idx == 0) Modifier.focusRequester(firstFocus) else Modifier,
                    )
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                Text(
                    text = errorMessage!!,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            when {
                loading -> {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgress()
                    }
                }

                groups.isEmpty() -> {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "No duplicate scenes found at distance $distance.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    ) {
                        itemsIndexed(groups) { groupIndex, group ->
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .background(tokens.cardContainer, RoundedCornerShape(tokens.cardCornerRadius))
                                        .border(1.dp, tokens.subtleBorder, RoundedCornerShape(tokens.cardCornerRadius))
                                        .padding(12.dp),
                            ) {
                                Text(
                                    text = "Group ${groupIndex + 1} (${group.size} scenes)",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = tokens.accent,
                                    fontWeight = FontWeight.SemiBold,
                                )

                                group.forEach { scene ->
                                    val file = scene.files.firstOrNull()
                                    val displayTitle =
                                        scene.title?.takeIf { it.isNotBlank() }
                                            ?: file?.basename?.takeIf { it.isNotBlank() }
                                            ?: "Scene #${scene.id}"
                                    val metaParts =
                                        buildList {
                                            if (file != null && file.width > 0 && file.height > 0) {
                                                add("${file.width}×${file.height}")
                                            }
                                            val sizeBytes = file?.size?.toString()?.toLongOrNull() ?: 0L
                                            if (sizeBytes > 0L) {
                                                add(formatBytes(sizeBytes))
                                            }
                                            if (file != null && file.duration > 0) {
                                                add(formatDuration(file.duration))
                                            }
                                            if (scene.organized) {
                                                add("Organized")
                                            }
                                        }.joinToString(" • ")

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        if (!scene.paths.screenshot.isNullOrBlank()) {
                                            AsyncImage(
                                                model = scene.paths.screenshot,
                                                contentDescription = displayTitle,
                                                contentScale = ContentScale.Crop,
                                                modifier =
                                                    Modifier
                                                        .width(108.dp)
                                                        .height(60.dp)
                                                        .clip(RoundedCornerShape(6.dp)),
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = displayTitle,
                                                style = MaterialTheme.typography.bodyLarge,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            if (metaParts.isNotBlank()) {
                                                Text(
                                                    text = metaParts,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                            if (!file?.path.isNullOrBlank()) {
                                                Text(
                                                    text = file!!.path,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }

                                        Button(
                                            onClick = { onOpenScene(scene.id) },
                                            enabled = deletingSceneId == null,
                                        ) {
                                            Text("Open", maxLines = 1, softWrap = false)
                                        }

                                        if (canDelete) {
                                            if (confirmDeleteSceneId == scene.id) {
                                                Button(
                                                    enabled = deletingSceneId == null,
                                                    onClick = {
                                                        deletingSceneId = scene.id
                                                        confirmDeleteSceneId = null
                                                        scope.launch {
                                                            runCatching {
                                                                withContext(Dispatchers.IO) {
                                                                    MutationEngine(server).deleteScene(
                                                                        sceneId = scene.id,
                                                                        deleteFiles = true,
                                                                        deleteGenerated = true,
                                                                    )
                                                                }
                                                            }.onSuccess {
                                                                groups =
                                                                    groups
                                                                        .map { g -> g.filterNot { it.id == scene.id } }
                                                                        .filter { it.size > 1 }
                                                                deletingSceneId = null
                                                                Toast.makeText(context, "Deleted scene", Toast.LENGTH_SHORT).show()
                                                            }.onFailure { err ->
                                                                errorMessage = err.localizedMessage ?: "Failed to delete scene"
                                                                deletingSceneId = null
                                                            }
                                                        }
                                                    },
                                                ) {
                                                    Text("Confirm Delete", maxLines = 1, softWrap = false)
                                                }
                                                Button(
                                                    enabled = deletingSceneId == null,
                                                    onClick = { confirmDeleteSceneId = null },
                                                ) {
                                                    Text("Cancel", maxLines = 1, softWrap = false)
                                                }
                                            } else {
                                                Button(
                                                    enabled = deletingSceneId == null,
                                                    onClick = { confirmDeleteSceneId = scene.id },
                                                ) {
                                                    Text(
                                                        if (deletingSceneId == scene.id) "Deleting…" else "Delete",
                                                        maxLines = 1,
                                                        softWrap = false,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatBytes(bytes: Long): String {
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1024.0) {
        String.format(Locale.US, "%.2f GB", mb / 1024.0)
    } else {
        String.format(Locale.US, "%.0f MB", mb)
    }
}

private fun formatDuration(seconds: Double): String {
    val total = seconds.toInt().coerceAtLeast(0)
    val mins = total / 60
    val secs = total % 60
    return String.format(Locale.US, "%d:%02d", mins, secs)
}

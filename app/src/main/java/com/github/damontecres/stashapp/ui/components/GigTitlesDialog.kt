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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.apollographql.apollo.api.Optional
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.api.type.FindFilterType
import com.github.damontecres.stashapp.api.type.SortDirectionEnum
import com.github.damontecres.stashapp.ui.compat.Button
import com.github.damontecres.stashapp.ui.compat.FilterChipButton
import com.github.damontecres.stashapp.ui.compat.PrimaryActionButton
import com.github.damontecres.stashapp.ui.theme.LocalAppDesignTokens
import com.github.damontecres.stashapp.ui.tryRequestFocus
import com.github.damontecres.stashapp.util.DerivedPerformanceInfo
import com.github.damontecres.stashapp.util.KnownEntities
import com.github.damontecres.stashapp.util.MutationEngine
import com.github.damontecres.stashapp.util.PerformanceTitleParser
import com.github.damontecres.stashapp.util.QueryEngine
import com.github.damontecres.stashapp.util.StashServer
import com.github.damontecres.stashapp.util.TitleStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** How many scenes are sampled for the two pass (repeat detection) analysis */
private const val GIG_TITLE_SAMPLE_LIMIT = 500

private data class GigTitleRow(
    val sceneId: String,
    val info: DerivedPerformanceInfo,
    val applied: Boolean = false,
)

private enum class GigTitleFilter(
    val label: String,
) {
    ALL("All"),
    READY("Ready"),
    REVIEW("Review"),
    UNPARSEABLE("Unparsed"),
    SKIPPED("Skipped"),
    ;

    fun matches(status: TitleStatus): Boolean =
        when (this) {
            ALL -> true
            READY -> status == TitleStatus.READY
            REVIEW -> status == TitleStatus.REVIEW
            UNPARSEABLE -> status == TitleStatus.UNPARSEABLE
            SKIPPED -> status == TitleStatus.NON_PERFORMANCE
        }
}

private fun DerivedPerformanceInfo.summaryLine(): String =
    buildList {
        song?.let { add(it) }
        if (artists.isNotEmpty()) add(artists.joinToString(" & "))
        venue?.let { add(it) }
        festival?.let { add(it) }
        date?.let { add(it) }
    }.joinToString(" • ")

/**
 * Splits performance titles into song/artist/venue/festival/date using [PerformanceTitleParser] and lets the user
 * apply the derived song titles back to the server. Only scenes that already have a title are analyzed.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GigTitlesDialog(
    server: StashServer,
    canEdit: Boolean,
    onOpenScene: (String) -> Unit,
    onDismissRequest: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tokens = LocalAppDesignTokens.current
    val firstFocus = remember { FocusRequester() }

    var loading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var rows by remember { mutableStateOf<List<GigTitleRow>>(emptyList()) }
    var sampledScenes by remember { mutableStateOf(0) }
    var filter by remember { mutableStateOf(GigTitleFilter.ALL) }
    var busySceneId by remember { mutableStateOf<String?>(null) }
    var applyingAll by remember { mutableStateOf(false) }

    fun reload() {
        loading = true
        errorMessage = null
        scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    val scenes =
                        QueryEngine(server).findScenes(
                            findFilter =
                                FindFilterType(
                                    sort = Optional.present("date"),
                                    direction = Optional.present(SortDirectionEnum.DESC),
                                    per_page = Optional.present(GIG_TITLE_SAMPLE_LIMIT),
                                ),
                            useRandom = false,
                        )
                    val known =
                        KnownEntities(
                            artists =
                                scenes
                                    .flatMap { it.performers }
                                    .mapNotNull { it.name }
                                    .filter { it.isNotBlank() }
                                    .distinct(),
                            venues =
                                scenes
                                    .mapNotNull { it.studio?.name }
                                    .filter { it.isNotBlank() }
                                    .distinct(),
                            festivals =
                                scenes
                                    .flatMap { it.groups }
                                    .mapNotNull { it.group.name }
                                    .filter { it.isNotBlank() }
                                    .distinct(),
                        )
                    val titled =
                        scenes.mapNotNull { scene ->
                            scene.title?.takeIf { it.isNotBlank() }?.let { scene.id to it }
                        }
                    val infos = PerformanceTitleParser.derive(titled.map { it.second }, known)
                    Triple(titled.map { it.first }.zip(infos), scenes.size, titled.size)
                }
            }.onSuccess { (pairs, sceneCount, _) ->
                rows = pairs.map { (sceneId, info) -> GigTitleRow(sceneId, info) }
                sampledScenes = sceneCount
                loading = false
            }.onFailure { err ->
                errorMessage = err.localizedMessage ?: "Failed to load scenes"
                loading = false
            }
        }
    }

    LaunchedEffect(server) {
        reload()
    }

    suspend fun applyRow(row: GigTitleRow): Boolean {
        val newTitle = row.info.titleToApply ?: return false
        val updated =
            runCatching {
                withContext(Dispatchers.IO) {
                    MutationEngine(server).updateSceneTitle(row.sceneId, newTitle)
                }
            }.getOrNull()
        return if (updated != null) {
            rows = rows.map { if (it.sceneId == row.sceneId) it.copy(applied = true) else it }
            true
        } else {
            false
        }
    }

    val readyRows = rows.filter { it.info.status == TitleStatus.READY && !it.applied }
    val visibleRows = rows.filter { filter.matches(it.info.status) }
    val reviewCount = rows.count { it.info.status == TitleStatus.REVIEW }

    fun applyAllReady() {
        if (!canEdit || applyingAll || busySceneId != null || readyRows.isEmpty()) return
        val pending = readyRows
        applyingAll = true
        errorMessage = null
        scope.launch {
            var applied = 0
            var failed = 0
            pending.forEach { row ->
                busySceneId = row.sceneId
                if (applyRow(row)) applied++ else failed++
            }
            busySceneId = null
            applyingAll = false
            val message =
                when {
                    failed == 0 -> "Applied $applied title${if (applied == 1) "" else "s"}"
                    applied == 0 -> "Failed to apply $failed title${if (failed == 1) "" else "s"}"
                    else -> "Applied $applied, failed $failed"
                }
            if (failed > 0) errorMessage = message
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(Unit) {
        firstFocus.tryRequestFocus()
    }

    BasicDialog(
        onDismissRequest = { if (busySceneId == null && !applyingAll) onDismissRequest() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
        elevation = 8.dp,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier =
                Modifier
                    .fillMaxWidth(0.92f)
                    .fillMaxHeight(0.9f)
                    .padding(20.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.gig_titles),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text =
                            if (loading) {
                                stringResource(R.string.gig_titles_subtitle)
                            } else {
                                "${rows.size} titled performances from $sampledScenes scenes • $reviewCount to review"
                            },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Button(
                    onClick = onDismissRequest,
                    enabled = busySceneId == null && !applyingAll,
                ) {
                    Text(text = stringResource(R.string.close))
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                GigTitleFilter.entries.forEachIndexed { idx, option ->
                    val count = rows.count { option.matches(it.info.status) }
                    FilterChipButton(
                        label = "${option.label} ($count)",
                        selected = filter == option,
                        onClick = { filter = option },
                        modifier = if (idx == 0) Modifier.focusRequester(firstFocus) else Modifier,
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PrimaryActionButton(
                    enabled = canEdit && readyRows.isNotEmpty() && !applyingAll && busySceneId == null,
                    onClick = { applyAllReady() },
                ) {
                    Icon(Icons.Default.Check, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text(
                        text =
                            if (applyingAll) {
                                "Applying…"
                            } else {
                                "Apply all ready (${readyRows.size})"
                            },
                        maxLines = 1,
                        softWrap = false,
                    )
                }
                Button(
                    enabled = !loading && busySceneId == null && !applyingAll,
                    onClick = { reload() },
                ) {
                    Text(text = "Reload", maxLines = 1, softWrap = false)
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
                    Box(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgress()
                    }
                }

                visibleRows.isEmpty() -> {
                    Box(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text =
                                if (rows.isEmpty()) {
                                    "No titled performances found on this server."
                                } else {
                                    "Nothing in this bucket."
                                },
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    ) {
                        items(visibleRows, key = { it.sceneId }) { row ->
                            GigTitleRowCard(
                                row = row,
                                canEdit = canEdit,
                                busy = busySceneId == row.sceneId || applyingAll,
                                onOpenScene = onOpenScene,
                                onApply = {
                                    busySceneId = row.sceneId
                                    scope.launch {
                                        val ok = applyRow(row)
                                        busySceneId = null
                                        if (!ok) {
                                            errorMessage = "Failed to update title for scene ${row.sceneId}"
                                        }
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}


@Composable
private fun GigTitleRowCard(
    row: GigTitleRow,
    canEdit: Boolean,
    busy: Boolean,
    onOpenScene: (String) -> Unit,
    onApply: () -> Unit,
) {
    val tokens = LocalAppDesignTokens.current
    val info = row.info
    val statusColor =
        when (info.status) {
            TitleStatus.READY -> tokens.accent
            TitleStatus.REVIEW -> MaterialTheme.colorScheme.error
            TitleStatus.UNPARSEABLE -> MaterialTheme.colorScheme.onSurfaceVariant
            TitleStatus.NON_PERFORMANCE -> MaterialTheme.colorScheme.onSurfaceVariant
        }
    val summary = info.summaryLine()
    val proposed = info.titleToApply

    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier =
            Modifier
                .fillMaxWidth()
                .background(tokens.cardContainer, RoundedCornerShape(tokens.cardCornerRadius))
                .border(1.dp, tokens.subtleBorder, RoundedCornerShape(tokens.cardCornerRadius))
                .padding(12.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = info.rawTitle,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (summary.isNotBlank()) {
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (proposed != null && proposed != info.rawTitle) {
                    Text(
                        text = "→ $proposed",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                val notes = info.notes.joinToString(" • ")
                if (notes.isNotBlank()) {
                    Text(
                        text = notes,
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Text(
                text = info.status.name,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = statusColor,
                maxLines = 1,
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = { onOpenScene(row.sceneId) }, enabled = !busy) {
                Text(text = "Open", maxLines = 1, softWrap = false)
            }
            if (info.status == TitleStatus.READY && canEdit) {
                Button(
                    onClick = onApply,
                    enabled = !busy && !row.applied,
                ) {
                    Text(
                        text =
                            when {
                                row.applied -> "Applied"
                                busy -> "Applying…"
                                else -> "Apply title"
                            },
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}


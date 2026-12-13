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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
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
import com.github.damontecres.stashapp.api.fragment.SlimSceneData
import com.github.damontecres.stashapp.api.type.CustomFieldsInput
import com.github.damontecres.stashapp.api.type.FindFilterType
import com.github.damontecres.stashapp.api.type.GroupCreateInput
import com.github.damontecres.stashapp.api.type.PerformerCreateInput
import com.github.damontecres.stashapp.api.type.SceneGroupInput
import com.github.damontecres.stashapp.api.type.SceneUpdateInput
import com.github.damontecres.stashapp.api.type.SortDirectionEnum
import com.github.damontecres.stashapp.api.type.TagCreateInput
import com.github.damontecres.stashapp.ui.compat.Button
import com.github.damontecres.stashapp.ui.compat.FilterChipButton
import com.github.damontecres.stashapp.ui.compat.PrimaryActionButton
import com.github.damontecres.stashapp.ui.theme.LocalAppDesignTokens
import com.github.damontecres.stashapp.ui.tryRequestFocus
import com.github.damontecres.stashapp.util.DATE_PRECISION_FIELD
import com.github.damontecres.stashapp.util.DerivedPerformanceInfo
import com.github.damontecres.stashapp.util.EntityType
import com.github.damontecres.stashapp.util.KnownEntities
import com.github.damontecres.stashapp.util.MutationEngine
import com.github.damontecres.stashapp.util.NEEDS_SONG_TAG
import com.github.damontecres.stashapp.util.ORIGINAL_TITLE_FIELD
import com.github.damontecres.stashapp.util.PerformanceTitleParser
import com.github.damontecres.stashapp.util.ProposedEntity
import com.github.damontecres.stashapp.util.QueryEngine
import com.github.damontecres.stashapp.util.StashServer
import com.github.damontecres.stashapp.util.TitleStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Page size when paginating all scenes on the server */
private const val GIG_TITLE_PAGE_SIZE = 250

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

private fun normalizeEntityLookup(name: String): String = name.trim().lowercase()

/**
 * Splits performance titles into song/artist/venue/festival/date using [PerformanceTitleParser] and lets the user
 * apply the derived song titles (and optionally metadata) back to the server. Only scenes that already have a title
 * are analyzed.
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
    val firstFocus = remember { FocusRequester() }

    var loading by remember { mutableStateOf(true) }
    var scanProgress by remember { mutableStateOf<String?>(null) }
    var scanJob by remember { mutableStateOf<Job?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var rows by remember { mutableStateOf<List<GigTitleRow>>(emptyList()) }
    var loadedScenes by remember { mutableStateOf<List<SlimSceneData>>(emptyList()) }
    var filter by remember { mutableStateOf(GigTitleFilter.ALL) }
    var applyMetadata by remember { mutableStateOf(false) }
    var busySceneId by remember { mutableStateOf<String?>(null) }
    var applyingAll by remember { mutableStateOf(false) }
    var creatingEntities by remember { mutableStateOf(false) }

    val performerIds = remember { mutableStateMapOf<String, String>() }
    val studioIds = remember { mutableStateMapOf<String, String>() }
    val groupIds = remember { mutableStateMapOf<String, String>() }
    val tagIds = remember { mutableStateMapOf<String, String>() }
    val scenesById = remember(loadedScenes) { loadedScenes.associateBy { it.id } }

    fun rederiveRows(scenes: List<SlimSceneData>) {
        val known =
            KnownEntities(
                artists =
                    (performerIds.keys + scenes.flatMap { s -> s.performers.mapNotNull { it.name } })
                        .filter { it.isNotBlank() }
                        .distinct(),
                venues =
                    (studioIds.keys + scenes.mapNotNull { it.studio?.name })
                        .filter { it.isNotBlank() }
                        .distinct(),
                festivals =
                    (groupIds.keys + scenes.flatMap { s -> s.groups.mapNotNull { it.group.name } })
                        .filter { it.isNotBlank() }
                        .distinct(),
            )
        val titled =
            scenes.mapNotNull { scene ->
                scene.title?.takeIf { it.isNotBlank() }?.let { scene.id to it }
            }
        val infos = PerformanceTitleParser.derive(titled.map { it.second }, known)
        val previouslyApplied = rows.filter { it.applied }.map { it.sceneId }.toSet()
        rows =
            titled.map { it.first }.zip(infos).map { (sceneId, info) ->
                GigTitleRow(sceneId, info, applied = sceneId in previouslyApplied)
            }
    }

    fun reload() {
        scanJob?.cancel()
        loading = true
        scanProgress = "Loading scenes…"
        errorMessage = null
        scanJob =
            scope.launch {
                runCatching {
                    withContext(Dispatchers.IO) {
                        val queryEngine = QueryEngine(server)
                        val allScenes = mutableListOf<SlimSceneData>()
                        var page = 1
                        while (true) {
                            coroutineContext.ensureActive()
                            val batch =
                                queryEngine.findScenes(
                                    findFilter =
                                        FindFilterType(
                                            sort = Optional.present("date"),
                                            direction = Optional.present(SortDirectionEnum.DESC),
                                            page = Optional.present(page),
                                            per_page = Optional.present(GIG_TITLE_PAGE_SIZE),
                                        ),
                                    useRandom = false,
                                )
                            allScenes += batch
                            withContext(Dispatchers.Main) {
                                scanProgress = "Loaded ${allScenes.size} scenes…"
                            }
                            if (batch.size < GIG_TITLE_PAGE_SIZE) break
                            page++
                        }

                        coroutineContext.ensureActive()
                        withContext(Dispatchers.Main) {
                            scanProgress = "Loading artists, venues, and festivals…"
                        }
                        val allFilter = FindFilterType(per_page = Optional.present(-1))
                        val performers = queryEngine.findPerformers(findFilter = allFilter, useRandom = false)
                        val studios = queryEngine.findStudios(findFilter = allFilter, useRandom = false)
                        val groups = queryEngine.findGroups(findFilter = allFilter, useRandom = false)
                        val tags = queryEngine.findTags(findFilter = allFilter, useRandom = false)
                        Triple(allScenes, Triple(performers, studios, groups), tags)
                    }
                }.onSuccess { (scenes, entities, tags) ->
                    val (performers, studios, groups) = entities
                    performerIds.clear()
                    performers.forEach { p -> p.name.takeIf { it.isNotBlank() }?.let { performerIds[normalizeEntityLookup(it)] = p.id } }
                    studioIds.clear()
                    studios.forEach { s -> s.name.takeIf { it.isNotBlank() }?.let { studioIds[normalizeEntityLookup(it)] = s.id } }
                    groupIds.clear()
                    groups.forEach { g -> g.name.takeIf { it.isNotBlank() }?.let { groupIds[normalizeEntityLookup(it)] = g.id } }
                    tagIds.clear()
                    tags.forEach { t -> t.name.takeIf { it.isNotBlank() }?.let { tagIds[normalizeEntityLookup(it)] = t.id } }

                    // Also map exact original casing into KnownEntities via a helper pass
                    val known =
                        KnownEntities(
                            artists = performers.map { it.name }.filter { it.isNotBlank() }.distinct(),
                            venues = studios.map { it.name }.filter { it.isNotBlank() }.distinct(),
                            festivals = groups.map { it.name }.filter { it.isNotBlank() }.distinct(),
                        )
                    loadedScenes = scenes
                    val titled =
                        scenes.mapNotNull { scene ->
                            scene.title?.takeIf { it.isNotBlank() }?.let { scene.id to it }
                        }
                    val infos =
                        withContext(Dispatchers.Default) {
                            PerformanceTitleParser.derive(titled.map { it.second }, known)
                        }
                    rows = titled.map { it.first }.zip(infos).map { (sceneId, info) -> GigTitleRow(sceneId, info) }
                    scanProgress = null
                    loading = false
                    scanJob = null
                }.onFailure { err ->
                    scanProgress = null
                    loading = false
                    scanJob = null
                    if (err !is CancellationException) {
                        errorMessage = err.localizedMessage ?: "Failed to load scenes"
                    }
                }
            }
    }

    LaunchedEffect(server) {
        reload()
    }

    suspend fun applyRow(row: GigTitleRow): Boolean {
        val newTitle = row.info.titleToApply ?: return false
        val info = row.info
        val scene = scenesById[row.sceneId]
        val updated =
            runCatching {
                withContext(Dispatchers.IO) {
                    val mutationEngine = MutationEngine(server)
                    if (!applyMetadata || scene == null) {
                        mutationEngine.updateSceneTitle(row.sceneId, newTitle)
                    } else {
                        val mergedPerformerIds =
                            (scene.performers.map { it.id } + info.artists.mapNotNull { performerIds[normalizeEntityLookup(it)] })
                                .distinct()

                        val resolvedStudioId =
                            if (scene.studio == null) {
                                info.venue?.let { studioIds[normalizeEntityLookup(it)] }
                            } else {
                                null
                            }

                        val existingGroupInputs =
                            scene.groups.map {
                                SceneGroupInput(
                                    group_id = it.group.id,
                                    scene_index = Optional.presentIfNotNull(it.scene_index),
                                )
                            }
                        val festivalGroupId = info.festival?.let { groupIds[normalizeEntityLookup(it)] }
                        val mergedGroups =
                            if (festivalGroupId != null && existingGroupInputs.none { it.group_id == festivalGroupId }) {
                                existingGroupInputs + SceneGroupInput(group_id = festivalGroupId, scene_index = Optional.absent())
                            } else {
                                existingGroupInputs
                            }

                        val existingTagIds = scene.tags.map { it.slimTagData.id }
                        val mergedTagIds =
                            if (info.needsSong) {
                                val key = normalizeEntityLookup(NEEDS_SONG_TAG)
                                val needsSongId =
                                    tagIds[key]
                                        ?: mutationEngine.createTag(TagCreateInput(name = NEEDS_SONG_TAG))?.also { created ->
                                            tagIds[key] = created.id
                                        }?.id
                                if (needsSongId != null && needsSongId !in existingTagIds) {
                                    existingTagIds + needsSongId
                                } else {
                                    existingTagIds
                                }
                            } else {
                                existingTagIds
                            }

                        val customPartial =
                            buildMap<String, Any?> {
                                put(ORIGINAL_TITLE_FIELD, info.rawTitle)
                                if (info.date != null) {
                                    put(DATE_PRECISION_FIELD, info.precision.name)
                                }
                            }

                        mutationEngine.updateScene(
                            SceneUpdateInput(
                                id = row.sceneId,
                                title = Optional.present(newTitle),
                                date =
                                    if (scene.date.isNullOrBlank() && info.date != null) {
                                        Optional.present(info.date)
                                    } else {
                                        Optional.absent()
                                    },
                                studio_id = Optional.presentIfNotNull(resolvedStudioId),
                                performer_ids = Optional.present(mergedPerformerIds),
                                groups = Optional.present(mergedGroups),
                                tag_ids = Optional.present(mergedTagIds),
                                custom_fields = Optional.present(CustomFieldsInput(partial = Optional.present(customPartial))),
                            ),
                        )
                    }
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

    val missingProposed: List<ProposedEntity> =
        rows
            .flatMap { it.info.proposedEntities }
            .distinctBy { it.type to normalizeEntityLookup(it.name) }
            .filter { proposed ->
                val key = normalizeEntityLookup(proposed.name)
                when (proposed.type) {
                    EntityType.ARTIST -> key !in performerIds
                    EntityType.VENUE -> key !in studioIds
                    EntityType.FESTIVAL -> key !in groupIds
                }
            }

    fun createMissingEntities() {
        if (!canEdit || creatingEntities || applyingAll || busySceneId != null || missingProposed.isEmpty()) return
        val toCreate = missingProposed
        creatingEntities = true
        errorMessage = null
        scope.launch {
            var created = 0
            var failed = 0
            withContext(Dispatchers.IO) {
                val mut = MutationEngine(server)
                toCreate.forEach { entity ->
                    val key = normalizeEntityLookup(entity.name)
                    val ok =
                        runCatching {
                            when (entity.type) {
                                EntityType.ARTIST ->
                                    mut.createPerformer(PerformerCreateInput(name = entity.name))?.also {
                                        performerIds[key] = it.id
                                    } != null

                                EntityType.VENUE ->
                                    mut.createStudio(entity.name)?.also {
                                        studioIds[key] = it.id
                                    } != null

                                EntityType.FESTIVAL ->
                                    mut.createGroup(GroupCreateInput(name = entity.name)).also {
                                        groupIds[key] = it.id
                                    }.id.isNotBlank()
                            }
                        }.getOrDefault(false)
                    if (ok) created++ else failed++
                }
            }
            if (created > 0) {
                rederiveRows(loadedScenes)
            }
            creatingEntities = false
            val message =
                when {
                    failed == 0 -> "Created $created entit${if (created == 1) "y" else "ies"}"
                    created == 0 -> "Failed to create $failed entit${if (failed == 1) "y" else "ies"}"
                    else -> "Created $created, failed $failed"
                }
            if (failed > 0) errorMessage = message
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    fun applyAllReady() {
        if (!canEdit || applyingAll || creatingEntities || busySceneId != null || readyRows.isEmpty()) return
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
                    failed == 0 -> "Applied $applied ${if (applyMetadata) "performance" else "title"}${if (applied == 1) "" else "s"}"
                    applied == 0 -> "Failed to apply $failed ${if (applyMetadata) "performance" else "title"}${if (failed == 1) "" else "s"}"
                    else -> "Applied $applied, failed $failed"
                }
            if (failed > 0) errorMessage = message
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(Unit) {
        firstFocus.tryRequestFocus()
    }

    val isBusy = busySceneId != null || applyingAll || creatingEntities

    BasicDialog(
        onDismissRequest = {
            if (!isBusy) {
                scanJob?.cancel()
                onDismissRequest()
            }
        },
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
                                scanProgress ?: stringResource(R.string.gig_titles_subtitle)
                            } else {
                                "${rows.size} titled performances from ${loadedScenes.size} scenes • $reviewCount to review"
                            },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (loading) {
                    Button(
                        onClick = {
                            scanJob?.cancel()
                            scanJob = null
                            scanProgress = null
                            loading = false
                        },
                    ) {
                        Text(text = stringResource(R.string.stashapp_actions_cancel))
                    }
                }
                Button(
                    onClick = {
                        scanJob?.cancel()
                        onDismissRequest()
                    },
                    enabled = !isBusy,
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

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PrimaryActionButton(
                    enabled = canEdit && readyRows.isNotEmpty() && !isBusy,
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
                if (canEdit) {
                    FilterChipButton(
                        label = "Also apply metadata",
                        selected = applyMetadata,
                        onClick = { if (!isBusy) applyMetadata = !applyMetadata },
                    )
                }
                if (canEdit && missingProposed.isNotEmpty()) {
                    Button(
                        enabled = !loading && !isBusy,
                        onClick = { createMissingEntities() },
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                        Text(
                            text =
                                if (creatingEntities) {
                                    "Creating…"
                                } else {
                                    "Create missing (${missingProposed.size})"
                                },
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
                Button(
                    enabled = !loading && !isBusy,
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
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CircularProgress()
                            if (!scanProgress.isNullOrBlank()) {
                                Text(
                                    text = scanProgress!!,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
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
                                applyMetadata = applyMetadata,
                                busy = busySceneId == row.sceneId || applyingAll || creatingEntities,
                                onOpenScene = onOpenScene,
                                onApply = {
                                    busySceneId = row.sceneId
                                    scope.launch {
                                        val ok = applyRow(row)
                                        busySceneId = null
                                        if (!ok) {
                                            errorMessage = "Failed to update scene ${row.sceneId}"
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
    applyMetadata: Boolean,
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
                if (info.proposedEntities.isNotEmpty()) {
                    val proposedText =
                        info.proposedEntities.joinToString(", ") { "${it.type.name.lowercase()}: ${it.name}" }
                    Text(
                        text = "New: $proposedText",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.accent,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                val notes = PerformanceTitleParser.humanReadableNotes(info.notes)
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
                                applyMetadata -> "Apply title & metadata"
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

package com.github.damontecres.stashapp.ui.components

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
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
import com.apollographql.apollo.api.Optional
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.api.ScrapeSingleSceneQuery
import com.github.damontecres.stashapp.api.type.SceneFilterType
import com.github.damontecres.stashapp.ui.compat.Button
import com.github.damontecres.stashapp.ui.compat.FilterChipButton
import com.github.damontecres.stashapp.ui.compat.PrimaryActionButton
import com.github.damontecres.stashapp.ui.theme.LocalAppDesignTokens
import com.github.damontecres.stashapp.util.BatchIdentifyOptions
import com.github.damontecres.stashapp.util.BatchSceneItem
import com.github.damontecres.stashapp.util.SceneApplyOptions
import com.github.damontecres.stashapp.util.StashServer
import com.github.damontecres.stashapp.util.TaggerEngine
import com.github.damontecres.stashapp.util.TaggerSource
import com.github.damontecres.stashapp.util.TaggerUtils
import com.github.damontecres.stashapp.ui.tryRequestFocus
import kotlinx.coroutines.launch

private enum class BatchTaggerScope {
    CURRENT_FILTER,
    UNORGANIZED,
    ALL,
}

private enum class BatchTaggerMode {
    INTERACTIVE,
    IDENTIFY,
}

private enum class BatchTaggerStep {
    SETUP,
    LOADING,
    REVIEW,
    SUMMARY,
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BatchSceneTaggerDialog(
    server: StashServer,
    initialSceneFilter: SceneFilterType? = null,
    initialFilterLabel: String? = null,
    onDismissRequest: () -> Unit,
    onCompleted: () -> Unit,
    onJobStarted: ((jobId: String, label: String) -> Unit)? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tokens = LocalAppDesignTokens.current
    val engine = remember(server) { TaggerEngine(server) }

    var sources by remember { mutableStateOf<List<TaggerSource>>(emptyList()) }
    var loadingSources by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var selectedScope by remember(initialSceneFilter) {
        mutableStateOf(
            if (initialSceneFilter != null) {
                BatchTaggerScope.CURRENT_FILTER
            } else {
                BatchTaggerScope.UNORGANIZED
            },
        )
    }
    var selectedMode by remember { mutableStateOf(BatchTaggerMode.INTERACTIVE) }
    var selectedSourceIndex by remember { mutableIntStateOf(0) }
    var selectedIdentifySourceIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var identifyOptions by remember { mutableStateOf(BatchIdentifyOptions()) }
    var applyOptions by remember { mutableStateOf(SceneApplyOptions()) }

    var step by remember { mutableStateOf(BatchTaggerStep.SETUP) }
    var loadingMessage by remember { mutableStateOf("") }
    var loadingProgress by remember { mutableStateOf<Float?>(null) }

    var batchScenes by remember { mutableStateOf<List<BatchSceneItem>>(emptyList()) }
    var scrapedMatches by remember { mutableStateOf<List<List<ScrapeSingleSceneQuery.ScrapeSingleScene>>>(emptyList()) }
    var currentIndex by remember { mutableIntStateOf(0) }
    var selectedMatchIndex by remember { mutableIntStateOf(0) }
    var hydratedMatch by remember { mutableStateOf<ScrapeSingleSceneQuery.ScrapeSingleScene?>(null) }
    var hydrating by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var appliedCount by remember { mutableIntStateOf(0) }
    var skippedCount by remember { mutableIntStateOf(0) }
    var failedCount by remember { mutableIntStateOf(0) }

    val initialFocusRequester = remember { FocusRequester() }

    LaunchedEffect(server) {
        loadingSources = true
        errorMessage = null
        runCatching { engine.listSceneSources() }
            .onSuccess { list ->
                sources = list
                selectedSourceIndex = 0
                val stashBoxes = list.filter { it.isStashBox }.map { it.id }.toSet()
                selectedIdentifySourceIds =
                    stashBoxes.ifEmpty {
                        list.firstOrNull()?.let { setOf(it.id) } ?: emptySet()
                    }
                loadingSources = false
            }.onFailure { err ->
                errorMessage = err.localizedMessage ?: "Failed to load tagger sources"
                loadingSources = false
            }
    }

    LaunchedEffect(step, loadingSources) {
        if (step == BatchTaggerStep.SETUP && !loadingSources) {
            initialFocusRequester.tryRequestFocus()
        }
    }

    val activeSource = sources.getOrNull(selectedSourceIndex)
    val currentScene = batchScenes.getOrNull(currentIndex)
    val currentMatches = scrapedMatches.getOrNull(currentIndex).orEmpty()
    val rawSelectedMatch = currentMatches.getOrNull(selectedMatchIndex)

    LaunchedEffect(step, currentIndex, selectedMatchIndex, rawSelectedMatch, activeSource) {
        hydratedMatch = null
        if (step != BatchTaggerStep.REVIEW) return@LaunchedEffect
        val source = activeSource ?: return@LaunchedEffect
        val match = rawSelectedMatch ?: return@LaunchedEffect
        if (!TaggerUtils.needsSceneHydration(source, match)) {
            hydratedMatch = match
            return@LaunchedEffect
        }
        hydrating = true
        runCatching { engine.hydrateSceneMatch(source, match) }
            .onSuccess { hydrated -> hydratedMatch = hydrated }
            .onFailure { hydratedMatch = match }
        hydrating = false
    }

    fun resolveTargetFilter(): SceneFilterType? =
        when (selectedScope) {
            BatchTaggerScope.CURRENT_FILTER -> initialSceneFilter
            BatchTaggerScope.UNORGANIZED -> SceneFilterType(organized = Optional.present(false))
            BatchTaggerScope.ALL -> null
        }

    fun startInteractiveBatch() {
        val source = activeSource ?: return
        step = BatchTaggerStep.LOADING
        errorMessage = null
        loadingMessage = "Fetching scenes…"
        loadingProgress = null
        scope.launch {
            runCatching {
                val (totalCount, scenes) =
                    engine.fetchBatchScenes(
                        sceneFilter = resolveTargetFilter(),
                        maxCount = 200,
                        onProgress = { fetched, total ->
                            loadingMessage = "Fetched $fetched of $total scenes…"
                            if (total > 0) {
                                loadingProgress = (fetched.toFloat() / total.coerceAtMost(200)).coerceIn(0f, 1f)
                            }
                        },
                    )
                if (scenes.isEmpty()) {
                    errorMessage = "No scenes matched the selected scope."
                    step = BatchTaggerStep.SETUP
                    return@launch
                }
                loadingMessage =
                    if (totalCount > scenes.size) {
                        "Scraping first ${scenes.size} of $totalCount scenes with ${source.name}…"
                    } else {
                        "Scraping ${scenes.size} scenes with ${source.name}…"
                    }
                loadingProgress = 0f

                val ids = scenes.map { it.id }
                val results =
                    runCatching {
                        engine.scrapeMultiScenes(
                            source = source,
                            sceneIds = ids,
                            chunkSize = 20,
                            onProgress = { done, total ->
                                loadingMessage = "Scraped $done of $total scenes…"
                                loadingProgress = if (total > 0) done.toFloat() / total else null
                            },
                        )
                    }.getOrElse {
                        // Fallback for scrapers that only support single-scene scraping
                        scenes.mapIndexed { idx, item ->
                            loadingMessage = "Scraped ${idx + 1} of ${scenes.size} scenes…"
                            loadingProgress = (idx + 1).toFloat() / scenes.size
                            runCatching {
                                engine.scrapeScene(
                                    source = source,
                                    sceneId = item.id,
                                    fallbackQuery = item.displayTitle,
                                )
                            }.getOrDefault(emptyList())
                        }
                    }

                batchScenes = scenes
                scrapedMatches = results
                currentIndex = 0
                selectedMatchIndex = 0
                appliedCount = 0
                skippedCount = 0
                failedCount = 0
                step = BatchTaggerStep.REVIEW
            }.onFailure { err ->
                errorMessage = err.localizedMessage ?: "Batch scrape failed"
                step = BatchTaggerStep.SETUP
            }
        }
    }

    fun startIdentifyJob() {
        val chosenSources = sources.filter { it.id in selectedIdentifySourceIds }
        if (chosenSources.isEmpty()) {
            errorMessage = "Select at least one source for Identify."
            return
        }
        step = BatchTaggerStep.LOADING
        errorMessage = null
        loadingMessage = "Preparing Identify job…"
        loadingProgress = null
        scope.launch {
            runCatching {
                val sceneIds =
                    if (selectedScope == BatchTaggerScope.ALL) {
                        null
                    } else {
                        val (_, scenes) =
                            engine.fetchBatchScenes(
                                sceneFilter = resolveTargetFilter(),
                                maxCount = 2000,
                                onProgress = { fetched, total ->
                                    loadingMessage = "Collecting scenes ($fetched / $total)…"
                                    if (total > 0) {
                                        loadingProgress = (fetched.toFloat() / total.coerceAtMost(2000)).coerceIn(0f, 1f)
                                    }
                                },
                            )
                        if (scenes.isEmpty()) {
                            errorMessage = "No scenes matched the selected scope."
                            step = BatchTaggerStep.SETUP
                            return@launch
                        }
                        scenes.map { it.id }
                    }
                loadingMessage = "Starting server Identify job…"
                loadingProgress = null
                val jobId =
                    engine.startMetadataIdentify(
                        sources = chosenSources,
                        sceneIds = sceneIds,
                        options = identifyOptions,
                    )
                val label = "Identify (${chosenSources.joinToString { it.name }})"
                Toast.makeText(context, R.string.batch_tagger_identify_started, Toast.LENGTH_SHORT).show()
                onJobStarted?.invoke(jobId, label)
                onCompleted()
                onDismissRequest()
            }.onFailure { err ->
                errorMessage = err.localizedMessage ?: "Failed to start Identify job"
                step = BatchTaggerStep.SETUP
            }
        }
    }

    fun advanceOrFinish() {
        if (currentIndex + 1 < batchScenes.size) {
            currentIndex += 1
            selectedMatchIndex = 0
        } else {
            step = BatchTaggerStep.SUMMARY
        }
    }

    fun applyCurrentAndAdvance() {
        val source = activeSource ?: return
        val item = currentScene ?: return
        val match = hydratedMatch ?: rawSelectedMatch ?: return
        saving = true
        errorMessage = null
        scope.launch {
            runCatching {
                val fullScene = engine.loadFullScene(item.id)
                    ?: error("Scene #${item.id} not found")
                engine.applyScrapedScene(fullScene, source, match, applyOptions)
            }.onSuccess {
                appliedCount += 1
                saving = false
                advanceOrFinish()
            }.onFailure { err ->
                errorMessage = err.localizedMessage ?: "Failed to update scene"
                saving = false
            }
        }
    }

    fun applyFirstToRemaining() {
        val source = activeSource ?: return
        saving = true
        errorMessage = null
        step = BatchTaggerStep.LOADING
        loadingMessage = "Applying matches to remaining scenes…"
        val remainingIndices = currentIndex until batchScenes.size
        val totalRemaining = remainingIndices.count()
        loadingProgress = 0f
        scope.launch {
            var done = 0
            for (idx in remainingIndices) {
                val item = batchScenes[idx]
                val firstMatch = scrapedMatches.getOrNull(idx)?.firstOrNull()
                if (firstMatch == null) {
                    skippedCount += 1
                } else {
                    runCatching {
                        val hydrated =
                            if (TaggerUtils.needsSceneHydration(source, firstMatch)) {
                                engine.hydrateSceneMatch(source, firstMatch) ?: firstMatch
                            } else {
                                firstMatch
                            }
                        val fullScene = engine.loadFullScene(item.id)
                            ?: error("Scene #${item.id} not found")
                        engine.applyScrapedScene(fullScene, source, hydrated, applyOptions)
                    }.onSuccess {
                        appliedCount += 1
                    }.onFailure {
                        failedCount += 1
                    }
                }
                done += 1
                loadingMessage = "Processed $done of $totalRemaining remaining scenes…"
                loadingProgress = done.toFloat() / totalRemaining.coerceAtLeast(1)
            }
            saving = false
            step = BatchTaggerStep.SUMMARY
        }
    }

    BasicDialog(
        onDismissRequest = { if (!saving && step != BatchTaggerStep.LOADING) onDismissRequest() },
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
                        text = stringResource(R.string.batch_tagger_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(R.string.batch_tagger_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Button(
                    onClick = onDismissRequest,
                    enabled = !saving && step != BatchTaggerStep.LOADING,
                ) {
                    Text(text = stringResource(R.string.close))
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                Text(
                    text = errorMessage!!,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            when (step) {
                BatchTaggerStep.SETUP -> {
                    if (loadingSources) {
                        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            CircularProgress()
                        }
                    } else if (sources.isEmpty()) {
                        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Text(
                                text = stringResource(R.string.tagger_no_sources),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                        ) {
                            item(key = "scope_section") {
                                Text(
                                    text = stringResource(R.string.batch_tagger_scope),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(Modifier.height(6.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    if (initialSceneFilter != null) {
                                        val label =
                                            if (!initialFilterLabel.isNullOrBlank()) {
                                                "${stringResource(R.string.batch_tagger_scope_current)} ($initialFilterLabel)"
                                            } else {
                                                stringResource(R.string.batch_tagger_scope_current)
                                            }
                                        FilterChipButton(
                                            label = label,
                                            selected = selectedScope == BatchTaggerScope.CURRENT_FILTER,
                                            onClick = { selectedScope = BatchTaggerScope.CURRENT_FILTER },
                                            modifier = Modifier.focusRequester(initialFocusRequester),
                                        )
                                    }
                                    FilterChipButton(
                                        label = stringResource(R.string.batch_tagger_scope_unorganized),
                                        selected = selectedScope == BatchTaggerScope.UNORGANIZED,
                                        onClick = { selectedScope = BatchTaggerScope.UNORGANIZED },
                                        modifier =
                                            if (initialSceneFilter == null) {
                                                Modifier.focusRequester(initialFocusRequester)
                                            } else {
                                                Modifier
                                            },
                                    )
                                    FilterChipButton(
                                        label = stringResource(R.string.batch_tagger_scope_all),
                                        selected = selectedScope == BatchTaggerScope.ALL,
                                        onClick = { selectedScope = BatchTaggerScope.ALL },
                                    )
                                }
                            }

                            item(key = "mode_section") {
                                Text(
                                    text = stringResource(R.string.batch_tagger_mode),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(Modifier.height(6.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    FilterChipButton(
                                        label = stringResource(R.string.batch_tagger_mode_interactive),
                                        selected = selectedMode == BatchTaggerMode.INTERACTIVE,
                                        onClick = { selectedMode = BatchTaggerMode.INTERACTIVE },
                                    )
                                    FilterChipButton(
                                        label = stringResource(R.string.batch_tagger_mode_identify),
                                        selected = selectedMode == BatchTaggerMode.IDENTIFY,
                                        onClick = { selectedMode = BatchTaggerMode.IDENTIFY },
                                    )
                                }
                            }

                            item(key = "source_section") {
                                Text(
                                    text =
                                        if (selectedMode == BatchTaggerMode.INTERACTIVE) {
                                            "Tagger Source"
                                        } else {
                                            "Identify Sources (ordered)"
                                        },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(Modifier.height(6.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    sources.forEachIndexed { idx, source ->
                                        val isSelected =
                                            if (selectedMode == BatchTaggerMode.INTERACTIVE) {
                                                idx == selectedSourceIndex
                                            } else {
                                                source.id in selectedIdentifySourceIds
                                            }
                                        FilterChipButton(
                                            label = source.name,
                                            selected = isSelected,
                                            onClick = {
                                                if (selectedMode == BatchTaggerMode.INTERACTIVE) {
                                                    selectedSourceIndex = idx
                                                } else {
                                                    selectedIdentifySourceIds =
                                                        if (source.id in selectedIdentifySourceIds) {
                                                            selectedIdentifySourceIds - source.id
                                                        } else {
                                                            selectedIdentifySourceIds + source.id
                                                        }
                                                }
                                            },
                                        )
                                    }
                                }
                            }

                            if (selectedMode == BatchTaggerMode.IDENTIFY) {
                                item(key = "identify_options") {
                                    Text(
                                        text = "Identify Options",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        FilterChipButton(
                                            label = stringResource(R.string.tagger_organized),
                                            selected = identifyOptions.setOrganized,
                                            onClick = {
                                                identifyOptions =
                                                    identifyOptions.copy(setOrganized = !identifyOptions.setOrganized)
                                            },
                                        )
                                        FilterChipButton(
                                            label = "Set Cover Image",
                                            selected = identifyOptions.setCoverImage,
                                            onClick = {
                                                identifyOptions =
                                                    identifyOptions.copy(setCoverImage = !identifyOptions.setCoverImage)
                                            },
                                        )
                                        FilterChipButton(
                                            label = "Skip Multiple Matches",
                                            selected = identifyOptions.skipMultipleMatches,
                                            onClick = {
                                                identifyOptions =
                                                    identifyOptions.copy(
                                                        skipMultipleMatches = !identifyOptions.skipMultipleMatches,
                                                    )
                                            },
                                        )
                                        FilterChipButton(
                                            label = "Skip Single-Name Performers",
                                            selected = identifyOptions.skipSingleNamePerformers,
                                            onClick = {
                                                identifyOptions =
                                                    identifyOptions.copy(
                                                        skipSingleNamePerformers =
                                                            !identifyOptions.skipSingleNamePerformers,
                                                    )
                                            },
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.End,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            PrimaryActionButton(
                                onClick = {
                                    if (selectedMode == BatchTaggerMode.INTERACTIVE) {
                                        startInteractiveBatch()
                                    } else {
                                        startIdentifyJob()
                                    }
                                },
                            ) {
                                Text(
                                    text =
                                        if (selectedMode == BatchTaggerMode.INTERACTIVE) {
                                            stringResource(R.string.batch_tagger_start_review)
                                        } else {
                                            stringResource(R.string.batch_tagger_start_identify)
                                        },
                                )
                            }
                        }
                    }
                }

                BatchTaggerStep.LOADING -> {
                    Box(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth(0.6f),
                        ) {
                            CircularProgress()
                            Text(
                                text = loadingMessage,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            val prog = loadingProgress
                            if (prog != null) {
                                LinearProgressIndicator(
                                    progress = { prog },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                }

                BatchTaggerStep.REVIEW -> {
                    val item = currentScene
                    if (item == null) {
                        step = BatchTaggerStep.SUMMARY
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .background(tokens.cardContainer, RoundedCornerShape(tokens.cardCornerRadius))
                                    .border(1.dp, tokens.subtleBorder, RoundedCornerShape(tokens.cardCornerRadius))
                                    .padding(12.dp),
                        ) {
                            if (!item.screenshot.isNullOrBlank()) {
                                AsyncImage(
                                    model = item.screenshot,
                                    contentDescription = item.displayTitle,
                                    contentScale = ContentScale.Crop,
                                    modifier =
                                        Modifier
                                            .width(120.dp)
                                            .height(68.dp)
                                            .clip(RoundedCornerShape(8.dp)),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Scene ${currentIndex + 1} of ${batchScenes.size} • Applied: $appliedCount • Skipped: $skippedCount",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = tokens.accent,
                                )
                                Text(
                                    text = item.displayTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (!item.basename.isNullOrBlank() && item.basename != item.displayTitle) {
                                    Text(
                                        text = item.basename,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }

                        if (currentMatches.isEmpty()) {
                            Box(
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "No matches found for this scene.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        } else {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(horizontal = 2.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                itemsIndexed(currentMatches) { index, match ->
                                    val sub =
                                        listOfNotNull(match.date, match.studio?.name)
                                            .filter { it.isNotBlank() }
                                            .joinToString(" • ")
                                            .ifBlank { null }
                                    val perfCount = match.performers?.size ?: 0
                                    val tagCount = match.tags?.size ?: 0
                                    val meta =
                                        listOfNotNull(
                                            if (perfCount > 0) "$perfCount performers" else null,
                                            if (tagCount > 0) "$tagCount tags" else null,
                                        ).joinToString(" • ").ifBlank { null }
                                    TaggerMatchCard(
                                        selected = index == selectedMatchIndex,
                                        imageRaw = match.image,
                                        title = match.title?.takeIf { it.isNotBlank() } ?: "Untitled",
                                        subtitle = sub,
                                        meta = meta,
                                        onClick = { selectedMatchIndex = index },
                                    )
                                }
                            }

                            val preview = hydratedMatch ?: rawSelectedMatch
                            if (preview != null) {
                                LazyColumn(
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f).fillMaxWidth(),
                                ) {
                                    if (hydrating) {
                                        item {
                                            Text(
                                                text = stringResource(R.string.tagger_loading_details),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    val performersText =
                                        preview.performers
                                            ?.mapNotNull { it.name?.takeIf { n -> n.isNotBlank() } }
                                            ?.joinToString(", ")
                                            ?.takeIf { it.isNotBlank() }
                                    if (performersText != null) {
                                        item {
                                            Text(
                                                text = "Performers: $performersText",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    val tagsText =
                                        preview.tags
                                            ?.mapNotNull { it.name?.takeIf { n -> n.isNotBlank() } }
                                            ?.joinToString(", ")
                                            ?.takeIf { it.isNotBlank() }
                                    if (tagsText != null) {
                                        item {
                                            Text(
                                                text = "Tags: $tagsText",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    item {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            FilterChipButton(
                                                label = stringResource(R.string.tagger_create_missing),
                                                selected = applyOptions.createMissing,
                                                onClick = {
                                                    applyOptions =
                                                        applyOptions.copy(createMissing = !applyOptions.createMissing)
                                                },
                                            )
                                            FilterChipButton(
                                                label = stringResource(R.string.tagger_organized),
                                                selected = applyOptions.markOrganized,
                                                onClick = {
                                                    applyOptions =
                                                        applyOptions.copy(markOrganized = !applyOptions.markOrganized)
                                                },
                                            )
                                        }
                                    }
                                }
                            } else {
                                Spacer(Modifier.weight(1f))
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            PrimaryActionButton(
                                enabled = !saving && (hydratedMatch ?: rawSelectedMatch) != null,
                                onClick = { applyCurrentAndAdvance() },
                            ) {
                                Text(
                                    text =
                                        if (saving) {
                                            stringResource(R.string.tagger_applying)
                                        } else {
                                            stringResource(R.string.batch_tagger_apply_next)
                                        },
                                )
                            }
                            Button(
                                enabled = !saving,
                                onClick = {
                                    skippedCount += 1
                                    advanceOrFinish()
                                },
                            ) {
                                Text(text = stringResource(R.string.batch_tagger_skip))
                            }
                            Button(
                                enabled = !saving,
                                onClick = { applyFirstToRemaining() },
                            ) {
                                Text(text = stringResource(R.string.batch_tagger_apply_all_remaining))
                            }
                            Spacer(Modifier.weight(1f))
                            Button(
                                enabled = !saving,
                                onClick = { step = BatchTaggerStep.SUMMARY },
                            ) {
                                Text(text = stringResource(R.string.batch_tagger_skip_all))
                            }
                        }
                    }
                }

                BatchTaggerStep.SUMMARY -> {
                    Box(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "Batch Tagging Complete",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Applied: $appliedCount • Skipped: $skippedCount" +
                                    if (failedCount > 0) " • Failed: $failedCount" else "",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.End,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        PrimaryActionButton(
                            onClick = {
                                onCompleted()
                                onDismissRequest()
                            },
                        ) {
                            Text(text = stringResource(R.string.close))
                        }
                    }
                }
            }
        }
    }
}

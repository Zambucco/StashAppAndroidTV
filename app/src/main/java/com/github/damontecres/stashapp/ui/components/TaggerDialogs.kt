package com.github.damontecres.stashapp.ui.components

import android.util.Base64
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.surfaceColorAtElevation
import coil3.compose.AsyncImage
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.api.ScrapeSinglePerformerQuery
import com.github.damontecres.stashapp.api.ScrapeSingleSceneQuery
import com.github.damontecres.stashapp.api.fragment.FullSceneData
import com.github.damontecres.stashapp.api.fragment.PerformerData
import com.github.damontecres.stashapp.ui.LocalMusicEventsMode
import com.github.damontecres.stashapp.ui.compat.Button
import com.github.damontecres.stashapp.ui.compat.FilterChipButton
import com.github.damontecres.stashapp.ui.compat.PrimaryActionButton
import com.github.damontecres.stashapp.ui.components.filter.InputTextAction
import com.github.damontecres.stashapp.ui.components.filter.InputTextDialog
import com.github.damontecres.stashapp.ui.theme.LocalAppDesignTokens
import com.github.damontecres.stashapp.ui.tryRequestFocus
import com.github.damontecres.stashapp.util.PerformerApplyOptions
import com.github.damontecres.stashapp.util.SceneApplyOptions
import com.github.damontecres.stashapp.util.StashServer
import com.github.damontecres.stashapp.util.TaggerEngine
import com.github.damontecres.stashapp.util.TaggerSource
import com.github.damontecres.stashapp.util.TaggerUtils
import com.github.damontecres.stashapp.util.toScrapeContext
import com.github.damontecres.stashapp.util.titleOrFilename
import kotlinx.coroutines.launch

private fun toCoilImageModel(raw: String?): Any? {
    if (raw.isNullOrBlank()) return null
    if (raw.startsWith("data:", ignoreCase = true)) {
        val commaIndex = raw.indexOf(',')
        if (commaIndex > 0 && raw.substring(0, commaIndex).contains("base64", ignoreCase = true)) {
            return runCatching {
                Base64.decode(raw.substring(commaIndex + 1), Base64.DEFAULT)
            }.getOrNull()
        }
    }
    return raw
}

@Composable
private fun TaggerDialogScaffold(
    title: String,
    subtitle: String,
    sources: List<TaggerSource>,
    selectedSourceIndex: Int,
    loadingSources: Boolean,
    scraping: Boolean,
    saving: Boolean,
    errorMessage: String?,
    hasResults: Boolean,
    canApply: Boolean,
    canSearchByName: Boolean,
    onSelectSource: (Int) -> Unit,
    onSearchByNameClick: () -> Unit,
    onApplyClick: () -> Unit,
    onDismissRequest: () -> Unit,
    resultsContent: @Composable () -> Unit,
) {
    val firstSourceFocusRequester = remember { FocusRequester() }
    LaunchedEffect(sources.size) {
        if (sources.isNotEmpty()) {
            firstSourceFocusRequester.tryRequestFocus()
        }
    }

    BasicDialog(
        onDismissRequest = { if (!saving) onDismissRequest() },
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
                        text = title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Button(
                    onClick = onSearchByNameClick,
                    enabled = canSearchByName && !saving,
                ) {
                    Text(text = stringResource(R.string.tagger_search_query))
                }
                Button(
                    onClick = onDismissRequest,
                    enabled = !saving,
                ) {
                    Text(text = stringResource(R.string.close))
                }
            }

            if (sources.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 2.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    itemsIndexed(sources, key = { _, src -> src.id }) { index, source ->
                        FilterChipButton(
                            label = source.name,
                            selected = index == selectedSourceIndex,
                            onClick = { onSelectSource(index) },
                            enabled = !saving,
                            modifier =
                                if (index == 0) {
                                    Modifier.focusRequester(firstSourceFocusRequester)
                                } else {
                                    Modifier
                                },
                        )
                    }
                }
            }

            Box(
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxWidth(),
            ) {
                when {
                    loadingSources || scraping -> {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            CircularProgress()
                        }
                    }

                    sources.isEmpty() && errorMessage == null -> {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            Text(
                                text = stringResource(R.string.tagger_no_sources),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    errorMessage != null -> {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxSize().padding(16.dp),
                        ) {
                            Text(
                                text = errorMessage,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }

                    !hasResults -> {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxSize().padding(16.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.tagger_no_results),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    else -> {
                        resultsContent()
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                PrimaryActionButton(
                    onClick = onApplyClick,
                    enabled = canApply && !saving && !scraping && !loadingSources,
                ) {
                    Text(
                        text =
                            stringResource(
                                if (saving) R.string.tagger_applying else R.string.tagger_apply,
                            ),
                    )
                }
                Button(
                    onClick = onDismissRequest,
                    enabled = !saving,
                ) {
                    Text(text = stringResource(R.string.close))
                }
            }
        }
    }
}

@Composable
internal fun TaggerMatchCard(
    selected: Boolean,
    imageRaw: String?,
    title: String,
    subtitle: String?,
    meta: String?,
    onClick: () -> Unit,
    portrait: Boolean = false,
) {
    val tokens = LocalAppDesignTokens.current
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val cardShape = RoundedCornerShape(tokens.cardCornerRadius)
    val bgColor =
        when {
            selected -> tokens.accentMuted
            focused -> MaterialTheme.colorScheme.surfaceColorAtElevation(4.dp)
            else -> tokens.cardContainer
        }
    val borderStroke =
        when {
            focused -> BorderStroke(tokens.focusBorderWidth, tokens.focusBorder)
            selected -> BorderStroke(1.5.dp, tokens.accent)
            else -> BorderStroke(1.dp, tokens.subtleBorder)
        }
    val imageModel = remember(imageRaw) { toCoilImageModel(imageRaw) }

    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .background(bgColor, shape = cardShape)
                .border(borderStroke, shape = cardShape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick,
                ).padding(10.dp),
    ) {
        if (imageModel != null) {
            AsyncImage(
                model = imageModel,
                contentDescription = null,
                contentScale = if (portrait) ContentScale.Crop else ContentScale.Crop,
                modifier =
                    Modifier
                        .size(width = if (portrait) 54.dp else 96.dp, height = if (portrait) 72.dp else 56.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
            )
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier.weight(1f),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (!meta.isNullOrBlank()) {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun TaggerSplitPane(
    listPane: @Composable () -> Unit,
    detailPane: @Composable ColumnScope.() -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        Box(
            modifier =
                Modifier
                    .weight(0.38f)
                    .fillMaxHeight(),
        ) {
            listPane()
        }
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(14.dp),
            modifier =
                Modifier
                    .weight(0.62f)
                    .fillMaxHeight()
                    .background(
                        MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp),
                        shape = RoundedCornerShape(12.dp),
                    ).border(
                        1.dp,
                        LocalAppDesignTokens.current.subtleBorder,
                        RoundedCornerShape(12.dp),
                    ),
        ) {
            item {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                    content = detailPane,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SceneTaggerDialog(
    server: StashServer,
    scene: FullSceneData,
    onDismissRequest: () -> Unit,
    onApplied: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val engine = remember(server) { TaggerEngine(server) }
    val musicEventsMode = LocalMusicEventsMode.current

    var sources by remember { mutableStateOf<List<TaggerSource>>(emptyList()) }
    var selectedSourceIndex by remember { mutableIntStateOf(0) }
    var loadingSources by remember { mutableStateOf(true) }
    var scraping by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var scrapeGeneration by remember { mutableIntStateOf(0) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var results by remember { mutableStateOf<List<ScrapeSingleSceneQuery.ScrapeSingleScene>>(emptyList()) }
    var hydratedResults by remember { mutableStateOf<Map<Int, ScrapeSingleSceneQuery.ScrapeSingleScene>>(emptyMap()) }
    var attemptedHydration by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var hydrating by remember { mutableStateOf(false) }
    var selectedResultIndex by remember { mutableIntStateOf(0) }
    var options by remember { mutableStateOf(SceneApplyOptions()) }
    var showQueryDialog by remember { mutableStateOf(false) }

    val fallbackQuery = remember(scene) { scene.titleOrFilename ?: "" }

    fun runScrape(
        sourceList: List<TaggerSource>,
        index: Int,
        explicitQuery: String? = null,
    ) {
        val source = sourceList.getOrNull(index) ?: return
        scrapeGeneration += 1
        val gen = scrapeGeneration
        selectedSourceIndex = index
        scraping = true
        hydrating = false
        errorMessage = null
        results = emptyList()
        hydratedResults = emptyMap()
        attemptedHydration = emptySet()
        selectedResultIndex = 0
        scope.launch {
            runCatching {
                engine.scrapeScene(
                    source = source,
                    sceneId = scene.id,
                    fallbackQuery = fallbackQuery,
                    explicitQuery = explicitQuery,
                    sceneContext = scene.toScrapeContext(),
                    musicEventsMode = musicEventsMode,
                )
            }.onSuccess { scraped ->
                if (gen == scrapeGeneration) {
                    results = scraped
                    scraping = false
                }
            }.onFailure { err ->
                if (gen == scrapeGeneration) {
                    errorMessage = TaggerUtils.formatScrapeError(source.name, err.localizedMessage)
                    scraping = false
                }
            }
        }
    }

    LaunchedEffect(scrapeGeneration, selectedResultIndex, results) {
        val source = sources.getOrNull(selectedSourceIndex) ?: return@LaunchedEffect
        val rawMatch = results.getOrNull(selectedResultIndex) ?: return@LaunchedEffect
        if (selectedResultIndex in attemptedHydration) return@LaunchedEffect
        if (!TaggerUtils.needsSceneHydration(source, rawMatch)) return@LaunchedEffect

        val gen = scrapeGeneration
        val idx = selectedResultIndex
        hydrating = true
        try {
            val hydrated = engine.hydrateSceneMatch(source, rawMatch)
            if (gen == scrapeGeneration) {
                attemptedHydration = attemptedHydration + idx
                if (hydrated != null) {
                    hydratedResults = hydratedResults + (idx to hydrated)
                }
            }
        } finally {
            if (gen == scrapeGeneration) {
                hydrating = false
            }
        }
    }

    LaunchedEffect(server, scene.id, musicEventsMode) {
        loadingSources = true
        errorMessage = null
        runCatching { engine.listSceneSources(musicEventsMode = musicEventsMode) }
            .onSuccess { list ->
                sources = list
                loadingSources = false
                if (list.isNotEmpty()) {
                    runScrape(list, 0)
                }
            }.onFailure { err ->
                loadingSources = false
                errorMessage = err.localizedMessage ?: "Failed to load scrapers"
            }
    }

    val rawSelectedMatch = results.getOrNull(selectedResultIndex)
    val selectedMatch = hydratedResults[selectedResultIndex] ?: rawSelectedMatch
    val selectedSource = sources.getOrNull(selectedSourceIndex)
    val pendingHydration =
        selectedSource != null &&
            rawSelectedMatch != null &&
            selectedResultIndex !in attemptedHydration &&
            TaggerUtils.needsSceneHydration(selectedSource, rawSelectedMatch)
    val canSearchByName =
        selectedSource?.let {
            it.isStashBox || it.supportsName || it.supportsUrl || it.supportsFragment
        } == true

    TaggerDialogScaffold(
        title = stringResource(R.string.tag_scene),
        subtitle = fallbackQuery,
        sources = sources,
        selectedSourceIndex = selectedSourceIndex,
        loadingSources = loadingSources,
        scraping = scraping,
        saving = saving,
        errorMessage = errorMessage,
        hasResults = results.isNotEmpty(),
        canApply = selectedMatch != null && selectedSource != null && !hydrating && !pendingHydration,
        canSearchByName = canSearchByName,
        onSelectSource = { idx -> runScrape(sources, idx) },
        onSearchByNameClick = { showQueryDialog = true },
        onApplyClick = {
            val match = selectedMatch ?: return@TaggerDialogScaffold
            val source = selectedSource ?: return@TaggerDialogScaffold
            saving = true
            scope.launch {
                runCatching {
                    engine.applyScrapedScene(scene, source, match, options)
                }.onSuccess {
                    saving = false
                    Toast.makeText(context, R.string.tagger_applied, Toast.LENGTH_SHORT).show()
                    onApplied()
                    onDismissRequest()
                }.onFailure { err ->
                    saving = false
                    Toast
                        .makeText(
                            context,
                            err.localizedMessage ?: "Error applying metadata",
                            Toast.LENGTH_LONG,
                        ).show()
                }
            }
        },
        onDismissRequest = onDismissRequest,
    ) {
        TaggerSplitPane(
            listPane = {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(2.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    itemsIndexed(results) { index, rawItem ->
                        val item = hydratedResults[index] ?: rawItem
                        val studioName = item.studio?.name
                        val subtitle = listOfNotNull(item.date, studioName).joinToString(" • ")
                        val perfCount = item.performers?.size ?: 0
                        val tagCount = item.tags?.size ?: 0
                        val meta = "$perfCount performers • $tagCount tags"
                        TaggerMatchCard(
                            selected = index == selectedResultIndex,
                            imageRaw = item.image,
                            title = item.title?.ifBlank { null } ?: "(Untitled)",
                            subtitle = subtitle.ifBlank { null },
                            meta = meta,
                            onClick = { selectedResultIndex = index },
                            portrait = false,
                        )
                    }
                }
            },
            detailPane = {
                val match = selectedMatch ?: return@TaggerSplitPane
                if (hydrating || pendingHydration) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgress(
                            modifier = Modifier.size(20.dp),
                            fillMaxSize = false,
                        )
                        Text(
                            text = stringResource(R.string.tagger_loading_details),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                val coverModel = remember(match.image) { toCoilImageModel(match.image) }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (coverModel != null) {
                        AsyncImage(
                            model = coverModel,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier =
                                Modifier
                                    .width(180.dp)
                                    .height(102.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                        )
                    }
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = match.title?.ifBlank { null } ?: "(Untitled)",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        val infoParts =
                            listOfNotNull(
                                match.date?.takeIf { it.isNotBlank() },
                                match.code?.takeIf { it.isNotBlank() }?.let { "Code: $it" },
                                match.director?.takeIf { it.isNotBlank() }?.let { "Dir: $it" },
                            )
                        if (infoParts.isNotEmpty()) {
                            Text(
                                text = infoParts.joinToString(" • "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        match.studio?.let { st ->
                            val badge = if (st.stored_id == null) " (new)" else ""
                            Text(
                                text = "Studio: ${st.name}$badge",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }

                if (!match.performers.isNullOrEmpty()) {
                    val perfSummary =
                        match.performers.joinToString(", ") { p ->
                            val name = p.name ?: "?"
                            if (p.stored_id == null) "$name (new)" else name
                        }
                    Text(
                        text = "Performers (${match.performers.size}): $perfSummary",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                if (!match.tags.isNullOrEmpty()) {
                    val previewTags =
                        match.tags.take(12).joinToString(", ") { t ->
                            if (t.stored_id == null) "${t.name} (new)" else t.name
                        }
                    val suffix = if (match.tags.size > 12) " +${match.tags.size - 12} more" else ""
                    Text(
                        text = "Tags (${match.tags.size}): $previewTags$suffix",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (!match.details.isNullOrBlank()) {
                    Text(
                        text = match.details,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(Modifier.height(2.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChipButton("Title", options.applyTitle, { options = options.copy(applyTitle = !options.applyTitle) })
                    FilterChipButton("Date", options.applyDate, { options = options.copy(applyDate = !options.applyDate) })
                    FilterChipButton("Code", options.applyCode, { options = options.copy(applyCode = !options.applyCode) })
                    FilterChipButton("Studio", options.applyStudio, { options = options.copy(applyStudio = !options.applyStudio) })
                    FilterChipButton("Performers", options.applyPerformers, { options = options.copy(applyPerformers = !options.applyPerformers) })
                    FilterChipButton("Tags", options.applyTags, { options = options.copy(applyTags = !options.applyTags) })
                    FilterChipButton("Details", options.applyDetails, { options = options.copy(applyDetails = !options.applyDetails) })
                    FilterChipButton("Cover", options.applyCover, { options = options.copy(applyCover = !options.applyCover) })
                    FilterChipButton("URLs", options.applyUrls, { options = options.copy(applyUrls = !options.applyUrls) })
                    FilterChipButton("StashID", options.applyStashId, { options = options.copy(applyStashId = !options.applyStashId) })
                    FilterChipButton(
                        stringResource(R.string.tagger_create_missing),
                        options.createMissing,
                        { options = options.copy(createMissing = !options.createMissing) },
                    )
                    FilterChipButton(
                        stringResource(R.string.tagger_organized),
                        options.markOrganized,
                        { options = options.copy(markOrganized = !options.markOrganized) },
                    )
                }
            },
        )
    }

    if (showQueryDialog) {
        InputTextDialog(
            onDismissRequest = { showQueryDialog = false },
            action =
                InputTextAction(
                    title = stringResource(R.string.tagger_search_query),
                    value = fallbackQuery,
                    keyboardType = KeyboardType.Text,
                    onSubmit = { query ->
                        if (query.isNotBlank()) {
                            runScrape(sources, selectedSourceIndex, explicitQuery = query)
                        }
                    },
                ),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PerformerTaggerDialog(
    server: StashServer,
    performer: PerformerData,
    onDismissRequest: () -> Unit,
    onApplied: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val engine = remember(server) { TaggerEngine(server) }
    val musicEventsMode = LocalMusicEventsMode.current

    var sources by remember { mutableStateOf<List<TaggerSource>>(emptyList()) }
    var selectedSourceIndex by remember { mutableIntStateOf(0) }
    var loadingSources by remember { mutableStateOf(true) }
    var scraping by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var scrapeGeneration by remember { mutableIntStateOf(0) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var results by remember { mutableStateOf<List<ScrapeSinglePerformerQuery.ScrapeSinglePerformer>>(emptyList()) }
    var hydratedResults by remember { mutableStateOf<Map<Int, ScrapeSinglePerformerQuery.ScrapeSinglePerformer>>(emptyMap()) }
    var attemptedHydration by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var hydrating by remember { mutableStateOf(false) }
    var selectedResultIndex by remember { mutableIntStateOf(0) }
    var selectedImageIndex by remember { mutableIntStateOf(0) }
    var options by remember { mutableStateOf(PerformerApplyOptions()) }
    var showQueryDialog by remember { mutableStateOf(false) }

    fun runScrape(
        sourceList: List<TaggerSource>,
        index: Int,
        explicitQuery: String? = null,
    ) {
        val source = sourceList.getOrNull(index) ?: return
        scrapeGeneration += 1
        val gen = scrapeGeneration
        selectedSourceIndex = index
        scraping = true
        hydrating = false
        errorMessage = null
        results = emptyList()
        hydratedResults = emptyMap()
        attemptedHydration = emptySet()
        selectedResultIndex = 0
        selectedImageIndex = 0
        scope.launch {
            runCatching {
                engine.scrapePerformer(
                    source = source,
                    performer = performer,
                    explicitQuery = explicitQuery,
                )
            }.onSuccess { scraped ->
                if (gen == scrapeGeneration) {
                    results = scraped
                    scraping = false
                }
            }.onFailure { err ->
                if (gen == scrapeGeneration) {
                    errorMessage = TaggerUtils.formatScrapeError(source.name, err.localizedMessage)
                    scraping = false
                }
            }
        }
    }

    LaunchedEffect(scrapeGeneration, selectedResultIndex, results) {
        val source = sources.getOrNull(selectedSourceIndex) ?: return@LaunchedEffect
        val rawMatch = results.getOrNull(selectedResultIndex) ?: return@LaunchedEffect
        if (selectedResultIndex in attemptedHydration) return@LaunchedEffect
        if (!TaggerUtils.needsPerformerHydration(source, rawMatch)) return@LaunchedEffect

        val gen = scrapeGeneration
        val idx = selectedResultIndex
        hydrating = true
        try {
            val hydrated = engine.hydratePerformerMatch(source, rawMatch)
            if (gen == scrapeGeneration) {
                attemptedHydration = attemptedHydration + idx
                if (hydrated != null) {
                    hydratedResults = hydratedResults + (idx to hydrated)
                    selectedImageIndex = 0
                }
            }
        } finally {
            if (gen == scrapeGeneration) {
                hydrating = false
            }
        }
    }

    LaunchedEffect(server, performer.id, musicEventsMode) {
        loadingSources = true
        errorMessage = null
        runCatching { engine.listPerformerSources(musicEventsMode = musicEventsMode) }
            .onSuccess { list ->
                sources = list
                loadingSources = false
                if (list.isNotEmpty()) {
                    runScrape(list, 0)
                }
            }.onFailure { err ->
                loadingSources = false
                errorMessage = err.localizedMessage ?: "Failed to load scrapers"
            }
    }

    val rawSelectedMatch = results.getOrNull(selectedResultIndex)
    val selectedMatch = hydratedResults[selectedResultIndex] ?: rawSelectedMatch
    val selectedSource = sources.getOrNull(selectedSourceIndex)
    val pendingHydration =
        selectedSource != null &&
            rawSelectedMatch != null &&
            selectedResultIndex !in attemptedHydration &&
            TaggerUtils.needsPerformerHydration(selectedSource, rawSelectedMatch)
    val canSearchByName =
        selectedSource?.let {
            it.isStashBox || it.supportsName || it.supportsUrl || it.supportsFragment
        } == true

    TaggerDialogScaffold(
        title = stringResource(R.string.tag_performer),
        subtitle = performer.name,
        sources = sources,
        selectedSourceIndex = selectedSourceIndex,
        loadingSources = loadingSources,
        scraping = scraping,
        saving = saving,
        errorMessage = errorMessage,
        hasResults = results.isNotEmpty(),
        canApply = selectedMatch != null && selectedSource != null && !hydrating && !pendingHydration,
        canSearchByName = canSearchByName,
        onSelectSource = { idx -> runScrape(sources, idx) },
        onSearchByNameClick = { showQueryDialog = true },
        onApplyClick = {
            val match = selectedMatch ?: return@TaggerDialogScaffold
            val source = selectedSource ?: return@TaggerDialogScaffold
            saving = true
            scope.launch {
                runCatching {
                    engine.applyScrapedPerformer(
                        performer = performer,
                        source = source,
                        scraped = match,
                        selectedImageIndex = selectedImageIndex,
                        options = options,
                    )
                }.onSuccess {
                    saving = false
                    Toast.makeText(context, R.string.tagger_applied, Toast.LENGTH_SHORT).show()
                    onApplied()
                    onDismissRequest()
                }.onFailure { err ->
                    saving = false
                    Toast
                        .makeText(
                            context,
                            err.localizedMessage ?: "Error applying performer metadata",
                            Toast.LENGTH_LONG,
                        ).show()
                }
            }
        },
        onDismissRequest = onDismissRequest,
    ) {
        TaggerSplitPane(
            listPane = {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(2.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    itemsIndexed(results) { index, rawItem ->
                        val item = hydratedResults[index] ?: rawItem
                        val normalized =
                            TaggerUtils.normalizeScrapedPerformerIdentity(
                                rawName = item.name,
                                rawAliases = item.aliases,
                                urls = item.urls,
                                fallbackName = performer.name,
                            )
                        val subtitle =
                            listOfNotNull(
                                item.disambiguation?.takeIf { it.isNotBlank() },
                                item.country?.takeIf { it.isNotBlank() },
                                item.birthdate?.takeIf { it.isNotBlank() },
                            ).joinToString(" • ")
                        val imageCount = item.images?.size ?: 0
                        val tagCount = item.tags?.size ?: 0
                        val meta = "$imageCount photos • $tagCount tags"
                        TaggerMatchCard(
                            selected = index == selectedResultIndex,
                            imageRaw = item.images?.firstOrNull(),
                            title = normalized.name ?: "(Unnamed)",
                            subtitle = subtitle.ifBlank { null },
                            meta = meta,
                            onClick = {
                                selectedResultIndex = index
                                selectedImageIndex = 0
                            },
                            portrait = true,
                        )
                    }
                }
            },
            detailPane = {
                val match = selectedMatch ?: return@TaggerSplitPane
                val normalizedMatch =
                    TaggerUtils.normalizeScrapedPerformerIdentity(
                        rawName = match.name,
                        rawAliases = match.aliases,
                        urls = match.urls,
                        fallbackName = performer.name,
                    )
                if (hydrating || pendingHydration) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgress(
                            modifier = Modifier.size(20.dp),
                            fillMaxSize = false,
                        )
                        Text(
                            text = stringResource(R.string.tagger_loading_details),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                val images = match.images.orEmpty()
                val safeImageIdx = if (images.isNotEmpty()) selectedImageIndex % images.size else 0
                val imageModel = remember(images, safeImageIdx) { toCoilImageModel(images.getOrNull(safeImageIdx)) }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (imageModel != null) {
                        AsyncImage(
                            model = imageModel,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier =
                                Modifier
                                    .width(110.dp)
                                    .height(148.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                        )
                    }
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        val heading =
                            buildString {
                                append(normalizedMatch.name ?: "(Unnamed)")
                                if (!match.disambiguation.isNullOrBlank()) {
                                    append(" (${match.disambiguation})")
                                }
                            }
                        Text(
                            text = heading,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        val bioParts =
                            listOfNotNull(
                                match.gender?.takeIf { it.isNotBlank() },
                                match.birthdate?.takeIf { it.isNotBlank() },
                                match.country?.takeIf { it.isNotBlank() },
                                match.ethnicity?.takeIf { it.isNotBlank() },
                            )
                        if (bioParts.isNotEmpty()) {
                            Text(
                                text = bioParts.joinToString(" • "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        val measurementParts =
                            listOfNotNull(
                                match.height?.takeIf { it.isNotBlank() }?.let { "H: $it" },
                                match.weight?.takeIf { it.isNotBlank() }?.let { "W: $it" },
                                match.measurements?.takeIf { it.isNotBlank() },
                                match.eye_color?.takeIf { it.isNotBlank() }?.let { "Eyes: $it" },
                                match.hair_color?.takeIf { it.isNotBlank() }?.let { "Hair: $it" },
                            )
                        if (measurementParts.isNotEmpty()) {
                            Text(
                                text = measurementParts.joinToString(" • "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (images.size > 1) {
                            Spacer(Modifier.height(2.dp))
                            Button(
                                onClick = { selectedImageIndex = (safeImageIdx + 1) % images.size },
                            ) {
                                Text(
                                    text = "${stringResource(R.string.tagger_next_photo)} (${safeImageIdx + 1}/${images.size})",
                                )
                            }
                        }
                    }
                }

                if (normalizedMatch.aliases.isNotEmpty()) {
                    Text(
                        text = "Aliases: ${normalizedMatch.aliases.joinToString(", ")}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (!match.tags.isNullOrEmpty()) {
                    val previewTags =
                        match.tags.take(12).joinToString(", ") { t ->
                            if (t.stored_id == null) "${t.name} (new)" else t.name
                        }
                    val suffix = if (match.tags.size > 12) " +${match.tags.size - 12} more" else ""
                    Text(
                        text = "Tags (${match.tags.size}): $previewTags$suffix",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (!match.details.isNullOrBlank()) {
                    Text(
                        text = match.details,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(Modifier.height(2.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChipButton("Name", options.applyName, { options = options.copy(applyName = !options.applyName) })
                    FilterChipButton(
                        "Disambiguation",
                        options.applyDisambiguation,
                        { options = options.copy(applyDisambiguation = !options.applyDisambiguation) },
                    )
                    FilterChipButton("Aliases", options.applyAliases, { options = options.copy(applyAliases = !options.applyAliases) })
                    FilterChipButton("Bio & Stats", options.applyBio, { options = options.copy(applyBio = !options.applyBio) })
                    FilterChipButton("Details", options.applyDetails, { options = options.copy(applyDetails = !options.applyDetails) })
                    FilterChipButton("Image", options.applyImage, { options = options.copy(applyImage = !options.applyImage) })
                    FilterChipButton("Tags", options.applyTags, { options = options.copy(applyTags = !options.applyTags) })
                    FilterChipButton("URLs", options.applyUrls, { options = options.copy(applyUrls = !options.applyUrls) })
                    FilterChipButton("StashID", options.applyStashId, { options = options.copy(applyStashId = !options.applyStashId) })
                    FilterChipButton(
                        stringResource(R.string.tagger_create_missing),
                        options.createMissing,
                        { options = options.copy(createMissing = !options.createMissing) },
                    )
                }
            },
        )
    }

    if (showQueryDialog) {
        InputTextDialog(
            onDismissRequest = { showQueryDialog = false },
            action =
                InputTextAction(
                    title = stringResource(R.string.tagger_search_query),
                    value = performer.name,
                    keyboardType = KeyboardType.Text,
                    onSubmit = { query ->
                        if (query.isNotBlank()) {
                            runScrape(sources, selectedSourceIndex, explicitQuery = query)
                        }
                    },
                ),
        )
    }
}

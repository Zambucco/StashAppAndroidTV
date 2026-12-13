package com.github.damontecres.stashapp.ui.pages

import android.util.Log
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.ui.semantics.Role
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme

import androidx.compose.material3.Text
import androidx.compose.material3.surfaceColorAtElevation
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.api.ListDirectoryQuery
import com.github.damontecres.stashapp.data.JobResult
import com.github.damontecres.stashapp.navigation.Destination
import com.github.damontecres.stashapp.ui.ComposeUiConfig
import com.github.damontecres.stashapp.ui.LocalGlobalContext
import com.github.damontecres.stashapp.ui.Material3AppTheme
import com.github.damontecres.stashapp.ui.compat.Button
import com.github.damontecres.stashapp.ui.compat.FilterChipButton
import com.github.damontecres.stashapp.ui.compat.PrimaryActionButton
import com.github.damontecres.stashapp.ui.compat.isTvDevice
import com.github.damontecres.stashapp.ui.components.BatchSceneTaggerDialog
import com.github.damontecres.stashapp.ui.components.CircularProgress
import com.github.damontecres.stashapp.ui.components.DuplicateScenesDialog
import com.github.damontecres.stashapp.ui.components.GigTitlesDialog
import com.github.damontecres.stashapp.ui.components.SwitchWithLabel
import com.github.damontecres.stashapp.ui.theme.LocalAppDesignTokens
import com.github.damontecres.stashapp.ui.theme.TABULAR_NUMS
import com.github.damontecres.stashapp.ui.tryRequestFocus
import com.github.damontecres.stashapp.util.DEFAULT_PLUGIN_TASKS
import com.github.damontecres.stashapp.util.DEFAULT_STAGING_PATHS
import com.github.damontecres.stashapp.util.GenerateOptions
import com.github.damontecres.stashapp.util.MutationEngine
import com.github.damontecres.stashapp.util.QueryEngine
import com.github.damontecres.stashapp.util.QuickPluginTask
import com.github.damontecres.stashapp.util.SUBTITLE_GEN_PLUGIN_ID
import com.github.damontecres.stashapp.util.ScanOptions
import com.github.damontecres.stashapp.util.StashServer
import com.github.damontecres.stashapp.util.buildAutoSubtitlesPluginSettings
import com.github.damontecres.stashapp.util.extractAutoSubtitlesPath
import com.github.damontecres.stashapp.util.mergePluginTasks
import com.github.damontecres.stashapp.util.organizePluginTasks
import com.github.damontecres.stashapp.util.parseAutoSubtitlesEnabled
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private const val TAG = "UtilitiesPage"

private enum class UtilitiesSection(
    val titleRes: Int,
) {
    QUICK_ACTIONS(R.string.quick_actions),
    SCAN_GENERATE(R.string.scan_and_generate),
    FOLDERS(R.string.target_folders),
    PLUGINS(R.string.plugin_tasks),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UtilitiesPage(
    server: StashServer,
    uiConfig: ComposeUiConfig,
    modifier: Modifier = Modifier,
    onUpdateTitle: ((AnnotatedString) -> Unit)? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val selectedPaths = remember { mutableStateListOf<String>() }
    var libraryPaths by remember(server) { mutableStateOf<List<String>>(emptyList()) }
    var pluginTasks by remember(server) { mutableStateOf(DEFAULT_PLUGIN_TASKS) }

    var scanOptions by remember { mutableStateOf(ScanOptions()) }
    var generateOptions by remember { mutableStateOf(GenerateOptions()) }

    var runningJobLabel by remember { mutableStateOf<String?>(null) }
    var jobStatusText by remember { mutableStateOf<String?>(null) }
    var showBatchTaggerDialog by remember { mutableStateOf(false) }
    var showDuplicatesDialog by remember { mutableStateOf(false) }
    var showGigTitlesDialog by remember { mutableStateOf(false) }
    var showFolderPicker by remember { mutableStateOf(false) }

    var subtitlePluginInstalled by remember(server) { mutableStateOf(false) }
    var subtitlePluginSettings by remember(server) { mutableStateOf<Map<String, Any?>>(emptyMap()) }
    var autoSubtitlesEnabled by remember(server) { mutableStateOf(false) }
    var savingAutoSubtitles by remember(server) { mutableStateOf(false) }

    var activeSection by rememberSaveable { mutableStateOf(UtilitiesSection.QUICK_ACTIONS) }
    val railFocusRequesters = remember { UtilitiesSection.entries.associateWith { FocusRequester() } }
    val paneFirstFocus = remember { FocusRequester() }
    var paneHasFocus by remember { mutableStateOf(false) }
    val paneListState = rememberLazyListState()

    val titleText = stringResource(R.string.utilities)
    LaunchedEffect(titleText) {
        onUpdateTitle?.invoke(AnnotatedString(titleText))
    }

    LaunchedEffect(activeSection) {
        paneListState.scrollToItem(0)
    }

    LaunchedEffect(server) {
        withContext(Dispatchers.IO) {
            val queryEngine = QueryEngine(server)
            try {
                libraryPaths = queryEngine.getLibraryPaths().map { it.path }.distinct()
            } catch (ex: Exception) {
                Log.w(TAG, "Failed to load library paths", ex)
            }
            try {
                val discovered =
                    queryEngine.getPluginTasks().map {
                        QuickPluginTask(
                            pluginId = it.plugin.id,
                            taskName = it.name,
                            displayName = "${it.plugin.name}: ${it.name}",
                            description = it.description,
                            pluginName = it.plugin.name,
                        )
                    }
                pluginTasks = mergePluginTasks(discovered)
            } catch (ex: Exception) {
                Log.w(TAG, "Failed to load plugin tasks", ex)
            }
            try {
                val subState = queryEngine.getPluginConfigState(SUBTITLE_GEN_PLUGIN_ID)
                subtitlePluginInstalled = subState.installed
                subtitlePluginSettings = subState.settings
                autoSubtitlesEnabled = parseAutoSubtitlesEnabled(subState.settings)
            } catch (ex: Exception) {
                Log.w(TAG, "Failed to load subtitle plugin settings", ex)
            }
        }
    }

    fun launchJob(
        label: String,
        action: suspend () -> String,
    ) {
        if (!uiConfig.readOnlyModeDisabled) {
            Toast
                .makeText(context, R.string.read_only_utilities_notice, Toast.LENGTH_SHORT)
                .show()
            return
        }
        if (runningJobLabel != null) {
            return
        }
        runningJobLabel = label
        jobStatusText = "$label: starting…"
        scope.launch {
            try {
                val jobId = withContext(Dispatchers.IO) { action() }
                jobStatusText = "$label: queued ($jobId)"
                val result =
                    withContext(Dispatchers.IO) {
                        QueryEngine(server).waitForJob(jobId) { job ->
                            val pct = job.progress?.times(100)?.toInt()?.coerceIn(0, 100)
                            val desc = job.description ?: job.status.name
                            jobStatusText =
                                if (pct != null) {
                                    "$label: $desc ($pct%)"
                                } else {
                                    "$label: $desc"
                                }
                        }
                    }
                when (result) {
                    JobResult.Success -> {
                        jobStatusText = "$label: finished"
                        Toast.makeText(context, "$label finished", Toast.LENGTH_SHORT).show()
                    }

                    is JobResult.Failure -> {
                        val err = result.message ?: "Failed"
                        jobStatusText = "$label failed: $err"
                        Toast.makeText(context, "$label failed: $err", Toast.LENGTH_LONG).show()
                    }

                    JobResult.NotFound -> {
                        jobStatusText = "$label: submitted"
                        Toast.makeText(context, "$label submitted", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (ex: Exception) {
                Log.e(TAG, "Job $label failed", ex)
                jobStatusText = "$label error: ${ex.localizedMessage}"
                Toast
                    .makeText(
                        context,
                        "$label error: ${ex.localizedMessage ?: "Unknown error"}",
                        Toast.LENGTH_LONG,
                    ).show()
            } finally {
                runningJobLabel = null
            }
        }
    }

    val presetPaths = (DEFAULT_STAGING_PATHS + libraryPaths).distinct()
    val actionsEnabled = uiConfig.readOnlyModeDisabled && runningJobLabel == null
    val expandedCategories = remember(server) { mutableStateMapOf<String, Boolean>() }
    val organizedTasks = remember(pluginTasks) { organizePluginTasks(pluginTasks) }
    val tokens = LocalAppDesignTokens.current
    val panelShape = RoundedCornerShape(tokens.dialogCornerRadius)
    val scopeSummary =
        if (selectedPaths.isEmpty()) {
            stringResource(R.string.entire_library)
        } else {
            "${selectedPaths.size} folder${if (selectedPaths.size == 1) "" else "s"}"
        }

    val detailPaneContent: LazyListScope.(Boolean) -> Unit = { attachFocusRequester ->
        if (!uiConfig.readOnlyModeDisabled) {
            item(key = "ro_notice") {
                Text(
                    text = stringResource(R.string.read_only_utilities_notice),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }

        if (jobStatusText != null) {
            item(key = "job_status_banner") {
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .background(tokens.elevatedSurface, panelShape)
                            .border(1.dp, tokens.subtleBorder, panelShape)
                            .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (runningJobLabel != null) {
                        CircularProgress(modifier = Modifier.size(28.dp))
                    }
                    Text(
                        text = jobStatusText!!,
                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = TABULAR_NUMS),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }

        when (activeSection) {
            UtilitiesSection.QUICK_ACTIONS -> {
                item(key = "quick_presets_card") {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .background(tokens.cardContainer, panelShape)
                                .border(1.dp, tokens.subtleBorder, panelShape)
                                .padding(18.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.quick_actions),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Active scope: $scopeSummary",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            PrimaryActionButton(
                                enabled = actionsEnabled,
                                onClick = {
                                    launchJob("Scan (Staging)") {
                                        MutationEngine(server).triggerScopedScan(DEFAULT_STAGING_PATHS, scanOptions)
                                    }
                                },
                                modifier =
                                    if (attachFocusRequester) {
                                        Modifier.focusRequester(paneFirstFocus)
                                    } else {
                                        Modifier
                                    },
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null)
                                Spacer(Modifier.size(8.dp))
                                Text(text = stringResource(R.string.scan_staging_now), maxLines = 1, softWrap = false)
                            }

                            Button(
                                enabled = actionsEnabled,
                                onClick = {
                                    val pathsSnapshot = selectedPaths.toList()
                                    val label =
                                        if (pathsSnapshot.isEmpty()) {
                                            "Scan (Library)"
                                        } else {
                                            "Scan (${pathsSnapshot.size} folder${if (pathsSnapshot.size == 1) "" else "s"})"
                                        }
                                    launchJob(label) {
                                        MutationEngine(server).triggerScopedScan(pathsSnapshot, scanOptions)
                                    }
                                },
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null)
                                Spacer(Modifier.size(8.dp))
                                Text(text = stringResource(R.string.scan_full_library), maxLines = 1, softWrap = false)
                            }

                            if (uiConfig.readOnlyModeDisabled) {
                                val navigationManager = LocalGlobalContext.current.navigationManager
                                Button(
                                    onClick = { navigationManager.navigate(Destination.CustomiseHome) },
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = null)
                                    Spacer(Modifier.size(8.dp))
                                    Text(text = stringResource(R.string.customise_home_screen), maxLines = 1, softWrap = false)
                                }
                            }

                            Button(
                                enabled = actionsEnabled,
                                onClick = {
                                    val pathsSnapshot = selectedPaths.toList()
                                    val label =
                                        if (pathsSnapshot.isEmpty()) {
                                            "Generate (Library)"
                                        } else {
                                            "Generate (${pathsSnapshot.size} folder${if (pathsSnapshot.size == 1) "" else "s"})"
                                        }
                                    launchJob(label) {
                                        MutationEngine(server).triggerScopedGenerate(pathsSnapshot, generateOptions)
                                    }
                                },
                            ) {
                                Icon(Icons.Default.Build, contentDescription = null)
                                Spacer(Modifier.size(8.dp))
                                Text(text = stringResource(R.string.run_generate), maxLines = 1, softWrap = false)
                            }

                            Button(
                                onClick = { activeSection = UtilitiesSection.FOLDERS },
                            ) {
                                Icon(Icons.Default.Search, contentDescription = null)
                                Spacer(Modifier.size(8.dp))
                                Text(text = stringResource(R.string.target_folders), maxLines = 1, softWrap = false)
                            }

                            // Adult-content tools are hidden when the library is presented as music/events
                            if (!uiConfig.hideAdultContent) {
                                Button(
                                    enabled = actionsEnabled,
                                    onClick = { showBatchTaggerDialog = true },
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = null)
                                    Spacer(Modifier.size(8.dp))
                                    Text(text = stringResource(R.string.batch_tagger_title), maxLines = 1, softWrap = false)
                                }

                                Button(
                                    onClick = { showDuplicatesDialog = true },
                                ) {
                                    Icon(Icons.Default.Search, contentDescription = null)
                                    Spacer(Modifier.size(8.dp))
                                    Text(text = stringResource(R.string.utilities_duplicates), maxLines = 1, softWrap = false)
                                }
                            }

                            // Music/events only: split performance titles into their parts
                            if (uiConfig.musicEventsMode) {
                                Button(
                                    onClick = { showGigTitlesDialog = true },
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                                    Spacer(Modifier.size(8.dp))
                                    Text(text = stringResource(R.string.gig_titles), maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }
                }
            }

            UtilitiesSection.SCAN_GENERATE -> {
                item(key = "scan_generate_card") {
                    Column(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .background(tokens.cardContainer, panelShape)
                                .border(1.dp, tokens.subtleBorder, panelShape)
                                .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.scan_and_generate),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            val coversChecked = scanOptions.covers && generateOptions.covers
                            SwitchWithLabel(
                                label = stringResource(R.string.option_covers),
                                checked = coversChecked,
                                onStateChange = { checked ->
                                    scanOptions = scanOptions.copy(covers = checked)
                                    generateOptions = generateOptions.copy(covers = checked)
                                },
                                modifier = if (attachFocusRequester) Modifier.focusRequester(paneFirstFocus) else Modifier,
                            )
                            val previewsChecked = scanOptions.previews && generateOptions.previews
                            SwitchWithLabel(
                                label = stringResource(R.string.option_previews),
                                checked = previewsChecked,
                                onStateChange = { checked ->
                                    scanOptions = scanOptions.copy(previews = checked)
                                    generateOptions = generateOptions.copy(previews = checked)
                                },
                            )
                            val spritesChecked = scanOptions.sprites && generateOptions.sprites
                            SwitchWithLabel(
                                label = stringResource(R.string.option_sprites),
                                checked = spritesChecked,
                                onStateChange = { checked ->
                                    scanOptions = scanOptions.copy(sprites = checked)
                                    generateOptions = generateOptions.copy(sprites = checked)
                                },
                            )
                            val phashesChecked = scanOptions.phashes && generateOptions.phashes
                            SwitchWithLabel(
                                label = stringResource(R.string.option_phashes),
                                checked = phashesChecked,
                                onStateChange = { checked ->
                                    scanOptions = scanOptions.copy(phashes = checked)
                                    generateOptions = generateOptions.copy(phashes = checked)
                                },
                            )
                            SwitchWithLabel(
                                label = stringResource(R.string.option_markers),
                                checked = generateOptions.markers,
                                onStateChange = { checked ->
                                    generateOptions = generateOptions.copy(markers = checked)
                                },
                            )
                            val thumbsChecked = scanOptions.thumbnails && generateOptions.imageThumbnails
                            SwitchWithLabel(
                                label = stringResource(R.string.option_thumbnails),
                                checked = thumbsChecked,
                                onStateChange = { checked ->
                                    scanOptions = scanOptions.copy(thumbnails = checked)
                                    generateOptions = generateOptions.copy(imageThumbnails = checked)
                                },
                            )
                            SwitchWithLabel(
                                label = stringResource(R.string.option_rescan),
                                checked = scanOptions.rescan,
                                onStateChange = { checked ->
                                    scanOptions = scanOptions.copy(rescan = checked)
                                },
                            )
                            SwitchWithLabel(
                                label = stringResource(R.string.option_overwrite),
                                checked = generateOptions.overwrite,
                                onStateChange = { checked ->
                                    generateOptions = generateOptions.copy(overwrite = checked)
                                },
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            PrimaryActionButton(
                                enabled = actionsEnabled,
                                onClick = {
                                    val pathsSnapshot = selectedPaths.toList()
                                    val optionsSnapshot = scanOptions
                                    val label =
                                        if (pathsSnapshot.isEmpty()) {
                                            "Scan (Library)"
                                        } else {
                                            "Scan (${pathsSnapshot.size} folder${if (pathsSnapshot.size == 1) "" else "s"})"
                                        }
                                    launchJob(label) {
                                        MutationEngine(server).triggerScopedScan(pathsSnapshot, optionsSnapshot)
                                    }
                                },
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null)
                                Spacer(Modifier.size(6.dp))
                                Text(text = stringResource(R.string.run_scan))
                            }

                            Button(
                                enabled = actionsEnabled,
                                onClick = {
                                    val pathsSnapshot = selectedPaths.toList()
                                    val optionsSnapshot = generateOptions
                                    val label =
                                        if (pathsSnapshot.isEmpty()) {
                                            "Generate (Library)"
                                        } else {
                                            "Generate (${pathsSnapshot.size} folder${if (pathsSnapshot.size == 1) "" else "s"})"
                                        }
                                    launchJob(label) {
                                        MutationEngine(server).triggerScopedGenerate(pathsSnapshot, optionsSnapshot)
                                    }
                                },
                            ) {
                                Icon(Icons.Default.Build, contentDescription = null)
                                Spacer(Modifier.size(6.dp))
                                Text(text = stringResource(R.string.run_generate))
                            }
                        }
                    }
                }
            }

            UtilitiesSection.FOLDERS -> {
                item(key = "folders_card") {
                    Column(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .background(tokens.cardContainer, panelShape)
                                .border(1.dp, tokens.subtleBorder, panelShape)
                                .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.target_folders),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(presetPaths) { path ->
                                val isSelected = path in selectedPaths
                                FilterChipButton(
                                    label = path,
                                    selected = isSelected,
                                    onClick = {
                                        if (isSelected) {
                                            selectedPaths.remove(path)
                                        } else {
                                            selectedPaths.add(path)
                                        }
                                    },
                                    modifier =
                                        if (attachFocusRequester && path == presetPaths.firstOrNull()) {
                                            Modifier.focusRequester(paneFirstFocus)
                                        } else {
                                            Modifier
                                        },
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Button(
                                onClick = { showFolderPicker = true },
                                modifier =
                                    if (attachFocusRequester && presetPaths.isEmpty()) {
                                        Modifier.focusRequester(paneFirstFocus)
                                    } else {
                                        Modifier
                                    },
                            ) {
                                Icon(Icons.Default.Search, contentDescription = null)
                                Spacer(Modifier.size(6.dp))
                                Text(text = stringResource(R.string.browse_folders))
                            }

                            if (selectedPaths.isNotEmpty()) {
                                Button(onClick = { selectedPaths.clear() }) {
                                    Icon(Icons.Default.Clear, contentDescription = null)
                                    Spacer(Modifier.size(6.dp))
                                    Text(text = stringResource(R.string.clear_selection))
                                }
                            }
                        }

                        val scopeText =
                            if (selectedPaths.isEmpty()) {
                                "Scope: ${stringResource(R.string.entire_library)}"
                            } else {
                                "Selected (${selectedPaths.size}): ${selectedPaths.joinToString(", ")}"
                            }
                        Text(
                            text = scopeText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            UtilitiesSection.PLUGINS -> {
                if (subtitlePluginInstalled) {
                    item(key = "auto_subtitles_card") {
                        Column(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .background(tokens.cardContainer, panelShape)
                                    .border(1.dp, tokens.subtleBorder, panelShape)
                                    .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.auto_subtitles_section),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            SwitchWithLabel(
                                label = stringResource(R.string.auto_subtitles_toggle),
                                checked = autoSubtitlesEnabled,
                                enabled = uiConfig.readOnlyModeDisabled && !savingAutoSubtitles,
                                modifier = if (attachFocusRequester) Modifier.focusRequester(paneFirstFocus) else Modifier,
                                onStateChange = { desired ->
                                    val previousEnabled = autoSubtitlesEnabled
                                    autoSubtitlesEnabled = desired
                                    savingAutoSubtitles = true
                                    val updatedSettings =
                                        buildAutoSubtitlesPluginSettings(
                                            existingSettings = subtitlePluginSettings,
                                            enabled = desired,
                                        )
                                    scope.launch {
                                        try {
                                            val saved =
                                                withContext(Dispatchers.IO) {
                                                    MutationEngine(server).configurePlugin(
                                                        pluginId = SUBTITLE_GEN_PLUGIN_ID,
                                                        settings = updatedSettings,
                                                    )
                                                }
                                            val effective = saved.ifEmpty { updatedSettings }
                                            subtitlePluginSettings = effective
                                            autoSubtitlesEnabled = parseAutoSubtitlesEnabled(effective)
                                            Toast
                                                .makeText(
                                                    context,
                                                    if (autoSubtitlesEnabled) {
                                                        R.string.auto_subtitles_enabled_toast
                                                    } else {
                                                        R.string.auto_subtitles_disabled_toast
                                                    },
                                                    Toast.LENGTH_SHORT,
                                                ).show()
                                        } catch (ex: Exception) {
                                            Log.w(TAG, "Failed updating subtitleGen config", ex)
                                            autoSubtitlesEnabled = previousEnabled
                                            Toast
                                                .makeText(
                                                    context,
                                                    context.getString(
                                                        R.string.auto_subtitles_update_failed,
                                                        ex.localizedMessage ?: "Unknown error",
                                                    ),
                                                    Toast.LENGTH_LONG,
                                                ).show()
                                        } finally {
                                            savingAutoSubtitles = false
                                        }
                                    }
                                },
                            )
                            Text(
                                text =
                                    stringResource(
                                        R.string.auto_subtitles_summary,
                                        extractAutoSubtitlesPath(subtitlePluginSettings),
                                    ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                item(key = "plugin_tasks_hdr") {
                    Text(
                        text = stringResource(R.string.plugin_tasks),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }

                if (!uiConfig.hideAdultContent) {
                    item(key = "pinned_duplicates_utility") {
                        Button(
                            onClick = { showDuplicatesDialog = true },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(imageVector = Icons.Default.Search, contentDescription = null)
                            Spacer(Modifier.size(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.utilities_duplicates),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = stringResource(R.string.duplicates_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                items(
                    items = organizedTasks.pinnedTasks,
                    key = { "pinned:${it.pluginId}:${it.taskName}" },
                ) { task ->
                    Button(
                        enabled = actionsEnabled,
                        onClick = {
                            launchJob(task.displayName) {
                                MutationEngine(server).runPluginTask(task.pluginId, task.taskName)
                            }
                        },
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .then(
                                    if (attachFocusRequester && !subtitlePluginInstalled && task == organizedTasks.pinnedTasks.firstOrNull()) {
                                        Modifier.focusRequester(paneFirstFocus)
                                    } else {
                                        Modifier
                                    },
                                ),
                    ) {
                        Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(Modifier.size(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = task.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            val subtitle = task.description?.takeIf { it.isNotBlank() } ?: "${task.pluginId} (${task.taskName})"
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                organizedTasks.categories.forEach { category ->
                    val isExpanded = expandedCategories[category.key] == true
                    item(key = "cat:${category.key}") {
                        Button(
                            onClick = { expandedCategories[category.key] = !isExpanded },
                            colors =
                                ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(
                                imageVector =
                                    if (isExpanded) {
                                        Icons.Default.KeyboardArrowDown
                                    } else {
                                        Icons.AutoMirrored.Filled.KeyboardArrowRight
                                    },
                                contentDescription = null,
                            )
                            Spacer(Modifier.size(10.dp))
                            Text(
                                text = "${category.name} (${category.tasks.size})",
                                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = TABULAR_NUMS),
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    if (isExpanded) {
                        items(
                            items = category.tasks,
                            key = { "task:${category.key}:${it.pluginId}:${it.taskName}" },
                        ) { task ->
                            Button(
                                enabled = actionsEnabled,
                                onClick = {
                                    launchJob("${category.name}: ${task.taskName}") {
                                        MutationEngine(server).runPluginTask(task.pluginId, task.taskName)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().padding(start = 24.dp),
                            ) {
                                Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null)
                                Spacer(Modifier.size(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = task.taskName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    val subtitle = task.description?.takeIf { it.isNotBlank() } ?: task.pluginId
                                    Text(
                                        text = subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBatchTaggerDialog) {
        BatchSceneTaggerDialog(
            server = server,
            onDismissRequest = { showBatchTaggerDialog = false },
            onCompleted = {},
            onJobStarted = { _, label -> jobStatusText = "$label: queued on server" },
        )
    }

    if (showDuplicatesDialog) {
        val navigationManager = LocalGlobalContext.current.navigationManager
        DuplicateScenesDialog(
            server = server,
            canDelete = uiConfig.readOnlyModeDisabled,
            onOpenScene = { sceneId ->
                showDuplicatesDialog = false
                navigationManager.navigate(Destination.Item(com.github.damontecres.stashapp.data.DataType.SCENE, sceneId))
            },
            onDismissRequest = { showDuplicatesDialog = false },
        )
    }

    if (isTvDevice) {
        LaunchedEffect(Unit) {
            railFocusRequesters[activeSection]?.tryRequestFocus()
        }
        BackHandler(enabled = paneHasFocus) {
            railFocusRequesters[activeSection]?.tryRequestFocus()
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            modifier = modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 16.dp),
        ) {
            val railShape = RoundedCornerShape(tokens.cardCornerRadius)
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier =
                    Modifier
                        .weight(0.30f)
                        .fillMaxHeight()
                        .clip(railShape)
                        .background(tokens.cardContainer, railShape)
                        .border(1.dp, tokens.subtleBorder, railShape)
                        .padding(14.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                ) {
                    Text(
                        text = titleText,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = scopeSummary,
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = TABULAR_NUMS),
                        color = tokens.accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(tokens.subtleBorder),
                )
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                ) {
                    items(UtilitiesSection.entries, key = { it.name }) { section ->
                        UtilitiesSectionRailItem(
                            section = section,
                            selected = activeSection == section,
                            focusRequester = railFocusRequesters.getValue(section),
                            rightTargetFocus = paneFirstFocus,
                            onFocused = {
                                if (activeSection != section) {
                                    activeSection = section
                                }
                            },
                            onActivate = {
                                activeSection = section
                                paneFirstFocus.tryRequestFocus()
                            },
                        )
                    }
                }
            }

            val paneShape = RoundedCornerShape(tokens.cardCornerRadius)
            Column(
                modifier =
                    Modifier
                        .weight(0.70f)
                        .fillMaxHeight()
                        .clip(paneShape)
                        .background(MaterialTheme.colorScheme.surfaceColorAtElevation(2.dp), paneShape)
                        .border(1.dp, tokens.subtleBorder, paneShape)
                        .onFocusChanged { paneHasFocus = it.hasFocus },
            ) {
                LazyColumn(
                    state = paneListState,
                    contentPadding = PaddingValues(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                ) {
                    detailPaneContent(true)
                }
            }
        }
    } else {
        Column(modifier = modifier.fillMaxSize()) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                items(UtilitiesSection.entries, key = { it.name }) { section ->
                    FilterChipButton(
                        label = stringResource(section.titleRes),
                        selected = activeSection == section,
                        onClick = { activeSection = section },
                    )
                }
            }
            LazyColumn(
                state = paneListState,
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) {
                detailPaneContent(false)
            }
        }
    }

    if (showFolderPicker) {
        FolderPickerDialog(
            server = server,
            initialPath = selectedPaths.lastOrNull() ?: libraryPaths.firstOrNull() ?: "/data",
            onSelectPath = { chosenPath ->
                if (chosenPath !in selectedPaths) {
                    selectedPaths.add(chosenPath)
                }
                showFolderPicker = false
            },
            onDismissRequest = { showFolderPicker = false },
        )
    }

    val navigationManager = LocalGlobalContext.current.navigationManager
    if (showGigTitlesDialog) {
        GigTitlesDialog(
            server = server,
            canEdit = uiConfig.readOnlyModeDisabled,
            onOpenScene = { sceneId ->
                showGigTitlesDialog = false
                navigationManager.navigate(
                    Destination.Item(
                        com.github.damontecres.stashapp.data.DataType.SCENE,
                        sceneId,
                    ),
                )
            },
            onDismissRequest = { showGigTitlesDialog = false },
        )
    }
}

@Composable
private fun UtilitiesSectionRailItem(
    section: UtilitiesSection,
    selected: Boolean,
    focusRequester: FocusRequester,
    rightTargetFocus: FocusRequester,
    onFocused: () -> Unit,
    onActivate: () -> Unit,
) {
    val tokens = LocalAppDesignTokens.current
    val itemShape = RoundedCornerShape(10.dp)
    var isFocused by remember { mutableStateOf(false) }
    val containerColor =
        when {
            isFocused -> MaterialTheme.colorScheme.surfaceColorAtElevation(4.dp)
            selected -> tokens.accentMuted
            else -> Color.Transparent
        }
    val contentColor =
        if (isFocused || selected) {
            MaterialTheme.colorScheme.onSurface
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        }
    val borderStroke =
        when {
            isFocused -> BorderStroke(tokens.focusBorderWidth, tokens.focusBorder)
            selected -> BorderStroke(1.dp, tokens.accent.copy(alpha = 0.45f))
            else -> BorderStroke(1.dp, Color.Transparent)
        }
    Material3AppTheme {
        Surface(
            shape = itemShape,
            color = containerColor,
            contentColor = contentColor,
            border = borderStroke,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
                    .focusProperties { right = rightTargetFocus }
                    .onFocusChanged {
                        isFocused = it.isFocused
                        if (it.isFocused) onFocused()
                    }.selectable(
                        selected = selected,
                        onClick = onActivate,
                        role = Role.Tab,
                    ).onPreviewKeyEvent { event ->
                        if (event.type == KeyEventType.KeyDown && event.key == Key.DirectionRight) {
                            rightTargetFocus.tryRequestFocus()
                            true
                        } else {
                            false
                        }
                    },
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Box(
                    modifier =
                        Modifier
                            .width(3.dp)
                            .height(20.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (selected) tokens.accent else Color.Transparent),
                )
                Text(
                    text = stringResource(section.titleRes),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun FolderPickerDialog(
    server: StashServer,
    initialPath: String,
    onSelectPath: (String) -> Unit,
    onDismissRequest: () -> Unit,
) {
    var currentPath by remember { mutableStateOf<String?>(initialPath) }
    var directory by remember { mutableStateOf<ListDirectoryQuery.Directory?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var errorText by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(currentPath) {
        isLoading = true
        errorText = null
        try {
            directory =
                withContext(Dispatchers.IO) {
                    QueryEngine(server).listDirectory(currentPath)
                }
        } catch (ex: Exception) {
            Log.w(TAG, "Failed listing directory $currentPath", ex)
            errorText = ex.localizedMessage ?: "Failed to list directory"
        } finally {
            isLoading = false
        }
    }

    Material3AppTheme {
        val tokens = LocalAppDesignTokens.current
        val dialogShape = RoundedCornerShape(tokens.dialogCornerRadius)
        Dialog(
            onDismissRequest = onDismissRequest,
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Box(
                modifier =
                    Modifier
                        .fillMaxSize(0.85f)
                        .graphicsLayer {
                            clip = true
                            shape = dialogShape
                        }.background(tokens.elevatedSurface)
                        .border(1.dp, tokens.subtleBorder, dialogShape)
                        .padding(20.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = directory?.path ?: currentPath ?: "/",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        val activePath = directory?.path ?: currentPath
                        if (!activePath.isNullOrBlank()) {
                            Button(onClick = { onSelectPath(activePath) }) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                )
                                Spacer(Modifier.size(6.dp))
                                Text(text = stringResource(R.string.select_this_folder))
                            }
                        }
                        val parent = directory?.parent
                        if (!parent.isNullOrBlank()) {
                            Button(onClick = { currentPath = parent }) {
                                Text(text = stringResource(R.string.parent_folder))
                            }
                        } else if (errorText != null && currentPath != null) {
                            Button(onClick = { currentPath = null }) {
                                Text(text = "/")
                            }
                        }
                    }

                    if (isLoading) {
                        Box(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgress()
                        }
                    } else if (errorText != null) {
                        Text(
                            text = errorText!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    } else {
                        val subDirs = directory?.directories.orEmpty().sorted()
                        LazyColumn(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            items(subDirs) { subPath ->
                                val folderName = File(subPath).name.ifBlank { subPath }
                                Button(
                                    onClick = { currentPath = subPath },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = "$folderName ($subPath)",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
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

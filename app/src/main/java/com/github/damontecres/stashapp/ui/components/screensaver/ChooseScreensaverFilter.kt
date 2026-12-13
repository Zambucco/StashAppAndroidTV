package com.github.damontecres.stashapp.ui.components.screensaver

import android.content.Context
import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.apollographql.apollo.api.Optional
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.StashApplication
import com.github.damontecres.stashapp.api.fragment.GalleryData
import com.github.damontecres.stashapp.api.fragment.PerformerData
import com.github.damontecres.stashapp.api.fragment.SavedFilter
import com.github.damontecres.stashapp.api.fragment.StudioData
import com.github.damontecres.stashapp.api.type.CriterionModifier
import com.github.damontecres.stashapp.api.type.HierarchicalMultiCriterionInput
import com.github.damontecres.stashapp.api.type.ImageFilterType
import com.github.damontecres.stashapp.api.type.MultiCriterionInput
import com.github.damontecres.stashapp.api.type.SortDirectionEnum
import com.github.damontecres.stashapp.data.DataType
import com.github.damontecres.stashapp.data.SortAndDirection
import com.github.damontecres.stashapp.data.SortOption
import com.github.damontecres.stashapp.data.StashFindFilter
import com.github.damontecres.stashapp.suppliers.FilterArgs
import com.github.damontecres.stashapp.suppliers.toFilterArgs
import com.github.damontecres.stashapp.ui.ComposeUiConfig
import com.github.damontecres.stashapp.ui.compat.Button
import com.github.damontecres.stashapp.ui.compat.ListItem
import com.github.damontecres.stashapp.ui.compat.PrimaryActionButton
import com.github.damontecres.stashapp.ui.compat.isTvDevice
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import com.github.damontecres.stashapp.ui.components.BasicDialog
import com.github.damontecres.stashapp.ui.components.DialogItem
import com.github.damontecres.stashapp.ui.components.DialogPopup
import com.github.damontecres.stashapp.ui.components.filter.CreateFilterContent
import com.github.damontecres.stashapp.ui.pages.SearchForDialog
import com.github.damontecres.stashapp.ui.theme.LocalAppDesignTokens
import com.github.damontecres.stashapp.ui.tryRequestFocus
import com.github.damontecres.stashapp.util.FilterParser
import com.github.damontecres.stashapp.util.QueryEngine
import com.github.damontecres.stashapp.util.StashParcelable
import com.github.damontecres.stashapp.util.StashServer
import com.github.damontecres.stashapp.util.launchDefault
import com.github.damontecres.stashapp.util.launchIO
import com.github.damontecres.stashapp.util.name
import com.github.damontecres.stashapp.util.showToastOnMain
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToByteArray
import java.io.File

private const val TAG = "ChooseScreensaver"

object ScreensaverFilterPresets {
    const val LABEL_RANDOM_IMAGES = "Random images"

    private fun randomFindFilter(): StashFindFilter =
        StashFindFilter(
            sortAndDirection = SortAndDirection(SortOption.Random, SortDirectionEnum.ASC),
        )

    fun randomImages(): FilterArgs =
        FilterArgs(
            dataType = DataType.IMAGE,
            name = LABEL_RANDOM_IMAGES,
            findFilter = randomFindFilter(),
        )

    fun forGallery(
        id: String,
        title: String?,
    ): FilterArgs {
        val label = title?.trim()?.takeIf { it.isNotEmpty() } ?: "#$id"
        return FilterArgs(
            dataType = DataType.IMAGE,
            name = "Set: $label",
            findFilter = randomFindFilter(),
            objectFilter =
                ImageFilterType(
                    galleries =
                        Optional.present(
                            MultiCriterionInput(
                                value = Optional.present(listOf(id)),
                                modifier = CriterionModifier.INCLUDES_ALL,
                            ),
                        ),
                ),
        )
    }

    fun forPerformer(
        id: String,
        name: String,
    ): FilterArgs {
        val label = name.trim().ifEmpty { "#$id" }
        return FilterArgs(
            dataType = DataType.IMAGE,
            name = "Performer: $label",
            findFilter = randomFindFilter(),
            objectFilter =
                ImageFilterType(
                    performers =
                        Optional.present(
                            MultiCriterionInput(
                                value = Optional.present(listOf(id)),
                                modifier = CriterionModifier.INCLUDES_ALL,
                            ),
                        ),
                ),
        )
    }

    fun forStudio(
        id: String,
        name: String,
        includeSubStudios: Boolean = true,
    ): FilterArgs {
        val label = name.trim().ifEmpty { "#$id" }
        return FilterArgs(
            dataType = DataType.IMAGE,
            name = "Studio: $label",
            findFilter = randomFindFilter(),
            objectFilter =
                ImageFilterType(
                    studios =
                        Optional.present(
                            HierarchicalMultiCriterionInput(
                                value = Optional.present(listOf(id)),
                                modifier = CriterionModifier.INCLUDES,
                                depth = Optional.present(if (includeSubStudios) -1 else 0),
                            ),
                        ),
                ),
        )
    }

    fun isRandomAllImages(filter: ScreensaverFilter?): Boolean {
        if (filter == null) return true
        return filter.savedFilterId.isNullOrBlank() &&
            filter.filter.objectFilter == null &&
            filter.filter.findFilter?.q.isNullOrBlank() &&
            filter.filter.sortAndDirection.isRandom
    }

    fun resolveDisplayLabel(
        filter: ScreensaverFilter?,
        savedFilterName: String? = null,
    ): String {
        if (!savedFilterName.isNullOrBlank()) {
            return "Saved: $savedFilterName"
        }
        if (filter == null || isRandomAllImages(filter)) {
            return LABEL_RANDOM_IMAGES
        }
        val filterName = filter.filter.name
        if (!filterName.isNullOrBlank()) {
            return if (!filter.savedFilterId.isNullOrBlank() && !filterName.startsWith("Saved:")) {
                "Saved: $filterName"
            } else {
                filterName
            }
        }
        return "Custom filter"
    }
}

@OptIn(ExperimentalSerializationApi::class)
suspend fun resolveActiveScreensaverFilter(
    context: Context,
    server: StashServer,
): FilterArgs {
    val file = getScreensaverFile(context, server)
    val screensaverFilter =
        try {
            if (file.exists()) {
                Log.d(TAG, "Reading ScreensaverFilter")
                ScreensaverFilter.read(file)
            } else {
                ScreensaverFilter.makeDefault()
            }
        } catch (ex: Exception) {
            Log.e(TAG, "Error loading screensaver filter", ex)
            ScreensaverFilter.makeDefault()
        }
    val resolved =
        if (!screensaverFilter.savedFilterId.isNullOrBlank()) {
            Log.v(TAG, "Fetching saved filter ${screensaverFilter.savedFilterId}")
            runCatching {
                QueryEngine(server)
                    .getSavedFilter(screensaverFilter.savedFilterId)
                    ?.toFilterArgs(FilterParser(server.version))
            }.getOrNull()
        } else {
            screensaverFilter.filter
        } ?: screensaverFilter.filter
    return resolved.withResolvedRandom()
}

suspend fun loadScreensaverSummary(
    context: Context,
    server: StashServer,
): String {
    val file = getScreensaverFile(context, server)
    if (!file.exists()) {
        return ScreensaverFilterPresets.LABEL_RANDOM_IMAGES
    }
    return try {
        val loaded = ScreensaverFilter.read(file)
        val savedName =
            if (!loaded.savedFilterId.isNullOrBlank() && loaded.filter.name.isNullOrBlank()) {
                runCatching {
                    QueryEngine(server).getSavedFilter(loaded.savedFilterId)?.name
                }.getOrNull()
            } else {
                null
            }
        ScreensaverFilterPresets.resolveDisplayLabel(loaded, savedName)
    } catch (ex: Exception) {
        Log.w(TAG, "Error loading screensaver summary", ex)
        ScreensaverFilterPresets.LABEL_RANDOM_IMAGES
    }
}

@OptIn(ExperimentalSerializationApi::class)
class ChooseScreensaverFilterViewModel : ViewModel() {
    private val context = StashApplication.getApplication()
    private val server = StashServer.requireCurrentServer()

    val state = MutableStateFlow(ChooseScreensaverFilterState())

    init {
        viewModelScope.launchIO {
            val file = getScreensaverFile(context, server)
            if (file.exists()) {
                try {
                    val loaded = ScreensaverFilter.read(file)
                    state.update {
                        it.copy(
                            filter = loaded.filter,
                            savedFilterId = loaded.savedFilterId,
                            filterConfigured = !ScreensaverFilterPresets.isRandomAllImages(loaded),
                        )
                    }
                } catch (ex: Exception) {
                    Log.e(TAG, "Error reading filter", ex)
                    showToastOnMain(context, "Error reading filter: ${ex.localizedMessage}", Toast.LENGTH_LONG)
                }
            }
            val savedFilters = QueryEngine(server).getSavedFilters(DataType.IMAGE)
            state.update { current ->
                val savedFilter = current.savedFilterId?.let { id -> savedFilters.firstOrNull { it.id == id } }
                current.copy(
                    savedFilters = savedFilters,
                    savedFilter = savedFilter,
                )
            }
        }
    }

    @OptIn(ExperimentalSerializationApi::class)
    fun saveFilter(
        filter: FilterArgs,
        filterId: String? = null,
        onSaved: ((String) -> Unit)? = null,
    ) {
        viewModelScope.launchIO {
            try {
                val toSave = ScreensaverFilter(filterId, filter)
                val file = getScreensaverFile(context, server)
                file.parentFile!!.mkdirs()
                toSave.write(file)
                val savedFilter = filterId?.let { id -> state.value.savedFilters.firstOrNull { it.id == id } }
                val configured = !ScreensaverFilterPresets.isRandomAllImages(toSave)
                val displayLabel = ScreensaverFilterPresets.resolveDisplayLabel(toSave, savedFilter?.name)
                state.update {
                    it.copy(
                        filter = filter,
                        filterConfigured = configured,
                        savedFilterId = filterId,
                        savedFilter = savedFilter,
                    )
                }
                showToastOnMain(context, "Screensaver: $displayLabel", Toast.LENGTH_SHORT)
                onSaved?.invoke(displayLabel)
            } catch (ex: Exception) {
                Log.e(TAG, "Error saving filter", ex)
                showToastOnMain(context, "Error saving filter: ${ex.localizedMessage}", Toast.LENGTH_LONG)
            }
        }
    }

    fun saveFilter(
        savedFilter: SavedFilter,
        onSaved: ((String) -> Unit)? = null,
    ) {
        viewModelScope.launchDefault {
            val filterArgs = savedFilter.toFilterArgs(FilterParser(server.version))
            saveFilter(filterArgs, savedFilter.id, onSaved)
        }
    }

    fun deleteFilter(onSaved: ((String) -> Unit)? = null) {
        viewModelScope.launchIO {
            val file = getScreensaverFile(context, server)
            file.delete()
            state.update {
                it.copy(
                    filter = ScreensaverFilter.makeDefault().filter,
                    filterConfigured = false,
                    savedFilterId = null,
                    savedFilter = null,
                )
            }
            showToastOnMain(
                context,
                "Screensaver set to ${ScreensaverFilterPresets.LABEL_RANDOM_IMAGES}",
                Toast.LENGTH_SHORT,
            )
            onSaved?.invoke(ScreensaverFilterPresets.LABEL_RANDOM_IMAGES)
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory =
            viewModelFactory {
                initializer { ChooseScreensaverFilterViewModel() }
            }
    }
}

fun getScreensaverFile(
    context: Context,
    server: StashServer,
): File {
    val filename = server.serverPreferences.serverKey
    val parentDir = File(context.filesDir, "screensaver")
    return File(parentDir, filename)
}

data class ChooseScreensaverFilterState(
    val savedFilters: List<SavedFilter> = emptyList(),
    val filter: FilterArgs = ScreensaverFilter.makeDefault().filter,
    val filterConfigured: Boolean = false,
    val savedFilterId: String? = null,
    val savedFilter: SavedFilter? = null,
) {
    val activeLabel: String
        get() =
            ScreensaverFilterPresets.resolveDisplayLabel(
                filter = if (filterConfigured) ScreensaverFilter(savedFilterId, filter) else null,
                savedFilterName = savedFilter?.name,
            )
}

@Serializable
data class ScreensaverFilter(
    val savedFilterId: String?,
    val filter: FilterArgs,
) {
    companion object {
        fun makeDefault() = ScreensaverFilter(null, ScreensaverFilterPresets.randomImages())

        @OptIn(ExperimentalSerializationApi::class)
        suspend fun read(file: File): ScreensaverFilter {
            val bytes =
                file.inputStream().use {
                    it.readBytes()
                }
            return StashParcelable.decodeFromByteArray(serializer(), bytes)
        }
    }

    @OptIn(ExperimentalSerializationApi::class)
    suspend fun write(file: File) {
        val bytes = StashParcelable.encodeToByteArray(this)
        file.outputStream().use { it.write(bytes) }
    }
}

@Composable
fun ChooseScreensaverFilterDialog(
    uiConfig: ComposeUiConfig,
    onDismissRequest: () -> Unit,
    onFilterChanged: (String) -> Unit = {},
    onStartScreensaver: (() -> Unit)? = null,
) {
    val isTv = isTvDevice
    BasicDialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        elevation = 8.dp,
    ) {
        ChooseScreensaverFilter(
            uiConfig = uiConfig,
            onDismissRequest = onDismissRequest,
            onFilterChanged = onFilterChanged,
            onStartScreensaver = onStartScreensaver,
            modifier =
                Modifier
                    .fillMaxWidth(if (isTv) 0.72f else 0.92f)
                    .fillMaxHeight(if (isTv) 0.88f else 0.85f)
                    .padding(20.dp),
        )
    }
}

@Composable
fun ChooseScreensaverFilter(
    uiConfig: ComposeUiConfig,
    onDismissRequest: () -> Unit = {},
    onFilterChanged: (String) -> Unit = {},
    onStartScreensaver: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    viewModel: ChooseScreensaverFilterViewModel = viewModel(factory = ChooseScreensaverFilterViewModel.Factory),
) {
    val state by viewModel.state.collectAsState()
    val tokens = LocalAppDesignTokens.current
    val initialFocusRequester = remember { FocusRequester() }

    var showSavedFilterDialog by remember { mutableStateOf(false) }
    var showCreateFilterDialog by remember { mutableStateOf(false) }
    var activePicker by remember { mutableStateOf<DataType?>(null) }

    LaunchedEffect(Unit) {
        initialFocusRequester.tryRequestFocus()
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier,
    ) {
        Text(
            text = stringResource(R.string.screensaver_source_title),
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.headlineSmall,
        )
        Box(
            modifier =
                Modifier
                    .background(
                        color = tokens.accent.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(8.dp),
                    ).padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            Text(
                text = "Active: ${state.activeLabel}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
                color = tokens.accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(vertical = 4.dp),
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxWidth(),
        ) {
            item(key = "random_images") {
                ListItem(
                    selected = !state.filterConfigured,
                    headlineContent = {
                        Text(stringResource(R.string.screensaver_random_images))
                    },
                    supportingContent = {
                        Text(stringResource(R.string.screensaver_random_images_desc))
                    },
                    onClick = {
                        viewModel.deleteFilter(onSaved = onFilterChanged)
                    },
                    modifier = Modifier.focusRequester(initialFocusRequester),
                )
            }
            item(key = "choose_set") {
                ListItem(
                    selected = state.filter.objectFilter.let { (it as? ImageFilterType)?.galleries?.getOrNull() != null },
                    headlineContent = {
                        Text(stringResource(R.string.screensaver_choose_set))
                    },
                    supportingContent = {
                        Text(stringResource(R.string.screensaver_choose_set_desc))
                    },
                    onClick = {
                        activePicker = DataType.GALLERY
                    },
                )
            }
            item(key = "choose_performer") {
                ListItem(
                    selected = state.filter.objectFilter.let { (it as? ImageFilterType)?.performers?.getOrNull() != null },
                    headlineContent = {
                        Text(stringResource(R.string.screensaver_choose_performer))
                    },
                    supportingContent = {
                        Text(stringResource(R.string.screensaver_choose_performer_desc))
                    },
                    onClick = {
                        activePicker = DataType.PERFORMER
                    },
                )
            }
            item(key = "choose_studio") {
                ListItem(
                    selected = state.filter.objectFilter.let { (it as? ImageFilterType)?.studios?.getOrNull() != null },
                    headlineContent = {
                        Text(stringResource(R.string.screensaver_choose_studio))
                    },
                    supportingContent = {
                        Text(stringResource(R.string.screensaver_choose_studio_desc))
                    },
                    onClick = {
                        activePicker = DataType.STUDIO
                    },
                )
            }
            item(key = "saved_filter") {
                ListItem(
                    selected = state.savedFilterId != null,
                    enabled = state.savedFilters.isNotEmpty(),
                    headlineContent = {
                        Text(stringResource(R.string.screensaver_saved_filter))
                    },
                    supportingContent = {
                        val supportText =
                            if (state.savedFilters.isEmpty()) {
                                "No saved image filters in Stash"
                            } else {
                                "${state.savedFilters.size} saved filters available"
                            }
                        Text(supportText)
                    },
                    onClick = {
                        showSavedFilterDialog = true
                    },
                )
            }
            item(key = "advanced_filter") {
                ListItem(
                    selected = false,
                    headlineContent = {
                        Text(stringResource(R.string.screensaver_advanced_filter))
                    },
                    supportingContent = {
                        Text(stringResource(R.string.screensaver_advanced_filter_desc))
                    },
                    onClick = {
                        showCreateFilterDialog = true
                    },
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (onStartScreensaver != null) {
                PrimaryActionButton(
                    onClick = onStartScreensaver,
                    contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                    )
                    Spacer(Modifier.size(8.dp))
                    Text(text = stringResource(R.string.screensaver_start))
                }
            }
            Button(
                onClick = { viewModel.deleteFilter(onSaved = onFilterChanged) },
                enabled = state.filterConfigured,
            ) {
                Text(text = stringResource(R.string.screensaver_reset_random))
            }
            Button(onClick = onDismissRequest) {
                Text(text = stringResource(R.string.close))
            }
        }
    }

    activePicker?.let { pickerType ->
        val pickerTitle =
            when (pickerType) {
                DataType.GALLERY -> "Choose a set"
                DataType.PERFORMER -> "Choose a performer"
                DataType.STUDIO -> stringResource(R.string.screensaver_choose_studio)
                else -> "Choose item"
            }
        SearchForDialog(
            show = true,
            dataType = pickerType,
            dialogTitle = pickerTitle,
            allowCreate = false,
            suggestionSort = SortOption.ImagesCount,
            excludePathGalleries = false,
            onItemClick = { item ->
                val chosenFilter =
                    when (item) {
                        is GalleryData -> ScreensaverFilterPresets.forGallery(item.id, item.name)
                        is PerformerData -> ScreensaverFilterPresets.forPerformer(item.id, item.name)
                        is StudioData -> ScreensaverFilterPresets.forStudio(item.id, item.name)
                        else -> null
                    }
                if (chosenFilter != null) {
                    viewModel.saveFilter(chosenFilter, onSaved = onFilterChanged)
                }
                activePicker = null
            },
            onDismissRequest = { activePicker = null },
            uiConfig = uiConfig,
        )
    }

    DialogPopup(
        showDialog = showSavedFilterDialog,
        title = "Choose saved filter",
        dialogItems =
            remember(state.savedFilters) {
                state.savedFilters.map { saved ->
                    DialogItem(saved.name) {
                        viewModel.saveFilter(saved, onSaved = onFilterChanged)
                    }
                }
            },
        onDismissRequest = { showSavedFilterDialog = false },
        waitToLoad = false,
    )

    if (showCreateFilterDialog) {
        Dialog(
            onDismissRequest = { showCreateFilterDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            val elevatedContainerColor = MaterialTheme.colorScheme.background
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .drawBehind { drawRect(color = elevatedContainerColor) }
                        .padding(PaddingValues(24.dp)),
            ) {
                CreateScreensaverFilter(
                    uiConfig = uiConfig,
                    onSubmit = { customFilter ->
                        showCreateFilterDialog = false
                        viewModel.saveFilter(customFilter, onSaved = onFilterChanged)
                    },
                    initialFilter = state.filter,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@Composable
fun CreateScreensaverFilter(
    uiConfig: ComposeUiConfig,
    onSubmit: (FilterArgs) -> Unit,
    initialFilter: FilterArgs,
    modifier: Modifier = Modifier,
) {
    CreateFilterContent(
        uiConfig = uiConfig,
        dataType = DataType.IMAGE,
        initialFilter = initialFilter,
        saveEnabled = false,
        onSubmit = { _, filter -> onSubmit.invoke(filter) },
        modifier = modifier,
    )
}

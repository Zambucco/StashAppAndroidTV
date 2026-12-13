package com.github.damontecres.stashapp.ui.pages

import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.apollographql.apollo.api.Optional
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.api.fragment.GalleryData
import com.github.damontecres.stashapp.api.fragment.PerformerData
import com.github.damontecres.stashapp.api.fragment.TagData
import com.github.damontecres.stashapp.api.type.CriterionModifier
import com.github.damontecres.stashapp.api.type.GalleryFilterType
import com.github.damontecres.stashapp.api.type.ImageFilterType
import com.github.damontecres.stashapp.api.type.MultiCriterionInput
import com.github.damontecres.stashapp.api.type.SceneFilterType
import com.github.damontecres.stashapp.data.DataType
import com.github.damontecres.stashapp.navigation.Destination
import com.github.damontecres.stashapp.proto.TabType
import com.github.damontecres.stashapp.suppliers.DataSupplierOverride
import com.github.damontecres.stashapp.suppliers.FilterArgs
import com.github.damontecres.stashapp.ui.ComposeUiConfig
import com.github.damontecres.stashapp.ui.LocalGlobalContext
import com.github.damontecres.stashapp.ui.compat.FilterChipButton
import com.github.damontecres.stashapp.ui.dataTypePluralName
import com.github.damontecres.stashapp.ui.components.BasicItemInfo
import com.github.damontecres.stashapp.ui.components.DeleteDialog
import com.github.damontecres.stashapp.ui.components.DialogItem
import com.github.damontecres.stashapp.ui.components.DialogPopup
import com.github.damontecres.stashapp.ui.components.EditItem
import com.github.damontecres.stashapp.ui.components.ItemDetails
import com.github.damontecres.stashapp.ui.components.ItemOnClicker
import com.github.damontecres.stashapp.ui.components.LongClicker
import com.github.damontecres.stashapp.ui.components.StashGridTab
import com.github.damontecres.stashapp.ui.components.TabPage
import com.github.damontecres.stashapp.ui.components.TabProvider
import com.github.damontecres.stashapp.ui.components.TableRow
import com.github.damontecres.stashapp.ui.components.createTabFunc
import com.github.damontecres.stashapp.ui.components.scene.AddRemove
import com.github.damontecres.stashapp.ui.components.tabFindFilter
import com.github.damontecres.stashapp.ui.filterArgsSaver
import com.github.damontecres.stashapp.ui.showAddPerf
import com.github.damontecres.stashapp.ui.showAddTag
import com.github.damontecres.stashapp.ui.showSetStudio
import com.github.damontecres.stashapp.ui.titleCount
import com.github.damontecres.stashapp.ui.tryRequestFocus
import com.github.damontecres.stashapp.util.GalleryChapter
import com.github.damontecres.stashapp.util.LoggingCoroutineExceptionHandler
import com.github.damontecres.stashapp.util.MutationEngine
import com.github.damontecres.stashapp.util.PageFilterKey
import com.github.damontecres.stashapp.util.QueryEngine
import com.github.damontecres.stashapp.util.StashCoroutineExceptionHandler
import com.github.damontecres.stashapp.util.StashServer
import com.github.damontecres.stashapp.util.chapterToPagerIndex
import com.github.damontecres.stashapp.util.formatChapterLabel
import com.github.damontecres.stashapp.util.formatPerformerNames
import com.github.damontecres.stashapp.util.galleryChapterSlideshowFilter
import com.github.damontecres.stashapp.util.getUiTabs
import com.github.damontecres.stashapp.util.name
import com.github.damontecres.stashapp.util.showSetRatingToast
import kotlinx.coroutines.launch

private const val TAG = "GalleryPage"

@Composable
fun GalleryPage(
    server: StashServer,
    id: String,
    itemOnClick: ItemOnClicker<Any>,
    longClicker: LongClicker<Any>,
    uiConfig: ComposeUiConfig,
    modifier: Modifier = Modifier,
    onUpdateTitle: ((AnnotatedString) -> Unit)? = null,
) {
    val context = LocalContext.current
    var gallery by remember { mutableStateOf<GalleryData?>(null) }
    var studio by remember { mutableStateOf<GalleryData.Studio?>(null) }
    var tags by remember { mutableStateOf<List<TagData>>(listOf()) }
    var performers by remember { mutableStateOf<List<PerformerData>>(listOf()) }
    // Remember separately so we don't have refresh the whole page
    var rating100 by remember { mutableIntStateOf(0) }
    var chapters by remember { mutableStateOf<List<GalleryChapter>>(listOf()) }
    LaunchedEffect(id) {
        try {
            val queryEngine = QueryEngine(server)
            gallery = queryEngine.getGallery(id)
            gallery?.let {
                rating100 = it.rating100 ?: 0
                studio = it.studio
                tags = queryEngine.getTags(it.tags.map { it.slimTagData.id })
                performers =
                    if (it.performers.isNotEmpty()) {
                        queryEngine.findPerformers(
                            performerIds = it.performers.map { p -> p.slimPerformerData.id },
                        )
                    } else {
                        emptyList()
                    }
            }
        } catch (ex: QueryEngine.QueryException) {
            Log.e(TAG, "No gallery found with ID $id", ex)
            Toast.makeText(context, "No gallery found with ID $id", Toast.LENGTH_LONG).show()
        }
    }
    LaunchedEffect(id) {
        // Lazy, separate query so GalleryData (used in grids) stays small. Runs in parallel with the
        // gallery query so the row exists early enough for focus restoration after Back.
        chapters =
            try {
                QueryEngine(server).getGalleryChapters(id)
            } catch (ex: QueryEngine.QueryException) {
                Log.w(TAG, "Error fetching chapters for gallery $id", ex)
                listOf()
            }
    }

    val scope = rememberCoroutineScope()
    val navigationManager = LocalGlobalContext.current.navigationManager
    var performersRefreshKey by remember { mutableIntStateOf(0) }
    var performerTabDialog by remember { mutableStateOf<DialogParams?>(null) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    val createTab =
        createTabFunc(
            server,
            itemOnClick,
            longClicker,
            uiConfig,
        )

    gallery?.let { gallery ->
        val handleEdit: (EditItem) -> Unit = { edit ->
            val mutationEngine = MutationEngine(server)
            val queryEngine = QueryEngine(server)
            scope.launch(StashCoroutineExceptionHandler()) {
                if (edit.dataType == DataType.TAG) {
                    val ids = tags.map { it.id }.toMutableList()
                    edit.action.exec(edit.id, ids)
                    val newGallery =
                        mutationEngine.updateGallery(
                            galleryId = gallery.id,
                            tagIds = ids,
                        )
                    val newTagIds =
                        newGallery?.let { it.tags.map { it.slimTagData.id } }
                    if (newTagIds != null) {
                        tags = queryEngine.getTags(newTagIds)
                        if (edit.action == AddRemove.ADD) {
                            tags
                                .firstOrNull { it.id == edit.id }
                                ?.let { showAddTag(it) }
                        }
                    }
                } else if (edit.dataType == DataType.PERFORMER) {
                    val removedName = performers.firstOrNull { it.id == edit.id }?.name
                    val ids = performers.map { it.id }.toMutableList()
                    edit.action.exec(edit.id, ids)
                    val newGallery =
                        mutationEngine.updateGallery(
                            galleryId = gallery.id,
                            performerIds = ids,
                        )
                    if (newGallery != null) {
                        val updatedPerfIds =
                            newGallery.performers.map { it.slimPerformerData.id }
                        performers =
                            if (updatedPerfIds.isNotEmpty()) {
                                queryEngine.findPerformers(performerIds = updatedPerfIds)
                            } else {
                                emptyList()
                            }
                        performersRefreshKey++
                        if (edit.action == AddRemove.ADD) {
                            val perf = queryEngine.getPerformer(edit.id)
                            if (perf != null) {
                                showAddPerf(perf)
                            }
                        } else if (removedName != null) {
                            Toast
                                .makeText(
                                    context,
                                    context.getString(R.string.removed_performer, removedName),
                                    Toast.LENGTH_SHORT,
                                ).show()
                        }
                    }
                } else if (edit.dataType == DataType.STUDIO) {
                    val newGallery =
                        mutationEngine.updateGallery(
                            galleryId = gallery.id,
                            studioId = edit.id,
                        )
                    if (newGallery != null) {
                        studio = newGallery.studio
                        if (edit.action == AddRemove.ADD && newGallery.studio != null) {
                            showSetStudio(newGallery.studio.name)
                        }
                    }
                }
            }
        }
        val galleries =
            Optional.present(
                MultiCriterionInput(
                    value = Optional.present(listOf(gallery.id)),
                    modifier = CriterionModifier.INCLUDES_ALL,
                ),
            )
        val uiTabs =
            getUiTabs(uiConfig.preferences.interfacePreferences.tabPreferences, DataType.GALLERY)
        val performersTabTitle = dataTypePluralName(DataType.PERFORMER)
        val tabs =
            listOf(
                TabProvider(stringResource(R.string.stashapp_details), TabType.DETAILS) {
                    GalleryDetails(
                        modifier = Modifier.fillMaxSize(),
                        uiConfig = uiConfig,
                        gallery = gallery,
                        studio = studio,
                        tags = tags,
                        performers = performers,
                        rating100 = rating100,
                        rating100Click = { newRating100 ->
                            val mutationEngine = MutationEngine(server)
                            scope.launch(LoggingCoroutineExceptionHandler(server, scope)) {
                                val newGallery =
                                    mutationEngine.updateGallery(
                                        galleryId = gallery.id,
                                        rating100 = newRating100,
                                    )
                                if (newGallery != null) {
                                    rating100 = newGallery.rating100 ?: 0
                                    showSetRatingToast(
                                        context,
                                        newGallery.rating100 ?: 0,
                                        server.serverPreferences.ratingsAsStars,
                                    )
                                }
                            }
                        },
                        itemOnClick = itemOnClick,
                        longClicker = longClicker,
                        onEdit = handleEdit,
                        onDelete = { showDeleteDialog = true },
                        chapters = chapters,
                        onChapterClick = { chapter ->
                            navigationManager.navigate(
                                Destination.Slideshow(
                                    filterArgs = galleryChapterSlideshowFilter(gallery.id),
                                    position = chapterToPagerIndex(chapter.imageIndex, gallery.image_count),
                                    automatic = false,
                                ),
                            )
                        },
                    )
                },
                createTab(
                    FilterArgs(
                        dataType = DataType.IMAGE,
                        findFilter = tabFindFilter(server, PageFilterKey.GALLERY_IMAGES),
                        objectFilter = ImageFilterType(galleries = galleries),
                    ),
                ),
                createTab(
                    FilterArgs(
                        dataType = DataType.SCENE,
                        objectFilter = SceneFilterType(galleries = galleries),
                    ),
                ),
                TabProvider(performersTabTitle, TabType.PERFORMERS) { positionCallback ->
                    key(performersRefreshKey) {
                        var filter by rememberSaveable(performersTabTitle, saver = filterArgsSaver) {
                            mutableStateOf(
                                FilterArgs(
                                    dataType = DataType.PERFORMER,
                                    override = DataSupplierOverride.GalleryPerformer(gallery.id),
                                ),
                            )
                        }
                        StashGridTab(
                            name = performersTabTitle,
                            server = server,
                            initialFilter = filter,
                            itemOnClick = itemOnClick,
                            longClicker = { item, filterAndPosition ->
                                val perf = item as PerformerData
                                performerTabDialog =
                                    DialogParams(
                                        fromLongClick = true,
                                        title = perf.name,
                                        items =
                                            buildList {
                                                add(
                                                    DialogItem(
                                                        context.getString(R.string.go_to),
                                                        Icons.Default.Info,
                                                    ) {
                                                        itemOnClick.onClick(perf, filterAndPosition)
                                                    },
                                                )
                                                if (uiConfig.readOnlyModeDisabled) {
                                                    add(
                                                        DialogItem(
                                                            onClick = {
                                                                handleEdit(
                                                                    EditItem(
                                                                        perf.id,
                                                                        DataType.PERFORMER,
                                                                        AddRemove.REMOVE,
                                                                    ),
                                                                )
                                                            },
                                                            headlineContent = {
                                                                Text(stringResource(R.string.stashapp_actions_remove))
                                                            },
                                                            leadingContent = {
                                                                Icon(
                                                                    imageVector = Icons.Default.Delete,
                                                                    contentDescription = stringResource(R.string.stashapp_actions_remove),
                                                                    tint = Color.Red,
                                                                )
                                                            },
                                                        ),
                                                    )
                                                }
                                            },
                                    )
                            },
                            composeUiConfig = uiConfig,
                            onFilterChange = { filter = it },
                            positionCallback = positionCallback,
                            viewModel = viewModel(key = "gallery_${gallery.id}_performers_$performersRefreshKey"),
                        )
                    }
                },
            ).filter { it.type in uiTabs }
        val title = AnnotatedString(gallery.name ?: "")
        LaunchedEffect(title) { onUpdateTitle?.invoke(title) }
        TabPage(
            title,
            uiConfig.preferences.interfacePreferences.rememberSelectedTab,
            tabs,
            DataType.GALLERY,
            modifier,
            onUpdateTitle == null,
        )
        performerTabDialog?.let { params ->
            DialogPopup(
                showDialog = true,
                title = params.title,
                dialogItems = params.items,
                onDismissRequest = { performerTabDialog = null },
                waitToLoad = params.fromLongClick,
            )
        }
        if (showDeleteDialog) {
            DeleteDialog(
                onDismissRequest = { showDeleteDialog = false },
                dataType = DataType.GALLERY,
                name = gallery.name ?: "",
                files = gallery.files.map { it.path }.ifEmpty { listOfNotNull(gallery.folder?.path) },
                showFileOptions = true,
                onDeleteConfirm = { deleteFiles, deleteGenerated ->
                    showDeleteDialog = false
                    val mutationEngine = MutationEngine(server)
                    scope.launch(
                        LoggingCoroutineExceptionHandler(
                            server,
                            scope,
                            toastMessage = context.getString(R.string.error_deleting_gallery),
                        ),
                    ) {
                        val deleted = mutationEngine.deleteGallery(gallery.id, deleteFiles, deleteGenerated)
                        if (deleted) {
                            Toast
                                .makeText(
                                    context,
                                    context.getString(R.string.stashapp_actions_delete) + ": ${gallery.name ?: gallery.id}",
                                    Toast.LENGTH_SHORT,
                                ).show()
                            navigationManager.goBack()
                        } else {
                            Toast
                                .makeText(
                                    context,
                                    context.getString(R.string.error_deleting_gallery),
                                    Toast.LENGTH_SHORT,
                                ).show()
                        }
                    }
                },
            )
        }
    }
}

@Composable
fun GalleryDetails(
    gallery: GalleryData,
    tags: List<TagData>,
    studio: GalleryData.Studio?,
    uiConfig: ComposeUiConfig,
    rating100: Int,
    rating100Click: (rating100: Int) -> Unit,
    itemOnClick: ItemOnClicker<Any>,
    longClicker: LongClicker<Any>,
    onEdit: (EditItem) -> Unit,
    modifier: Modifier = Modifier,
    performers: List<PerformerData> = emptyList(),
    onDelete: (() -> Unit)? = null,
    chapters: List<GalleryChapter> = emptyList(),
    onChapterClick: (GalleryChapter) -> Unit = {},
) {
    val navigationManager = LocalGlobalContext.current.navigationManager
    val context = LocalContext.current
    val performerSummary =
        formatPerformerNames(performers.map { it.name }, maxShown = 4).ifBlank { null }
    val rows =
        buildList {
            add(
                TableRow.from(R.string.stashapp_studio, studio?.name) {
                    navigationManager.navigate(
                        Destination.Item(
                            DataType.STUDIO,
                            studio!!.id,
                        ),
                    )
                },
            )
            add(
                TableRow.from(
                    R.string.stashapp_performers,
                    performerSummary,
                    onClick =
                        if (performers.size == 1) {
                            {
                                navigationManager.navigate(
                                    Destination.Item(
                                        DataType.PERFORMER,
                                        performers.first().id,
                                    ),
                                )
                            }
                        } else {
                            null
                        },
                ),
            )
            add(TableRow.from(R.string.stashapp_date, gallery.date))
            add(TableRow.from(R.string.stashapp_scene_code, gallery.code))
            add(
                TableRow.from(R.string.stashapp_photographer, gallery.photographer) {
                    navigationManager.navigate(
                        Destination.Filter(
                            filterArgs =
                                FilterArgs(
                                    dataType = DataType.GALLERY,
                                    name = context.getString(R.string.stashapp_photographer) + ": " + gallery.photographer,
                                    objectFilter =
                                        GalleryFilterType(
                                            photographer = stringCriterion(gallery.photographer!!),
                                        ),
                                ),
                        ),
                    )
                },
            )
            add(TableRow.from(R.string.stashapp_description, gallery.details))
        }.filterNotNull()
    ItemDetails(
        modifier = modifier,
        uiConfig = uiConfig,
        imageUrl = gallery.paths.cover,
        tableRows = rows,
        favorite = null,
        favoriteClick = null,
        rating100 = rating100,
        rating100Click = rating100Click,
        tags = tags,
        performers = performers,
        basicItemInfo = BasicItemInfo(gallery.id, gallery.created_at, gallery.updated_at),
        itemOnClick = itemOnClick,
        longClicker = longClicker,
        onEdit = onEdit,
        editableTypes = setOf(DataType.TAG, DataType.PERFORMER, DataType.STUDIO),
        onDelete = onDelete,
        customFields = gallery.custom_fields,
        dataType = DataType.GALLERY,
        bodyContent =
            if (chapters.isNotEmpty()) {
                {
                    item(key = "gallery_chapters") {
                        GalleryChaptersRow(
                            chapters = chapters,
                            onChapterClick = onChapterClick,
                            modifier = Modifier.padding(top = 12.dp),
                        )
                    }
                }
            } else {
                null
            },
    )
}

/**
 * "Chapters (n)" row of focusable chips; Center opens the slideshow at the chapter. The clicked
 * chip is remembered (saveable) so focus returns to it after Back from the slideshow (R1/R2).
 */
@Composable
private fun GalleryChaptersRow(
    chapters: List<GalleryChapter>,
    onChapterClick: (GalleryChapter) -> Unit,
    modifier: Modifier = Modifier,
) {
    var restoreIndex by rememberSaveable { mutableIntStateOf(-1) }
    var focusedIndex by remember { mutableIntStateOf(0) }
    val focusRequesters = remember(chapters.size) { List(chapters.size) { FocusRequester() } }
    LaunchedEffect(focusRequesters) {
        val target = restoreIndex
        if (target in focusRequesters.indices) {
            focusedIndex = target
            if (!focusRequesters[target].tryRequestFocus()) {
                // Not laid out yet on the first frame after returning
                withFrameNanos { }
                focusRequesters[target].tryRequestFocus()
            }
        }
        restoreIndex = -1
    }
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier,
    ) {
        Text(
            text = stringResource(R.string.gallery_chapters_count, chapters.size),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            // Room for the focused chip's border and glow
            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .focusRestorer(focusRequesters.getOrNull(focusedIndex) ?: FocusRequester.Default),
        ) {
            itemsIndexed(chapters, key = { _, chapter -> chapter.id }) { index, chapter ->
                FilterChipButton(
                    label = formatChapterLabel(chapter),
                    selected = false,
                    onClick = {
                        restoreIndex = index
                        onChapterClick(chapter)
                    },
                    modifier =
                        Modifier
                            .focusRequester(focusRequesters[index])
                            .onFocusChanged { if (it.isFocused) focusedIndex = index },
                )
            }
        }
    }
}

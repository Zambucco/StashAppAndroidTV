package com.github.damontecres.stashapp.ui.pages

import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.apollographql.apollo.api.Optional
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.api.fragment.StudioData
import com.github.damontecres.stashapp.api.fragment.TagData
import com.github.damontecres.stashapp.api.type.CriterionModifier
import com.github.damontecres.stashapp.api.type.FindFilterType
import com.github.damontecres.stashapp.api.type.GalleryFilterType
import com.github.damontecres.stashapp.api.type.GroupFilterType
import com.github.damontecres.stashapp.api.type.HierarchicalMultiCriterionInput
import com.github.damontecres.stashapp.api.type.ImageFilterType
import com.github.damontecres.stashapp.api.type.MultiCriterionInput
import com.github.damontecres.stashapp.api.type.PerformerFilterType
import com.github.damontecres.stashapp.api.type.SceneFilterType
import com.github.damontecres.stashapp.api.type.SceneMarkerFilterType
import com.github.damontecres.stashapp.api.type.StudioFilterType
import com.github.damontecres.stashapp.data.DataType
import com.github.damontecres.stashapp.navigation.Destination
import com.github.damontecres.stashapp.proto.TabType
import com.github.damontecres.stashapp.suppliers.FilterArgs
import com.github.damontecres.stashapp.ui.ComposeUiConfig
import com.github.damontecres.stashapp.ui.LocalGlobalContext
import com.github.damontecres.stashapp.ui.LocalMusicEventsMode
import com.github.damontecres.stashapp.ui.components.BasicItemInfo
import com.github.damontecres.stashapp.ui.components.CircularProgress
import com.github.damontecres.stashapp.ui.components.EditItem
import com.github.damontecres.stashapp.ui.components.ItemDetails
import com.github.damontecres.stashapp.ui.components.ItemOnClicker
import com.github.damontecres.stashapp.ui.components.LongClicker
import com.github.damontecres.stashapp.ui.components.StashGridTab
import com.github.damontecres.stashapp.ui.components.StudioStashBoxDialog
import com.github.damontecres.stashapp.ui.components.TabPage
import com.github.damontecres.stashapp.ui.components.TabProvider
import com.github.damontecres.stashapp.ui.components.TableRow
import com.github.damontecres.stashapp.ui.components.scene.AddRemove
import com.github.damontecres.stashapp.ui.components.tabFindFilter
import com.github.damontecres.stashapp.ui.filterArgsSaver
import com.github.damontecres.stashapp.ui.showAddTag
import com.github.damontecres.stashapp.ui.showSetStudio
import com.github.damontecres.stashapp.util.DiscoverEngine
import com.github.damontecres.stashapp.util.LoggingCoroutineExceptionHandler
import com.github.damontecres.stashapp.util.MutationEngine
import com.github.damontecres.stashapp.util.PageFilterKey
import com.github.damontecres.stashapp.util.QueryEngine
import com.github.damontecres.stashapp.util.StashCoroutineExceptionHandler
import com.github.damontecres.stashapp.util.StashServer
import com.github.damontecres.stashapp.util.StudioStashLink
import com.github.damontecres.stashapp.util.getUiTabs
import com.github.damontecres.stashapp.util.showSetRatingToast
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "StudioPage"

@Composable
fun StudioPage(
    server: StashServer,
    id: String,
    includeSubStudios: Boolean,
    itemOnClick: ItemOnClicker<Any>,
    longClicker: LongClicker<Any>,
    uiConfig: ComposeUiConfig,
    modifier: Modifier = Modifier,
    onUpdateTitle: ((AnnotatedString) -> Unit)? = null,
) {
    val context = LocalContext.current
    var studio by remember { mutableStateOf<StudioData?>(null) }
    // Remember separately so we don't have refresh the whole page
    var favorite by remember { mutableStateOf(false) }
    var rating100 by remember { mutableIntStateOf(0) }
    var tags by remember { mutableStateOf<List<TagData>>(listOf()) }
    var parentStudio by remember { mutableStateOf<StudioData.Parent_studio?>(null) }
    var stashLinks by remember(id) { mutableStateOf<List<StudioStashLink>>(emptyList()) }
    var showStashBoxDialog by remember(id) { mutableStateOf(false) }
    val navigationManager = LocalGlobalContext.current.navigationManager
    LaunchedEffect(id) {
        launch {
            stashLinks =
                runCatching { DiscoverEngine(server).getStudioStashLinks(id) }
                    .getOrDefault(emptyList())
        }
        try {
            val queryEngine = QueryEngine(server)
            studio = queryEngine.getStudio(id)
            studio?.let {
                favorite = it.favorite
                rating100 = it.rating100 ?: 0
                parentStudio = it.parent_studio
                tags = queryEngine.getTags(it.tags.map { it.slimTagData.id })
            }
        } catch (ex: QueryEngine.QueryException) {
            Log.e(TAG, "No studio found with ID $id", ex)
            Toast.makeText(context, context.getString(R.string.studio_not_found, id), Toast.LENGTH_LONG).show()
        }
    }

    val scope = rememberCoroutineScope()

    studio?.let { studio ->
        val subToggleLabel =
            stringResource(
                if (uiConfig.musicEventsMode) {
                    R.string.music_include_sub_studio_content
                } else {
                    R.string.stashapp_include_sub_studio_content
                },
            )
        val subStudiosLabel =
            stringResource(
                if (uiConfig.musicEventsMode) R.string.music_sub_studios else R.string.stashapp_subsidiary_studios,
            )
        val subToggleEnabled = studio.child_studios.isNotEmpty()

        val studiosFunc = { includeSubStudios: Boolean ->
            Optional.present(
                HierarchicalMultiCriterionInput(
                    value = Optional.present(listOf(studio.id)),
                    modifier = CriterionModifier.INCLUDES,
                    depth = Optional.present(if (includeSubStudios) -1 else 0),
                ),
            )
        }

        val detailsTab =
            TabProvider(stringResource(R.string.stashapp_details), TabType.DETAILS) {
                StudioDetails(
                    studio = studio,
                    parentStudio = parentStudio,
                    uiConfig = uiConfig,
                    favorite = favorite,
                    favoriteClick = {
                        val mutationEngine = MutationEngine(server)
                        scope.launch(LoggingCoroutineExceptionHandler(server, scope)) {
                            val newStudio =
                                mutationEngine.updateStudio(
                                    studioId = studio.id,
                                    favorite = !favorite,
                                )
                            if (newStudio != null) {
                                favorite = newStudio.favorite
                                if (newStudio.favorite) {
                                    Toast
                                        .makeText(
                                            context,
                                            context.getString(R.string.studio_favorited),
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                }
                            }
                        }
                    },
                    rating100 = rating100,
                    tags = tags,
                    rating100Click = { newRating100 ->
                        val mutationEngine = MutationEngine(server)
                        scope.launch(LoggingCoroutineExceptionHandler(server, scope)) {
                            val newStudio =
                                mutationEngine.updateStudio(
                                    studioId = studio.id,
                                    rating100 = newRating100,
                                )
                            if (newStudio != null) {
                                rating100 = newStudio.rating100 ?: 0
                                showSetRatingToast(
                                    context,
                                    newStudio.rating100 ?: 0,
                                    server.serverPreferences.ratingsAsStars,
                                )
                            }
                        }
                    },
                    onEdit = { edit ->
                        val mutationEngine = MutationEngine(server)
                        val queryEngine = QueryEngine(server)
                        scope.launch(StashCoroutineExceptionHandler()) {
                            if (edit.dataType == DataType.TAG) {
                                val ids = tags.map { it.id }.toMutableList()
                                edit.action.exec(edit.id, ids)
                                val newItem =
                                    mutationEngine.updateStudio(
                                        studioId = studio.id,
                                        tagIds = ids,
                                    )
                                val newTagIds =
                                    newItem?.let { it.tags.map { it.slimTagData.id } }
                                if (newTagIds != null) {
                                    tags = queryEngine.getTags(newTagIds)
                                    if (edit.action == AddRemove.ADD) {
                                        tags
                                            .firstOrNull { it.id == edit.id }
                                            ?.let { showAddTag(it) }
                                    }
                                }
                            } else if (edit.dataType == DataType.STUDIO) {
                                // TODO the wording in the dialogs & toasts don't specify its the parent studio
                                val newItem =
                                    mutationEngine.updateStudio(
                                        studioId = studio.id,
                                        parentStudioId = edit.id,
                                    )
                                if (newItem?.parent_studio != null) {
                                    parentStudio = newItem.parent_studio
                                    showSetStudio(newItem.parent_studio.name)
                                }
                            }
                        }
                    },
                    itemOnClick = itemOnClick,
                    longClicker = longClicker,
                    stashLinks = stashLinks,
                    onStashBoxClick = if (stashLinks.isNotEmpty()) { { showStashBoxDialog = true } } else null,
                    modifier = Modifier.fillMaxSize(),
                )
            }

        // Scenes
        var scenesSubTags by rememberSaveable { mutableStateOf(false) }
        var scenesFilter by rememberSaveable(scenesSubTags, saver = filterArgsSaver) {
            mutableStateOf(
                FilterArgs(
                    DataType.SCENE,
                    findFilter = tabFindFilter(server, PageFilterKey.STUDIO_SCENES),
                    objectFilter = SceneFilterType(studios = studiosFunc(scenesSubTags)),
                ),
            )
        }
        val scenesTab =
            remember(scenesFilter, scenesSubTags) {
                TabProvider(
                    context.getString(R.string.stashapp_scenes),
                    TabType.SCENES,
                ) { positionCallback ->
                    StashGridTab(
                        name = context.getString(R.string.stashapp_scenes),
                        server = server,
                        initialFilter = scenesFilter,
                        itemOnClick = itemOnClick,
                        longClicker = longClicker,
                        modifier = Modifier,
                        positionCallback = positionCallback,
                        subToggleLabel = subToggleLabel,
                        onSubToggleCheck = { scenesSubTags = it },
                        subToggleChecked = scenesSubTags,
                        subToggleEnabled = subToggleEnabled,
                        composeUiConfig = uiConfig,
                        onFilterChange = { scenesFilter = it },
                    )
                }
            }

        // Galleries
        var galleriesSubTags by rememberSaveable { mutableStateOf(false) }
        var galleriesFilter by rememberSaveable(galleriesSubTags, saver = filterArgsSaver) {
            mutableStateOf(
                FilterArgs(
                    DataType.GALLERY,
                    findFilter = tabFindFilter(server, PageFilterKey.STUDIO_GALLERIES),
                    objectFilter = GalleryFilterType(studios = studiosFunc(galleriesSubTags)),
                ),
            )
        }
        val galleriesTab =
            remember(galleriesSubTags, galleriesFilter) {
                TabProvider(
                    context.getString(R.string.stashapp_galleries),
                    TabType.GALLERIES,
                ) { positionCallback ->
                    StashGridTab(
                        name = context.getString(R.string.stashapp_galleries),
                        server = server,
                        initialFilter = galleriesFilter,
                        itemOnClick = itemOnClick,
                        longClicker = longClicker,
                        modifier = Modifier,
                        positionCallback = positionCallback,
                        subToggleLabel = subToggleLabel,
                        onSubToggleCheck = { galleriesSubTags = it },
                        subToggleChecked = galleriesSubTags,
                        subToggleEnabled = subToggleEnabled,
                        composeUiConfig = uiConfig,
                        onFilterChange = { galleriesFilter = it },
                    )
                }
            }
        // images
        var imagesSubTags by rememberSaveable { mutableStateOf(false) }
        var imagesFilter by rememberSaveable(imagesSubTags, saver = filterArgsSaver) {
            mutableStateOf(
                FilterArgs(
                    DataType.IMAGE,
                    findFilter = tabFindFilter(server, PageFilterKey.STUDIO_IMAGES),
                    objectFilter = ImageFilterType(studios = studiosFunc(imagesSubTags)),
                ),
            )
        }
        val imagesTab =
            remember(imagesSubTags, imagesFilter) {
                TabProvider(
                    context.getString(R.string.stashapp_images),
                    TabType.IMAGES,
                ) { positionCallback ->
                    StashGridTab(
                        name = context.getString(R.string.stashapp_images),
                        server = server,
                        initialFilter = imagesFilter,
                        itemOnClick = itemOnClick,
                        longClicker = longClicker,
                        modifier = Modifier,
                        positionCallback = positionCallback,
                        subToggleLabel = subToggleLabel,
                        onSubToggleCheck = { imagesSubTags = it },
                        subToggleChecked = imagesSubTags,
                        subToggleEnabled = subToggleEnabled,
                        composeUiConfig = uiConfig,
                        onFilterChange = { imagesFilter = it },
                    )
                }
            }
        // markers
        var markersSubTags by rememberSaveable { mutableStateOf(false) }
        var markersFilter by rememberSaveable(markersSubTags, saver = filterArgsSaver) {
            mutableStateOf(
                FilterArgs(
                    DataType.MARKER,
                    findFilter = null,
                    objectFilter =
                        SceneMarkerFilterType(
                            scene_filter =
                                Optional.present(
                                    SceneFilterType(studios = studiosFunc(markersSubTags)),
                                ),
                        ),
                ),
            )
        }
        val markersTab =
            remember(markersSubTags, markersFilter) {
                TabProvider(
                    context.getString(R.string.stashapp_markers),
                    TabType.MARKERS,
                ) { positionCallback ->
                    StashGridTab(
                        name = context.getString(R.string.stashapp_markers),
                        server = server,
                        initialFilter = markersFilter,
                        itemOnClick = itemOnClick,
                        longClicker = longClicker,
                        modifier = Modifier,
                        positionCallback = positionCallback,
                        subToggleLabel = subToggleLabel,
                        onSubToggleCheck = { markersSubTags = it },
                        subToggleChecked = markersSubTags,
                        subToggleEnabled = subToggleEnabled,
                        composeUiConfig = uiConfig,
                        onFilterChange = { markersFilter = it },
                    )
                }
            }

        // performers
        var performersSubTags by rememberSaveable { mutableStateOf(false) }
        var performersFilter by rememberSaveable(performersSubTags, saver = filterArgsSaver) {
            mutableStateOf(
                FilterArgs(
                    DataType.PERFORMER,
                    findFilter = tabFindFilter(server, PageFilterKey.STUDIO_PERFORMERS),
                    objectFilter = PerformerFilterType(studios = studiosFunc(performersSubTags)),
                ),
            )
        }
        val performersTab =
            remember(performersSubTags, performersFilter) {
                TabProvider(
                    context.getString(R.string.stashapp_performers),
                    TabType.PERFORMERS,
                ) { positionCallback ->
                    StashGridTab(
                        name = context.getString(R.string.stashapp_performers),
                        server = server,
                        initialFilter = performersFilter,
                        itemOnClick = itemOnClick,
                        longClicker = longClicker,
                        modifier = Modifier,
                        positionCallback = positionCallback,
                        subToggleLabel = subToggleLabel,
                        onSubToggleCheck = { performersSubTags = it },
                        subToggleChecked = performersSubTags,
                        subToggleEnabled = subToggleEnabled,
                        composeUiConfig = uiConfig,
                        onFilterChange = { performersFilter = it },
                    )
                }
            }

        // groups
        var groupsSubTags by rememberSaveable { mutableStateOf(false) }
        var groupsFilter by rememberSaveable(groupsSubTags, saver = filterArgsSaver) {
            mutableStateOf(
                FilterArgs(
                    DataType.GROUP,
                    findFilter = tabFindFilter(server, PageFilterKey.STUDIO_GROUPS),
                    objectFilter = GroupFilterType(studios = studiosFunc(groupsSubTags)),
                ),
            )
        }
        val groupsTab =
            remember(groupsSubTags, groupsFilter) {
                TabProvider(
                    context.getString(R.string.stashapp_groups),
                    TabType.GROUPS,
                ) { positionCallback ->
                    StashGridTab(
                        name = context.getString(R.string.stashapp_groups),
                        server = server,
                        initialFilter = groupsFilter,
                        itemOnClick = itemOnClick,
                        longClicker = longClicker,
                        modifier = Modifier,
                        positionCallback = positionCallback,
                        subToggleLabel = subToggleLabel,
                        onSubToggleCheck = { groupsSubTags = it },
                        subToggleChecked = groupsSubTags,
                        subToggleEnabled = subToggleEnabled,
                        composeUiConfig = uiConfig,
                        onFilterChange = { groupsFilter = it },
                    )
                }
            }

        // Subsidiary studios
        // StudioFilterType.parents is not hierarchical, so "include sub-studios" is resolved client side:
        // collect all descendant ids, then filter for studios whose parent is the studio or any descendant
        var subStudiosDeep by rememberSaveable { mutableStateOf(false) }
        var subStudiosLoading by remember { mutableStateOf(false) }
        var subStudioFilter by rememberSaveable(subStudiosDeep, saver = filterArgsSaver) {
            mutableStateOf(
                FilterArgs(
                    dataType = DataType.STUDIO,
                    findFilter = tabFindFilter(server, PageFilterKey.STUDIO_CHILDREN),
                    objectFilter = StudioFilterType(parents = studioParentsCriterion(listOf(studio.id))),
                ),
            )
        }
        LaunchedEffect(studio.id, subStudiosDeep) {
            if (!subStudiosDeep) {
                // The filter was already reset to the single id by the rememberSaveable key
                subStudiosLoading = false
                return@LaunchedEffect
            }
            subStudiosLoading = true
            try {
                val queryEngine = QueryEngine(server)
                val descendantIds =
                    withContext(Dispatchers.IO) {
                        collectDescendantIds(studio.child_studios.map { it.id }) { parentIds ->
                            queryEngine
                                .findStudios(
                                    findFilter = FindFilterType(per_page = Optional.present(-1)),
                                    studioFilter = StudioFilterType(parents = studioParentsCriterion(parentIds)),
                                    useRandom = false,
                                ).map { it.id }
                        }
                    }
                subStudioFilter =
                    subStudioFilter.copy(
                        objectFilter =
                            StudioFilterType(
                                parents = studioParentsCriterion(listOf(studio.id) + descendantIds),
                            ),
                    )
            } catch (ex: CancellationException) {
                throw ex
            } catch (ex: Exception) {
                Log.e(TAG, "Error fetching sub-studios of ${studio.id}", ex)
                Toast
                    .makeText(context, context.getString(R.string.error_fetching_sub_studios, ex.message ?: ""), Toast.LENGTH_LONG)
                    .show()
            } finally {
                subStudiosLoading = false
            }
        }
        val subStudiosTab =
            remember(subStudioFilter, subStudiosDeep, subStudiosLoading, subStudiosLabel) {
                TabProvider(
                    subStudiosLabel,
                    TabType.SUBSIDIARY_STUDIOS,
                ) { positionCallback ->
                    Box(modifier = Modifier.fillMaxSize()) {
                        StashGridTab(
                            name = subStudiosLabel,
                            server = server,
                            initialFilter = subStudioFilter,
                            itemOnClick = itemOnClick,
                            longClicker = longClicker,
                            modifier = Modifier,
                            positionCallback = positionCallback,
                            composeUiConfig = uiConfig,
                            subToggleLabel = subToggleLabel,
                            onSubToggleCheck = { subStudiosDeep = it },
                            subToggleChecked = subStudiosDeep,
                            subToggleEnabled = subToggleEnabled,
                            onFilterChange = { subStudioFilter = it },
                        )
                        if (subStudiosLoading) {
                            // Non-focusable, so focus stays where it is while descendants are resolved
                            CircularProgress(
                                modifier =
                                    Modifier
                                        .align(Alignment.Center)
                                        .size(64.dp),
                                fillMaxSize = false,
                            )
                        }
                    }
                }
            }

        val uiTabs =
            getUiTabs(uiConfig.preferences.interfacePreferences.tabPreferences, DataType.STUDIO)
        val tabs =
            listOf(
                detailsTab,
                scenesTab,
                galleriesTab,
                imagesTab,
                performersTab,
                groupsTab,
                markersTab,
                subStudiosTab,
            ).filter { it.type in uiTabs }
        val title = AnnotatedString(studio.name)
        LaunchedEffect(title) { onUpdateTitle?.invoke(title) }
        TabPage(
            title,
            uiConfig.preferences.interfacePreferences.rememberSelectedTab,
            tabs,
            DataType.STUDIO,
            modifier,
            onUpdateTitle == null,
        )
        if (showStashBoxDialog && stashLinks.isNotEmpty()) {
            StudioStashBoxDialog(
                server = server,
                studioName = studio.name,
                studioLinks = stashLinks,
                onOpenLocalScene = { sceneId ->
                    showStashBoxDialog = false
                    navigationManager.navigate(Destination.Item(DataType.SCENE, sceneId))
                },
                onDismissRequest = { showStashBoxDialog = false },
            )
        }
    }
}

@Composable
fun StudioDetails(
    studio: StudioData,
    parentStudio: StudioData.Parent_studio?,
    uiConfig: ComposeUiConfig,
    favorite: Boolean,
    favoriteClick: () -> Unit,
    rating100: Int,
    tags: List<TagData>,
    rating100Click: (rating100: Int) -> Unit,
    itemOnClick: ItemOnClicker<Any>,
    longClicker: LongClicker<Any>,
    onEdit: (EditItem) -> Unit,
    modifier: Modifier = Modifier,
    stashLinks: List<StudioStashLink> = emptyList(),
    onStashBoxClick: (() -> Unit)? = null,
) {
    val navigationManager = LocalGlobalContext.current.navigationManager
    val musicEventsMode = LocalMusicEventsMode.current
    val rows =
        buildList {
            if (onStashBoxClick != null && !uiConfig.hideAdultContent) {
                stashLinks.forEach { link ->
                    add(
                        TableRow(
                            key = link.boxName,
                            value = "${link.stashId.take(8)}… (Browse Scenes)",
                            onClick = onStashBoxClick,
                        ),
                    )
                }
            }
            add(TableRow.from(R.string.edit_studio_location, com.github.damontecres.stashapp.util.VenueTools.location(studio)))
            add(TableRow.from(R.string.stashapp_description, studio.details))
            add(
                TableRow.from(
                    if (musicEventsMode) R.string.music_part_of else R.string.stashapp_parent_studio,
                    parentStudio?.name,
                ) {
                    navigationManager.navigate(
                        Destination.Item(
                            DataType.STUDIO,
                            parentStudio!!.id,
                        ),
                    )
                },
            )
            if (studio.aliases.isNotEmpty()) {
                add(
                    TableRow.from(
                        R.string.stashapp_aliases,
                        studio.aliases.joinToString(", "),
                    ),
                )
            }
        }.filterNotNull()
    ItemDetails(
        modifier = modifier,
        uiConfig = uiConfig,
        imageUrl = studio.image_path,
        tableRows = rows,
        favorite = favorite,
        favoriteClick = favoriteClick,
        rating100 = rating100,
        rating100Click = rating100Click,
        basicItemInfo = BasicItemInfo(studio.id, studio.created_at, studio.updated_at),
        itemOnClick = itemOnClick,
        longClicker = longClicker,
        tags = tags,
        onEdit = onEdit,
        stashBoxLabel = stashLinks.firstOrNull()?.boxName.takeUnless { uiConfig.hideAdultContent },
        onStashBoxClick = onStashBoxClick.takeUnless { uiConfig.hideAdultContent },
        editableTypes = setOf(DataType.TAG, DataType.STUDIO),
        customFields = studio.custom_fields,
        dataType = DataType.STUDIO,
    )
}


/**
 * Non-hierarchical "parent studio is one of [ids]" criterion
 */
internal fun studioParentsCriterion(ids: List<String>): Optional<MultiCriterionInput> =
    Optional.present(
        MultiCriterionInput(
            value = Optional.present(ids),
            modifier = CriterionModifier.INCLUDES,
        ),
    )

/**
 * Breadth-first collection of descendant ids, starting with [rootChildIds] as the first level.
 *
 * [fetchChildIds] is called once per level with the current frontier and must return the ids of their children.
 * Already seen ids are skipped, so cycles terminate. Stops after [maxDepth] levels or [maxIds] ids.
 *
 * @return the distinct descendant ids in BFS order
 */
internal suspend fun collectDescendantIds(
    rootChildIds: List<String>,
    maxDepth: Int = 10,
    maxIds: Int = 500,
    fetchChildIds: suspend (parentIds: List<String>) -> List<String>,
): List<String> {
    val seen = mutableSetOf<String>()
    val result = mutableListOf<String>()
    var frontier = rootChildIds.distinct()
    var depth = 1
    while (frontier.isNotEmpty() && depth <= maxDepth && result.size < maxIds) {
        for (id in frontier) {
            if (seen.add(id)) {
                result.add(id)
                if (result.size >= maxIds) break
            }
        }
        if (result.size >= maxIds || depth == maxDepth) break
        frontier = fetchChildIds(frontier).distinct().filter { it !in seen }
        depth++
    }
    return result
}

package com.github.damontecres.stashapp.ui.pages

import android.util.Log
import android.widget.Toast
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.apollographql.apollo.api.Optional
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.api.fragment.GroupData
import com.github.damontecres.stashapp.api.fragment.GroupRelationshipType
import com.github.damontecres.stashapp.api.fragment.TagData
import com.github.damontecres.stashapp.api.type.CriterionModifier
import com.github.damontecres.stashapp.api.type.GroupFilterType
import com.github.damontecres.stashapp.api.type.HierarchicalMultiCriterionInput
import com.github.damontecres.stashapp.api.type.PerformerFilterType
import com.github.damontecres.stashapp.api.type.SceneFilterType
import com.github.damontecres.stashapp.api.type.StudioFilterType
import com.github.damontecres.stashapp.ui.LocalMusicEventsMode
import com.github.damontecres.stashapp.api.type.SceneMarkerFilterType
import com.github.damontecres.stashapp.api.type.SortDirectionEnum
import com.github.damontecres.stashapp.data.DataType
import com.github.damontecres.stashapp.data.SortAndDirection
import com.github.damontecres.stashapp.data.SortOption
import com.github.damontecres.stashapp.data.StashFindFilter
import com.github.damontecres.stashapp.navigation.Destination
import com.github.damontecres.stashapp.proto.TabType
import com.github.damontecres.stashapp.suppliers.DataSupplierOverride
import com.github.damontecres.stashapp.suppliers.FilterArgs
import com.github.damontecres.stashapp.ui.ComposeUiConfig
import com.github.damontecres.stashapp.ui.LocalGlobalContext
import com.github.damontecres.stashapp.ui.cards.CardContext
import com.github.damontecres.stashapp.ui.components.CompactHeaderToggleButton
import com.github.damontecres.stashapp.ui.components.ItemDetailsFooter
import com.github.damontecres.stashapp.ui.components.ItemOnClicker
import com.github.damontecres.stashapp.ui.components.ItemsRow
import com.github.damontecres.stashapp.ui.components.rememberCompactHeader
import com.github.damontecres.stashapp.ui.components.visibleDetailRows
import com.github.damontecres.stashapp.ui.components.LongClicker
import com.github.damontecres.stashapp.ui.components.Rating100
import com.github.damontecres.stashapp.ui.components.StashGridTab
import com.github.damontecres.stashapp.ui.components.TabPage
import com.github.damontecres.stashapp.ui.components.TabProvider
import com.github.damontecres.stashapp.ui.components.TableRow
import com.github.damontecres.stashapp.ui.components.TableRowComposable
import com.github.damontecres.stashapp.ui.components.moreInfoSection
import com.github.damontecres.stashapp.ui.components.ratingBarHeight
import com.github.damontecres.stashapp.ui.components.tabFindFilter
import com.github.damontecres.stashapp.ui.musicAwareString
import com.github.damontecres.stashapp.ui.filterArgsSaver
import com.github.damontecres.stashapp.ui.theme.LocalAppDesignTokens
import com.github.damontecres.stashapp.ui.titleCount
import com.github.damontecres.stashapp.util.LoggingCoroutineExceptionHandler
import com.github.damontecres.stashapp.util.MutationEngine
import com.github.damontecres.stashapp.util.PageFilterKey
import com.github.damontecres.stashapp.util.QueryEngine
import com.github.damontecres.stashapp.util.StashServer
import com.github.damontecres.stashapp.util.customFieldEntries
import com.github.damontecres.stashapp.util.getUiTabs
import com.github.damontecres.stashapp.util.isNotNullOrBlank
import com.github.damontecres.stashapp.util.showSetRatingToast
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

private const val TAG = "GroupPage"

@Composable
fun GroupPage(
    server: StashServer,
    id: String,
    includeSubGroups: Boolean,
    itemOnClick: ItemOnClicker<Any>,
    longClicker: LongClicker<Any>,
    uiConfig: ComposeUiConfig,
    modifier: Modifier = Modifier,
    onUpdateTitle: ((AnnotatedString) -> Unit)? = null,
) {
    var group by remember { mutableStateOf<GroupData?>(null) }
    // Remember separately so we don't have refresh the whole page
    var rating100 by remember { mutableIntStateOf(0) }
    var tags by remember { mutableStateOf<List<TagData>>(listOf()) }
    val context = LocalContext.current
    LaunchedEffect(id) {
        try {
            val queryEngine = QueryEngine(server)
            group = queryEngine.getGroup(id)
            group?.let {
                rating100 = it.rating100 ?: 0
                tags = queryEngine.getTags(it.tags.map { it.slimTagData.id })
            }
        } catch (ex: QueryEngine.QueryException) {
            Log.e(TAG, "No group found with ID $id", ex)
            Toast.makeText(context, "No group found with ID $id", Toast.LENGTH_LONG).show()
        }
    }
    val scope = rememberCoroutineScope()

    group?.let { group ->
        val musicEventsMode = LocalMusicEventsMode.current
        // Tab names follow the library mode (Performances / Artists / Tracks in GigVault)
        val scenesLabel = context.getString(if (musicEventsMode) R.string.music_scenes else R.string.stashapp_scenes)
        val performersLabel =
            context.getString(if (musicEventsMode) R.string.music_performers else R.string.stashapp_performers)
        val markersLabel = context.getString(if (musicEventsMode) R.string.music_markers else R.string.stashapp_markers)
        val subToggleLabel =
            if (group.sub_group_count > 0) stringResource(R.string.stashapp_include_sub_group_content) else null
        val groupsFunc = { includeSubGroups: Boolean ->
            Optional.present(
                HierarchicalMultiCriterionInput(
                    value = Optional.present(listOf(group.id)),
                    modifier = CriterionModifier.INCLUDES,
                    depth = Optional.present(if (includeSubGroups) -1 else 0),
                ),
            )
        }

        val detailsTab =
            TabProvider(stringResource(R.string.stashapp_details), TabType.DETAILS) {
                GroupDetails(
                    modifier = Modifier.fillMaxSize(),
                    uiConfig = uiConfig,
                    group = group,
                    tags = tags,
                    rating100 = rating100,
                    rating100Click = { newRating100 ->
                        val mutationEngine = MutationEngine(server)
                        scope.launch(LoggingCoroutineExceptionHandler(server, scope)) {
                            val newGroup =
                                mutationEngine.updateGroup(
                                    groupId = group.id,
                                    rating100 = newRating100,
                                )
                            if (newGroup != null) {
                                rating100 = newGroup.rating100 ?: 0
                                showSetRatingToast(
                                    context,
                                    newGroup.rating100 ?: 0,
                                    server.serverPreferences.ratingsAsStars,
                                )
                            }
                        }
                    },
                    itemOnClick = itemOnClick,
                    longClicker = longClicker,
                )
            }

        // Scenes
        var scenesSubTags by rememberSaveable { mutableStateOf(false) }
        var scenesFilter by rememberSaveable(scenesSubTags, saver = filterArgsSaver) {
            mutableStateOf(
                FilterArgs(
                    DataType.SCENE,
                    findFilter =
                        tabFindFilter(server, PageFilterKey.GROUP_SCENES)
                            ?: StashFindFilter(
                                SortAndDirection(
                                    SortOption.GroupSceneNumber,
                                    SortDirectionEnum.ASC,
                                ),
                            ),
                    objectFilter = SceneFilterType(groups = groupsFunc(scenesSubTags)),
                ),
            )
        }
        val cardContext =
            remember(group.id) { CardContext.SceneCardContext(sceneInGroupId = group.id) }
        val scenesTab =
            remember(scenesFilter, scenesSubTags, scenesLabel) {
                TabProvider(
                    scenesLabel,
                    TabType.SCENES,
                ) { positionCallback ->
                    StashGridTab(
                        name = scenesLabel,
                        server = server,
                        initialFilter = scenesFilter,
                        itemOnClick = itemOnClick,
                        longClicker = longClicker,
                        modifier = Modifier,
                        positionCallback = positionCallback,
                        subToggleLabel = subToggleLabel,
                        onSubToggleCheck = { scenesSubTags = it },
                        subToggleChecked = scenesSubTags,
                        composeUiConfig = uiConfig,
                        onFilterChange = { scenesFilter = it },
                        cardContext = { _, _ -> cardContext },
                    )
                }
            }

        // Performers
        var performersSubTags by rememberSaveable { mutableStateOf(false) }
        var performerFilter by rememberSaveable(performersSubTags, saver = filterArgsSaver) {
            mutableStateOf(
                FilterArgs(
                    DataType.PERFORMER,
                    findFilter = tabFindFilter(server, PageFilterKey.GROUP_PERFORMERS),
                    objectFilter = PerformerFilterType(groups = groupsFunc(performersSubTags)),
                ),
            )
        }
        val performerTab =
            remember(performerFilter, performersSubTags, performersLabel) {
                TabProvider(
                    performersLabel,
                    TabType.PERFORMERS,
                ) { positionCallback ->
                    StashGridTab(
                        name = performersLabel,
                        server = server,
                        initialFilter = performerFilter,
                        itemOnClick = itemOnClick,
                        longClicker = longClicker,
                        modifier = Modifier,
                        positionCallback = positionCallback,
                        subToggleLabel = subToggleLabel,
                        onSubToggleCheck = { performersSubTags = it },
                        subToggleChecked = performersSubTags,
                        composeUiConfig = uiConfig,
                        onFilterChange = { performerFilter = it },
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
                                    SceneFilterType(groups = groupsFunc(markersSubTags)),
                                ),
                        ),
                ),
            )
        }
        val markersTab =
            remember(markersSubTags, markersFilter, markersLabel) {
                TabProvider(
                    markersLabel,
                    TabType.MARKERS,
                ) { positionCallback ->
                    StashGridTab(
                        name = markersLabel,
                        server = server,
                        initialFilter = markersFilter,
                        itemOnClick = itemOnClick,
                        longClicker = longClicker,
                        modifier = Modifier,
                        positionCallback = positionCallback,
                        subToggleLabel = subToggleLabel,
                        onSubToggleCheck = { markersSubTags = it },
                        subToggleChecked = markersSubTags,
                        composeUiConfig = uiConfig,
                        onFilterChange = { markersFilter = it },
                    )
                }
            }

        val containingTabTitle =
            if (musicEventsMode) "Parent Festival" else stringResource(R.string.stashapp_containing_groups)
        // containing groups
        val containingGroupsTab =
            TabProvider(
                containingTabTitle,
                TabType.CONTAINING_GROUPS,
            ) { positionCallback ->
                var filter by rememberSaveable(saver = filterArgsSaver) {
                    mutableStateOf(
                        FilterArgs(
                            dataType = DataType.GROUP,
                            override =
                                DataSupplierOverride.GroupRelationship(
                                    group.id,
                                    GroupRelationshipType.CONTAINING,
                                ),
                        ),
                    )
                }
                StashGridTab(
                    name = stringResource(R.string.stashapp_containing_groups),
                    server = server,
                    initialFilter = filter,
                    itemOnClick = itemOnClick,
                    longClicker = longClicker,
                    modifier = Modifier,
                    positionCallback = positionCallback,
                    composeUiConfig = uiConfig,
                    subToggleLabel = null,
                    onFilterChange = { filter = it },
                )
            }

        // sub groups
        // When enabled, include sub-groups at every depth instead of only the direct children
        var subGroupsDeep by rememberSaveable { mutableStateOf(false) }
        var subGroupsFilter by rememberSaveable(subGroupsDeep, saver = filterArgsSaver) {
            mutableStateOf(
                FilterArgs(
                    dataType = DataType.GROUP,
                    findFilter = tabFindFilter(server, PageFilterKey.GROUP_SUB_GROUPS),
                    override =
                        DataSupplierOverride.GroupRelationship(
                            group.id,
                            GroupRelationshipType.SUB,
                            depth = subGroupsDepth(subGroupsDeep),
                        ),
                ),
            )
        }
        val subGroupsTabTitle =
            if (musicEventsMode) "Sub-Festivals" else context.getString(R.string.stashapp_sub_groups)
        val subGroupsTab =
            remember(subGroupsFilter, subGroupsDeep, subGroupsTabTitle) {
                TabProvider(
                    subGroupsTabTitle,
                    TabType.SUB_GROUPS,
                ) { positionCallback ->
                    StashGridTab(
                        name = subGroupsTabTitle,
                        server = server,
                        initialFilter = subGroupsFilter,
                        itemOnClick = itemOnClick,
                        longClicker = longClicker,
                        composeUiConfig = uiConfig,
                        modifier = Modifier,
                        positionCallback = positionCallback,
                        subToggleLabel = subToggleLabel,
                        onSubToggleCheck = { subGroupsDeep = it },
                        subToggleChecked = subGroupsDeep,
                        onFilterChange = { subGroupsFilter = it },
                    )
                }
            }

        // Venues / stages where this festival's performances took place (GigVault only)
        var venuesFilter by rememberSaveable(saver = filterArgsSaver) {
            mutableStateOf(
                FilterArgs(
                    DataType.STUDIO,
                    objectFilter =
                        StudioFilterType(
                            scenes_filter = Optional.present(SceneFilterType(groups = groupsFunc(true))),
                            // ...or venues manually added to this festival
                            OR =
                                Optional.present(
                                    StudioFilterType(
                                        custom_fields =
                                            Optional.present(
                                                listOf(
                                                    com.github.damontecres.stashapp.util.VenueTools
                                                        .linkedVenuesCriterion(group.id),
                                                ),
                                            ),
                                    ),
                                ),
                        ),
                ),
            )
        }
        val venuesTab =
            remember(venuesFilter) {
                TabProvider(
                    context.getString(R.string.music_studios),
                    TabType.STUDIOS,
                ) { positionCallback ->
                    StashGridTab(
                        name = context.getString(R.string.music_studios),
                        server = server,
                        initialFilter = venuesFilter,
                        itemOnClick = itemOnClick,
                        longClicker = longClicker,
                        modifier = Modifier,
                        positionCallback = positionCallback,
                        subToggleLabel = null,
                        composeUiConfig = uiConfig,
                        onFilterChange = { venuesFilter = it },
                    )
                }
            }

        val uiTabs =
            getUiTabs(uiConfig.preferences.interfacePreferences.tabPreferences, DataType.GROUP)
        val tabs =
            if (musicEventsMode) {
                // GigVault: Details, Performances, Sub-Festivals, Venues (stages), Artists, Tracks, Parent Festival.
                listOf(detailsTab, scenesTab, subGroupsTab, venuesTab, performerTab, markersTab, containingGroupsTab)
                    .filter {
                        when (it.type) {
                            TabType.STUDIOS -> true
                            TabType.SUB_GROUPS -> (group.sub_group_count ?: 0) > 0 || it.type in uiTabs
                            TabType.CONTAINING_GROUPS -> group.containing_groups.isNotEmpty() || it.type in uiTabs
                            else -> it.type in uiTabs
                        }
                    }
            } else {
                listOf(
                    detailsTab,
                    scenesTab,
                    performerTab,
                    markersTab,
                    containingGroupsTab,
                    subGroupsTab,
                ).filter { it.type in uiTabs }
            }
        val title = AnnotatedString(group.name)
        LaunchedEffect(title) { onUpdateTitle?.invoke(title) }
        TabPage(
            title,
            uiConfig.preferences.interfacePreferences.rememberSelectedTab,
            tabs,
            DataType.GROUP,
            modifier,
            onUpdateTitle == null,
        )
    }
}

@Composable
fun GroupDetails(
    group: GroupData,
    tags: List<TagData>,
    uiConfig: ComposeUiConfig,
    rating100: Int,
    rating100Click: (rating100: Int) -> Unit,
    itemOnClick: ItemOnClicker<Any>,
    longClicker: LongClicker<Any>,
    modifier: Modifier = Modifier,
) {
    val navigationManager = LocalGlobalContext.current.navigationManager
    val context = LocalContext.current
    // "Director" reads as "Promoter" when the server is presented as a music/events library
    val directorLabel = musicAwareString(R.string.stashapp_director, R.string.music_promoter)
    val rows =
        buildList {
            add(TableRow.from(R.string.stashapp_date, group.date))
            add(TableRow.from(R.string.stashapp_duration, group.duration?.seconds?.toString()))
            add(
                TableRow.from(R.string.stashapp_studio, group.studio?.name) {
                    navigationManager.navigate(Destination.Item(DataType.STUDIO, group.studio!!.id))
                },
            )
            add(
                TableRow.from(directorLabel, group.director) {
                    navigationManager.navigate(
                        Destination.Filter(
                            filterArgs =
                                FilterArgs(
                                    dataType = DataType.GROUP,
                                    name = directorLabel + ": " + group.director,
                                    objectFilter = GroupFilterType(director = stringCriterion(group.director!!)),
                                ),
                        ),
                    )
                },
            )
            add(TableRow.from(R.string.edit_studio_location, com.github.damontecres.stashapp.util.VenueTools.location(group)))
            add(TableRow.from(R.string.stashapp_synopsis, group.synopsis))
        }.filterNotNull()
    val moreInfoEntries = remember(group.custom_fields) { customFieldEntries(group.custom_fields) }
    val compactHeader = rememberCompactHeader(DataType.GROUP, uiConfig)
    val compact = compactHeader.compact
    LazyColumn(modifier = modifier) {
        // Stable key so that toggling compact mode keeps focus on the toggle button (R3)
        item(key = "group_details_header") {
            CompactHeaderToggleButton(
                compact = compact,
                onClick = compactHeader.toggle,
                modifier = Modifier.padding(start = 12.dp, top = 8.dp),
            )
        }
        item(key = "group_details_rating") {
            Rating100(
                rating100 = rating100,
                uiConfig = uiConfig,
                onRatingChange = rating100Click,
                enabled = true,
                modifier =
                    Modifier
                        .height(ratingBarHeight)
                        .padding(start = 12.dp),
            )
        }
        if (group.front_image_path.isNotNullOrBlank() || group.back_image_path.isNotNullOrBlank()) {
            item {
                GroupCover(
                    groupId = group.id,
                    frontImagePath = group.front_image_path,
                    backImagePath = group.back_image_path,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }

        items(visibleDetailRows(rows, compact)) { row ->
            TableRowComposable(row)
        }
        if (!compact && tags.isNotEmpty()) {
            item {
                ItemsRow(
                    title = titleCount(R.string.stashapp_tags, tags),
                    items = tags,
                    uiConfig = uiConfig,
                    itemOnClick = itemOnClick,
                    longClicker = longClicker,
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
        }
        if (!compact) {
            moreInfoSection(moreInfoEntries)
            item {
                ItemDetailsFooter(
                    id = group.id,
                    createdAt = group.created_at.toString(),
                    updatedAt = group.updated_at.toString(),
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(top = 32.dp),
                )
            }
        }
    }
}


/**
 * The hierarchy depth used for the sub-groups tab: direct children only, or all levels
 */
internal fun subGroupsDepth(includeAllLevels: Boolean): Int = if (includeAllLevels) -1 else 1

/**
 * Returns the image path to display for a group cover, or null if there is no image at all.
 *
 * If only the back image exists, it is always shown.
 */
internal fun groupCoverPath(
    frontImagePath: String?,
    backImagePath: String?,
    showBack: Boolean,
): String? {
    val hasFront = frontImagePath.isNotNullOrBlank()
    val hasBack = backImagePath.isNotNullOrBlank()
    return when {
        hasFront && hasBack -> if (showBack) backImagePath else frontImagePath
        hasFront -> frontImagePath
        hasBack -> backImagePath
        else -> null
    }
}

/**
 * Whether the group cover can be flipped between front and back
 */
internal fun groupCoverCanFlip(
    frontImagePath: String?,
    backImagePath: String?,
): Boolean = frontImagePath.isNotNullOrBlank() && backImagePath.isNotNullOrBlank()

/**
 * A single focusable group cover. Clicking it toggles between the front and back cover if both exist.
 *
 * The focusable [Surface] stays the same instance when toggling, so focus does not move.
 */
@Composable
fun GroupCover(
    groupId: String,
    frontImagePath: String?,
    backImagePath: String?,
    modifier: Modifier = Modifier,
) {
    var showBack by rememberSaveable(groupId) { mutableStateOf(false) }
    val path = groupCoverPath(frontImagePath, backImagePath, showBack) ?: return
    val canFlip = groupCoverCanFlip(frontImagePath, backImagePath)
    val hasBack = backImagePath.isNotNullOrBlank()
    val tokens = LocalAppDesignTokens.current
    val shape = RoundedCornerShape(tokens.cardCornerRadius)
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) tokens.focusScale else 1f,
        label = "group_cover_scale",
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.fillMaxWidth(),
    ) {
        Surface(
            onClick = {
                if (canFlip) {
                    showBack = !showBack
                }
            },
            modifier =
                Modifier
                    .onFocusChanged { isFocused = it.isFocused }
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    },
            shape = shape,
            color = Color.Transparent,
            border =
                if (isFocused) {
                    BorderStroke(tokens.focusBorderWidth, tokens.focusBorder)
                } else {
                    null
                },
        ) {
            Box {
                Crossfade(
                    targetState = path,
                    animationSpec = tween(durationMillis = 300),
                    label = "group_cover",
                ) { imagePath ->
                    AsyncImage(
                        modifier =
                            Modifier.sizeIn(
                                minWidth = 160.dp,
                                minHeight = 240.dp,
                                maxHeight = 368.dp,
                            ),
                        model =
                            ImageRequest
                                .Builder(LocalContext.current)
                                .data(imagePath)
                                .crossfade(false)
                                .build(),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                    )
                }
                if (hasBack) {
                    // Non-focusable hint of what clicking will show
                    Text(
                        text =
                            stringResource(
                                if (showBack && canFlip) R.string.group_cover_hint_front else R.string.group_cover_hint_back,
                            ),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier =
                            Modifier
                                .align(Alignment.BottomStart)
                                .padding(8.dp)
                                .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(50))
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}

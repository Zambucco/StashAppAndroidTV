package com.github.damontecres.stashapp.ui.pages

import android.content.res.Configuration
import android.os.Build
import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.MutableCreationExtras
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.apollographql.apollo.api.Optional
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.StashApplication
import com.github.damontecres.stashapp.api.fragment.PerformerData
import com.github.damontecres.stashapp.api.fragment.StudioData
import com.github.damontecres.stashapp.api.fragment.TagData
import com.github.damontecres.stashapp.api.type.CircumcisedEnum
import com.github.damontecres.stashapp.api.type.CriterionModifier
import com.github.damontecres.stashapp.api.type.GalleryFilterType
import com.github.damontecres.stashapp.api.type.GroupFilterType
import com.github.damontecres.stashapp.api.type.HierarchicalMultiCriterionInput
import com.github.damontecres.stashapp.api.type.ImageFilterType
import com.github.damontecres.stashapp.api.type.MultiCriterionInput
import com.github.damontecres.stashapp.api.type.PerformerFilterType
import com.github.damontecres.stashapp.api.type.SceneFilterType
import com.github.damontecres.stashapp.api.type.SceneMarkerFilterType
import com.github.damontecres.stashapp.api.type.StringCriterionInput
import com.github.damontecres.stashapp.api.type.StudioFilterType
import com.github.damontecres.stashapp.data.DataType
import com.github.damontecres.stashapp.navigation.Destination
import com.github.damontecres.stashapp.navigation.NavigationListener
import com.github.damontecres.stashapp.navigation.NavigationManager
import com.github.damontecres.stashapp.proto.StashPreferences
import com.github.damontecres.stashapp.proto.TabType
import com.github.damontecres.stashapp.suppliers.FilterArgs
import com.github.damontecres.stashapp.ui.ComposeUiConfig
import com.github.damontecres.stashapp.ui.GlobalContext
import com.github.damontecres.stashapp.ui.LocalGlobalContext
import com.github.damontecres.stashapp.ui.LocalMusicEventsMode
import com.github.damontecres.stashapp.ui.PreviewTheme
import com.github.damontecres.stashapp.ui.compat.Button
import androidx.compose.material.icons.filled.Delete
import com.github.damontecres.stashapp.ui.components.BasicItemInfo
import com.github.damontecres.stashapp.ui.components.DeleteDialog
import com.github.damontecres.stashapp.ui.components.DialogItem
import com.github.damontecres.stashapp.ui.components.DialogPopup
import com.github.damontecres.stashapp.ui.components.EditItem
import com.github.damontecres.stashapp.ui.components.ItemDetails
import com.github.damontecres.stashapp.ui.components.ItemOnClicker
import com.github.damontecres.stashapp.ui.components.ItemsRow
import com.github.damontecres.stashapp.ui.components.LongClicker
import com.github.damontecres.stashapp.ui.components.PerformerStashBoxDialog
import com.github.damontecres.stashapp.ui.components.PerformerTaggerDialog
import com.github.damontecres.stashapp.ui.components.StashBoxQrDialog
import com.github.damontecres.stashapp.ui.components.StashGridTab
import com.github.damontecres.stashapp.ui.components.TabPage
import com.github.damontecres.stashapp.ui.components.TabProvider
import com.github.damontecres.stashapp.ui.components.TableRow
import com.github.damontecres.stashapp.ui.components.createTabFunc
import com.github.damontecres.stashapp.ui.components.filter.InputTextAction
import com.github.damontecres.stashapp.ui.components.filter.InputTextDialog
import com.github.damontecres.stashapp.ui.components.scene.AddRemove
import com.github.damontecres.stashapp.ui.components.tabFindFilter
import com.github.damontecres.stashapp.ui.musicAwareString
import com.github.damontecres.stashapp.ui.performerPreview
import com.github.damontecres.stashapp.ui.tagPreview
import com.github.damontecres.stashapp.ui.titleCount
import com.github.damontecres.stashapp.ui.tryRequestFocus
import com.github.damontecres.stashapp.ui.uiConfigPreview
import com.github.damontecres.stashapp.util.BandLineup
import com.github.damontecres.stashapp.util.BandTags
import com.github.damontecres.stashapp.util.DiscoverEngine
import com.github.damontecres.stashapp.util.DiscoverLibraryFilter
import com.github.damontecres.stashapp.util.LoggingCoroutineExceptionHandler
import com.github.damontecres.stashapp.util.MutationEngine
import com.github.damontecres.stashapp.util.PageFilterKey
import com.github.damontecres.stashapp.util.PerformerStashLink
import com.github.damontecres.stashapp.util.QueryEngine
import com.github.damontecres.stashapp.util.StashServer
import com.github.damontecres.stashapp.util.ageInYears
import com.github.damontecres.stashapp.util.getUiTabs
import com.github.damontecres.stashapp.util.isNotNullOrBlank
import com.github.damontecres.stashapp.util.isValidEditedName
import com.github.damontecres.stashapp.util.normalizeEditedName
import com.github.damontecres.stashapp.util.showSetRatingToast
import com.github.damontecres.stashapp.views.careerString
import kotlinx.coroutines.launch
import kotlin.math.floor
import kotlin.math.round
import kotlin.math.roundToInt

private const val TAG = "PerformerPage"

class PerformerDetailsViewModel(
    private val server: StashServer,
    val performerId: String,
) : ViewModel() {
    private val queryEngine = QueryEngine(server)
    private val mutationEngine = MutationEngine(server)
    private val discoverEngine = DiscoverEngine(server)
    private val exceptionHandler = LoggingCoroutineExceptionHandler(server, viewModelScope)

    private var performer: PerformerData? = null

    val loadingState = MutableLiveData<PerformerLoadingState>(PerformerLoadingState.Loading)
    val tags = MutableLiveData<List<TagData>>(listOf())
    val studios = MutableLiveData<List<StudioData>>(listOf())
    val stashLinks = MutableLiveData<List<PerformerStashLink>>(listOf())

    /**
     * The derived line-up of a band, ie. the performers it is regularly credited with. Empty unless the server is
     * presented as a music/events library.
     */
    val lineup = MutableLiveData<List<BandLineup.Member>>(listOf())

    val favorite = MutableLiveData(false)
    val rating100 = MutableLiveData(0)

    fun init(): PerformerDetailsViewModel {
        viewModelScope.launch(exceptionHandler.with("Error fetching performer")) {
            try {
                val performer = queryEngine.getPerformer(performerId)
                if (performer != null) {
                    refresh(performer)
                } else {
                    loadingState.value = PerformerLoadingState.Error
                }
            } catch (ex: Exception) {
                loadingState.value = PerformerLoadingState.Error
            }
        }
        return this
    }

    private suspend fun refresh(performer: PerformerData) {
        rating100.value = performer.rating100 ?: 0
        favorite.value = performer.favorite
        this@PerformerDetailsViewModel.performer = performer

        loadingState.value = PerformerLoadingState.Success(performer)

        viewModelScope.launch {
            stashLinks.value =
                runCatching { discoverEngine.getPerformerStashLinks(performer.id) }
                    .getOrDefault(emptyList())
        }

        tags.value = queryEngine.getTags(performer.tags.map { it.slimTagData.id })
        Log.v(TAG, "Got ${tags.value?.size} tags")

        studios.value =
            queryEngine.findStudios(
                studioFilter =
                    StudioFilterType(
                        scenes_filter =
                            Optional.present(
                                SceneFilterType(
                                    performers =
                                        Optional.present(
                                            MultiCriterionInput(
                                                value = Optional.present(listOf(performerId)),
                                                modifier = CriterionModifier.INCLUDES_ALL,
                                                excludes = Optional.absent(),
                                            ),
                                        ),
                                ),
                            ),
                    ),
            )
        Log.v(TAG, "Got ${studios.value?.size} studios")

        if (server.serverPreferences.musicEventsMode) {
            // Line-up = musicians added by hand (custom field) + those derived from the performers the band plays with
            viewModelScope.launch {
                lineup.value =
                    runCatching { BandLineup.computeWithManual(queryEngine, performer.id) }
                        .getOrElse {
                            Log.w(TAG, "Error computing line-up for ${performer.id}", it)
                            listOf()
                        }
                Log.v(TAG, "Got ${lineup.value?.size} line-up members")
            }
        }
    }

    fun addTag(id: String) = mutateTags { add(id) }

    /** Adds or removes [musician] from this band's line-up (custom field on the musician), then reloads it */
    fun setLineupMember(
        musician: PerformerData,
        add: Boolean,
        onDone: (changed: Boolean) -> Unit,
    ) {
        val band = performer ?: return
        viewModelScope.launch(exceptionHandler.with("Error updating line-up")) {
            val changed = BandLineup.setMembership(server, musician, band.id, add)
            lineup.value = BandLineup.computeWithManual(queryEngine, band.id)
            onDone(changed)
        }
    }

    fun removeTag(id: String) = mutateTags { remove(id) }

    private fun mutateTags(mutator: MutableList<String>.() -> Unit) {
        val ids = tags.value?.map { it.id }
        ids?.let {
            val mutable = it.toMutableList()
            mutator.invoke(mutable)
            viewModelScope.launch(exceptionHandler) {
                val newPerformer = mutationEngine.updatePerformer(performerId, tagIds = mutable)
                if (newPerformer != null) {
                    refresh(newPerformer)
                }
            }
        }
    }

    fun updateRating(rating100: Int) {
        viewModelScope.launch(exceptionHandler) {
            val newRating =
                mutationEngine.updatePerformer(performerId, rating100 = rating100)?.rating100 ?: 0
            this@PerformerDetailsViewModel.rating100.value = newRating
            showSetRatingToast(StashApplication.getApplication(), newRating)
        }
    }

    fun toggleFavorite() {
        viewModelScope.launch(exceptionHandler) {
            val newFavorite =
                mutationEngine
                    .updatePerformer(
                        performerId,
                        favorite = !favorite.value!!,
                    )?.favorite
            this@PerformerDetailsViewModel.favorite.value = newFavorite
        }
    }

    fun updateName(
        newName: String,
        onResult: ((Boolean) -> Unit)? = null,
    ) {
        val normalized = normalizeEditedName(newName)
        if (normalized == null) {
            onResult?.invoke(false)
            return
        }
        viewModelScope.launch(exceptionHandler) {
            val updated = mutationEngine.updatePerformer(performerId, name = normalized)
            if (updated != null) {
                refresh(updated)
                onResult?.invoke(true)
            } else {
                onResult?.invoke(false)
            }
        }
    }

    fun deletePerformer(onDeleted: (Boolean) -> Unit) {
        loadingState.value = PerformerLoadingState.Loading
        viewModelScope.launch(exceptionHandler) {
            val success = mutationEngine.deletePerformer(performerId)
            onDeleted(success)
            if (!success) {
                performer?.let { loadingState.value = PerformerLoadingState.Success(it) }
            }
        }
    }

    companion object {
        val SERVER_KEY = object : CreationExtras.Key<StashServer> {}
        val PERFORMER_ID_KEY = object : CreationExtras.Key<String> {}
        val Factory: ViewModelProvider.Factory =
            viewModelFactory {
                initializer {
                    val server = this[SERVER_KEY]!!
                    val performerId = this[PERFORMER_ID_KEY]!!
                    PerformerDetailsViewModel(server, performerId).init()
                }
            }
    }
}

sealed class PerformerLoadingState {
    data object Loading : PerformerLoadingState()

    data object Error : PerformerLoadingState()

    data class Success(
        val performer: PerformerData,
    ) : PerformerLoadingState()
}

@Composable
fun PerformerPage(
    server: StashServer,
    id: String,
    itemOnClick: ItemOnClicker<Any>,
    longClicker: LongClicker<Any>,
    uiConfig: ComposeUiConfig,
    modifier: Modifier = Modifier,
    onUpdateTitle: ((AnnotatedString) -> Unit)? = null,
) {
    val viewModel =
        ViewModelProvider.create(
            LocalViewModelStoreOwner.current!!,
            PerformerDetailsViewModel.Factory,
            MutableCreationExtras().apply {
                set(PerformerDetailsViewModel.SERVER_KEY, server)
                set(PerformerDetailsViewModel.PERFORMER_ID_KEY, id)
            },
        )[PerformerDetailsViewModel::class]
    val loadingState by viewModel.loadingState.observeAsState()
    val tags by viewModel.tags.observeAsState(listOf())
    val studios by viewModel.studios.observeAsState(listOf())
    val lineup by viewModel.lineup.observeAsState(listOf())
    val stashLinks by viewModel.stashLinks.observeAsState(listOf())
    val favorite by viewModel.favorite.observeAsState(false)
    val rating100 by viewModel.rating100.observeAsState(0)
    val context = LocalContext.current
    val navigationManager = LocalGlobalContext.current.navigationManager
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showTaggerDialog by remember { mutableStateOf(false) }
    var wasTaggerOpen by remember { mutableStateOf(false) }
    val tagButtonFocusRequester = remember { FocusRequester() }
    var showStashBoxDialog by remember { mutableStateOf(false) }
    var showEditNameDialog by remember { mutableStateOf(false) }
    // GigVault: pick a musician to add to this band's line-up
    var showAddMemberDialog by remember { mutableStateOf(false) }
    fun lineupToast(musician: PerformerData, add: Boolean, changed: Boolean) {
        val band = (loadingState as? PerformerLoadingState.Success)?.performer?.name.orEmpty()
        val res =
            when {
                !changed && add -> R.string.lineup_already_member
                !changed -> R.string.lineup_not_manual_member
                add -> R.string.lineup_member_added
                else -> R.string.lineup_member_removed
            }
        Toast.makeText(context, context.getString(res, musician.name, band), Toast.LENGTH_SHORT).show()
    }
    val removeMember = { musician: PerformerData ->
        viewModel.setLineupMember(musician, add = false) { changed -> lineupToast(musician, false, changed) }
    }
    val missingScenesFocusRequester = remember { FocusRequester() }
    val toStashDbFocusRequester = remember { FocusRequester() }
    var showMissingScenesDialog by remember { mutableStateOf(false) }
    var showQrDialog by remember { mutableStateOf(false) }
    // Set when a header dialog is dismissed so focus returns to the button that opened it (R1)
    var focusReturnTarget by remember { mutableStateOf<FocusRequester?>(null) }

    LaunchedEffect(focusReturnTarget) {
        focusReturnTarget?.let {
            it.tryRequestFocus()
            focusReturnTarget = null
        }
    }

    LaunchedEffect(showTaggerDialog) {
        if (showTaggerDialog) {
            wasTaggerOpen = true
        } else if (wasTaggerOpen) {
            wasTaggerOpen = false
            tagButtonFocusRequester.tryRequestFocus()
        }
    }

    when (val state = loadingState) {
        PerformerLoadingState.Error -> {
            Text(
                "Error",
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        PerformerLoadingState.Loading -> {
            Text(
                "Loading...",
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        is PerformerLoadingState.Success -> {
            PerformerDetailsPage(
                server = server,
                perf = state.performer,
                tags = tags,
                studios = studios,
                lineup = lineup,
                onRemoveLineupMember = { musician -> removeMember(musician) },
                uiConfig = uiConfig,
                favorite = favorite,
                onFavoriteClick = viewModel::toggleFavorite,
                rating100 = rating100,
                onRatingChange = viewModel::updateRating,
                itemOnClick = itemOnClick,
                longClicker = longClicker,
                onUpdateTitle = onUpdateTitle,
                onEdit = { edit ->
                    if (edit.dataType == DataType.TAG) {
                        if (edit.action == AddRemove.ADD) {
                            viewModel.addTag(edit.id)
                        } else {
                            viewModel.removeTag(edit.id)
                        }
                    }
                },
                onDelete = { showDeleteDialog = true },
                onTagClick = { showTaggerDialog = true },
                tagButtonFocusRequester = tagButtonFocusRequester,
                stashLinks = stashLinks,
                onStashBoxClick = if (stashLinks.isNotEmpty() && !uiConfig.hideAdultContent) { { showStashBoxDialog = true } } else null,
                onEditNameClick = { showEditNameDialog = true },
                extraHeaderButtons =
                    if (uiConfig.musicEventsMode &&
                        uiConfig.readOnlyModeDisabled &&
                        BandTags.isBand(state.performer, server.serverPreferences.bandTagName)
                    ) {
                        {
                            Button(onClick = { showAddMemberDialog = true }) {
                                Text(stringResource(R.string.lineup_add_musician))
                            }
                        }
                    } else if (stashLinks.isNotEmpty() && !uiConfig.hideAdultContent) {
                        {
                            PerformerStashLinkButtons(
                                onMissingScenesClick = { showMissingScenesDialog = true },
                                onToStashDbClick = { showQrDialog = true },
                                missingScenesFocusRequester = missingScenesFocusRequester,
                                toStashDbFocusRequester = toStashDbFocusRequester,
                            )
                        }
                    } else {
                        null
                    },
                modifier = modifier.fillMaxSize(),
            )
            if (showAddMemberDialog) {
                SearchForDialog(
                    show = true,
                    dataType = DataType.PERFORMER,
                    onItemClick = { item ->
                        showAddMemberDialog = false
                        val musician = item as? PerformerData
                        if (musician != null && musician.id != state.performer.id) {
                            viewModel.setLineupMember(musician, add = true) { changed -> lineupToast(musician, true, changed) }
                        }
                    },
                    onDismissRequest = { showAddMemberDialog = false },
                    uiConfig = uiConfig,
                    dialogTitle = stringResource(R.string.lineup_add_musician_to, state.performer.name),
                    allowCreate = true,
                )
            }
            if (showEditNameDialog) {
                InputTextDialog(
                    onDismissRequest = { showEditNameDialog = false },
                    action =
                        InputTextAction(
                            title = stringResource(R.string.edit_performer_name),
                            value = state.performer.name,
                            keyboardType = KeyboardType.Text,
                            isValid = ::isValidEditedName,
                            onSubmit = { newName ->
                                viewModel.updateName(newName) { ok ->
                                    Toast
                                        .makeText(
                                            context,
                                            context.getString(
                                                if (ok) {
                                                    R.string.performer_name_updated
                                                } else {
                                                    R.string.error_updating_performer_name
                                                },
                                            ),
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                }
                            },
                        ),
                )
            }
            if (showStashBoxDialog && stashLinks.isNotEmpty()) {
                PerformerStashBoxDialog(
                    server = server,
                    performerName = state.performer.name,
                    performerLinks = stashLinks,
                    onOpenLocalScene = { sceneId ->
                        showStashBoxDialog = false
                        navigationManager.navigate(Destination.Item(DataType.SCENE, sceneId))
                    },
                    onDismissRequest = { showStashBoxDialog = false },
                )
            }
            if (showMissingScenesDialog && stashLinks.isNotEmpty()) {
                PerformerStashBoxDialog(
                    server = server,
                    performerName = state.performer.name,
                    performerLinks = stashLinks,
                    initialLibraryFilter = DiscoverLibraryFilter.MISSING,
                    onOpenLocalScene = { sceneId ->
                        showMissingScenesDialog = false
                        navigationManager.navigate(Destination.Item(DataType.SCENE, sceneId))
                    },
                    onDismissRequest = {
                        showMissingScenesDialog = false
                        focusReturnTarget = missingScenesFocusRequester
                    },
                )
            }
            if (showQrDialog && stashLinks.isNotEmpty()) {
                StashBoxQrDialog(
                    links = stashLinks,
                    onDismissRequest = {
                        showQrDialog = false
                        focusReturnTarget = toStashDbFocusRequester
                    },
                )
            }
            if (showTaggerDialog) {
                PerformerTaggerDialog(
                    server = server,
                    performer = state.performer,
                    onDismissRequest = { showTaggerDialog = false },
                    onApplied = { viewModel.init() },
                )
            }
            if (showDeleteDialog) {
                DeleteDialog(
                    onDismissRequest = { showDeleteDialog = false },
                    dataType = DataType.PERFORMER,
                    name = state.performer.name,
                    files = emptyList(),
                    showFileOptions = false,
                    onDeleteConfirm = { _, _ ->
                        showDeleteDialog = false
                        viewModel.deletePerformer { deleted ->
                            if (deleted) {
                                Toast
                                    .makeText(
                                        context,
                                        context.getString(R.string.stashapp_actions_delete) + ": ${state.performer.name}",
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                navigationManager.goBack()
                            } else {
                                Toast
                                    .makeText(
                                        context,
                                        context.getString(R.string.error_deleting_performer),
                                        Toast.LENGTH_SHORT,
                                    ).show()
                            }
                        }
                    },
                )
            }
        }

        null -> {}
    }
}

@Composable
fun PerformerDetailsPage(
    server: StashServer,
    perf: PerformerData,
    tags: List<TagData>,
    studios: List<StudioData>,
    lineup: List<BandLineup.Member> = emptyList(),
    onRemoveLineupMember: ((PerformerData) -> Unit)? = null,
    uiConfig: ComposeUiConfig,
    favorite: Boolean,
    onFavoriteClick: () -> Unit,
    rating100: Int,
    onRatingChange: (Int) -> Unit,
    itemOnClick: ItemOnClicker<Any>,
    longClicker: LongClicker<Any>,
    onEdit: (EditItem) -> Unit,
    modifier: Modifier = Modifier,
    onDelete: (() -> Unit)? = null,
    onTagClick: (() -> Unit)? = null,
    tagButtonFocusRequester: FocusRequester? = null,
    stashLinks: List<PerformerStashLink> = emptyList(),
    onStashBoxClick: (() -> Unit)? = null,
    onEditNameClick: (() -> Unit)? = null,
    onUpdateTitle: ((AnnotatedString) -> Unit)? = null,
    extraHeaderButtons: (@Composable RowScope.() -> Unit)? = null,
) {
    var dialogParams by remember { mutableStateOf<DialogParams?>(null) }

    val performers =
        Optional.present(
            MultiCriterionInput(
                value = Optional.present(listOf(perf.id)),
                modifier = CriterionModifier.INCLUDES_ALL,
            ),
        )
    val uiTabs =
        getUiTabs(uiConfig.preferences.interfacePreferences.tabPreferences, DataType.PERFORMER)
    val createTab = createTabFunc(server, itemOnClick, longClicker, uiConfig)
    val tabs =
        listOf(
            TabProvider(stringResource(R.string.stashapp_details), TabType.DETAILS) {
                PerformerDetails(
                    perf = perf,
                    tags = tags,
                    studios = studios,
                    lineup = lineup,
                    onRemoveLineupMember = onRemoveLineupMember,
                    favorite = favorite,
                    favoriteClick = onFavoriteClick,
                    rating100 = rating100,
                    rating100Click = onRatingChange,
                    uiConfig = uiConfig,
                    itemOnClick = itemOnClick,
                    longClicker = longClicker,
                    onShowDialog = { dialogParams = it },
                    onEdit = onEdit,
                    onDelete = onDelete,
                    onTagClick = onTagClick,
                    tagButtonFocusRequester = tagButtonFocusRequester,
                    stashLinks = stashLinks,
                    onStashBoxClick = onStashBoxClick,
                    onEditNameClick = onEditNameClick,
                    extraHeaderButtons = extraHeaderButtons,
                    modifier = Modifier.fillMaxSize(),
                )
            },
            createTab(
                FilterArgs(
                    dataType = DataType.SCENE,
                    findFilter = tabFindFilter(server, PageFilterKey.PERFORMER_SCENES),
                    objectFilter = SceneFilterType(performers = performers),
                ),
            ),
            createTab(
                FilterArgs(
                    dataType = DataType.GALLERY,
                    findFilter = tabFindFilter(server, PageFilterKey.PERFORMER_GALLERIES),
                    objectFilter = GalleryFilterType(performers = performers),
                ),
            ),
            createTab(
                FilterArgs(
                    dataType = DataType.IMAGE,
                    findFilter = tabFindFilter(server, PageFilterKey.PERFORMER_IMAGES),
                    objectFilter = ImageFilterType(performers = performers),
                ),
            ),
            createTab(
                FilterArgs(
                    dataType = DataType.GROUP,
                    findFilter = tabFindFilter(server, PageFilterKey.PERFORMER_GROUPS),
                    objectFilter = GroupFilterType(performers = performers),
                ),
            ),
            createTab(
                FilterArgs(
                    dataType = DataType.MARKER,
                    findFilter = null,
                    objectFilter = SceneMarkerFilterType(performers = performers),
                ),
            ),
            TabProvider(
                musicAwareString(R.string.stashapp_appears_with, R.string.music_performs_with),
                TabType.APPEARS_WITH,
            ) {
                val context = LocalContext.current
                val navigationManager = LocalGlobalContext.current.navigationManager
                StashGridTab(
                    name = musicAwareString(R.string.stashapp_appears_with, R.string.music_performs_with),
                    server = server,
                    initialFilter =
                        FilterArgs(
                            dataType = DataType.PERFORMER,
                            findFilter =
                                tabFindFilter(
                                    server,
                                    PageFilterKey.PERFORMER_APPEARS_WITH,
                                ),
                            objectFilter = PerformerFilterType(performers = performers),
                        ),
                    itemOnClick = itemOnClick,
                    longClicker = { item, _ ->
                        item as PerformerData
                        val dialogItems =
                            listOf(
                                DialogItem(context.getString(R.string.go_to), Icons.Default.Info) {
                                    itemOnClick.onClick(item, null)
                                },
                                DialogItem(
                                    context.getString(R.string.scenes_together),
                                    Icons.Default.Person,
                                ) {
                                    val performerIds = listOf(perf.id, item.id)
                                    val name = "${perf.name} & ${item.name}"
                                    val filter =
                                        FilterArgs(
                                            dataType = DataType.SCENE,
                                            name = name,
                                            objectFilter =
                                                SceneFilterType(
                                                    performers =
                                                        Optional.present(
                                                            MultiCriterionInput(
                                                                value =
                                                                    Optional.present(
                                                                        performerIds,
                                                                    ),
                                                                modifier = CriterionModifier.INCLUDES_ALL,
                                                            ),
                                                        ),
                                                ),
                                        )
                                    navigationManager.navigate(
                                        Destination.Filter(
                                            filterArgs = filter,
                                            false,
                                        ),
                                    )
                                },
                            )
                        dialogParams = DialogParams(true, item.name, dialogItems)
                    },
                    composeUiConfig = uiConfig,
                    onFilterChange = {},
                    modifier = Modifier,
                )
            },
        )
            .filter { it.type in uiTabs }
            .let { allTabs ->
                if (uiConfig.musicEventsMode) {
                    // For a band/artist, the festivals it played and the line-up are the most useful tabs,
                    // so keep them near the top instead of after galleries/images
                    val musicOrder =
                        listOf(
                            TabType.DETAILS,
                            TabType.SCENES,
                            TabType.GROUPS,
                            TabType.APPEARS_WITH,
                            TabType.MARKERS,
                            TabType.GALLERIES,
                            TabType.IMAGES,
                        )
                    allTabs.sortedBy { tab ->
                        musicOrder.indexOf(tab.type).let { index -> if (index < 0) musicOrder.size else index }
                    }
                } else {
                    allTabs
                }
            }
    val title =
        buildAnnotatedString {
            withStyle(SpanStyle(color = Color.White, fontSize = 40.sp)) {
                append(perf.name)
            }
            if (perf.disambiguation.isNotNullOrBlank()) {
                withStyle(SpanStyle(color = Color.LightGray, fontSize = 24.sp)) {
                    append(" ")
                    append(perf.disambiguation)
                }
            }
        }
    LaunchedEffect(title) { onUpdateTitle?.invoke(title) }

    TabPage(
        title,
        uiConfig.preferences.interfacePreferences.rememberSelectedTab,
        tabs,
        DataType.PERFORMER,
        modifier,
        showTitle = onUpdateTitle == null,
    )
    dialogParams?.let {
        DialogPopup(
            showDialog = true,
            title = it.title,
            dialogItems = it.items,
            onDismissRequest = { dialogParams = null },
            dismissOnClick = true,
            waitToLoad = true,
            properties = DialogProperties(),
        )
    }
}

fun stringCriterion(
    value: String,
    modifier: CriterionModifier = CriterionModifier.EQUALS,
) = Optional.present(
    StringCriterionInput(
        value = value,
        modifier = modifier,
    ),
)

@Composable
fun PerformerDetails(
    perf: PerformerData,
    tags: List<TagData>,
    studios: List<StudioData>,
    lineup: List<BandLineup.Member> = emptyList(),
    onRemoveLineupMember: ((PerformerData) -> Unit)? = null,
    favorite: Boolean,
    favoriteClick: () -> Unit,
    rating100: Int,
    rating100Click: (rating100: Int) -> Unit,
    uiConfig: ComposeUiConfig,
    itemOnClick: ItemOnClicker<Any>,
    longClicker: LongClicker<Any>,
    onShowDialog: (DialogParams) -> Unit,
    onEdit: (EditItem) -> Unit,
    modifier: Modifier = Modifier,
    onDelete: (() -> Unit)? = null,
    onTagClick: (() -> Unit)? = null,
    tagButtonFocusRequester: FocusRequester? = null,
    stashLinks: List<PerformerStashLink> = emptyList(),
    onStashBoxClick: (() -> Unit)? = null,
    onEditNameClick: (() -> Unit)? = null,
    extraHeaderButtons: (@Composable RowScope.() -> Unit)? = null,
) {
    val navigationManager = LocalGlobalContext.current.navigationManager
    val context = LocalContext.current
    val navigateTo =
        { stringId: Int, value: String, perfFilter: PerformerFilterType ->
            navigationManager.navigate(
                Destination.Filter(
                    filterArgs =
                        FilterArgs(
                            DataType.PERFORMER,
                            name = context.getString(stringId) + ": " + value,
                            objectFilter = perfFilter,
                        ),
                ),
            )
        }

    val musicEventsMode = LocalMusicEventsMode.current
    val tableRows =
        remember(perf, stashLinks, onStashBoxClick, uiConfig.hideAdultContent, musicEventsMode) {
            buildList {
                // Stash-box links are adult content site links, so they are hidden in music/events mode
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
                if (perf.alias_list.isNotEmpty()) {
                    add(
                        TableRow.from(
                            context,
                            R.string.stashapp_aliases,
                            perf.alias_list.joinToString(", "),
                        ),
                    )
                }
                if (!perf.birthdate.isNullOrBlank()) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        val age = perf.ageInYears.toString()
                        add(
                            TableRow.from(
                                context,
                                R.string.stashapp_age,
                                "$age (${perf.birthdate})",
                            ),
                        )
                    }
                }
                add(TableRow.from(context, R.string.stashapp_death_date, perf.death_date))
                add(
                    TableRow.from(
                        context,
                        if (musicEventsMode) R.string.music_active_years else R.string.stashapp_career_length,
                        perf.careerString,
                    ),
                )
                add(
                    TableRow.from(context, R.string.stashapp_country, perf.country) {
                        navigateTo(
                            R.string.stashapp_country,
                            perf.country!!,
                            PerformerFilterType(country = stringCriterion(perf.country)),
                        )
                    },
                )
                if (!uiConfig.hideAdultContent) {
                    add(
                        TableRow.from(context, R.string.stashapp_ethnicity, perf.ethnicity) {
                            navigateTo(
                                R.string.stashapp_ethnicity,
                                perf.ethnicity!!,
                                PerformerFilterType(ethnicity = stringCriterion(perf.ethnicity)),
                            )
                        },
                    )
                    add(
                        TableRow.from(context, R.string.stashapp_hair_color, perf.hair_color) {
                            navigateTo(
                                R.string.stashapp_hair_color,
                                perf.hair_color!!,
                                PerformerFilterType(hair_color = stringCriterion(perf.hair_color)),
                            )
                        },
                    )
                    add(
                        TableRow.from(context, R.string.stashapp_eye_color, perf.eye_color) {
                            navigateTo(
                                R.string.stashapp_eye_color,
                                perf.eye_color!!,
                                PerformerFilterType(eye_color = stringCriterion(perf.eye_color)),
                            )
                        },
                    )
                }
                if (perf.height_cm != null) {
                    val feet = floor(perf.height_cm / 30.48).toInt()
                    val inches = (perf.height_cm / 2.54 - feet * 12).roundToInt()
                    add(
                        TableRow.from(
                            context,
                            R.string.stashapp_height,
                            "${perf.height_cm} cm ($feet'$inches\")",
                        ),
                    )
                }
                if (!uiConfig.hideAdultContent) {
                    if (perf.weight != null) {
                        val pounds = (perf.weight * 2.2).roundToInt()
                        add(
                            TableRow.from(
                                context,
                                R.string.stashapp_weight,
                                "${perf.weight} kg ($pounds lbs)",
                            ),
                        )
                    }
                    if (perf.penis_length != null) {
                        val inches = round(perf.penis_length / 2.54 * 100) / 100
                        add(
                            TableRow.from(
                                context,
                                R.string.stashapp_penis_length,
                                "${perf.penis_length} cm ($inches\")",
                            ),
                        )
                    }
                    val circString =
                        when (perf.circumcised) {
                            CircumcisedEnum.CUT -> context.getString(R.string.stashapp_circumcised_types_CUT)
                            CircumcisedEnum.UNCUT -> context.getString(R.string.stashapp_circumcised_types_UNCUT)
                            CircumcisedEnum.UNKNOWN__, null -> null
                        }
                    add(TableRow.from(context, R.string.stashapp_circumcised, circString))

                    add(TableRow.from(context, R.string.stashapp_tattoos, perf.tattoos))
                    add(TableRow.from(context, R.string.stashapp_piercings, perf.piercings))
                }
            }.filterNotNull()
        }
    ItemDetails(
        uiConfig = uiConfig,
        imageUrl = perf.image_path,
        tableRows = tableRows,
        itemOnClick = itemOnClick,
        longClicker = longClicker,
        modifier = modifier,
        favorite = favorite,
        favoriteClick = favoriteClick,
        rating100 = rating100,
        rating100Click = rating100Click,
        basicItemInfo = BasicItemInfo(perf.id, perf.created_at, perf.updated_at),
        tags = tags,
        onEdit = onEdit,
        onDelete = onDelete,
        onTagClick = onTagClick,
        tagButtonFocusRequester = tagButtonFocusRequester,
        stashBoxLabel = stashLinks.firstOrNull()?.boxName,
        onStashBoxClick = onStashBoxClick,
        extraEditItems =
            if (onEditNameClick != null) {
                listOf(
                    DialogItem(
                        context.getString(R.string.edit_performer_name),
                        Icons.Default.Edit,
                        onClick = onEditNameClick,
                    ),
                )
            } else {
                emptyList()
            },
        editableTypes = setOf(DataType.TAG),
        customFields = perf.custom_fields,
        dataType = DataType.PERFORMER,
        extraHeaderButtons = extraHeaderButtons,
        // A band's line-up goes at the top, above genres
        topContent = {
            if (lineup.isNotEmpty()) {
                item {
                    ItemsRow(
                        title = titleCount(R.string.music_lineup, lineup),
                        items = lineup.map { it.performer },
                        uiConfig = uiConfig,
                        itemOnClick = itemOnClick,
                        longClicker = { item, _ ->
                            item as PerformerData
                            val performances = lineup.firstOrNull { it.performer.id == item.id }?.performances ?: 0
                            val togetherFilter =
                                FilterArgs(
                                    dataType = DataType.SCENE,
                                    name = "${perf.name} & ${item.name}",
                                    objectFilter =
                                        SceneFilterType(
                                            performers =
                                                Optional.present(
                                                    MultiCriterionInput(
                                                        value = Optional.present(listOf(perf.id, item.id)),
                                                        modifier = CriterionModifier.INCLUDES_ALL,
                                                    ),
                                                ),
                                        ),
                                )
                            val dialogItems =
                                listOf(
                                    DialogItem(
                                        context.getString(R.string.go_to),
                                        Icons.Default.Info,
                                    ) {
                                        itemOnClick.onClick(item, null)
                                    },
                                    DialogItem(
                                        context.getString(
                                            if (uiConfig.musicEventsMode) R.string.music_scenes else R.string.stashapp_scenes,
                                        ),
                                        Icons.Default.PlayArrow,
                                    ) {
                                        navigationManager.navigate(
                                            Destination.Filter(
                                                filterArgs = togetherFilter,
                                                false,
                                            ),
                                        )
                                    },
                                ) +
                                    if (onRemoveLineupMember != null && lineup.any { it.performer.id == item.id && it.manual }) {
                                        listOf(
                                            DialogItem(
                                                context.getString(R.string.lineup_remove_musician),
                                                Icons.Default.Delete,
                                            ) {
                                                onRemoveLineupMember(item)
                                            },
                                        )
                                    } else {
                                        emptyList()
                                    }
                            onShowDialog.invoke(
                                DialogParams(
                                    true,
                                    context.getString(R.string.music_lineup_member_title, item.name, performances),
                                    dialogItems,
                                ),
                            )
                        },
                        modifier = Modifier.animateItem(),
                    )
                }
            }
            },
    ) {
        if (studios.isNotEmpty()) {
            item {
                ItemsRow(
                    title =
                        titleCount(
                            if (uiConfig.musicEventsMode) R.string.music_studios else R.string.stashapp_studios,
                            studios,
                        ),
                    items = studios,
                    uiConfig = uiConfig,
                    itemOnClick = itemOnClick,
                    longClicker = { item, _ ->
                        item as StudioData
                        val dialogItems =
                            listOf(
                                DialogItem(
                                    context.getString(R.string.go_to),
                                    Icons.Default.Info,
                                ) {
                                    itemOnClick.onClick(item, null)
                                },
                                DialogItem(
                                    context.getString(
                                        if (uiConfig.musicEventsMode) R.string.music_scenes else R.string.stashapp_scenes,
                                    ),
                                    Icons.Default.PlayArrow,
                                ) {
                                    val filter = performerStudioFilter(perf, item)
                                    navigationManager.navigate(
                                        Destination.Filter(
                                            filterArgs = filter,
                                            false,
                                        ),
                                    )
                                },
                            )
                        onShowDialog.invoke(DialogParams(true, item.name, dialogItems))
                    },
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }
}

@Preview(device = "id:tv_1080p", uiMode = Configuration.UI_MODE_TYPE_TELEVISION)
@Composable
private fun PerformerDetailsPreview() {
    val performer = performerPreview
    val itemOnClick =
        ItemOnClicker<Any> { item, filterAndPosition ->
        }
    val longClicker =
        LongClicker<Any> { item, filterAndPosition ->
        }
    PreviewTheme {
        CompositionLocalProvider(
            LocalGlobalContext provides
                GlobalContext(
                    StashServer("http://0.0.0.0", null),
                    object : NavigationManager {
                        override var previousDestination: Destination?
                            get() = null
                            set(value) {}

                        override fun navigate(destination: Destination) {
                        }

                        override fun goBack() {
                        }

                        override fun goToMain() {
                        }

                        override fun clearPinFragment() {
                        }

                        override fun addListener(listener: NavigationListener) {
                        }
                    },
                    StashPreferences.getDefaultInstance(),
                ),
        ) {
            PerformerDetails(
                perf = performer,
                tags = listOf(tagPreview, tagPreview.copy(id = "723")),
                studios = listOf(),
                favorite = performer.favorite,
                favoriteClick = {},
                rating100 = performer.rating100 ?: 0,
                rating100Click = {},
                uiConfig = uiConfigPreview,
                itemOnClick = itemOnClick,
                longClicker = longClicker,
                onShowDialog = {},
                onEdit = {},
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(color = MaterialTheme.colorScheme.background),
            )
        }
    }
}

private fun performerStudioFilter(
    perf: PerformerData,
    studio: StudioData,
) = FilterArgs(
    dataType = DataType.SCENE,
    name = "${studio.name} & ${perf.name}",
    findFilter = null,
    objectFilter =
        SceneFilterType(
            performers =
                Optional.present(
                    MultiCriterionInput(
                        value =
                            Optional.presentIfNotNull(
                                listOf(
                                    perf.id,
                                ),
                            ),
                        modifier = CriterionModifier.INCLUDES,
                    ),
                ),
            studios =
                Optional.present(
                    HierarchicalMultiCriterionInput(
                        value =
                            Optional.present(
                                listOf(
                                    studio.id,
                                ),
                            ),
                        modifier = CriterionModifier.EQUALS,
                    ),
                ),
        ),
)

/**
 * The "Missing scenes" and "To StashDB" header buttons, shown only for performers with stash-box links
 */
@Composable
fun PerformerStashLinkButtons(
    onMissingScenesClick: () -> Unit,
    onToStashDbClick: () -> Unit,
    missingScenesFocusRequester: FocusRequester,
    toStashDbFocusRequester: FocusRequester,
) {
    Button(
        onClick = onMissingScenesClick,
        contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
        modifier = Modifier.focusRequester(missingScenesFocusRequester),
    ) {
        Icon(
            imageVector = Icons.Default.Warning,
            contentDescription = null,
        )
        Spacer(Modifier.size(8.dp))
        Text(
            text = stringResource(R.string.performer_missing_scenes),
            style = MaterialTheme.typography.titleSmall,
        )
    }
    Button(
        onClick = onToStashDbClick,
        contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
        modifier = Modifier.focusRequester(toStashDbFocusRequester),
    ) {
        Icon(
            imageVector = Icons.Default.Share,
            contentDescription = null,
        )
        Spacer(Modifier.size(8.dp))
        Text(
            text = stringResource(R.string.to_stashdb),
            style = MaterialTheme.typography.titleSmall,
        )
    }
}

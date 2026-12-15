package com.github.damontecres.stashapp.ui.components

import android.content.Context
import android.util.Log
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.StashApplication
import com.github.damontecres.stashapp.api.fragment.FullSceneData
import com.github.damontecres.stashapp.api.fragment.GalleryData
import com.github.damontecres.stashapp.api.fragment.GroupData
import com.github.damontecres.stashapp.api.fragment.ImageData
import com.github.damontecres.stashapp.api.fragment.MarkerData
import com.github.damontecres.stashapp.api.fragment.PerformerData
import com.github.damontecres.stashapp.api.fragment.SlimSceneData
import com.github.damontecres.stashapp.api.fragment.StashData
import com.github.damontecres.stashapp.api.fragment.StudioData
import com.github.damontecres.stashapp.api.fragment.TagData
import com.github.damontecres.stashapp.api.type.ImageFilterType
import com.github.damontecres.stashapp.data.DataType
import com.github.damontecres.stashapp.filter.extractTitle
import com.github.damontecres.stashapp.navigation.Destination
import com.github.damontecres.stashapp.navigation.FilterAndPosition
import com.github.damontecres.stashapp.navigation.NavigationManager
import com.github.damontecres.stashapp.playback.PlaybackMode
import com.github.damontecres.stashapp.ui.components.filter.InputTextAction
import com.github.damontecres.stashapp.ui.pages.DialogParams
import com.github.damontecres.stashapp.ui.pages.MAX_PLAYLIST_SIZE
import com.github.damontecres.stashapp.ui.tryRequestFocus
import com.github.damontecres.stashapp.util.MutationEngine
import com.github.damontecres.stashapp.util.NameMatch
import com.github.damontecres.stashapp.util.PerformerImageTargetAction
import com.github.damontecres.stashapp.util.QueryEngine
import com.github.damontecres.stashapp.util.RightClickPickerRequest
import com.github.damontecres.stashapp.util.StashCoroutineExceptionHandler
import com.github.damontecres.stashapp.util.WebLookup
import com.github.damontecres.stashapp.util.BandTags
import androidx.compose.material.icons.filled.Add
import kotlin.coroutines.cancellation.CancellationException
import com.github.damontecres.stashapp.util.SceneWatchOverlay
import com.github.damontecres.stashapp.util.SceneWatchStateStore
import com.github.damontecres.stashapp.util.StashServer
import com.github.damontecres.stashapp.util.VenueTools
import com.github.damontecres.stashapp.util.appendUniqueId
import com.github.damontecres.stashapp.util.formatMarkerJumpLabel
import com.github.damontecres.stashapp.util.isFavourite
import com.github.damontecres.stashapp.util.isInProgress
import com.github.damontecres.stashapp.util.isNotNullOrBlank
import com.github.damontecres.stashapp.util.isSceneInProgress
import com.github.damontecres.stashapp.util.isValidEditedName
import com.github.damontecres.stashapp.util.isWatched
import com.github.damontecres.stashapp.util.launchGenerateSubtitles
import com.github.damontecres.stashapp.util.mergeUniquePerformers
import com.github.damontecres.stashapp.util.needsUpscaling
import com.github.damontecres.stashapp.util.readOnlyModeEnabled
import com.github.damontecres.stashapp.util.resolvePerformerImageAction
import com.github.damontecres.stashapp.util.resume_position
import com.github.damontecres.stashapp.util.toLongMilliseconds
import com.github.damontecres.stashapp.util.toggleSceneFavourite
import com.github.damontecres.stashapp.util.toggleSceneNeedsUpscaling
import com.github.damontecres.stashapp.views.durationToString
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicInteger
import kotlin.time.Duration.Companion.seconds

fun interface LongClicker<T> {
    fun longClick(
        item: T,
        filterAndPosition: FilterAndPosition?,
    )

    /**
     * Same as [longClick], but the caller can prepend context-specific actions (e.g. the slideshow's
     * "Chapters…" entry) to the top of the action dialog. Implementations that don't build a dialog
     * ignore [extraTopItems].
     */
    fun longClick(
        item: T,
        filterAndPosition: FilterAndPosition?,
        extraTopItems: List<DialogItem>,
    ) = longClick(item, filterAndPosition)
}

/**
 * Remembers which card opened the shared long-click action dialog (via long-press or the Menu key)
 * so focus can be returned to that card when the dialog is dismissed (roadmap rule R1).
 */
class LastActionOrigin {
    private var origin: FocusRequester? = null

    fun record(focusRequester: FocusRequester) {
        origin = focusRequester
    }

    /**
     * Forget the origin, but only if it is still [focusRequester] (e.g. when that card leaves composition)
     */
    fun clearIf(focusRequester: FocusRequester) {
        if (origin === focusRequester) origin = null
    }

    /**
     * Request focus on the recorded origin card, retrying once after a frame if it fails
     */
    fun restoreFocus(scope: CoroutineScope) {
        val target = origin ?: return
        if (!target.tryRequestFocus()) {
            scope.launch {
                withFrameNanos { }
                if (origin === target) target.tryRequestFocus()
            }
        }
    }
}

val LocalLastActionOrigin = staticCompositionLocalOf<LastActionOrigin?> { null }

internal fun isSceneCurrentlyWatched(
    basePlayCount: Int?,
    overlay: SceneWatchOverlay?,
): Boolean = (SceneWatchStateStore.resolvePlayCount(basePlayCount, overlay) ?: 0) > 0

internal fun buildNavigationLongPressItems(
    context: Context,
    onScrollToTop: (() -> Unit)?,
    onBackHome: (() -> Unit)?,
): List<DialogItem> =
    buildList {
        val navHeader = context.getString(R.string.action_group_navigation)
        if (onScrollToTop != null) {
            add(
                DialogItem(
                    text = context.getString(R.string.back_to_top),
                    icon = Icons.Default.KeyboardArrowUp,
                    onClick = onScrollToTop,
                ).copy(
                    column = DialogActionColumn.LEFT,
                    sectionHeader = navHeader,
                ),
            )
        }
        if (onBackHome != null) {
            add(
                DialogItem(
                    text = context.getString(R.string.back_home),
                    icon = Icons.Default.Home,
                    onClick = onBackHome,
                ).copy(
                    column = DialogActionColumn.LEFT,
                    sectionHeader = if (isEmpty()) navHeader else null,
                ),
            )
        }
    }

internal fun buildNeedsUpscalingDialogItem(
    context: Context,
    server: StashServer,
    scope: CoroutineScope,
    sceneId: String,
    isQueued: Boolean,
    onSceneMutated: (() -> Unit)?,
    column: DialogActionColumn = DialogActionColumn.LEFT,
): DialogItem {
    val label =
        context.getString(
            if (isQueued) R.string.remove_from_upscale_queue else R.string.queue_for_upscaling,
        )
    val icon = if (isQueued) Icons.Default.Check else Icons.Default.Build
    return DialogItem(
        text = label,
        icon = icon,
    ) {
        launchSceneQuickAction(context, scope, onSceneMutated) {
            val queued = toggleSceneNeedsUpscaling(server, sceneId)
            context.getString(
                if (queued) R.string.queued_for_upscaling else R.string.removed_from_upscale_queue,
            )
        }
    }.copy(column = column)
}

internal fun launchSceneQuickAction(
    context: Context,
    scope: CoroutineScope,
    onSceneMutated: (() -> Unit)?,
    block: suspend () -> String,
) {
    scope.launch(Dispatchers.Main) {
        try {
            val toastText = withContext(Dispatchers.IO) { block() }
            Toast.makeText(context, toastText, Toast.LENGTH_SHORT).show()
            onSceneMutated?.invoke()
        } catch (ex: Exception) {
            Log.e("DefaultLongClicker", "Scene quick action failed", ex)
            Toast
                .makeText(
                    context,
                    ex.localizedMessage ?: context.getString(R.string.failed_update),
                    Toast.LENGTH_LONG,
                ).show()
        }
    }
}

internal fun triggerUpdatePerformerImage(
    context: Context,
    server: StashServer,
    scope: CoroutineScope,
    imageName: String,
    imageUrl: String,
    attachedPerformers: List<Pair<String, String>>,
    showDialog: (DialogParams) -> Unit,
    openPerformerPicker: ((RightClickPickerRequest) -> Unit)?,
    galleryIds: List<String> = emptyList(),
    contextPerformerIds: List<String> = emptyList(),
    onMutated: (() -> Unit)? = null,
) {
    val startPicker = {
        openPerformerPicker?.invoke(
            RightClickPickerRequest(
                dataType = DataType.PERFORMER,
                title = "${context.getString(R.string.rc_set_performer_image)} — $imageName",
                allowCreate = false,
            ) { picked ->
                val performer = picked as? PerformerData ?: return@RightClickPickerRequest
                launchSceneQuickAction(context, scope, onMutated) {
                    MutationEngine(server).setPerformerImageFromUrl(performer.id, imageUrl)
                    context.getString(R.string.rc_performer_image_updated, performer.name)
                }
            },
        )
    }

    fun applyResolvedPerformers(candidates: List<Pair<String, String>>) {
        when (resolvePerformerImageAction(candidates)) {
            PerformerImageTargetAction.UPDATE_DIRECTLY -> {
                val (perfId, perfName) = candidates.first()
                launchSceneQuickAction(context, scope, onMutated) {
                    MutationEngine(server).setPerformerImageFromUrl(perfId, imageUrl)
                    context.getString(R.string.rc_performer_image_updated, perfName)
                }
            }

            PerformerImageTargetAction.CHOOSE_FROM_ATTACHED -> {
                showDialog(
                    DialogParams(
                        fromLongClick = false,
                        title = context.getString(R.string.rc_set_performer_image),
                        items =
                            candidates.map { (perfId, perfName) ->
                                DialogItem(perfName, Icons.Default.Person) {
                                    launchSceneQuickAction(context, scope, onMutated) {
                                        MutationEngine(server).setPerformerImageFromUrl(perfId, imageUrl)
                                        context.getString(R.string.rc_performer_image_updated, perfName)
                                    }
                                }
                            },
                    ),
                )
            }

            PerformerImageTargetAction.SEARCH_PERFORMER -> {
                startPicker()
            }
        }
    }

    val directPerformers = mergeUniquePerformers(attachedPerformers)
    when {
        directPerformers.isNotEmpty() -> {
            applyResolvedPerformers(directPerformers)
        }

        galleryIds.isNotEmpty() || contextPerformerIds.isNotEmpty() -> {
            scope.launch(Dispatchers.Main) {
                val resolved =
                    runCatching {
                        withContext(Dispatchers.IO) {
                            val engine = QueryEngine(server)
                            val galleryPerformers =
                                if (galleryIds.isNotEmpty()) {
                                    engine
                                        .getGalleries(galleryIds)
                                        .flatMap { g -> g.performers.map { p -> p.slimPerformerData.id to p.slimPerformerData.name } }
                                } else {
                                    emptyList()
                                }
                            val mergedFromGallery = mergeUniquePerformers(galleryPerformers)
                            if (mergedFromGallery.isNotEmpty() || contextPerformerIds.isEmpty()) {
                                mergedFromGallery
                            } else {
                                mergeUniquePerformers(
                                    contextPerformerIds.mapNotNull { id ->
                                        engine.getPerformer(id)?.let { it.id to it.name }
                                    },
                                )
                            }
                        }
                    }.getOrElse { ex ->
                        Log.e("DefaultLongClicker", "Failed resolving performer for image", ex)
                        emptyList()
                    }
                applyResolvedPerformers(resolved)
            }
        }

        else -> {
            startPicker()
        }
    }
}

internal fun triggerSetGalleryCover(
    context: Context,
    server: StashServer,
    scope: CoroutineScope,
    imageId: String,
    imageName: String,
    attachedGalleries: List<Pair<String, String>>,
    showDialog: (DialogParams) -> Unit,
    openGalleryPicker: ((RightClickPickerRequest) -> Unit)?,
    onMutated: (() -> Unit)? = null,
) {
    val startPicker = {
        openGalleryPicker?.invoke(
            RightClickPickerRequest(
                dataType = DataType.GALLERY,
                title = "${context.getString(R.string.rc_set_gallery_cover)} — $imageName",
                allowCreate = false,
            ) { picked ->
                val gallery = picked as? GalleryData ?: return@RightClickPickerRequest
                launchSceneQuickAction(context, scope, onMutated) {
                    MutationEngine(server).setGalleryCover(gallery.id, imageId)
                    context.getString(R.string.rc_gallery_cover_updated)
                }
            },
        )
    }
    when {
        attachedGalleries.size == 1 -> {
            launchSceneQuickAction(context, scope, onMutated) {
                MutationEngine(server).setGalleryCover(attachedGalleries.first().first, imageId)
                context.getString(R.string.rc_gallery_cover_updated)
            }
        }

        attachedGalleries.size > 1 -> {
            val needsTitleLookup = attachedGalleries.any { it.second.isBlank() }
            scope.launch(Dispatchers.Main) {
                try {
                    val resolvedList =
                        if (needsTitleLookup) {
                            val fetched =
                                withContext(Dispatchers.IO) {
                                    QueryEngine(server).getGalleries(attachedGalleries.map { it.first })
                                }
                            fetched.map { g -> g.id to (extractTitle(g) ?: g.id) }
                        } else {
                            attachedGalleries
                        }
                    showDialog(
                        DialogParams(
                            fromLongClick = false,
                            title = context.getString(R.string.rc_set_gallery_cover),
                            items =
                                buildList {
                                    resolvedList.forEach { (gId, gName) ->
                                        add(
                                            DialogItem(
                                                onClick = {
                                                    launchSceneQuickAction(context, scope, onMutated) {
                                                        MutationEngine(server).setGalleryCover(gId, imageId)
                                                        context.getString(R.string.rc_gallery_cover_updated)
                                                    }
                                                },
                                                headlineContent = { Text(gName) },
                                                leadingContent = {
                                                    Icon(
                                                        painter = painterResource(R.drawable.default_gallery),
                                                        contentDescription = gName,
                                                        modifier = Modifier.size(24.dp),
                                                    )
                                                },
                                            ),
                                        )
                                    }
                                    if (openGalleryPicker != null) {
                                        add(
                                            DialogItem(
                                                context.getString(R.string.rc_choose_gallery),
                                                Icons.Default.Search,
                                            ) {
                                                startPicker()
                                            },
                                        )
                                    }
                                },
                        ),
                    )
                } catch (ex: Exception) {
                    Log.e("DefaultLongClicker", "Failed loading galleries", ex)
                    Toast
                        .makeText(
                            context,
                            ex.localizedMessage ?: context.getString(R.string.failed_update),
                            Toast.LENGTH_SHORT,
                        ).show()
                }
            }
        }

        else -> {
            startPicker()
        }
    }
}

private fun extractPickedId(item: StashData): String? =
    when (item) {
        is TagData -> item.id
        is PerformerData -> item.id
        is GalleryData -> item.id
        is SlimSceneData -> item.id
        is GroupData -> item.id
        is StudioData -> item.id
        else -> null
    }

class DefaultLongClicker(
    private val nav: NavigationManager,
    private val itemOnClick: ItemOnClicker<Any>,
    private val alwaysStartFromBeginning: Boolean,
    private val markerPlayAllOnClick: (FilterAndPosition) -> Unit,
    private val server: StashServer? = null,
    private val scope: CoroutineScope? = null,
    private val onSceneMutated: (() -> Unit)? = null,
    private val onOpenPicker: ((RightClickPickerRequest) -> Unit)? = null,
    private val onOpenTextInput: ((InputTextAction) -> Unit)? = null,
    private val onOpenSceneTagger: ((FullSceneData) -> Unit)? = null,
    private val onShareScene: ((SlimSceneData) -> Unit)? = null,
    private val isOnHomeScreen: () -> Boolean = { false },
    private val onLongClick: (DialogParams) -> Unit,
) : LongClicker<Any> {
    private fun studioTextEdit(
        context: Context,
        scope: CoroutineScope,
        onOpenTextInput: (InputTextAction) -> Unit,
        title: String,
        value: String,
        allowBlank: Boolean,
        doneMessage: String,
        save: suspend (String) -> Any?,
    ) = onOpenTextInput.invoke(
        InputTextAction(
            title = title,
            value = value,
            keyboardType = KeyboardType.Text,
            isValid = { allowBlank || isValidEditedName(it) },
            onSubmit = { newValue ->
                launchSceneQuickAction(context, scope, onSceneMutated) {
                    save(newValue) ?: throw IllegalStateException(context.getString(R.string.error_updating_studio))
                    doneMessage
                }
            },
        ),
    )

    /** "Edit Festival…" (GigVault) / "Edit Group…" (Stashoid) submenu */
    private fun buildGroupEditMenu(
        context: Context,
        server: StashServer,
        scope: CoroutineScope,
        onOpenTextInput: (InputTextAction) -> Unit,
        group: GroupData,
        musicMode: Boolean,
    ): DialogParams {
        val location = VenueTools.location(group)
        val done = context.getString(if (musicMode) R.string.festival_updated else R.string.group_updated)
        val items =
            listOf(
                DialogItem(
                    headlineContent = { Text(context.getString(R.string.edit_studio_name)) },
                    supportingContent = { Text(group.name) },
                    leadingContent = { Icon(Icons.Default.Edit, contentDescription = null) },
                    onClick = {
                        studioTextEdit(
                            context, scope, onOpenTextInput,
                            title = context.getString(R.string.edit_studio_name),
                            value = group.name,
                            allowBlank = false,
                            doneMessage = done,
                        ) { VenueTools.updateGroupName(server, group.id, it)?.let { _ -> Unit } }
                    },
                ),
                DialogItem(
                    headlineContent = { Text(context.getString(R.string.edit_studio_location)) },
                    supportingContent = { Text(location ?: context.getString(R.string.not_set)) },
                    leadingContent = { Icon(Icons.Default.Place, contentDescription = null) },
                    onClick = {
                        locationLookupEdit(
                            context, scope, onOpenTextInput,
                            title = context.getString(R.string.edit_studio_location_hint),
                            value = location.orEmpty(),
                            doneMessage = done,
                            saveText = { VenueTools.updateGroupLocation(server, group.id, it) },
                            savePlace = { VenueTools.updateGroupPlace(server, group.id, it) },
                        )
                    },
                ),
                DialogItem(
                    headlineContent = { Text(context.getString(R.string.edit_studio_details)) },
                    supportingContent = {
                        Text(group.synopsis?.takeIf { it.isNotBlank() } ?: context.getString(R.string.not_set), maxLines = 1)
                    },
                    leadingContent = { Icon(Icons.Default.Info, contentDescription = null) },
                    onClick = {
                        studioTextEdit(
                            context, scope, onOpenTextInput,
                            title = context.getString(R.string.edit_studio_details),
                            value = group.synopsis.orEmpty(),
                            allowBlank = true,
                            doneMessage = done,
                        ) { VenueTools.updateGroupDetails(server, group.id, it)?.let { _ -> Unit } }
                    },
                ),
                DialogItem(
                    headlineContent = { Text(context.getString(R.string.edit_studio_website)) },
                    leadingContent = { Icon(Icons.Default.Home, contentDescription = null) },
                    onClick = {
                        studioTextEdit(
                            context, scope, onOpenTextInput,
                            title = context.getString(R.string.edit_studio_website),
                            value = "",
                            allowBlank = true,
                            doneMessage = done,
                        ) { VenueTools.updateGroupWebsite(server, group.id, it)?.let { _ -> Unit } }
                    },
                ),
            ) + if (musicMode) festivalExtraItems(context, server, scope, group) else emptyList()
        val title = context.getString(if (musicMode) R.string.edit_festival_title else R.string.edit_group_title, group.name)
        return DialogParams(fromLongClick = false, title = title, items = items)
    }

    /**
     * Location editor with an OpenStreetMap address lookup: after typing, matching addresses are offered to pick
     * from (saving map coordinates too), or the text can be kept as typed. Blank clears the location.
     */
    private fun locationLookupEdit(
        context: Context,
        scope: CoroutineScope,
        onOpenTextInput: (InputTextAction) -> Unit,
        title: String,
        value: String,
        doneMessage: String,
        saveText: suspend (String) -> Any?,
        savePlace: suspend (WebLookup.Place) -> Any?,
    ) = onOpenTextInput.invoke(
        InputTextAction(
            title = title,
            value = value,
            keyboardType = KeyboardType.Text,
            isValid = { true },
            onSubmit = { query ->
                val failed = context.getString(R.string.error_updating_studio)
                if (query.isBlank()) {
                    launchSceneQuickAction(context, scope, onSceneMutated) {
                        saveText("") ?: throw IllegalStateException(failed)
                        doneMessage
                    }
                } else {
                    scope.launch(StashCoroutineExceptionHandler()) {
                        val places =
                            try {
                                WebLookup.searchPlaces(query)
                            } catch (ex: CancellationException) {
                                throw ex
                            } catch (ex: Exception) {
                                Log.w("DefaultLongClicker", "Address lookup failed", ex)
                                emptyList()
                            }
                        // Closest names first (shared fuzzy matcher), so a venue typed as `Rockin Chair` offers
                        // the `Rocking Chair …` address above unrelated streets of the same town.
                        val ranked = places.sortedByDescending { NameMatch.similarity(query, it.displayName) }
                        val items =
                            buildList {
                                ranked.forEach { place ->
                                    add(
                                        DialogItem(
                                            headlineContent = { Text(place.displayName, maxLines = 2) },
                                            leadingContent = { Icon(Icons.Default.Place, contentDescription = null) },
                                            onClick = {
                                                launchSceneQuickAction(context, scope, onSceneMutated) {
                                                    savePlace(place) ?: throw IllegalStateException(failed)
                                                    doneMessage
                                                }
                                            },
                                        ),
                                    )
                                }
                                add(
                                    DialogItem(
                                        headlineContent = { Text(context.getString(R.string.location_use_as_typed)) },
                                        supportingContent = { Text(query, maxLines = 1) },
                                        leadingContent = { Icon(Icons.Default.Edit, contentDescription = null) },
                                        onClick = {
                                            launchSceneQuickAction(context, scope, onSceneMutated) {
                                                saveText(query) ?: throw IllegalStateException(failed)
                                                doneMessage
                                            }
                                        },
                                    ),
                                )
                            }
                        onLongClick.invoke(
                            DialogParams(
                                fromLongClick = false,
                                title = context.getString(R.string.location_pick_address, ranked.size),
                                items = items,
                            ),
                        )
                    }
                }
            },
        ),
    )

    /** GigVault festival extras: link/unlink venues and fill details from Wikipedia / MusicBrainz */
    private fun festivalExtraItems(
        context: Context,
        server: StashServer,
        scope: CoroutineScope,
        group: GroupData,
    ): List<DialogItem> =
        buildList {
            if (onOpenPicker != null) {
                listOf(true, false).forEach { link ->
                    add(
                        DialogItem(
                            headlineContent = {
                                Text(context.getString(if (link) R.string.festival_add_venue else R.string.festival_remove_venue))
                            },
                            leadingContent = {
                                Icon(if (link) Icons.Default.Add else Icons.Default.Clear, contentDescription = null)
                            },
                            onClick = {
                                onOpenPicker.invoke(
                                    RightClickPickerRequest(
                                        dataType = DataType.STUDIO,
                                        title =
                                            context.getString(
                                                if (link) R.string.festival_add_venue else R.string.festival_remove_venue,
                                            ) + " — " + group.name,
                                        allowCreate = link,
                                    ) { picked ->
                                        val studio = picked as? StudioData ?: return@RightClickPickerRequest
                                        launchSceneQuickAction(context, scope, onSceneMutated) {
                                            val changed = VenueTools.setVenueFestivalLink(server, studio, group.id, link)
                                            context.getString(
                                                when {
                                                    !changed && link -> R.string.festival_venue_already_linked
                                                    !changed -> R.string.festival_venue_not_linked
                                                    link -> R.string.festival_venue_added
                                                    else -> R.string.festival_venue_removed
                                                },
                                                studio.name,
                                                group.name,
                                            )
                                        }
                                    },
                                )
                            },
                        ),
                    )
                }
            }
            add(
                DialogItem(
                    headlineContent = { Text(context.getString(R.string.festival_lookup_online)) },
                    supportingContent = { Text(context.getString(R.string.festival_lookup_online_desc)) },
                    leadingContent = { Icon(Icons.Default.Search, contentDescription = null) },
                    onClick = { lookupFestivalOnline(context, server, scope, group) },
                ),
            )
        }

    private fun lookupFestivalOnline(
        context: Context,
        server: StashServer,
        scope: CoroutineScope,
        group: GroupData,
    ) {
        Toast.makeText(context, context.getString(R.string.festival_lookup_searching, group.name), Toast.LENGTH_SHORT).show()
        scope.launch(StashCoroutineExceptionHandler()) {
            val results =
                try {
                    WebLookup.searchFestival(group.name)
                } catch (ex: CancellationException) {
                    throw ex
                } catch (ex: Exception) {
                    Log.w("DefaultLongClicker", "Festival lookup failed", ex)
                    emptyList()
                }
            if (results.isEmpty()) {
                Toast.makeText(context, context.getString(R.string.festival_lookup_none, group.name), Toast.LENGTH_LONG).show()
                return@launch
            }
            val items =
                results
                    .sortedByDescending { NameMatch.similarity(group.name, it.title) }
                    .map { info ->
                        DialogItem(
                            headlineContent = { Text(info.title, maxLines = 1) },
                            supportingContent = {
                                Text(
                                    listOfNotNull(info.source, info.date, info.location ?: info.description)
                                        .filter { it.isNotBlank() }
                                        .joinToString(" · "),
                                    maxLines = 2,
                                )
                            },
                            leadingContent = { Icon(Icons.Default.Info, contentDescription = null) },
                            onClick = {
                                launchSceneQuickAction(context, scope, onSceneMutated) {
                                    val changed = VenueTools.applyFestivalInfo(server, group, info)
                                    if (changed.isEmpty()) {
                                        context.getString(R.string.festival_lookup_nothing_new)
                                    } else {
                                        context.getString(R.string.festival_lookup_applied, changed.joinToString(", "))
                                    }
                                }
                            },
                        )
                    }
            onLongClick.invoke(
                DialogParams(
                    fromLongClick = false,
                    title = context.getString(R.string.festival_lookup_pick, group.name),
                    items = items,
                ),
            )
        }
    }

    /** "Edit Studio…" submenu (shown as "Edit Venue…" in GigVault) */
    private fun buildStudioEditMenu(
        context: Context,
        server: StashServer,
        scope: CoroutineScope,
        onOpenTextInput: (InputTextAction) -> Unit,
        studio: StudioData,
    ): DialogParams {
        val location = VenueTools.location(studio)
        val items =
            buildList {
                add(
                    DialogItem(
                        headlineContent = { Text(context.getString(R.string.edit_studio_name)) },
                        supportingContent = { Text(studio.name) },
                        leadingContent = { Icon(Icons.Default.Edit, contentDescription = null) },
                        onClick = {
                            studioTextEdit(
                                context, scope, onOpenTextInput,
                                title = context.getString(R.string.edit_studio_name),
                                value = studio.name,
                                allowBlank = false,
                                doneMessage = context.getString(R.string.studio_updated),
                            ) { VenueTools.updateName(server, studio.id, it) }
                        },
                    ),
                )
                add(
                    DialogItem(
                        headlineContent = { Text(context.getString(R.string.edit_studio_location)) },
                        supportingContent = { Text(location ?: context.getString(R.string.not_set)) },
                        leadingContent = { Icon(Icons.Default.Place, contentDescription = null) },
                        onClick = {
                            locationLookupEdit(
                                context, scope, onOpenTextInput,
                                title = context.getString(R.string.edit_studio_location_hint),
                                value = location.orEmpty(),
                                doneMessage = context.getString(R.string.studio_updated),
                                saveText = { VenueTools.updateLocation(server, studio.id, it) },
                                savePlace = { VenueTools.updatePlace(server, studio.id, it) },
                            )
                        },
                    ),
                )
                add(
                    DialogItem(
                        headlineContent = { Text(context.getString(R.string.edit_studio_details)) },
                        supportingContent = {
                            Text(studio.details?.takeIf { it.isNotBlank() } ?: context.getString(R.string.not_set), maxLines = 1)
                        },
                        leadingContent = { Icon(Icons.Default.Info, contentDescription = null) },
                        onClick = {
                            studioTextEdit(
                                context, scope, onOpenTextInput,
                                title = context.getString(R.string.edit_studio_details),
                                value = studio.details.orEmpty(),
                                allowBlank = true,
                                doneMessage = context.getString(R.string.studio_updated),
                            ) { VenueTools.updateDetails(server, studio.id, it) }
                        },
                    ),
                )
                add(
                    DialogItem(
                        headlineContent = { Text(context.getString(R.string.edit_studio_website)) },
                        supportingContent = {
                            Text(studio.url?.takeIf { it.isNotBlank() } ?: context.getString(R.string.not_set), maxLines = 1)
                        },
                        leadingContent = { Icon(Icons.Default.Home, contentDescription = null) },
                        onClick = {
                            studioTextEdit(
                                context, scope, onOpenTextInput,
                                title = context.getString(R.string.edit_studio_website),
                                value = studio.url.orEmpty(),
                                allowBlank = true,
                                doneMessage = context.getString(R.string.studio_updated),
                            ) { VenueTools.updateWebsite(server, studio.id, it) }
                        },
                    ),
                )
                // Only music & events libraries have festivals
                if (server.serverPreferences.musicEventsMode) {
                    add(
                        DialogItem(
                            headlineContent = { Text(context.getString(R.string.convert_studio_to_festival)) },
                            supportingContent = { Text(context.getString(R.string.convert_studio_to_festival_desc)) },
                            leadingContent = { Icon(Icons.Default.Refresh, contentDescription = null) },
                            onClick = { confirmConvertToFestival(context, server, scope, studio) },
                        ),
                    )
                }
            }
        return DialogParams(fromLongClick = false, title = context.getString(R.string.edit_studio_title, studio.name), items = items)
    }

    private fun confirmConvertToFestival(
        context: Context,
        server: StashServer,
        scope: CoroutineScope,
        studio: StudioData,
    ) {
        onLongClick.invoke(
            DialogParams(
                fromLongClick = false,
                title = context.getString(R.string.convert_studio_to_festival_confirm, studio.name, studio.scene_count),
                items =
                    listOf(
                        DialogItem(context.getString(R.string.stashapp_actions_cancel), Icons.Default.Clear) {},
                        DialogItem(
                            headlineContent = { Text(context.getString(R.string.convert_studio_to_festival)) },
                            leadingContent = { Icon(Icons.Default.Check, contentDescription = null) },
                            onClick = {
                                launchSceneQuickAction(context, scope, onSceneMutated) {
                                    val result = VenueTools.convertToFestival(server, studio)
                                    context.getString(
                                        R.string.converted_studio_to_festival,
                                        result.festivalName,
                                        result.movedPerformances,
                                    )
                                }
                            },
                        ),
                    ),
            ),
        )
    }

    private fun addRelationMenuItem(
        context: Context,
        label: String,
        leadingContent: @androidx.compose.runtime.Composable (BoxScope.() -> Unit),
        dataType: DataType,
        pickerTitle: String,
        allowCreate: Boolean = true,
        fetchExistingIds: suspend (QueryEngine) -> List<String>,
        applyUpdatedIds: suspend (MutationEngine, List<String>) -> Unit,
    ): DialogItem {
        val activeServer = server!!
        val activeScope = scope!!
        return DialogItem(
            onClick = {
                onOpenPicker?.invoke(
                    RightClickPickerRequest(
                        dataType = dataType,
                        title = pickerTitle,
                        allowCreate = allowCreate,
                    ) { picked ->
                        val pickedId = extractPickedId(picked) ?: return@RightClickPickerRequest
                        val pickedLabel = extractTitle(picked) ?: pickedId
                        launchSceneQuickAction(context, activeScope, onSceneMutated) {
                            val existing = fetchExistingIds(QueryEngine(activeServer))
                            if (existing.contains(pickedId)) {
                                context.getString(R.string.rc_already_linked, pickedLabel)
                            } else {
                                applyUpdatedIds(MutationEngine(activeServer), appendUniqueId(existing, pickedId))
                                context.getString(R.string.rc_added_to_entity, pickedLabel)
                            }
                        }
                    },
                )
            },
            headlineContent = { Text(label) },
            leadingContent = leadingContent,
            keepMenuOpen = true,
        )
    }
    override fun longClick(
        item: Any,
        filterAndPosition: FilterAndPosition?,
    ) = longClick(item, filterAndPosition, emptyList())

    override fun longClick(
        item: Any,
        filterAndPosition: FilterAndPosition?,
        extraTopItems: List<DialogItem>,
    ) {
        if (item !is StashData) {
            // Filter cards (eg the "View all" card) carry a FilterArgs rather than a stash item,
            // so there is nothing to act on. This used to crash with a ClassCastException.
            Log.w("DefaultLongClicker", "Cannot long click on ${item::class.simpleName}")
            return
        }
        val context = StashApplication.getApplication()
        val title = extractTitle(item) ?: ""
        val items =
            buildList {
                addAll(extraTopItems)
                if (item is MarkerData) {
                    add(
                        DialogItem(
                            context.getString(R.string.play_scene),
                            Icons.Default.PlayArrow,
                        ) {
                            itemOnClick.onClick(item, filterAndPosition)
                        },
                    )
                    add(
                        DialogItem(
                            context.getString(R.string.go_to_scene),
                            Icons.AutoMirrored.Default.ArrowForward,
                        ) {
                            nav.navigate(
                                Destination.Item(DataType.SCENE, item.scene.minimalSceneData.id),
                            )
                        },
                    )
                    add(
                        DialogItem(
                            context.getString(R.string.stashapp_details),
                            Icons.Default.Info,
                        ) {
                            nav.navigate(
                                Destination.MarkerDetails(item.id),
                            )
                        },
                    )
                } else if (item !is ImageData) {
                    add(
                        DialogItem(
                            text = context.getString(R.string.go_to),
                            icon = Icons.Default.Info,
                        ) {
                            itemOnClick.onClick(
                                item,
                                filterAndPosition,
                            )
                        }.let { base ->
                            if (item is SlimSceneData) {
                                base.copy(
                                    column = DialogActionColumn.RIGHT,
                                    sectionHeader = context.getString(R.string.action_group_details),
                                )
                            } else {
                                base
                            }
                        },
                    )
                }
                if (item is SlimSceneData && onShareScene != null) {
                    add(
                        DialogItem(
                            headlineContent = { Text(context.getString(R.string.share_scene)) },
                            leadingContent = {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = null,
                                    modifier = Modifier.size(24.dp),
                                )
                            },
                            onClick = { onShareScene.invoke(item) },
                            column = DialogActionColumn.RIGHT,
                        ),
                    )
                }
                if (item is SlimSceneData) {
                    val playbackHeader = context.getString(R.string.action_group_playback)
                    if (item.resume_time != null && item.resume_time > 0 && !alwaysStartFromBeginning) {
                        add(
                            DialogItem(
                                context.getString(R.string.resume),
                                Icons.Default.PlayArrow,
                            ) {
                                nav.navigate(
                                    Destination.Playback(
                                        item.id,
                                        item.resume_position!!,
                                        PlaybackMode.Choose,
                                    ),
                                )
                            }.copy(
                                column = DialogActionColumn.LEFT,
                                sectionHeader = playbackHeader,
                            ),
                        )
                        add(
                            DialogItem(
                                context.getString(R.string.restart),
                                Icons.Default.Refresh,
                            ) {
                                nav.navigate(
                                    Destination.Playback(
                                        item.id,
                                        0L,
                                        PlaybackMode.Choose,
                                    ),
                                )
                            }.copy(column = DialogActionColumn.LEFT),
                        )
                    } else {
                        add(
                            DialogItem(
                                context.getString(R.string.play_scene),
                                Icons.Default.PlayArrow,
                            ) {
                                nav.navigate(
                                    Destination.Playback(
                                        item.id,
                                        0L,
                                        PlaybackMode.Choose,
                                    ),
                                )
                            }.copy(
                                column = DialogActionColumn.LEFT,
                                sectionHeader = playbackHeader,
                            ),
                        )
                    }
                }
                if ((item is SlimSceneData || item is MarkerData) &&
                    filterAndPosition != null &&
                    filterAndPosition.position < MAX_PLAYLIST_SIZE // TODO
                ) {
                    add(
                        DialogItem(
                            context.getString(R.string.play_from_here),
                            Icons.Default.PlayArrow,
                        ) {
                            if (item is MarkerData) {
                                markerPlayAllOnClick.invoke(filterAndPosition)
                            } else {
                                nav.navigate(
                                    Destination.Playlist(
                                        filterAndPosition.filter,
                                        filterAndPosition.position,
                                        30.seconds.inWholeMilliseconds,
                                    ),
                                )
                            }
                        }.copy(column = DialogActionColumn.LEFT),
                    )
                }
                if (item is SlimSceneData &&
                    item.scene_markers.isNotEmpty() &&
                    server != null &&
                    scope != null
                ) {
                    add(
                        DialogItem(
                            context.getString(R.string.jump_to_marker),
                            Icons.Default.Place,
                        ) {
                            scope.launch(Dispatchers.Main) {
                                try {
                                    val markers =
                                        withContext(Dispatchers.IO) {
                                            QueryEngine(server).findMarkersInScene(item.id)
                                        }
                                    if (markers.isNotEmpty()) {
                                        onLongClick.invoke(
                                            DialogParams(
                                                fromLongClick = false,
                                                title = context.getString(R.string.jump_to_marker),
                                                items =
                                                    markers.map { marker ->
                                                        val label =
                                                            formatMarkerJumpLabel(
                                                                title = marker.title,
                                                                primaryTagName = marker.primary_tag.slimTagData.name,
                                                                timestamp = durationToString(marker.seconds),
                                                            )
                                                        DialogItem(label, Icons.Default.Place) {
                                                            nav.navigate(
                                                                Destination.Playback(
                                                                    item.id,
                                                                    marker.seconds.toLongMilliseconds,
                                                                    PlaybackMode.Choose,
                                                                ),
                                                            )
                                                        }
                                                    },
                                            ),
                                        )
                                    }
                                } catch (ex: Exception) {
                                    Log.e("DefaultLongClicker", "Failed loading markers for ${item.id}", ex)
                                    Toast
                                        .makeText(
                                            context,
                                            ex.localizedMessage ?: context.getString(R.string.failed_update),
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                }
                            }
                        }.copy(column = DialogActionColumn.RIGHT),
                    )
                }
                if (item is SlimSceneData &&
                    server != null &&
                    scope != null &&
                    !readOnlyModeEnabled()
                ) {
                    val watched =
                        isSceneCurrentlyWatched(
                            basePlayCount = item.play_count,
                            overlay = SceneWatchStateStore.get(item.id),
                        )
                    add(
                        DialogItem(
                            context.getString(if (watched) R.string.mark_unwatched else R.string.mark_watched),
                            if (watched) Icons.Default.Refresh else Icons.Default.Check,
                        ) {
                            launchSceneQuickAction(context, scope, onSceneMutated) {
                                if (watched) {
                                    MutationEngine(server).markSceneUnwatched(item.id)
                                    context.getString(R.string.marked_unwatched)
                                } else {
                                    MutationEngine(server).markSceneWatched(item.id)
                                    context.getString(R.string.marked_watched)
                                }
                            }
                        }.copy(column = DialogActionColumn.LEFT),
                    )
                    val effectiveResumeTime =
                        SceneWatchStateStore.resolveResumeTime(
                            item.resume_time,
                            SceneWatchStateStore.get(item.id),
                        )
                    if (isSceneInProgress(effectiveResumeTime)) {
                        add(
                            DialogItem(
                                context.getString(R.string.clear_resume),
                                Icons.Default.Clear,
                            ) {
                                launchSceneQuickAction(context, scope, onSceneMutated) {
                                    MutationEngine(server).clearSceneResume(item.id)
                                    context.getString(R.string.resume_cleared)
                                }
                            }.copy(column = DialogActionColumn.LEFT, isDestructive = true),
                        )
                    }
                    val favLabel =
                        if (item.isFavourite) {
                            context.getString(R.string.remove_favourite)
                        } else {
                            context.getString(R.string.add_favourite)
                        }
                    val favIcon =
                        if (item.isFavourite) {
                            Icons.Default.Favorite
                        } else {
                            Icons.Default.FavoriteBorder
                        }
                    add(
                        DialogItem(favLabel, favIcon) {
                            launchSceneQuickAction(context, scope, onSceneMutated) {
                                val nowFav = toggleSceneFavourite(server, item.id)
                                context.getString(
                                    if (nowFav) {
                                        R.string.added_to_favourites
                                    } else {
                                        R.string.removed_from_favourites
                                    },
                                )
                            }
                        }.copy(column = DialogActionColumn.LEFT),
                    )
                    add(
                        buildNeedsUpscalingDialogItem(
                            context = context,
                            server = server,
                            scope = scope,
                            sceneId = item.id,
                            isQueued = item.needsUpscaling,
                            onSceneMutated = onSceneMutated,
                            column = DialogActionColumn.LEFT,
                        ),
                    )
                    if (onOpenSceneTagger != null) {
                        add(
                            DialogItem(
                                context.getString(R.string.tag_scene),
                                Icons.Default.Search,
                            ) {
                                scope.launch(Dispatchers.Main) {
                                    try {
                                        val fullScene =
                                            withContext(Dispatchers.IO) {
                                                QueryEngine(server).getScene(item.id)
                                            }
                                        if (fullScene != null) {
                                            onOpenSceneTagger.invoke(fullScene)
                                        } else {
                                            Toast
                                                .makeText(
                                                    context,
                                                    context.getString(R.string.failed_update),
                                                    Toast.LENGTH_SHORT,
                                                ).show()
                                        }
                                    } catch (ex: Exception) {
                                        Log.e("DefaultLongClicker", "Failed loading scene ${item.id} for tagger", ex)
                                        Toast
                                            .makeText(
                                                context,
                                                ex.localizedMessage ?: context.getString(R.string.failed_update),
                                                Toast.LENGTH_SHORT,
                                            ).show()
                                    }
                                }
                            }.copy(column = DialogActionColumn.RIGHT),
                        )
                    }
                    add(
                        DialogItem(
                            onClick = {
                                launchGenerateSubtitles(
                                    context = context,
                                    server = server,
                                    sceneId = item.id,
                                    sceneTitle = extractTitle(item) ?: item.id,
                                    onSceneMutated = onSceneMutated,
                                )
                            },
                            headlineContent = {
                                Text(context.getString(R.string.generate_subtitles))
                            },
                            leadingContent = {
                                Icon(
                                    painter = painterResource(R.drawable.captions_svgrepo_com),
                                    contentDescription = context.getString(R.string.generate_subtitles),
                                    modifier = Modifier.size(24.dp),
                                )
                            },
                            column = DialogActionColumn.RIGHT,
                        ),
                    )
                    if (item.galleries.isNotEmpty()) {
                        add(
                            DialogItem(
                                onClick = {
                                    triggerSetGalleryCoverFromScene(
                                        context = context,
                                        server = server,
                                        scope = scope,
                                        linkedGalleries = item.galleries.map { it.id to it.title.orEmpty() },
                                        showDialog = onLongClick,
                                        onMutated = onSceneMutated,
                                    )
                                },
                                headlineContent = {
                                    Text(context.getString(R.string.rc_set_gallery_cover_from_scene))
                                },
                                leadingContent = {
                                    Icon(
                                        painter = painterResource(R.drawable.default_gallery),
                                        contentDescription =
                                            context.getString(R.string.rc_set_gallery_cover_from_scene),
                                        modifier = Modifier.size(24.dp),
                                    )
                                },
                                column = DialogActionColumn.RIGHT,
                                keepMenuOpen = true,
                            ),
                        )
                    }
                    // Whisparr / StashDB actions are adult-library only
                    addAll(
                        buildSceneSourceMenuItems(
                            context = context,
                            server = server,
                            scope = scope,
                            sceneId = item.id,
                            sceneTitle = item.title ?: extractTitle(item) ?: item.id,
                            showSubDialog = onLongClick,
                            onSceneMutated = onSceneMutated,
                        ),
                    )
                    if (onOpenTextInput != null) {
                        add(
                            DialogItem(
                                context.getString(R.string.edit_scene_title),
                                Icons.Default.Edit,
                            ) {
                                onOpenTextInput.invoke(
                                    InputTextAction(
                                        title = context.getString(R.string.edit_scene_title),
                                        value = item.title ?: extractTitle(item) ?: "",
                                        keyboardType = KeyboardType.Text,
                                        isValid = ::isValidEditedName,
                                        onSubmit = { newTitle ->
                                            launchSceneQuickAction(context, scope, onSceneMutated) {
                                                val updated =
                                                    MutationEngine(server).updateSceneTitle(
                                                        sceneId = item.id,
                                                        title = newTitle,
                                                    )
                                                if (updated == null) {
                                                    throw IllegalStateException(
                                                        context.getString(R.string.error_updating_scene_title),
                                                    )
                                                }
                                                context.getString(R.string.scene_title_updated)
                                            }
                                        },
                                    ),
                                )
                            }.copy(column = DialogActionColumn.RIGHT),
                        )
                    }
                    if (onOpenPicker != null) {
                        add(
                            addRelationMenuItem(
                                context = context,
                                label = context.getString(R.string.rc_add_tag),
                                leadingContent = {
                                    Icon(
                                        painter = painterResource(R.drawable.default_tag),
                                        contentDescription = context.getString(R.string.rc_add_tag),
                                        modifier = Modifier.size(24.dp),
                                    )
                                },
                                dataType = DataType.TAG,
                                pickerTitle = "${context.getString(R.string.rc_add_tag)} — $title",
                                fetchExistingIds = { qe ->
                                    qe.getScene(item.id)?.tags?.map { it.tagData.id } ?: emptyList()
                                },
                                applyUpdatedIds = { me, ids ->
                                    me.setTagsOnScene(item.id, ids)
                                },
                            ).copy(column = DialogActionColumn.RIGHT),
                        )
                        add(
                            addRelationMenuItem(
                                context = context,
                                label = context.getString(R.string.rc_add_performer),
                                leadingContent = {
                                    Icon(
                                        imageVector = Icons.Default.Person,
                                        contentDescription = context.getString(R.string.rc_add_performer),
                                    )
                                },
                                dataType = DataType.PERFORMER,
                                pickerTitle = "${context.getString(R.string.rc_add_performer)} — $title",
                                fetchExistingIds = { qe ->
                                    qe.getScene(item.id)?.performers?.map { it.id } ?: emptyList()
                                },
                                applyUpdatedIds = { me, ids ->
                                    me.setPerformersOnScene(item.id, ids)
                                },
                            ).copy(column = DialogActionColumn.RIGHT),
                        )
                        add(
                            DialogItem(
                                onClick = {
                                    onOpenPicker.invoke(
                                        RightClickPickerRequest(
                                            dataType = DataType.STUDIO,
                                            title = "${context.getString(R.string.set_studio)} — $title",
                                            allowCreate = true,
                                        ) { picked ->
                                            val studio = picked as? StudioData ?: return@RightClickPickerRequest
                                            launchSceneQuickAction(context, scope, onSceneMutated) {
                                                MutationEngine(server).setStudioOnScene(item.id, studio.id)
                                                context.getString(R.string.rc_studio_updated, studio.name)
                                            }
                                        },
                                    )
                                },
                                headlineContent = {
                                    Text(context.getString(R.string.set_studio))
                                },
                                leadingContent = {
                                    Icon(
                                        painter = painterResource(R.drawable.default_studio),
                                        contentDescription = context.getString(R.string.set_studio),
                                        modifier = Modifier.size(24.dp),
                                    )
                                },
                                column = DialogActionColumn.RIGHT,
                                keepMenuOpen = true,
                            ),
                        )
                        add(
                            addRelationMenuItem(
                                context = context,
                                label = context.getString(R.string.add_group),
                                leadingContent = {
                                    Icon(
                                        painter = painterResource(R.drawable.default_group),
                                        contentDescription = context.getString(R.string.add_group),
                                        modifier = Modifier.size(24.dp),
                                    )
                                },
                                dataType = DataType.GROUP,
                                pickerTitle = "${context.getString(R.string.add_group)} — $title",
                                fetchExistingIds = { qe ->
                                    qe.getScene(item.id)?.groups?.map { it.group.groupData.id }
                                        ?: emptyList()
                                },
                                applyUpdatedIds = { me, ids ->
                                    me.setGroupsOnScene(item.id, ids)
                                },
                            ).copy(column = DialogActionColumn.RIGHT),
                        )
                        add(
                            addRelationMenuItem(
                                context = context,
                                label = context.getString(R.string.rc_add_gallery),
                                leadingContent = {
                                    Icon(
                                        painter = painterResource(R.drawable.default_gallery),
                                        contentDescription = context.getString(R.string.rc_add_gallery),
                                        modifier = Modifier.size(24.dp),
                                    )
                                },
                                dataType = DataType.GALLERY,
                                pickerTitle = "${context.getString(R.string.rc_add_gallery)} — $title",
                                allowCreate = false,
                                fetchExistingIds = { qe ->
                                    qe.getScene(item.id)?.galleries?.map { it.id } ?: emptyList()
                                },
                                applyUpdatedIds = { me, ids ->
                                    me.setGalleriesOnScene(item.id, ids)
                                },
                            ).copy(column = DialogActionColumn.RIGHT),
                        )
                    }
                    val deleteSceneItem =
                        DialogItem(
                            onClick = {
                                onLongClick.invoke(
                                    DialogParams(
                                        fromLongClick = false,
                                        title = context.getString(R.string.confirm_delete_scene, title),
                                        items =
                                            listOf(
                                                DialogItem(
                                                    context.getString(R.string.stashapp_actions_cancel),
                                                    Icons.Default.Clear,
                                                ) {},
                                                DialogItem(
                                                    onClick = {
                                                        launchSceneQuickAction(context, scope, onSceneMutated) {
                                                            val ok =
                                                                MutationEngine(server).deleteScene(
                                                                    sceneId = item.id,
                                                                    deleteFiles = true,
                                                                    deleteGenerated = true,
                                                                )
                                                            if (!ok) {
                                                                throw IllegalStateException(
                                                                    context.getString(R.string.error_deleting_scene),
                                                                )
                                                            }
                                                            context.getString(R.string.stashapp_actions_delete) + ": $title"
                                                        }
                                                    },
                                                    headlineContent = {
                                                        Text(context.getString(R.string.delete_with_files))
                                                    },
                                                    leadingContent = {
                                                        Icon(
                                                            imageVector = Icons.Default.Delete,
                                                            contentDescription = context.getString(R.string.delete_with_files),
                                                            tint = Color.Red,
                                                        )
                                                    },
                                                    isDestructive = true,
                                                ),
                                                DialogItem(
                                                    onClick = {
                                                        launchSceneQuickAction(context, scope, onSceneMutated) {
                                                            val ok =
                                                                MutationEngine(server).deleteScene(
                                                                    sceneId = item.id,
                                                                    deleteFiles = false,
                                                                    deleteGenerated = true,
                                                                )
                                                            if (!ok) {
                                                                throw IllegalStateException(
                                                                    context.getString(R.string.error_deleting_scene),
                                                                )
                                                            }
                                                            context.getString(R.string.stashapp_actions_delete) + ": $title"
                                                        }
                                                    },
                                                    headlineContent = {
                                                        Text(context.getString(R.string.delete_keep_files))
                                                    },
                                                    leadingContent = {
                                                        Icon(
                                                            imageVector = Icons.Default.Delete,
                                                            contentDescription = context.getString(R.string.delete_keep_files),
                                                        )
                                                    },
                                                    isDestructive = true,
                                                ),
                                            ),
                                    ),
                                )
                            },
                            headlineContent = {
                                Text(context.getString(R.string.delete_scene))
                            },
                            leadingContent = {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = context.getString(R.string.delete_scene),
                                    tint = Color.Red,
                                )
                            },
                            column = DialogActionColumn.LEFT,
                            isDestructive = true,
                        )
                    // Put Delete at the very top of the "Playback & quick status" column
                    val firstLeftIdx = indexOfFirst { it.column == DialogActionColumn.LEFT }
                    if (firstLeftIdx >= 0) {
                        val firstLeft = this[firstLeftIdx]
                        set(firstLeftIdx, firstLeft.copy(sectionHeader = null))
                        add(firstLeftIdx, deleteSceneItem.copy(sectionHeader = firstLeft.sectionHeader))
                    } else {
                        add(deleteSceneItem)
                    }
                }
                if (item is PerformerData &&
                    server != null &&
                    scope != null &&
                    !readOnlyModeEnabled()
                ) {
                    // GigVault: switch a performer between the Bands and Artists pages
                    val bandTag = BandTags.configuredTagName(server)
                    if (server.serverPreferences.musicEventsMode && bandTag != null) {
                        val isBand = BandTags.isBand(item, bandTag)
                        add(
                            DialogItem(
                                context.getString(if (isBand) R.string.mark_as_solo_artist else R.string.mark_as_band),
                                Icons.Default.Edit,
                            ) {
                                launchSceneQuickAction(context, scope, onSceneMutated) {
                                    BandTags.setBand(server, item, bandTag, !isBand)
                                    context.getString(
                                        if (isBand) R.string.marked_as_solo_artist else R.string.marked_as_band,
                                        item.name,
                                    )
                                }
                            },
                        )
                    }
                    if (onOpenTextInput != null) {
                        add(
                            DialogItem(
                                context.getString(R.string.edit_performer_name),
                                Icons.Default.Edit,
                            ) {
                                onOpenTextInput.invoke(
                                    InputTextAction(
                                        title = context.getString(R.string.edit_performer_name),
                                        value = item.name,
                                        keyboardType = KeyboardType.Text,
                                        isValid = ::isValidEditedName,
                                        onSubmit = { newName ->
                                            launchSceneQuickAction(context, scope, onSceneMutated) {
                                                val updated =
                                                    MutationEngine(server).updatePerformer(
                                                        performerId = item.id,
                                                        name = newName,
                                                    )
                                                if (updated == null) {
                                                    throw IllegalStateException(
                                                        context.getString(R.string.error_updating_performer_name),
                                                    )
                                                }
                                                context.getString(R.string.performer_name_updated)
                                            }
                                        },
                                    ),
                                )
                            },
                        )
                    }
                    if (onOpenPicker != null) {
                        add(
                            addRelationMenuItem(
                                context = context,
                                label = context.getString(R.string.rc_add_tag),
                                leadingContent = {
                                    Icon(
                                        painter = painterResource(R.drawable.default_tag),
                                        contentDescription = context.getString(R.string.rc_add_tag),
                                        modifier = Modifier.size(24.dp),
                                    )
                                },
                                dataType = DataType.TAG,
                                pickerTitle = "${context.getString(R.string.rc_add_tag)} — ${item.name}",
                                fetchExistingIds = { qe ->
                                    qe.getPerformer(item.id)?.tags?.map { it.slimTagData.id } ?: emptyList()
                                },
                                applyUpdatedIds = { me, ids ->
                                    me.updatePerformer(performerId = item.id, tagIds = ids)
                                },
                            ),
                        )
                    }
                    add(
                        DialogItem(
                            context.getString(R.string.rc_auto_tag),
                            Icons.Default.Build,
                        ) {
                            launchSceneQuickAction(context, scope, onSceneMutated = null) {
                                MutationEngine(server).triggerAutoTag(performerIds = listOf(item.id))
                                context.getString(R.string.rc_auto_tag_started, item.name)
                            }
                        },
                    )
                    add(
                        DialogItem(
                            onClick = {
                                onLongClick.invoke(
                                    DialogParams(
                                        fromLongClick = false,
                                        title = context.getString(R.string.confirm_delete_performer, item.name),
                                        items =
                                            listOf(
                                                DialogItem(
                                                    context.getString(R.string.stashapp_actions_cancel),
                                                    Icons.Default.Clear,
                                                ) {},
                                                DialogItem(
                                                    onClick = {
                                                        launchSceneQuickAction(context, scope, onSceneMutated) {
                                                            val ok = MutationEngine(server).deletePerformer(item.id)
                                                            if (!ok) {
                                                                throw IllegalStateException(
                                                                    context.getString(R.string.error_deleting_performer),
                                                                )
                                                            }
                                                            context.getString(R.string.stashapp_actions_delete) + ": ${item.name}"
                                                        }
                                                    },
                                                    headlineContent = {
                                                        Text(context.getString(R.string.stashapp_actions_delete))
                                                    },
                                                    leadingContent = {
                                                        Icon(
                                                            imageVector = Icons.Default.Delete,
                                                            contentDescription = context.getString(R.string.stashapp_actions_delete),
                                                            tint = Color.Red,
                                                        )
                                                    },
                                                    isDestructive = true,
                                                ),
                                            ),
                                    ),
                                )
                            },
                            headlineContent = {
                                Text(context.getString(R.string.delete_performer))
                            },
                            leadingContent = {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = context.getString(R.string.delete_performer),
                                    tint = Color.Red,
                                )
                            },
                            isDestructive = true,
                        ),
                    )
                }
                if (item is StudioData &&
                    server != null &&
                    scope != null &&
                    onOpenTextInput != null &&
                    !readOnlyModeEnabled()
                ) {
                    add(
                        DialogItem(
                            context.getString(R.string.edit_studio_menu),
                            Icons.Default.Edit,
                        ) {
                            onLongClick.invoke(
                                buildStudioEditMenu(context, server, scope, onOpenTextInput, item),
                            )
                        },
                    )
                }
                if (item is GroupData &&
                    server != null &&
                    scope != null &&
                    onOpenTextInput != null &&
                    !readOnlyModeEnabled()
                ) {
                    val musicMode = server.serverPreferences.musicEventsMode
                    add(
                        DialogItem(
                            context.getString(if (musicMode) R.string.edit_festival_menu else R.string.edit_group_menu),
                            Icons.Default.Edit,
                        ) {
                            onLongClick.invoke(buildGroupEditMenu(context, server, scope, onOpenTextInput, item, musicMode))
                        },
                    )
                }
                if (item is GalleryData &&
                    server != null &&
                    scope != null &&
                    !readOnlyModeEnabled()
                ) {
                    val galleryName = extractTitle(item) ?: item.id
                    if (onOpenPicker != null) {
                        add(
                            addRelationMenuItem(
                                context = context,
                                label = context.getString(R.string.rc_add_tag),
                                leadingContent = {
                                    Icon(
                                        painter = painterResource(R.drawable.default_tag),
                                        contentDescription = context.getString(R.string.rc_add_tag),
                                        modifier = Modifier.size(24.dp),
                                    )
                                },
                                dataType = DataType.TAG,
                                pickerTitle = "${context.getString(R.string.rc_add_tag)} — $galleryName",
                                fetchExistingIds = { qe ->
                                    qe.getGallery(item.id)?.tags?.map { it.slimTagData.id } ?: emptyList()
                                },
                                applyUpdatedIds = { me, ids ->
                                    me.updateGallery(galleryId = item.id, tagIds = ids)
                                },
                            ),
                        )
                        add(
                            addRelationMenuItem(
                                context = context,
                                label = context.getString(R.string.rc_add_performer),
                                leadingContent = {
                                    Icon(
                                        imageVector = Icons.Default.Person,
                                        contentDescription = context.getString(R.string.rc_add_performer),
                                    )
                                },
                                dataType = DataType.PERFORMER,
                                pickerTitle = "${context.getString(R.string.rc_add_performer)} — $galleryName",
                                fetchExistingIds = { qe ->
                                    qe.getGallery(item.id)?.performers?.map { it.slimPerformerData.id } ?: emptyList()
                                },
                                applyUpdatedIds = { me, ids ->
                                    me.updateGallery(galleryId = item.id, performerIds = ids)
                                },
                            ),
                        )
                        add(
                            addRelationMenuItem(
                                context = context,
                                label = context.getString(R.string.rc_add_scene),
                                leadingContent = {
                                    Icon(
                                        painter = painterResource(R.drawable.default_scene),
                                        contentDescription = context.getString(R.string.rc_add_scene),
                                        modifier = Modifier.size(24.dp),
                                    )
                                },
                                dataType = DataType.SCENE,
                                pickerTitle = "${context.getString(R.string.rc_add_scene)} — $galleryName",
                                allowCreate = false,
                                fetchExistingIds = { qe ->
                                    qe.getGallery(item.id)?.scenes?.map { it.id } ?: emptyList()
                                },
                                applyUpdatedIds = { me, ids ->
                                    me.updateGallery(galleryId = item.id, sceneIds = ids)
                                },
                            ),
                        )
                    }
                    if (item.image_count > 0) {
                        add(
                            DialogItem(
                                onClick = {
                                    triggerSetGalleryCoverFromGallery(
                                        context = context,
                                        server = server,
                                        scope = scope,
                                        galleryId = item.id,
                                        galleryName = galleryName,
                                        showDialog = onLongClick,
                                        onMutated = onSceneMutated,
                                    )
                                },
                                headlineContent = {
                                    Text(context.getString(R.string.rc_choose_gallery_cover_image))
                                },
                                leadingContent = {
                                    Icon(
                                        painter = painterResource(R.drawable.default_image),
                                        contentDescription =
                                            context.getString(R.string.rc_choose_gallery_cover_image),
                                        modifier = Modifier.size(24.dp),
                                    )
                                },
                            ),
                        )
                    }
                    add(
                        DialogItem(
                            onClick = {
                                onLongClick.invoke(
                                    DialogParams(
                                        fromLongClick = false,
                                        title = context.getString(R.string.confirm_delete_gallery, galleryName),
                                        items =
                                            listOf(
                                                DialogItem(
                                                    context.getString(R.string.stashapp_actions_cancel),
                                                    Icons.Default.Clear,
                                                ) {},
                                                DialogItem(
                                                    onClick = {
                                                        launchSceneQuickAction(context, scope, onSceneMutated) {
                                                            val ok =
                                                                MutationEngine(server).deleteGallery(
                                                                    galleryId = item.id,
                                                                    deleteFiles = false,
                                                                    deleteGenerated = true,
                                                                )
                                                            if (!ok) {
                                                                throw IllegalStateException(
                                                                    context.getString(R.string.error_deleting_gallery),
                                                                )
                                                            }
                                                            context.getString(R.string.stashapp_actions_delete) + ": $galleryName"
                                                        }
                                                    },
                                                    headlineContent = {
                                                        Text(context.getString(R.string.delete_keep_files))
                                                    },
                                                    leadingContent = {
                                                        Icon(
                                                            imageVector = Icons.Default.Delete,
                                                            contentDescription = context.getString(R.string.delete_keep_files),
                                                        )
                                                    },
                                                    isDestructive = true,
                                                ),
                                                DialogItem(
                                                    onClick = {
                                                        launchSceneQuickAction(context, scope, onSceneMutated) {
                                                            val ok =
                                                                MutationEngine(server).deleteGallery(
                                                                    galleryId = item.id,
                                                                    deleteFiles = true,
                                                                    deleteGenerated = true,
                                                                )
                                                            if (!ok) {
                                                                throw IllegalStateException(
                                                                    context.getString(R.string.error_deleting_gallery),
                                                                )
                                                            }
                                                            context.getString(R.string.stashapp_actions_delete) + ": $galleryName"
                                                        }
                                                    },
                                                    headlineContent = {
                                                        Text(context.getString(R.string.delete_with_files))
                                                    },
                                                    leadingContent = {
                                                        Icon(
                                                            imageVector = Icons.Default.Delete,
                                                            contentDescription = context.getString(R.string.delete_with_files),
                                                            tint = Color.Red,
                                                        )
                                                    },
                                                    isDestructive = true,
                                                ),
                                            ),
                                    ),
                                )
                            },
                            headlineContent = {
                                Text(context.getString(R.string.delete_gallery))
                            },
                            leadingContent = {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = context.getString(R.string.delete_gallery),
                                    tint = Color.Red,
                                )
                            },
                            isDestructive = true,
                        ),
                    )
                }
                if (item is ImageData) {
                    val imageName = extractTitle(item) ?: item.id
                    val imageUrl = item.paths.image
                    val canMutate = server != null && scope != null && !readOnlyModeEnabled()
                    val imageFilter = filterAndPosition?.filter?.objectFilter as? ImageFilterType
                    val galleryIds =
                        (
                            item.galleries.map { it.id } +
                                imageFilter?.galleries?.getOrNull()?.value?.getOrNull().orEmpty()
                        ).distinct()
                    val contextPerformerIds =
                        imageFilter?.performers?.getOrNull()?.value?.getOrNull().orEmpty().distinct()
                    if (canMutate && imageUrl.isNotNullOrBlank() && (item.performers.isNotEmpty() || galleryIds.isNotEmpty() || contextPerformerIds.isNotEmpty() || onOpenPicker != null)) {
                        add(
                            DialogItem(
                                onClick = {
                                    triggerUpdatePerformerImage(
                                        context = context,
                                        server = server,
                                        scope = scope,
                                        imageName = imageName,
                                        imageUrl = imageUrl,
                                        attachedPerformers = item.performers.map { it.id to it.name },
                                        showDialog = onLongClick,
                                        openPerformerPicker = onOpenPicker,
                                        galleryIds = galleryIds,
                                        contextPerformerIds = contextPerformerIds,
                                        onMutated = onSceneMutated,
                                    )
                                },
                                headlineContent = {
                                    Text(context.getString(R.string.rc_set_performer_image))
                                },
                                leadingContent = {
                                    Icon(
                                        imageVector = Icons.Default.Person,
                                        contentDescription = context.getString(R.string.rc_set_performer_image),
                                    )
                                },
                            ),
                        )
                    }
                    if (canMutate && (item.galleries.isNotEmpty() || onOpenPicker != null)) {
                        add(
                            DialogItem(
                                onClick = {
                                    triggerSetGalleryCover(
                                        context = context,
                                        server = server,
                                        scope = scope,
                                        imageId = item.id,
                                        imageName = imageName,
                                        attachedGalleries = item.galleries.map { it.id to "" },
                                        showDialog = onLongClick,
                                        openGalleryPicker = onOpenPicker,
                                        onMutated = onSceneMutated,
                                    )
                                },
                                headlineContent = {
                                    Text(context.getString(R.string.rc_set_gallery_cover))
                                },
                                leadingContent = {
                                    Icon(
                                        painter = painterResource(R.drawable.default_gallery),
                                        contentDescription = context.getString(R.string.rc_set_gallery_cover),
                                        modifier = Modifier.size(24.dp),
                                    )
                                },
                            ),
                        )
                    }
                    if (canMutate && item.galleries.isNotEmpty()) {
                        add(
                            DialogItem(
                                onClick = {
                                    triggerSetSceneCoverFromImage(
                                        context = context,
                                        server = server,
                                        scope = scope,
                                        image = item,
                                        showDialog = onLongClick,
                                        onMutated = onSceneMutated,
                                    )
                                },
                                headlineContent = {
                                    Text(context.getString(R.string.rc_set_scene_cover))
                                },
                                leadingContent = {
                                    Icon(
                                        painter = painterResource(R.drawable.default_scene),
                                        contentDescription = context.getString(R.string.rc_set_scene_cover),
                                        modifier = Modifier.size(24.dp),
                                    )
                                },
                            ),
                        )
                    }
                    if (filterAndPosition != null) {
                        add(
                            DialogItem(
                                onClick = {
                                    itemOnClick.onClick(item, filterAndPosition)
                                },
                                headlineContent = {
                                    Text(context.getString(R.string.rc_open_image))
                                },
                                leadingContent = {
                                    Icon(
                                        painter = painterResource(R.drawable.default_image),
                                        contentDescription = context.getString(R.string.rc_open_image),
                                        modifier = Modifier.size(24.dp),
                                    )
                                },
                            ),
                        )
                    }
                    if (canMutate && onOpenPicker != null) {
                        add(
                            addRelationMenuItem(
                                context = context,
                                label = context.getString(R.string.rc_add_tag),
                                leadingContent = {
                                    Icon(
                                        painter = painterResource(R.drawable.default_tag),
                                        contentDescription = context.getString(R.string.rc_add_tag),
                                        modifier = Modifier.size(24.dp),
                                    )
                                },
                                dataType = DataType.TAG,
                                pickerTitle = "${context.getString(R.string.rc_add_tag)} — $imageName",
                                fetchExistingIds = { qe ->
                                    qe.getImage(item.id)?.tags?.map { it.id } ?: emptyList()
                                },
                                applyUpdatedIds = { me, ids ->
                                    me.updateImage(imageId = item.id, tagIds = ids)
                                },
                            ),
                        )
                        add(
                            addRelationMenuItem(
                                context = context,
                                label = context.getString(R.string.rc_add_performer),
                                leadingContent = {
                                    Icon(
                                        imageVector = Icons.Default.Person,
                                        contentDescription = context.getString(R.string.rc_add_performer),
                                    )
                                },
                                dataType = DataType.PERFORMER,
                                pickerTitle = "${context.getString(R.string.rc_add_performer)} — $imageName",
                                fetchExistingIds = { qe ->
                                    qe.getImage(item.id)?.performers?.map { it.id } ?: emptyList()
                                },
                                applyUpdatedIds = { me, ids ->
                                    me.updateImage(imageId = item.id, performerIds = ids)
                                },
                            ),
                        )
                    }
                }
                if (item is TagData &&
                    server != null &&
                    scope != null &&
                    !readOnlyModeEnabled()
                ) {
                    add(
                        DialogItem(
                            context.getString(R.string.rc_auto_tag),
                            Icons.Default.Build,
                        ) {
                            launchSceneQuickAction(context, scope, onSceneMutated = null) {
                                MutationEngine(server).triggerAutoTag(tagIds = listOf(item.id))
                                context.getString(R.string.rc_auto_tag_started, item.name)
                            }
                        },
                    )
                    add(
                        DialogItem(
                            onClick = {
                                onLongClick.invoke(
                                    DialogParams(
                                        fromLongClick = false,
                                        title = context.getString(R.string.rc_confirm_delete_tag, item.name),
                                        items =
                                            listOf(
                                                DialogItem(
                                                    context.getString(R.string.stashapp_actions_cancel),
                                                    Icons.Default.Clear,
                                                ) {},
                                                DialogItem(
                                                    onClick = {
                                                        launchSceneQuickAction(context, scope, onSceneMutated) {
                                                            val ok = MutationEngine(server).deleteTag(item.id)
                                                            if (!ok) {
                                                                throw IllegalStateException(
                                                                    context.getString(R.string.rc_error_deleting_tag),
                                                                )
                                                            }
                                                            context.getString(R.string.stashapp_actions_delete) + ": ${item.name}"
                                                        }
                                                    },
                                                    headlineContent = {
                                                        Text(context.getString(R.string.stashapp_actions_delete))
                                                    },
                                                    leadingContent = {
                                                        Icon(
                                                            imageVector = Icons.Default.Delete,
                                                            contentDescription = context.getString(R.string.stashapp_actions_delete),
                                                            tint = Color.Red,
                                                        )
                                                    },
                                                    isDestructive = true,
                                                ),
                                            ),
                                    ),
                                )
                            },
                            headlineContent = {
                                Text(context.getString(R.string.rc_delete_tag))
                            },
                            leadingContent = {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = context.getString(R.string.rc_delete_tag),
                                    tint = Color.Red,
                                )
                            },
                            isDestructive = true,
                        ),
                    )
                }
                addAll(
                    buildNavigationLongPressItems(
                        context = context,
                        onScrollToTop = ScrollToTopRegistry.activeScrollToTopAction(),
                        onBackHome = if (isOnHomeScreen()) null else { { nav.goToMain() } },
                    ),
                )
            }
        onLongClick.invoke(DialogParams(true, title, items))
    }
}

data class LongClickerAction<T>(
    @StringRes val title: Int,
    val filter: (T) -> Boolean,
    val action: (T, FilterAndPosition?) -> Unit,
) {
    val id: Int = idCounter.getAndIncrement()

    companion object {
        private val idCounter = AtomicInteger(0)
    }
}

data class LongClickPopup(
    val item: Any,
    val filterAndPosition: FilterAndPosition?,
    val actions: List<LongClickerAction<Any>>,
)

fun buildLongClickActionList(
    nav: NavigationManager,
    itemOnClicker: ItemOnClicker<Any>,
): List<LongClickerAction<Any>> =
    listOf(
        LongClickerAction<Any>(
            R.string.go_to,
            { true },
            { item, fp -> itemOnClicker.onClick(item, fp!!) },
        ),
        LongClickerAction<Any>(
            R.string.play_scene,
            { it is SlimSceneData && (it.resume_position == null || it.resume_position!! <= 0) },
            { item, _ ->
                item as SlimSceneData
                nav.navigate(Destination.Playback(item.id, 0L, PlaybackMode.Choose))
            },
        ),
        LongClickerAction<Any>(
            R.string.resume,
            { it is SlimSceneData && (it.resume_position != null && it.resume_position!! > 0) },
            { item, _ ->
                item as SlimSceneData
                nav.navigate(
                    Destination.Playback(
                        item.id,
                        item.resume_position ?: 0,
                        PlaybackMode.Choose,
                    ),
                )
            },
        ),
        LongClickerAction<Any>(
            R.string.restart,
            { it is SlimSceneData && (it.resume_position != null && it.resume_position!! > 0) },
            { item, _ ->
                item as SlimSceneData
                nav.navigate(Destination.Playback(item.id, 0L, PlaybackMode.Choose))
            },
        ),
    )

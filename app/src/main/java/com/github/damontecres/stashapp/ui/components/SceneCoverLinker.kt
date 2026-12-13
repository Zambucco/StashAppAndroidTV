package com.github.damontecres.stashapp.ui.components

import android.content.Context
import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.apollographql.apollo.api.Optional
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.api.fragment.ImageData
import com.github.damontecres.stashapp.api.type.CriterionModifier
import com.github.damontecres.stashapp.api.type.FindFilterType
import com.github.damontecres.stashapp.api.type.ImageFilterType
import com.github.damontecres.stashapp.api.type.MultiCriterionInput
import com.github.damontecres.stashapp.api.type.SortDirectionEnum
import com.github.damontecres.stashapp.util.MutationEngine
import com.github.damontecres.stashapp.util.QueryEngine
import com.github.damontecres.stashapp.util.StashServer
import com.github.damontecres.stashapp.ui.pages.DialogParams
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Context-menu helpers that link gallery images and scene covers.
 *
 * Stash has no mutation that copies a scene's screenshot into a gallery (gallery covers must be one
 * of the gallery's own images), so the linkage works like this:
 * - Gallery/image -> scene cover: a scene's cover image accepts any URL, so the gallery cover (or a
 *   selected image of the gallery) is set as the cover of a scene linked to that gallery.
 * - Scene -> gallery cover: pick one of the images of a gallery linked to the scene.
 */
private const val TAG = "SceneCoverLinker"

private const val MAX_COVER_IMAGE_CHOICES = 200

/**
 * Set the cover of a scene linked to [image] (via the image's galleries) to the image itself.
 */
internal fun triggerSetSceneCoverFromImage(
    context: Context,
    server: StashServer,
    scope: CoroutineScope,
    image: ImageData,
    showDialog: (DialogParams) -> Unit,
    onMutated: (() -> Unit)? = null,
) {
    val imageUrl = image.paths.image
    if (imageUrl.isNullOrBlank()) {
        Toast
            .makeText(context, context.getString(R.string.failed_update), Toast.LENGTH_SHORT)
            .show()
        return
    }
    val imageName = image.title?.takeIf { it.isNotBlank() } ?: image.id
    val galleryIds = image.galleries.map { it.id }
    if (galleryIds.isEmpty()) {
        Toast
            .makeText(context, context.getString(R.string.rc_no_linked_scene), Toast.LENGTH_LONG)
            .show()
        return
    }
    scope.launch(Dispatchers.Main) {
        val scenes =
            try {
                withContext(Dispatchers.IO) {
                    QueryEngine(server)
                        .getGalleries(galleryIds)
                        .flatMap { gallery -> gallery.scenes.map { it.id } }
                        .distinct()
                }
            } catch (ex: Exception) {
                Log.e(TAG, "Failed loading galleries for image $imageName", ex)
                Toast
                    .makeText(
                        context,
                        ex.localizedMessage ?: context.getString(R.string.failed_update),
                        Toast.LENGTH_SHORT,
                    ).show()
                return@launch
            }
        if (scenes.isEmpty()) {
            Toast
                .makeText(context, context.getString(R.string.rc_no_linked_scene), Toast.LENGTH_LONG)
                .show()
            return@launch
        }
        triggerSetSceneCover(
            context = context,
            server = server,
            scope = scope,
            imageUrl = imageUrl,
            imageName = imageName,
            linkedScenes = scenes.map { it to "" },
            showDialog = showDialog,
            onMutated = onMutated,
        )
    }
}

/**
 * Set [imageUrl] as the cover of one of [linkedScenes] (id to title, title may be blank).
 */
internal fun triggerSetSceneCover(
    context: Context,
    server: StashServer,
    scope: CoroutineScope,
    imageUrl: String,
    imageName: String,
    linkedScenes: List<Pair<String, String>>,
    showDialog: (DialogParams) -> Unit,
    onMutated: (() -> Unit)? = null,
) {
    val distinct = linkedScenes.distinctBy { it.first }
    when {
        distinct.isEmpty() -> {
            Toast
                .makeText(context, context.getString(R.string.rc_no_linked_scene), Toast.LENGTH_LONG)
                .show()
        }

        distinct.size == 1 -> {
            val (sceneId, sceneTitle) = distinct.first()
            applySceneCover(context, server, scope, sceneId, sceneTitle, imageUrl, onMutated)
        }

        else -> {
            scope.launch(Dispatchers.Main) {
                val resolved =
                    withContext(Dispatchers.IO) {
                        resolveSceneTitles(server, distinct)
                    }
                showDialog(
                    DialogParams(
                        fromLongClick = false,
                        title = "${context.getString(R.string.rc_set_scene_cover)} — $imageName",
                        items =
                            resolved.map { (sceneId, sceneTitle) ->
                                DialogItem(
                                    onClick = {
                                        applySceneCover(
                                            context,
                                            server,
                                            scope,
                                            sceneId,
                                            sceneTitle,
                                            imageUrl,
                                            onMutated,
                                        )
                                    },
                                    headlineContent = { Text(sceneTitle.ifBlank { sceneId }) },
                                    leadingContent = {
                                        Icon(
                                            painter = painterResource(R.drawable.default_scene),
                                            contentDescription = null,
                                            modifier = Modifier.size(24.dp),
                                        )
                                    },
                                )
                            },
                    ),
                )
            }
        }
    }
}

/**
 * Set a gallery cover by picking one of the images of the gallery.
 *
 * @param galleryId the gallery whose cover is changed
 * @param galleryName used in the dialog title
 */
internal fun triggerSetGalleryCoverFromGallery(
    context: Context,
    server: StashServer,
    scope: CoroutineScope,
    galleryId: String,
    galleryName: String,
    showDialog: (DialogParams) -> Unit,
    onMutated: (() -> Unit)? = null,
) {
    scope.launch(Dispatchers.Main) {
        val images =
            try {
                withContext(Dispatchers.IO) { loadGalleryImages(server, galleryId) }
            } catch (ex: Exception) {
                Log.e(TAG, "Failed loading images for gallery $galleryId", ex)
                Toast
                    .makeText(
                        context,
                        ex.localizedMessage ?: context.getString(R.string.failed_update),
                        Toast.LENGTH_SHORT,
                    ).show()
                return@launch
            }
        if (images.isEmpty()) {
            Toast
                .makeText(context, context.getString(R.string.rc_gallery_has_no_images), Toast.LENGTH_LONG)
                .show()
            return@launch
        }
        showDialog(
            DialogParams(
                fromLongClick = false,
                title = "${context.getString(R.string.rc_choose_gallery_cover_image)} — $galleryName",
                items =
                    images.mapIndexed { index, image ->
                        val imageLabel =
                            image.title?.takeIf { it.isNotBlank() }
                                ?: context.getString(R.string.rc_image_number, index + 1)
                        DialogItem(
                            onClick = {
                                applyGalleryCover(context, server, scope, galleryId, image.id, onMutated)
                            },
                            headlineContent = { Text(imageLabel) },
                            leadingContent = {
                                val thumbnail = image.paths.thumbnail
                                if (!thumbnail.isNullOrBlank()) {
                                    AsyncImage(
                                        model = thumbnail,
                                        contentDescription = imageLabel,
                                        contentScale = ContentScale.Crop,
                                        modifier =
                                            Modifier
                                                .size(56.dp)
                                                .clip(RoundedCornerShape(6.dp)),
                                    )
                                }
                            },
                        )
                    },
            ),
        )
    }
}

/**
 * Set the cover of one of the galleries linked to a scene, chosen from that gallery's images.
 *
 * @param linkedGalleries gallery id to title (title may be blank)
 */
internal fun triggerSetGalleryCoverFromScene(
    context: Context,
    server: StashServer,
    scope: CoroutineScope,
    linkedGalleries: List<Pair<String, String>>,
    showDialog: (DialogParams) -> Unit,
    onMutated: (() -> Unit)? = null,
) {
    val distinct = linkedGalleries.distinctBy { it.first }
    when {
        distinct.isEmpty() -> {
            Toast
                .makeText(context, context.getString(R.string.rc_no_linked_gallery), Toast.LENGTH_LONG)
                .show()
        }

        distinct.size == 1 -> {
            val (galleryId, galleryTitle) = distinct.first()
            triggerSetGalleryCoverFromGallery(
                context = context,
                server = server,
                scope = scope,
                galleryId = galleryId,
                galleryName = galleryTitle.ifBlank { galleryId },
                showDialog = showDialog,
                onMutated = onMutated,
            )
        }

        else -> {
            showDialog(
                DialogParams(
                    fromLongClick = false,
                    title = context.getString(R.string.rc_set_gallery_cover_from_scene),
                    items =
                        distinct.map { (galleryId, galleryTitle) ->
                            DialogItem(
                                onClick = {
                                    triggerSetGalleryCoverFromGallery(
                                        context = context,
                                        server = server,
                                        scope = scope,
                                        galleryId = galleryId,
                                        galleryName = galleryTitle.ifBlank { galleryId },
                                        showDialog = showDialog,
                                        onMutated = onMutated,
                                    )
                                },
                                headlineContent = { Text(galleryTitle.ifBlank { galleryId }) },
                                leadingContent = {
                                    Icon(
                                        painter = painterResource(R.drawable.default_gallery),
                                        contentDescription = null,
                                        modifier = Modifier.size(24.dp),
                                    )
                                },
                            )
                        },
                ),
            )
        }
    }
}

private fun applySceneCover(
    context: Context,
    server: StashServer,
    scope: CoroutineScope,
    sceneId: String,
    sceneTitle: String,
    imageUrl: String,
    onMutated: (() -> Unit)?,
) {
    launchSceneQuickAction(context, scope, onMutated) {
        val title =
            sceneTitle.ifBlank {
                QueryEngine(server).getScene(sceneId)?.title?.takeIf { it.isNotBlank() } ?: sceneId
            }
        MutationEngine(server).setSceneCoverFromUrl(sceneId, imageUrl)
            ?: throw IllegalStateException(context.getString(R.string.failed_update))
        context.getString(R.string.rc_scene_cover_updated, title)
    }
}

private fun applyGalleryCover(
    context: Context,
    server: StashServer,
    scope: CoroutineScope,
    galleryId: String,
    imageId: String,
    onMutated: (() -> Unit)?,
) {
    launchSceneQuickAction(context, scope, onMutated) {
        val updated = MutationEngine(server).setGalleryCover(galleryId, imageId)
        if (!updated) {
            throw IllegalStateException(context.getString(R.string.failed_update))
        }
        context.getString(R.string.rc_gallery_cover_updated)
    }
}

/**
 * Fill in missing scene titles (e.g. scenes found via a gallery only carry their id).
 */
private suspend fun resolveSceneTitles(
    server: StashServer,
    scenes: List<Pair<String, String>>,
): List<Pair<String, String>> {
    if (scenes.none { it.second.isBlank() }) {
        return scenes
    }
    val queryEngine = QueryEngine(server)
    return scenes.map { (sceneId, sceneTitle) ->
        val title =
            sceneTitle.ifBlank {
                runCatching { queryEngine.getScene(sceneId)?.title }
                    .getOrNull()
                    .orEmpty()
            }
        sceneId to title
    }
}

private suspend fun loadGalleryImages(
    server: StashServer,
    galleryId: String,
): List<ImageData> =
    QueryEngine(server).findImages(
        findFilter =
            FindFilterType(
                sort = Optional.present("path"),
                direction = Optional.present(SortDirectionEnum.ASC),
                per_page = Optional.present(MAX_COVER_IMAGE_CHOICES),
            ),
        imageFilter =
            ImageFilterType(
                galleries =
                    Optional.present(
                        MultiCriterionInput(
                            value = Optional.present(listOf(galleryId)),
                            modifier = CriterionModifier.INCLUDES,
                        ),
                    ),
            ),
        useRandom = false,
    )

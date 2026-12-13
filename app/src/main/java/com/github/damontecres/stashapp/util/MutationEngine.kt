package com.github.damontecres.stashapp.util

import android.util.Base64
import android.util.Log
import com.apollographql.apollo.ApolloClient
import com.apollographql.apollo.api.ApolloResponse
import com.apollographql.apollo.api.Mutation
import com.apollographql.apollo.api.Optional
import com.github.damontecres.stashapp.api.ConfigurationUIQuery
import com.github.damontecres.stashapp.api.ConfigurePluginMutation
import com.github.damontecres.stashapp.api.ConfigureUIMutation
import com.github.damontecres.stashapp.api.ConfigureUISettingMutation
import com.github.damontecres.stashapp.api.CreateGroupMutation
import com.github.damontecres.stashapp.api.CreateMarkerMutation
import com.github.damontecres.stashapp.api.CreatePerformerMutation
import com.github.damontecres.stashapp.api.CreateStudioMutation
import com.github.damontecres.stashapp.api.CreateTagMutation
import com.github.damontecres.stashapp.api.DeleteGalleryMutation
import com.github.damontecres.stashapp.api.DeleteMarkerMutation
import com.github.damontecres.stashapp.api.DeletePerformerMutation
import com.github.damontecres.stashapp.api.DeleteSceneMutation
import com.github.damontecres.stashapp.api.DeleteTagMutation
import com.github.damontecres.stashapp.api.DestroySavedFilterMutation
import com.github.damontecres.stashapp.api.ImageDecrementOMutation
import com.github.damontecres.stashapp.api.ImageIncrementOMutation
import com.github.damontecres.stashapp.api.ImageResetOMutation
import com.github.damontecres.stashapp.api.InstallPackagesMutation
import com.github.damontecres.stashapp.api.MetadataAutoTagMutation
import com.github.damontecres.stashapp.api.MetadataGenerateMutation
import com.github.damontecres.stashapp.api.MetadataIdentifyMutation
import com.github.damontecres.stashapp.api.MetadataScanMutation
import com.github.damontecres.stashapp.api.RunPluginTaskMutation
import com.github.damontecres.stashapp.api.SaveFilterMutation
import com.github.damontecres.stashapp.api.SceneAddOMutation
import com.github.damontecres.stashapp.api.SceneAddPlayCountMutation
import com.github.damontecres.stashapp.api.SceneDeleteOMutation
import com.github.damontecres.stashapp.api.SceneResetActivityMutation
import com.github.damontecres.stashapp.api.SceneResetOMutation
import com.github.damontecres.stashapp.api.SceneResetPlayCountMutation
import com.github.damontecres.stashapp.api.SceneSaveActivityMutation
import com.github.damontecres.stashapp.api.SceneUpdateMutation
import com.github.damontecres.stashapp.api.SetGalleryCoverMutation
import com.github.damontecres.stashapp.api.UpdateGalleryMutation
import com.github.damontecres.stashapp.api.UpdateGroupMutation
import com.github.damontecres.stashapp.api.UpdateImageMutation
import com.github.damontecres.stashapp.api.UpdateMarkerMutation
import com.github.damontecres.stashapp.api.UpdatePerformerMutation
import com.github.damontecres.stashapp.api.UpdateStudioMutation
import com.github.damontecres.stashapp.api.UpdateTagMutation
import com.github.damontecres.stashapp.api.fragment.FullMarkerData
import com.github.damontecres.stashapp.api.fragment.GalleryData
import com.github.damontecres.stashapp.api.fragment.GroupData
import com.github.damontecres.stashapp.api.fragment.PerformerData
import com.github.damontecres.stashapp.api.fragment.SavedFilter
import com.github.damontecres.stashapp.api.fragment.StudioData
import com.github.damontecres.stashapp.api.fragment.TagData
import com.github.damontecres.stashapp.api.type.AutoTagMetadataInput
import com.github.damontecres.stashapp.api.type.DestroyFilterInput
import com.github.damontecres.stashapp.api.type.GalleryDestroyInput
import com.github.damontecres.stashapp.api.type.GallerySetCoverInput
import com.github.damontecres.stashapp.api.type.GalleryUpdateInput
import com.github.damontecres.stashapp.api.type.GenerateMetadataInput
import com.github.damontecres.stashapp.api.type.GroupCreateInput
import com.github.damontecres.stashapp.api.type.GroupUpdateInput
import com.github.damontecres.stashapp.api.type.ImageUpdateInput
import com.github.damontecres.stashapp.api.type.PackageSpecInput
import com.github.damontecres.stashapp.api.type.PackageType
import com.github.damontecres.stashapp.api.type.PerformerCreateInput
import com.github.damontecres.stashapp.api.type.PerformerDestroyInput
import com.github.damontecres.stashapp.api.type.PerformerUpdateInput
import com.github.damontecres.stashapp.api.type.SaveFilterInput
import com.github.damontecres.stashapp.api.type.ScanMetadataInput
import com.github.damontecres.stashapp.api.type.SceneDestroyInput
import com.github.damontecres.stashapp.api.type.SceneGroupInput
import com.github.damontecres.stashapp.api.type.SceneMarkerCreateInput
import com.github.damontecres.stashapp.api.type.SceneMarkerUpdateInput
import com.github.damontecres.stashapp.api.type.SceneUpdateInput
import com.github.damontecres.stashapp.api.type.StudioCreateInput
import com.github.damontecres.stashapp.api.type.StudioUpdateInput
import com.github.damontecres.stashapp.api.type.TagCreateInput
import com.github.damontecres.stashapp.api.type.TagDestroyInput
import com.github.damontecres.stashapp.api.type.TagUpdateInput
import com.github.damontecres.stashapp.data.OCounter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.util.concurrent.atomic.AtomicInteger

internal fun normalizeEditedName(raw: String?): String? =
    raw
        ?.replace(Regex("[\r\n]+"), " ")
        ?.trim()
        ?.takeIf { it.isNotEmpty() }

internal fun isValidEditedName(raw: String?): Boolean = normalizeEditedName(raw) != null

private val ISO_DATE_REGEX = Regex("""^(\d{4})-(\d{1,2})-(\d{1,2})$""")
private val DMY_DATE_REGEX = Regex("""^(\d{1,2})[/.\-](\d{1,2})[/.\-](\d{4})$""")

/**
 * Normalizes a typed date to Stash's `YYYY-MM-DD`. Accepts `YYYY-MM-DD` or day-first `DD/MM/YYYY`
 * (also `-` or `.` separators). Returns an empty string for blank input (clear the date) and null when invalid.
 */
internal fun normalizeEditedDate(raw: String?): String? {
    val text = raw?.trim().orEmpty()
    if (text.isEmpty()) return ""
    val (y, m, d) =
        ISO_DATE_REGEX.matchEntire(text)?.destructured?.let { (y, m, d) -> Triple(y, m, d) }
            ?: DMY_DATE_REGEX.matchEntire(text)?.destructured?.let { (d, m, y) -> Triple(y, m, d) }
            ?: return null
    return runCatching {
        java.time.LocalDate
            .of(y.toInt(), m.toInt(), d.toInt())
            .toString()
    }.getOrNull()
}

internal fun isValidEditedDate(raw: String?): Boolean = normalizeEditedDate(raw) != null

/**
 * Class for sending graphql mutations
 */
class MutationEngine(
    apolloClient: ApolloClient,
    server: StashServer?,
) : StashEngine(apolloClient, server) {
    constructor(server: StashServer) : this(server.apolloClient, server)

    private val readOnlyMode = readOnlyModeEnabled()

    suspend fun <D : Mutation.Data> executeMutation(
        mutation: Mutation<D>,
        overrideReadOnly: Boolean = false,
    ): ApolloResponse<D> =
        withContext(Dispatchers.IO) {
            if (!overrideReadOnly && readOnlyMode) {
                throw IllegalStateException("Read only mode enabled!")
            }
            val mutationName = mutation.name()
            val id = MUTATION_ID.getAndIncrement()

            Log.v(TAG, "executeMutation $id $mutationName start")
            val response = client.mutation(mutation).execute()
            if (response.data != null) {
                Log.v(TAG, "executeMutation $id $mutationName successful")
                return@withContext response
            } else if (response.exception != null) {
                throw createException(id, mutationName, response.exception!!) { msg, ex ->
                    MutationException(id, mutationName, msg, ex)
                }
            } else {
                val errorMsgs = response.errors!!.joinToString("\n") { it.message }
                Log.e(TAG, "Errors in $id $mutationName: ${response.errors}")
                throw MutationException(id, mutationName, "Error in $mutationName: $errorMsgs")
            }
        }

    /**
     * Saves the resume time for a given scene
     *
     * @param sceneId the scene ID
     * @param position the video playback position in milliseconds
     * @param duration how long has the playback been in milliseconds
     */
    suspend fun saveSceneActivity(
        sceneId: String,
        position: Long,
        duration: Long? = null,
    ): Boolean {
        val resumeTime = position / 1000.0
        val playDuration = if (duration != null && duration >= 1) duration / 1000.0 else null
        Log.v(
            TAG,
            "SceneSaveActivity sceneId=$sceneId, position=$position, playDuration=$playDuration",
        )
        val mutation =
            SceneSaveActivityMutation(
                scene_id = sceneId,
                resume_time = resumeTime,
                play_duration = playDuration,
            )
        val result = executeMutation(mutation, true)
        val ok = result.data!!.sceneSaveActivity
        if (ok) {
            if (position <= 0L) {
                SceneWatchStateStore.recordResumeCleared(sceneId)
            } else {
                SceneWatchStateStore.recordProgress(sceneId, resumeTime)
            }
        }
        return ok
    }

    suspend fun incrementPlayCount(sceneId: String): Int {
        Log.v(TAG, "incrementPlayCount on $sceneId")
        val mutation = SceneAddPlayCountMutation(sceneId, emptyList())
        val result = executeMutation(mutation, true)
        val count = result.data!!.sceneAddPlay.count
        SceneWatchStateStore.recordPlayCount(sceneId, count)
        return count
    }

    suspend fun resetSceneActivity(
        sceneId: String,
        resetResume: Boolean = true,
        resetDuration: Boolean = false,
    ): Boolean {
        Log.v(TAG, "resetSceneActivity on $sceneId (resetResume=$resetResume, resetDuration=$resetDuration)")
        val mutation =
            SceneResetActivityMutation(
                scene_id = sceneId,
                reset_resume = resetResume,
                reset_duration = resetDuration,
            )
        val ok = executeMutation(mutation, true).data?.sceneResetActivity == true
        if (ok && resetResume) {
            SceneWatchStateStore.recordResumeCleared(sceneId)
        }
        return ok
    }

    suspend fun resetPlayCount(sceneId: String): Int {
        Log.v(TAG, "resetPlayCount on $sceneId")
        val mutation = SceneResetPlayCountMutation(scene_id = sceneId)
        val count = executeMutation(mutation, true).data?.sceneResetPlayCount ?: 0
        SceneWatchStateStore.recordPlayCount(sceneId, count)
        return count
    }

    suspend fun markSceneWatched(sceneId: String) {
        incrementPlayCount(sceneId)
        resetSceneActivity(sceneId, resetResume = true, resetDuration = false)
    }

    suspend fun markSceneUnwatched(sceneId: String) {
        resetPlayCount(sceneId)
        resetSceneActivity(sceneId, resetResume = true, resetDuration = true)
    }

    suspend fun clearSceneResume(sceneId: String) {
        resetSceneActivity(sceneId, resetResume = true, resetDuration = false)
    }

    private fun getServerBoolean(
        preferenceKey: String,
        defValue: Boolean = false,
    ): Optional<Boolean> =
        Optional.presentIfNotNull(
            serverPreferences?.preferences?.getBoolean(
                preferenceKey,
                defValue,
            ),
        )

    suspend fun triggerScan(): String {
        val mutation =
            MetadataScanMutation(
                ScanMetadataInput(
                    scanGenerateClipPreviews = getServerBoolean(ServerPreferences.PREF_SCAN_GENERATE_CLIP_PREVIEWS),
                    scanGenerateCovers =
                        getServerBoolean(
                            ServerPreferences.PREF_SCAN_GENERATE_COVERS,
                            true,
                        ),
                    scanGeneratePhashes = getServerBoolean(ServerPreferences.PREF_SCAN_GENERATE_PHASHES),
                    scanGeneratePreviews = getServerBoolean(ServerPreferences.PREF_SCAN_GENERATE_PREVIEWS),
                    scanGenerateSprites = getServerBoolean(ServerPreferences.PREF_SCAN_GENERATE_SPRITES),
                    scanGenerateThumbnails = getServerBoolean(ServerPreferences.PREF_SCAN_GENERATE_THUMBNAILS),
                    scanGenerateImagePreviews = getServerBoolean(ServerPreferences.PREF_SCAN_GENERATE_IMAGE_PREVIEWS),
                ),
            )
        return executeMutation(mutation).data!!.metadataScan
    }

    suspend fun triggerGenerate(): String {
        val mutation =
            MetadataGenerateMutation(
                GenerateMetadataInput(
                    clipPreviews = getServerBoolean(ServerPreferences.PREF_GEN_CLIP_PREVIEWS),
                    covers = getServerBoolean(ServerPreferences.PREF_GEN_COVERS, true),
                    imagePreviews = getServerBoolean(ServerPreferences.PREF_GEN_IMAGE_PREVIEWS),
                    interactiveHeatmapsSpeeds = getServerBoolean(ServerPreferences.PREF_GEN_INTERACTIVE_HEATMAPS_SPEEDS),
                    markerImagePreviews = getServerBoolean(ServerPreferences.PREF_GEN_MARKER_IMAGE_PREVIEWS),
                    markers = getServerBoolean(ServerPreferences.PREF_GEN_MARKERS, true),
                    markerScreenshots = getServerBoolean(ServerPreferences.PREF_GEN_MARKER_SCREENSHOTS),
                    phashes = getServerBoolean(ServerPreferences.PREF_GEN_PHASHES, true),
                    previews = getServerBoolean(ServerPreferences.PREF_GEN_PREVIEWS, true),
                    sprites = getServerBoolean(ServerPreferences.PREF_GEN_SPRITES, true),
                    transcodes = getServerBoolean(ServerPreferences.PREF_GEN_TRANSCODES),
                    imageThumbnails = getServerBoolean(ServerPreferences.PREF_GEN_IMAGE_THUMBNAILS),
                ),
            )
        return executeMutation(mutation).data!!.metadataGenerate
    }

    suspend fun triggerScopedScan(
        paths: List<String>,
        options: ScanOptions,
    ): String {
        val mutation = MetadataScanMutation(buildScanMetadataInput(paths, options))
        return executeMutation(mutation).data!!.metadataScan
    }

    suspend fun triggerScopedGenerate(
        paths: List<String>,
        options: GenerateOptions,
    ): String {
        val mutation = MetadataGenerateMutation(buildGenerateMetadataInput(paths, options))
        return executeMutation(mutation).data!!.metadataGenerate
    }

    suspend fun startMetadataIdentify(
        input: com.github.damontecres.stashapp.api.type.IdentifyMetadataInput,
    ): String {
        val mutation = MetadataIdentifyMutation(input)
        return executeMutation(mutation).data!!.metadataIdentify
    }

    suspend fun runPluginTask(
        pluginId: String,
        taskName: String,
        argsMap: Map<String, Any?>? = null,
    ): String {
        val mutation =
            RunPluginTaskMutation(
                plugin_id = pluginId,
                task_name = taskName,
                args_map = argsMap,
            )
        return executeMutation(mutation).data!!.runPluginTask
    }

    suspend fun configurePlugin(
        pluginId: String,
        settings: Map<String, Any?>,
    ): Map<String, Any?> {
        val mutation =
            ConfigurePluginMutation(
                plugin_id = pluginId,
                input = settings,
            )
        val raw = executeMutation(mutation).data?.configurePlugin as? Map<*, *>
        return buildMap {
            raw?.forEach { (k, v) ->
                if (k is String) {
                    put(k, v)
                }
            }
        }
    }

    /**
     * Saves a single key inside Stash's server UI configuration (`configuration.ui`).
     *
     * Uses `configureUISetting` so only that one key is changed. If the server does not support it
     * (older Stash), falls back to reading the full current UI config and writing it back with only
     * [key] replaced, so other UI settings are preserved.
     */
    suspend fun setUISetting(
        key: String,
        value: Any,
    ) {
        try {
            executeMutation(ConfigureUISettingMutation(key = key, value = value))
            return
        } catch (ex: MutationException) {
            Log.w(TAG, "configureUISetting failed for key=$key, falling back to full configureUI write", ex)
        }
        val current =
            client
                .query(ConfigurationUIQuery())
                .execute()
                .data
                ?.configuration
                ?.ui as? Map<*, *>
                ?: throw IllegalStateException("Could not read current UI configuration from server")
        val updated = LinkedHashMap<String, Any?>()
        current.forEach { (k, v) -> if (k is String) updated[k] = v }
        // Replace case-insensitively in case the key is stored with a different case
        updated.keys.filter { it.equals(key, ignoreCase = true) }.forEach { updated.remove(it) }
        updated[key] = value
        executeMutation(ConfigureUIMutation(input = updated))
    }

    /**
     * Saves the home screen rows (the server UI config key `frontPageContent`, shared with the Stash web UI).
     */
    suspend fun setFrontPageContent(content: List<Map<String, Any?>>) {
        setUISetting("frontPageContent", content)
    }

    /**
     * Saves the synced TV Home Layout state (preserves presets, custom saved layouts, active selection,
     * and deletion tombstones across TVs connected to the same Stash server).
     */
    suspend fun setHomeLayouts(encodedStateJson: String) {
        setUISetting(HomeLayoutStore.SERVER_UI_KEY, encodedStateJson)
    }

    suspend fun setTagsOnScene(
        sceneId: String,
        tagIds: List<String>,
    ): SceneUpdateMutation.SceneUpdate? {
        Log.v(TAG, "setTagsOnScene sceneId=$sceneId, tagIds=$tagIds")
        val mutation =
            SceneUpdateMutation(
                input =
                    SceneUpdateInput(
                        id = sceneId,
                        tag_ids = Optional.present(tagIds),
                    ),
            )
        val result = executeMutation(mutation)
        return result.data?.sceneUpdate
    }

    suspend fun setGroupsOnScene(
        sceneId: String,
        groupIds: List<String>,
    ): SceneUpdateMutation.SceneUpdate? {
        Log.v(TAG, "setGroupsOnScene sceneId=$sceneId, tagIds=$groupIds")
        val mutation =
            SceneUpdateMutation(
                input =
                    SceneUpdateInput(
                        id = sceneId,
                        groups =
                            Optional.present(
                                groupIds.map {
                                    SceneGroupInput(
                                        group_id = it,
                                        scene_index = Optional.absent(),
                                    )
                                },
                            ),
                    ),
            )
        val result = executeMutation(mutation)
        return result.data?.sceneUpdate
    }

    suspend fun updateMarker(input: SceneMarkerUpdateInput): FullMarkerData? {
        val mutation = UpdateMarkerMutation(input = input)
        val result = executeMutation(mutation)
        return result.data?.sceneMarkerUpdate?.fullMarkerData
    }

    suspend fun setTagsOnMarker(
        markerId: String,
        primaryTagId: String,
        tagIds: List<String>,
    ): FullMarkerData? {
        Log.v(TAG, "setTagsOnMarker markerId=$markerId, primaryTagId=$primaryTagId, tagIds=$tagIds")
        return updateMarker(
            SceneMarkerUpdateInput(
                id = markerId,
                primary_tag_id = Optional.present(primaryTagId),
                tag_ids = Optional.present(tagIds),
            ),
        )
    }

    suspend fun setPerformersOnScene(
        sceneId: String,
        performerIds: List<String>,
    ): SceneUpdateMutation.SceneUpdate? {
        Log.v(TAG, "setPerformersOnScene sceneId=$sceneId, performerIds=$performerIds")
        val mutation =
            SceneUpdateMutation(
                input =
                    SceneUpdateInput(
                        id = sceneId,
                        performer_ids = Optional.present(performerIds),
                    ),
            )
        val result = executeMutation(mutation)
        return result.data?.sceneUpdate
    }

    suspend fun setStudioOnScene(
        sceneId: String,
        studioId: String?,
    ): SceneUpdateMutation.SceneUpdate? {
        Log.v(TAG, "setStudioOnScene sceneId=$sceneId, studioId=$studioId")
        val mutation =
            SceneUpdateMutation(
                input =
                    SceneUpdateInput(
                        id = sceneId,
                        studio_id = Optional.present(studioId),
                    ),
            )
        val result = executeMutation(mutation)
        return result.data?.sceneUpdate
    }

    suspend fun setGalleriesOnScene(
        sceneId: String,
        galleryIds: List<String>,
    ): SceneUpdateMutation.SceneUpdate? {
        Log.v(TAG, "setGalleriesOnScene sceneId=$sceneId, galleryIds=$galleryIds")
        val mutation =
            SceneUpdateMutation(
                input =
                    SceneUpdateInput(
                        id = sceneId,
                        gallery_ids = Optional.present(galleryIds),
                    ),
            )
        val result = executeMutation(mutation)
        return result.data?.sceneUpdate
    }

    suspend fun incrementOCounter(sceneId: String): OCounter {
        val mutation = SceneAddOMutation(sceneId, emptyList())
        val result = executeMutation(mutation)
        return OCounter(sceneId, result.data!!.sceneAddO.count)
    }

    suspend fun decrementOCounter(sceneId: String): OCounter {
        val mutation = SceneDeleteOMutation(sceneId, emptyList())
        val result = executeMutation(mutation)
        return OCounter(sceneId, result.data!!.sceneDeleteO.count)
    }

    suspend fun resetOCounter(sceneId: String): OCounter {
        val mutation = SceneResetOMutation(sceneId)
        val result = executeMutation(mutation)
        return OCounter(sceneId, result.data!!.sceneResetO)
    }

    suspend fun createMarker(
        sceneId: String,
        position: Long,
        primaryTagId: String,
    ): FullMarkerData? {
        val input =
            SceneMarkerCreateInput(
                title = "",
                seconds = position.toSeconds,
                scene_id = sceneId,
                primary_tag_id = primaryTagId,
                tag_ids = Optional.absent(),
            )
        val mutation = CreateMarkerMutation(input)
        val result = executeMutation(mutation)
        return result.data?.sceneMarkerCreate?.fullMarkerData
    }

    suspend fun deleteMarker(id: String): Boolean {
        val mutation = DeleteMarkerMutation(id)
        val result = executeMutation(mutation)
        return result.data?.sceneMarkerDestroy ?: false
    }

    suspend fun setRating(
        sceneId: String,
        rating100: Int,
    ): SceneUpdateMutation.SceneUpdate? {
        Log.v(TAG, "setRating sceneId=$sceneId, rating=$rating100")
        val mutation =
            SceneUpdateMutation(
                input =
                    SceneUpdateInput(
                        id = sceneId,
                        rating100 = Optional.present(rating100),
                    ),
            )
        return executeMutation(mutation).data?.sceneUpdate
    }

    suspend fun updateScene(input: SceneUpdateInput): SceneUpdateMutation.SceneUpdate? {
        val mutation = SceneUpdateMutation(input = input)
        return executeMutation(mutation).data?.sceneUpdate
    }

    suspend fun updateSceneTitle(
        sceneId: String,
        title: String,
    ): SceneUpdateMutation.SceneUpdate? {
        val normalized = normalizeEditedName(title) ?: return null
        Log.v(TAG, "updateSceneTitle sceneId=$sceneId, title=$normalized")
        return updateScene(
            SceneUpdateInput(
                id = sceneId,
                title = Optional.present(normalized),
            ),
        )
    }

    suspend fun updateSceneDate(
        sceneId: String,
        date: String,
    ): SceneUpdateMutation.SceneUpdate? {
        val normalized = normalizeEditedDate(date) ?: return null
        Log.v(TAG, "updateSceneDate sceneId=$sceneId, date=$normalized")
        return updateScene(
            SceneUpdateInput(
                id = sceneId,
                // Blank clears the date on the server
                date = Optional.present(normalized.ifEmpty { null }),
            ),
        )
    }

    suspend fun deleteScene(
        sceneId: String,
        deleteFiles: Boolean,
        deleteGenerated: Boolean,
    ): Boolean {
        Log.v(
            TAG,
            "deleteScene: sceneId=$sceneId, deleteFiles=$deleteFiles, deleteGenerated=$deleteGenerated",
        )
        val mutation =
            DeleteSceneMutation(
                input =
                    SceneDestroyInput(
                        id = sceneId,
                        delete_file = Optional.present(deleteFiles),
                        delete_generated = Optional.present(deleteGenerated),
                    ),
            )
        return executeMutation(mutation).data?.sceneDestroy == true
    }

    suspend fun incrementImageOCounter(imageId: String): OCounter {
        val mutation = ImageIncrementOMutation(imageId)
        val result = executeMutation(mutation)
        return OCounter(imageId, result.data!!.imageIncrementO)
    }

    suspend fun decrementImageOCounter(imageId: String): OCounter {
        val mutation = ImageDecrementOMutation(imageId)
        val result = executeMutation(mutation)
        return OCounter(imageId, result.data!!.imageDecrementO)
    }

    suspend fun resetImageOCounter(imageId: String): OCounter {
        val mutation = ImageResetOMutation(imageId)
        val result = executeMutation(mutation)
        return OCounter(imageId, result.data!!.imageResetO)
    }

    suspend fun updateImage(
        imageId: String,
        studioId: String? = null,
        performerIds: List<String>? = null,
        tagIds: List<String>? = null,
        galleryIds: List<String>? = null,
        rating100: Int? = null,
    ): UpdateImageMutation.ImageUpdate? {
        val mutation =
            UpdateImageMutation(
                ImageUpdateInput(
                    id = imageId,
                    studio_id = Optional.presentIfNotNull(studioId),
                    performer_ids = Optional.presentIfNotNull(performerIds),
                    tag_ids = Optional.presentIfNotNull(tagIds),
                    gallery_ids = Optional.presentIfNotNull(galleryIds),
                    rating100 = Optional.presentIfNotNull(rating100),
                ),
            )
        val result = executeMutation(mutation)
        return result.data?.imageUpdate
    }

    suspend fun updatePerformer(
        performerId: String,
        favorite: Boolean? = null,
        rating100: Int? = null,
        tagIds: List<String>? = null,
        name: String? = null,
    ): PerformerData? {
        val normalizedName =
            if (name != null) {
                normalizeEditedName(name) ?: return null
            } else {
                null
            }
        val input =
            PerformerUpdateInput(
                id = performerId,
                name = Optional.presentIfNotNull(normalizedName),
                favorite = Optional.presentIfNotNull(favorite),
                rating100 = Optional.presentIfNotNull(rating100),
                tag_ids = Optional.presentIfNotNull(tagIds),
            )
        return updatePerformer(input)
    }

    suspend fun updatePerformer(input: PerformerUpdateInput): PerformerData? {
        val mutation = UpdatePerformerMutation(input)
        val result = executeMutation(mutation)
        return result.data?.performerUpdate?.performerData
    }

    suspend fun createTag(input: TagCreateInput): TagData? {
        val mutation = CreateTagMutation(input)
        val result = executeMutation(mutation)
        return result.data?.tagCreate?.tagData
    }

    suspend fun setTagFavorite(
        tagId: String,
        favorite: Boolean,
    ): TagData? {
        val input =
            TagUpdateInput(
                id = tagId,
                favorite = Optional.present(favorite),
            )
        val mutation = UpdateTagMutation(input)
        return executeMutation(mutation).data?.tagUpdate?.tagData
    }

    suspend fun createPerformer(input: PerformerCreateInput): PerformerData? {
        val mutation = CreatePerformerMutation(input)
        val result = executeMutation(mutation)
        return result.data?.performerCreate?.performerData
    }

    suspend fun deletePerformer(performerId: String): Boolean {
        Log.v(TAG, "deletePerformer: performerId=$performerId")
        val mutation =
            DeletePerformerMutation(
                input = PerformerDestroyInput(id = performerId),
            )
        return executeMutation(mutation).data?.performerDestroy == true
    }

    suspend fun createGroup(input: GroupCreateInput): GroupData {
        val mutation = CreateGroupMutation(input)
        val result = executeMutation(mutation)
        return result.data?.groupCreate?.groupData!!
    }

    suspend fun updateGallery(
        galleryId: String,
        rating100: Int,
    ): GalleryData? {
        val mutation =
            UpdateGalleryMutation(
                GalleryUpdateInput(
                    id = galleryId,
                    rating100 = Optional.present(rating100),
                ),
            )
        val result = executeMutation(mutation)
        return result.data?.galleryUpdate?.galleryData
    }

    suspend fun updateGallery(
        galleryId: String,
        rating100: Int? = null,
        tagIds: List<String>? = null,
        performerIds: List<String>? = null,
        studioId: String? = null,
        sceneIds: List<String>? = null,
    ): GalleryData? {
        val mutation =
            UpdateGalleryMutation(
                GalleryUpdateInput(
                    id = galleryId,
                    rating100 = Optional.presentIfNotNull(rating100),
                    tag_ids = Optional.presentIfNotNull(tagIds),
                    performer_ids = Optional.presentIfNotNull(performerIds),
                    studio_id = Optional.presentIfNotNull(studioId),
                    scene_ids = Optional.presentIfNotNull(sceneIds),
                ),
            )
        val result = executeMutation(mutation)
        return result.data?.galleryUpdate?.galleryData
    }

    suspend fun setGalleryCover(
        galleryId: String,
        coverImageId: String,
    ): Boolean {
        Log.v(TAG, "setGalleryCover: galleryId=$galleryId, coverImageId=$coverImageId")
        val mutation =
            SetGalleryCoverMutation(
                input =
                    GallerySetCoverInput(
                        gallery_id = galleryId,
                        cover_image_id = coverImageId,
                    ),
            )
        return executeMutation(mutation).data?.setGalleryCover == true
    }

    /**
     * Set a scene's cover (screenshot) image from a remote image URL.
     *
     * The Stash server downloads the URL and regenerates the scene screenshot, so this can also be
     * used to point a scene's cover at a gallery's cover image (or any of its images).
     */
    suspend fun setSceneCoverFromUrl(
        sceneId: String,
        imageUrl: String,
    ): SceneUpdateMutation.SceneUpdate? {
        Log.v(TAG, "setSceneCoverFromUrl: sceneId=$sceneId, imageUrl=$imageUrl")
        return updateScene(
            SceneUpdateInput(
                id = sceneId,
                cover_image = Optional.present(imageUrl),
            ),
        )
    }

    suspend fun deleteTag(tagId: String): Boolean {
        Log.v(TAG, "deleteTag: tagId=$tagId")
        val mutation =
            DeleteTagMutation(
                input = TagDestroyInput(id = tagId),
            )
        return executeMutation(mutation).data?.tagDestroy == true
    }

    suspend fun triggerAutoTag(
        performerIds: List<String>? = null,
        tagIds: List<String>? = null,
        studioIds: List<String>? = null,
    ): String {
        Log.v(TAG, "triggerAutoTag: performers=$performerIds, tags=$tagIds, studios=$studioIds")
        val mutation =
            MetadataAutoTagMutation(
                input =
                    AutoTagMetadataInput(
                        performers = Optional.presentIfNotNull(performerIds),
                        tags = Optional.presentIfNotNull(tagIds),
                        studios = Optional.presentIfNotNull(studioIds),
                    ),
            )
        return executeMutation(mutation).data!!.metadataAutoTag
    }

    suspend fun setPerformerImageFromUrl(
        performerId: String,
        imageUrl: String,
    ): PerformerData? {
        val imagePayload =
            withContext(Dispatchers.IO) {
                try {
                    val client = server?.okHttpClient ?: StashClient.okHttpClient
                    val request = Request.Builder().url(imageUrl).get().build()
                    client.newCall(request).execute().use { resp ->
                        val body = resp.body
                        if (resp.isSuccessful && body != null) {
                            val bytes = body.bytes()
                            if (bytes.isNotEmpty()) {
                                val mime = resp.header("Content-Type")?.substringBefore(';')?.ifBlank { null } ?: "image/jpeg"
                                val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
                                "data:$mime;base64,$encoded"
                            } else {
                                imageUrl
                            }
                        } else {
                            imageUrl
                        }
                    }
                } catch (ex: Exception) {
                    Log.w(TAG, "Falling back to direct URL for performer image $performerId", ex)
                    imageUrl
                }
            }
        return updatePerformer(
            PerformerUpdateInput(
                id = performerId,
                image = Optional.present(imagePayload),
            ),
        )
    }

    suspend fun deleteGallery(
        galleryId: String,
        deleteFiles: Boolean,
        deleteGenerated: Boolean,
    ): Boolean {
        Log.v(
            TAG,
            "deleteGallery: galleryId=$galleryId, deleteFiles=$deleteFiles, deleteGenerated=$deleteGenerated",
        )
        val mutation =
            DeleteGalleryMutation(
                input =
                    GalleryDestroyInput(
                        ids = listOf(galleryId),
                        delete_file = Optional.present(deleteFiles),
                        delete_generated = Optional.present(deleteGenerated),
                    ),
            )
        return executeMutation(mutation).data?.galleryDestroy == true
    }

    suspend fun installPackage(
        type: PackageType,
        input: PackageSpecInput,
    ): String {
        val mutation = InstallPackagesMutation(type, listOf(input))
        val result = executeMutation(mutation)
        return result.data!!.installPackages
    }

    suspend fun saveFilter(input: SaveFilterInput): SavedFilter {
        val mutation = SaveFilterMutation(input)
        return executeMutation(mutation).data!!.saveFilter.savedFilter
    }

    /**
     * Rename a saved filter. saveFilter overwrites the whole record, so every other field is copied
     * unmodified from [saved] (see [buildRenameSaveFilterInput]).
     */
    suspend fun renameSavedFilter(
        saved: SavedFilter,
        newName: String,
    ): SavedFilter = saveFilter(buildRenameSaveFilterInput(saved, newName))

    suspend fun destroySavedFilter(id: String): Boolean {
        val mutation = DestroySavedFilterMutation(DestroyFilterInput(id = id))
        return executeMutation(mutation).data?.destroySavedFilter == true
    }

    suspend fun updateStudio(
        studioId: String,
        favorite: Boolean? = null,
        rating100: Int? = null,
        parentStudioId: String? = null,
        tagIds: List<String>? = null,
    ): StudioData? {
        val input =
            StudioUpdateInput(
                id = studioId,
                favorite = Optional.presentIfNotNull(favorite),
                rating100 = Optional.presentIfNotNull(rating100),
                parent_id = Optional.presentIfNotNull(parentStudioId),
                tag_ids = Optional.presentIfNotNull(tagIds),
            )
        val mutation = UpdateStudioMutation(input)
        return executeMutation(mutation).data?.studioUpdate?.studioData
    }

    suspend fun createStudio(name: String): StudioData? {
        val input = StudioCreateInput(name = name)
        return createStudio(input)
    }

    suspend fun createStudio(input: StudioCreateInput): StudioData? {
        val mutation = CreateStudioMutation(input)
        return executeMutation(mutation).data?.studioCreate?.studioData
    }

    suspend fun updateGroup(
        groupId: String,
        rating100: Int? = null,
    ): GroupData? {
        val input =
            GroupUpdateInput(
                id = groupId,
                rating100 = Optional.present(rating100),
            )
        val mutation = UpdateGroupMutation(input)
        return executeMutation(mutation).data?.groupUpdate?.groupData
    }

    companion object {
        const val TAG = "MutationEngine"

        private val MUTATION_ID = AtomicInteger(0)
    }

    open class MutationException(
        id: Int,
        mutationName: String,
        msg: String? = null,
        cause: Exception? = null,
    ) : ServerCommunicationException(id, mutationName, msg, cause)
}

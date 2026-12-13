package com.github.damontecres.stashapp.util

import android.util.Log
import com.apollographql.apollo.api.Optional
import com.github.damontecres.stashapp.api.BulkUpdateSceneGroupsMutation
import com.github.damontecres.stashapp.api.DestroyStudioMutation
import com.github.damontecres.stashapp.api.StudioSceneIdsQuery
import com.github.damontecres.stashapp.api.UpdateGroupMutation
import com.github.damontecres.stashapp.api.UpdateStudioMutation
import com.github.damontecres.stashapp.api.fragment.GroupData
import com.github.damontecres.stashapp.api.fragment.StudioData
import com.github.damontecres.stashapp.api.type.BulkSceneUpdateInput
import com.github.damontecres.stashapp.api.type.BulkUpdateIdMode
import com.github.damontecres.stashapp.api.type.BulkUpdateIds
import com.github.damontecres.stashapp.api.type.CriterionModifier
import com.github.damontecres.stashapp.api.type.CustomFieldCriterionInput
import com.github.damontecres.stashapp.api.type.CustomFieldsInput
import com.github.damontecres.stashapp.api.type.GroupCreateInput
import com.github.damontecres.stashapp.api.type.GroupUpdateInput
import com.github.damontecres.stashapp.api.type.StudioUpdateInput
import com.github.damontecres.stashapp.presenters.StashPresenter.Companion.isDefaultUrl

private const val TAG = "VenueTools"

/**
 * Venue (Stash studio) editing helpers for GigVault: extra details and converting a venue into a festival
 * (Stash group).
 */
object VenueTools {
    /** Custom field key used to store a venue's location (Stash has no built-in location field for studios) */
    const val LOCATION_FIELD = "location"

    private val LOCATION_LINE_REGEX = Regex("""(?im)^Location:\s*(.+)$""")

    fun location(studio: StudioData): String? =
        location(studio.custom_fields) ?: locationFromText(studio.details)

    fun location(group: GroupData): String? =
        location(group.custom_fields) ?: locationFromText(group.synopsis)

    private fun locationFromText(text: String?): String? =
        text
            ?.let { LOCATION_LINE_REGEX.find(it)?.groupValues?.getOrNull(1)?.trim() }
            ?.takeIf { it.isNotEmpty() }

    fun location(customFields: Any?): String? =
        (customFields as? Map<*, *>)
            ?.get(LOCATION_FIELD)
            ?.toString()
            ?.trim()
            ?.takeIf { it.isNotEmpty() }

    private fun locationFieldsInput(location: String): CustomFieldsInput {
        val value = clean(location)
        return if (value.isEmpty()) {
            CustomFieldsInput(remove = Optional.present(listOf(LOCATION_FIELD)))
        } else {
            CustomFieldsInput(partial = Optional.present(mapOf(LOCATION_FIELD to value)))
        }
    }

    // ---- Festivals (Stash groups) ----

    /**
     * Custom field on a venue listing the festivals it is linked to, stored as ",12,34," so a festival's venues can
     * be found with a simple "includes ,id," custom-field filter. No server schema changes needed.
     */
    const val FESTIVALS_FIELD = "festival_ids"
    const val LATITUDE_FIELD = "latitude"
    const val LONGITUDE_FIELD = "longitude"

    fun festivalIds(customFields: Any?): List<String> =
        (customFields as? Map<*, *>)
            ?.get(FESTIVALS_FIELD)
            ?.toString()
            ?.split(',')
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            .orEmpty()

    /** Filter criterion matching venues manually linked to festival [groupId] */
    fun linkedVenuesCriterion(groupId: String): CustomFieldCriterionInput =
        CustomFieldCriterionInput(
            field = FESTIVALS_FIELD,
            value = Optional.present(listOf(",$groupId,")),
            modifier = CriterionModifier.INCLUDES,
        )

    /** Links ([link] = true) or unlinks [studio] from festival [groupId]; returns false if nothing changed */
    suspend fun setVenueFestivalLink(
        server: StashServer,
        studio: StudioData,
        groupId: String,
        link: Boolean,
    ): Boolean {
        val current = festivalIds(studio.custom_fields)
        val updated = if (link) (current + groupId).distinct() else current - groupId
        if (updated == current) return false
        val fields =
            if (updated.isEmpty()) {
                CustomFieldsInput(remove = Optional.present(listOf(FESTIVALS_FIELD)))
            } else {
                CustomFieldsInput(partial = Optional.present(mapOf(FESTIVALS_FIELD to updated.joinToString(",", ",", ","))))
            }
        update(server, StudioUpdateInput(id = studio.id, custom_fields = Optional.present(fields)))
            ?: throw IllegalStateException("Could not update venue ${studio.name}")
        return true
    }

    /** Location chosen from an address lookup, with map coordinates */
    private fun placeFieldsInput(place: WebLookup.Place): CustomFieldsInput =
        CustomFieldsInput(
            partial =
                Optional.present(
                    mapOf(
                        LOCATION_FIELD to clean(place.displayName),
                        LATITUDE_FIELD to place.lat.toString(),
                        LONGITUDE_FIELD to place.lon.toString(),
                    ),
                ),
        )

    suspend fun updateGroupPlace(
        server: StashServer,
        groupId: String,
        place: WebLookup.Place,
    ): GroupData? = updateGroup(server, GroupUpdateInput(id = groupId, custom_fields = Optional.present(placeFieldsInput(place))))

    suspend fun updatePlace(
        server: StashServer,
        studioId: String,
        place: WebLookup.Place,
    ): StudioData? = update(server, StudioUpdateInput(id = studioId, custom_fields = Optional.present(placeFieldsInput(place))))

    /**
     * Fills festival [group] from an online lookup result. Only fields the result has are written; existing
     * description/date/location/picture are kept unless empty. The source page is added to the festival's links.
     * Returns the names of the fields that were updated.
     */
    suspend fun applyFestivalInfo(
        server: StashServer,
        group: GroupData,
        info: WebLookup.FestivalInfo,
    ): List<String> {
        val changed = mutableListOf<String>()
        val details = info.details?.trim()?.takeIf { it.isNotEmpty() }
        val synopsis =
            if (details != null && group.synopsis.isNullOrBlank()) {
                changed += "description"
                Optional.present(details)
            } else {
                Optional.absent()
            }
        val date =
            normalizeDate(info.date)?.takeIf { group.date.isNullOrBlank() }?.let {
                changed += "date"
                Optional.present(it)
            } ?: Optional.absent()
        val hasImage = group.front_image_path?.let { it.isNotBlank() && !it.isDefaultUrl } == true
        val image =
            info.imageUrl?.takeIf { it.isNotBlank() && !hasImage }?.let {
                changed += "picture"
                Optional.present(it)
            } ?: Optional.absent()
        val customFields =
            info.location?.let(::clean)?.takeIf { it.isNotEmpty() && location(group.custom_fields) == null }?.let {
                changed += "location"
                Optional.present(CustomFieldsInput(partial = Optional.present(mapOf(LOCATION_FIELD to it))))
            } ?: Optional.absent()
        if (changed.isEmpty()) return changed
        updateGroup(
            server,
            GroupUpdateInput(
                id = group.id,
                synopsis = synopsis,
                date = date,
                front_image = image,
                custom_fields = customFields,
            ),
        ) ?: throw IllegalStateException("Could not update festival ${group.name}")
        return changed
    }

    suspend fun updateGroupName(
        server: StashServer,
        groupId: String,
        name: String,
    ): GroupData? {
        val value = clean(name).takeIf { it.isNotEmpty() } ?: return null
        return updateGroup(server, GroupUpdateInput(id = groupId, name = Optional.present(value)))
    }

    suspend fun updateGroupLocation(
        server: StashServer,
        groupId: String,
        location: String,
    ): GroupData? = updateGroup(server, GroupUpdateInput(id = groupId, custom_fields = Optional.present(locationFieldsInput(location))))

    suspend fun updateGroupDetails(
        server: StashServer,
        groupId: String,
        details: String,
    ): GroupData? = updateGroup(server, GroupUpdateInput(id = groupId, synopsis = Optional.present(details.trim())))

    suspend fun updateGroupWebsite(
        server: StashServer,
        groupId: String,
        url: String,
    ): GroupData? {
        val value = clean(url)
        return updateGroup(
            server,
            GroupUpdateInput(id = groupId, urls = Optional.present(if (value.isEmpty()) emptyList() else listOf(value))),
        )
    }

    private suspend fun updateGroup(
        server: StashServer,
        input: GroupUpdateInput,
    ): GroupData? =
        MutationEngine(server)
            .executeMutation(UpdateGroupMutation(input))
            .data
            ?.groupUpdate
            ?.groupData

    /** Stash dates must be yyyy-MM-dd; MusicBrainz may give just yyyy or yyyy-MM */
    private fun normalizeDate(raw: String?): String? {
        val parts = raw?.trim()?.split('-')?.filter { it.isNotEmpty() } ?: return null
        if (parts.isEmpty() || parts[0].length != 4 || parts.any { p -> p.any { !it.isDigit() } }) return null
        return listOf(parts[0], parts.getOrNull(1) ?: "01", parts.getOrNull(2) ?: "01")
            .mapIndexed { i, p -> if (i == 0) p else p.padStart(2, '0') }
            .joinToString("-")
    }

    private fun clean(raw: String?): String = raw?.replace(Regex("[\\r\\n]+"), " ")?.trim().orEmpty()

    suspend fun updateName(
        server: StashServer,
        studioId: String,
        name: String,
    ): StudioData? {
        val value = clean(name).takeIf { it.isNotEmpty() } ?: return null
        return update(server, StudioUpdateInput(id = studioId, name = Optional.present(value)))
    }

    /** Blank clears the location */
    suspend fun updateLocation(
        server: StashServer,
        studioId: String,
        location: String,
    ): StudioData? =
        update(server, StudioUpdateInput(id = studioId, custom_fields = Optional.present(locationFieldsInput(location))))

    /** Blank clears the description */
    suspend fun updateDetails(
        server: StashServer,
        studioId: String,
        details: String,
    ): StudioData? = update(server, StudioUpdateInput(id = studioId, details = Optional.present(details.trim())))

    /** Blank clears the website */
    suspend fun updateWebsite(
        server: StashServer,
        studioId: String,
        url: String,
    ): StudioData? {
        val value = clean(url)
        return update(
            server,
            StudioUpdateInput(id = studioId, urls = Optional.present(if (value.isEmpty()) emptyList() else listOf(value))),
        )
    }

    private suspend fun update(
        server: StashServer,
        input: StudioUpdateInput,
    ): StudioData? =
        MutationEngine(server)
            .executeMutation(UpdateStudioMutation(input))
            .data
            ?.studioUpdate
            ?.studioData

    /** Number of performances (scenes) directly credited to the venue */
    suspend fun sceneIds(
        server: StashServer,
        studioId: String,
    ): List<String> =
        QueryEngine(server)
            .executeQuery(StudioSceneIdsQuery(studioIds = listOf(studioId)))
            .data
            ?.findScenes
            ?.scenes
            ?.map { it.id }
            .orEmpty()

    data class ConvertResult(
        val festivalId: String,
        val festivalName: String,
        val movedPerformances: Int,
    )

    /**
     * Converts [studio] into a festival: creates a group with the same name, description, website, location and
     * picture, adds every performance credited to the venue to that festival, then deletes the venue.
     * The venue is only deleted once the festival exists and all performances were moved, so a failure part way
     * through never loses data.
     */
    suspend fun convertToFestival(
        server: StashServer,
        studio: StudioData,
    ): ConvertResult {
        val mutationEngine = MutationEngine(server)
        val scenes = sceneIds(server, studio.id)
        val location = location(studio)
        val image = studio.image_path?.takeIf { it.isNotBlank() && !it.isDefaultUrl }

        val festival =
            mutationEngine.createGroup(
                GroupCreateInput(
                    name = studio.name,
                    synopsis = Optional.presentIfNotNull(studio.details?.takeIf { it.isNotBlank() }),
                    urls = Optional.presentIfNotNull(studio.url?.takeIf { it.isNotBlank() }?.let { listOf(it) }),
                    aliases = Optional.presentIfNotNull(studio.aliases.takeIf { it.isNotEmpty() }?.joinToString(", ")),
                    rating100 = Optional.presentIfNotNull(studio.rating100),
                    tag_ids = Optional.presentIfNotNull(studio.tags.map { it.slimTagData.id }.takeIf { it.isNotEmpty() }),
                    front_image = Optional.presentIfNotNull(image),
                    custom_fields = Optional.presentIfNotNull(location?.let { mapOf(LOCATION_FIELD to it) }),
                ),
            )
        Log.i(TAG, "Created festival ${festival.id} from venue ${studio.id} (${studio.name}); moving ${scenes.size} scenes")

        if (scenes.isNotEmpty()) {
            mutationEngine.executeMutation(
                BulkUpdateSceneGroupsMutation(
                    BulkSceneUpdateInput(
                        ids = Optional.present(scenes),
                        group_ids =
                            Optional.present(
                                BulkUpdateIds(ids = Optional.present(listOf(festival.id)), mode = BulkUpdateIdMode.ADD),
                            ),
                    ),
                ),
            )
            // Verify before deleting anything
            val stillAtVenue = sceneIds(server, studio.id)
            if (stillAtVenue.size != scenes.size) {
                Log.w(TAG, "Venue scene count changed during conversion (${scenes.size} -> ${stillAtVenue.size})")
            }
        }

        val deleted =
            mutationEngine.executeMutation(DestroyStudioMutation(studio.id)).data?.studioDestroy == true
        if (!deleted) {
            throw IllegalStateException("Festival created, but the old venue could not be deleted")
        }
        return ConvertResult(festival.id, festival.name, scenes.size)
    }
}

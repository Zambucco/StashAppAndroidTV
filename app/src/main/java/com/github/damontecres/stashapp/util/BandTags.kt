package com.github.damontecres.stashapp.util

import com.apollographql.apollo.api.Optional
import com.github.damontecres.stashapp.api.fragment.TagData
import com.github.damontecres.stashapp.api.fragment.PerformerData
import com.github.damontecres.stashapp.api.type.PerformerUpdateInput
import com.github.damontecres.stashapp.api.type.TagCreateInput
import com.github.damontecres.stashapp.api.type.CriterionModifier
import com.github.damontecres.stashapp.api.type.FindFilterType
import com.github.damontecres.stashapp.api.type.HierarchicalMultiCriterionInput
import com.github.damontecres.stashapp.api.type.PerformerFilterType
import com.github.damontecres.stashapp.api.type.StringCriterionInput
import com.github.damontecres.stashapp.api.type.TagFilterType
import com.github.damontecres.stashapp.data.DataType
import com.github.damontecres.stashapp.suppliers.FilterArgs

/**
 * The opt-in "Bands" browse page, backed by a plain tag.
 *
 * Performers are already the band hub in a music/events library, so a separate Bands list is only useful when
 * a server mixes bands and people: the tag name is configured per server (see
 * [ServerPreferences.bandTagName]) and the page is hidden while it is blank or when the tag does not exist.
 */
object BandTags {
    /**
     * The band tag name configured for this server, or null when the Bands page is disabled
     */
    fun configuredTagName(server: StashServer): String? =
        server.serverPreferences.bandTagName.trim().takeIf { it.isNotBlank() }

    /**
     * Find the tag named [name] (case sensitive, as Stash tag names are unique) or null if it does not exist
     */
    suspend fun findTag(
        queryEngine: QueryEngine,
        name: String,
    ): TagData? =
        queryEngine
            .findTags(
                findFilter = FindFilterType(per_page = Optional.present(1)),
                tagFilter =
                    TagFilterType(
                        name =
                            Optional.present(
                                StringCriterionInput(
                                    value = name,
                                    modifier = CriterionModifier.EQUALS,
                                ),
                            ),
                    ),
                useRandom = false,
            ).firstOrNull { it.name.equals(name, ignoreCase = true) }

    /**
     * Artists page = performers WITHOUT the band tag (solo artists and individual musicians), or null when the
     * server has no such tag
     */
    suspend fun artistsFilter(
        queryEngine: QueryEngine,
        tagName: String,
        title: String,
    ): FilterArgs? {
        val tag = findTag(queryEngine, tagName) ?: return null
        return FilterArgs(
            dataType = DataType.PERFORMER,
            name = title,
            objectFilter =
                PerformerFilterType(
                    tags =
                        Optional.present(
                            HierarchicalMultiCriterionInput(
                                value = Optional.present(listOf(tag.id)),
                                modifier = CriterionModifier.EXCLUDES,
                            ),
                        ),
                ),
        )
    }

    fun isBand(
        performer: PerformerData,
        tagName: String?,
    ): Boolean = tagName != null && performer.tags.any { it.slimTagData.name.equals(tagName, ignoreCase = true) }

    /** Marks [performer] as a band ([band] = true) or a solo artist / musician, creating the band tag if needed */
    suspend fun setBand(
        server: StashServer,
        performer: PerformerData,
        tagName: String,
        band: Boolean,
    ) {
        val tagId =
            findTag(QueryEngine(server), tagName)?.id
                ?: MutationEngine(server).createTag(TagCreateInput(name = tagName))?.id
                ?: throw IllegalStateException("Could not create the $tagName tag")
        val current = performer.tags.map { it.slimTagData.id }
        val updated = if (band) (current + tagId).distinct() else current - tagId
        if (updated == current) return
        MutationEngine(server).updatePerformer(
            PerformerUpdateInput(id = performer.id, tag_ids = Optional.present(updated)),
        ) ?: throw IllegalStateException("Could not update ${performer.name}")
    }

    /**
     * Build the performers filter for the band tag named [tagName], or null when the server has no such tag
     *
     * @param title the title to show for the resulting page
     */
    suspend fun performersFilter(
        queryEngine: QueryEngine,
        tagName: String,
        title: String,
    ): FilterArgs? {
        val tag = findTag(queryEngine, tagName) ?: return null
        return FilterArgs(
            dataType = DataType.PERFORMER,
            name = title,
            objectFilter =
                PerformerFilterType(
                    tags =
                        Optional.present(
                            HierarchicalMultiCriterionInput(
                                value = Optional.present(listOf(tag.id)),
                                modifier = CriterionModifier.INCLUDES,
                            ),
                        ),
                ),
        )
    }
}

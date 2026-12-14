package com.github.damontecres.stashapp.util

import android.util.Log
import com.apollographql.apollo.api.Optional
import com.github.damontecres.stashapp.api.fragment.PerformerData
import com.github.damontecres.stashapp.api.type.CriterionModifier
import com.github.damontecres.stashapp.api.type.CustomFieldCriterionInput
import com.github.damontecres.stashapp.api.type.CustomFieldsInput
import com.github.damontecres.stashapp.api.type.PerformerFilterType
import com.github.damontecres.stashapp.api.type.PerformerUpdateInput
import com.github.damontecres.stashapp.api.type.FindFilterType
import com.github.damontecres.stashapp.api.type.MultiCriterionInput
import com.github.damontecres.stashapp.api.type.SceneFilterType

private const val TAG = "BandLineup"

/**
 * Derives a band's line-up (its members) from the performers it is credited with.
 *
 * Stash has no schema for "member of", so the line-up is derived: every performance the band is credited in
 * is sampled, the co-credited performers are counted, and the ones that appear in at least
 * [DEFAULT_THRESHOLD_PERCENT]% of those performances are considered members. Nothing is written to the server
 * and the result is only cached in memory by the page that requested it.
 */
object BandLineup {
    /**
     * A performer must be co-credited in at least this share of the band's performances to be in the line-up
     */
    const val DEFAULT_THRESHOLD_PERCENT = 50

    /**
     * A one-off guest appearance should not put somebody in the line-up
     */
    const val MIN_APPEARANCES = 2

    /**
     * How many performances are sampled when counting co-performers
     */
    const val MAX_SAMPLED_PERFORMANCES = 300

    /**
     * How many members are shown in the line-up row
     */
    const val MAX_MEMBERS = 20

    data class Member(
        val performer: PerformerData,
        val performances: Int,
        /** Added by hand ("Add Musician…") rather than derived from co-credits */
        val manual: Boolean = false,
    )

    /**
     * Custom field on a musician listing the bands they were added to by hand, stored as ",12,34," so a band's
     * members can be found with an "includes ,id," custom-field filter. No server schema changes needed.
     */
    const val BANDS_FIELD = "band_ids"

    fun bandIds(customFields: Any?): List<String> =
        (customFields as? Map<*, *>)
            ?.get(BANDS_FIELD)
            ?.toString()
            ?.split(',')
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            .orEmpty()

    /** Musicians added to [bandId] by hand */
    suspend fun manualMembers(
        queryEngine: QueryEngine,
        bandId: String,
    ): List<PerformerData> =
        queryEngine.findPerformers(
            findFilter = FindFilterType(per_page = Optional.present(MAX_MEMBERS), sort = Optional.present("name")),
            performerFilter =
                PerformerFilterType(
                    custom_fields =
                        Optional.present(
                            listOf(
                                CustomFieldCriterionInput(
                                    field = BANDS_FIELD,
                                    value = Optional.present(listOf(",$bandId,")),
                                    modifier = CriterionModifier.INCLUDES,
                                ),
                            ),
                        ),
                ),
            useRandom = false,
        )

    /** Adds ([add] = true) or removes [musician] from band [bandId]; returns false if nothing changed */
    suspend fun setMembership(
        server: StashServer,
        musician: PerformerData,
        bandId: String,
        add: Boolean,
    ): Boolean {
        require(musician.id != bandId) { "A band can't be its own member" }
        val current = bandIds(musician.custom_fields)
        val updated = if (add) (current + bandId).distinct() else current - bandId
        if (updated == current) return false
        val fields =
            if (updated.isEmpty()) {
                CustomFieldsInput(remove = Optional.present(listOf(BANDS_FIELD)))
            } else {
                CustomFieldsInput(partial = Optional.present(mapOf(BANDS_FIELD to updated.joinToString(",", ",", ","))))
            }
        MutationEngine(server).updatePerformer(
            PerformerUpdateInput(id = musician.id, custom_fields = Optional.present(fields)),
        ) ?: throw IllegalStateException("Could not update ${musician.name}")
        return true
    }

    /**
     * Members added by hand first (with how many performances they share with the band), then the derived ones
     */
    suspend fun computeWithManual(
        queryEngine: QueryEngine,
        bandId: String,
    ): List<Member> {
        val derived = runCatching { compute(queryEngine, bandId) }.getOrDefault(listOf())
        val manual =
            runCatching { manualMembers(queryEngine, bandId) }
                .onFailure { Log.w(TAG, "Error fetching manual members of $bandId", it) }
                .getOrDefault(listOf())
        val derivedById = derived.associateBy { it.performer.id }
        val manualIds = manual.map { it.id }.toSet()
        return manual.map { Member(it, derivedById[it.id]?.performances ?: 0, manual = true) } +
            derived.filter { it.performer.id !in manualIds }
    }

    /**
     * Fetch the line-up of the band with [bandId], ordered by how many performances each member played
     */
    suspend fun compute(
        queryEngine: QueryEngine,
        bandId: String,
        thresholdPercent: Int = DEFAULT_THRESHOLD_PERCENT,
    ): List<Member> {
        val performances =
            queryEngine.findScenes(
                findFilter = FindFilterType(per_page = Optional.present(MAX_SAMPLED_PERFORMANCES)),
                sceneFilter =
                    SceneFilterType(
                        performers =
                            Optional.present(
                                MultiCriterionInput(
                                    value = Optional.present(listOf(bandId)),
                                    modifier = CriterionModifier.INCLUDES_ALL,
                                ),
                            ),
                    ),
                useRandom = false,
            )
        if (performances.isEmpty()) return listOf()

        val appearances = mutableMapOf<String, Int>()
        performances.forEach { performance ->
            performance.performers.orEmpty().filterNotNull().forEach { performer ->
                if (performer.id != bandId) {
                    appearances[performer.id] = (appearances[performer.id] ?: 0) + 1
                }
            }
        }

        val selected = selectMembers(appearances, performances.size, thresholdPercent)
        if (selected.isEmpty()) return listOf()

        val performers =
            try {
                queryEngine.findPerformers(
                    findFilter = FindFilterType(per_page = Optional.present(selected.size)),
                    performerIds = selected.map { it.first },
                    useRandom = false,
                ).associateBy { it.id }
            } catch (ex: Exception) {
                Log.e(TAG, "Error fetching line-up performers for $bandId", ex)
                return listOf()
            }
        return selected.mapNotNull { (performerId, count) ->
            performers[performerId]?.let { Member(it, count) }
        }
    }

    /**
     * Rank the co-performers of a band, keeping those that appear in at least [thresholdPercent]% of the
     * [performanceCount] sampled performances (and at least [MIN_APPEARANCES] times).
     *
     * Pure so it can be unit tested; returns `(performerId, performances)` pairs, most frequent first.
     */
    internal fun selectMembers(
        appearances: Map<String, Int>,
        performanceCount: Int,
        thresholdPercent: Int = DEFAULT_THRESHOLD_PERCENT,
        limit: Int = MAX_MEMBERS,
    ): List<Pair<String, Int>> {
        if (performanceCount <= 0) return listOf()
        val threshold = (thresholdPercent.coerceIn(0, 100) * performanceCount.toLong() + 99) / 100
        return appearances
            .filter { (_, count) -> count >= MIN_APPEARANCES && count >= threshold }
            .entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .take(limit)
            .map { it.key to it.value }
    }
}

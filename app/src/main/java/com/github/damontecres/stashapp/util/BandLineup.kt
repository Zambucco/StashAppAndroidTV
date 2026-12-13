package com.github.damontecres.stashapp.util

import android.util.Log
import com.apollographql.apollo.api.Optional
import com.github.damontecres.stashapp.api.fragment.PerformerData
import com.github.damontecres.stashapp.api.type.CriterionModifier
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
    )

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

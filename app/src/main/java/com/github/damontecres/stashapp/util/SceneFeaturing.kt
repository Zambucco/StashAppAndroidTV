package com.github.damontecres.stashapp.util

import com.apollographql.apollo.api.Optional
import com.github.damontecres.stashapp.api.type.CustomFieldsInput
import com.github.damontecres.stashapp.api.type.SceneUpdateInput

/**
 * "Band featuring guest" credits for GigVault performances, eg "Ace Trio featuring Miff Smith".
 *
 * A featured artist is a normal performer on the scene; the scene's [FIELD] custom field (",12,34,") marks which
 * of its performers are guests rather than the headline act. No server schema changes needed.
 */
object SceneFeaturing {
    const val FIELD = "featuring_ids"

    fun featuredIds(customFields: Any?): List<String> =
        (customFields as? Map<*, *>)
            ?.get(FIELD)
            ?.toString()
            ?.split(',')
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            .orEmpty()

    /** "Ace Trio featuring Miff Smith"-style text from the headline acts and the guests */
    fun creditText(
        headliners: List<String>,
        featured: List<String>,
    ): String =
        when {
            featured.isEmpty() -> headliners.joinToString(", ")
            headliners.isEmpty() -> featured.joinToString(", ")
            else -> headliners.joinToString(", ") + " featuring " + featured.joinToString(" & ")
        }

    /** Marks ([featured] = true) or unmarks [performerId] as a featured guest on [sceneId] */
    suspend fun setFeatured(
        server: StashServer,
        sceneId: String,
        currentCustomFields: Any?,
        performerId: String,
        featured: Boolean,
    ): Boolean {
        val current = featuredIds(currentCustomFields)
        val updated = if (featured) (current + performerId).distinct() else current - performerId
        if (updated == current) return false
        val fields =
            if (updated.isEmpty()) {
                CustomFieldsInput(remove = Optional.present(listOf(FIELD)))
            } else {
                CustomFieldsInput(partial = Optional.present(mapOf(FIELD to updated.joinToString(",", ",", ","))))
            }
        MutationEngine(server).updateScene(SceneUpdateInput(id = sceneId, custom_fields = Optional.present(fields)))
            ?: throw IllegalStateException("Could not update performance $sceneId")
        return true
    }
}

package com.github.damontecres.stashapp.util

import com.apollographql.apollo.api.Optional
import com.github.damontecres.stashapp.api.fragment.FullSceneData
import com.github.damontecres.stashapp.api.fragment.SlimSceneData
import com.github.damontecres.stashapp.api.type.CriterionModifier
import com.github.damontecres.stashapp.api.type.HierarchicalMultiCriterionInput
import com.github.damontecres.stashapp.api.type.IntCriterionInput
import com.github.damontecres.stashapp.api.type.SceneFilterType
import com.github.damontecres.stashapp.api.type.StringCriterionInput
import com.github.damontecres.stashapp.api.type.TagCreateInput
import com.github.damontecres.stashapp.api.type.TagFilterType
import com.github.damontecres.stashapp.views.getRatingAsDecimalString

const val FAVOURITE_TAG_NAME = "Favourite"
const val SUBTITLES_TAG_NAME = "Subtitles"
const val NEEDS_UPSCALING_TAG_NAME = "Needs Upscaling"

enum class SceneQuickFilter {
    ALL,
    UNWATCHED,
    WATCHED,
    FAVOURITES,
    MARKERS,
}

fun applySceneQuickFilter(
    baseFilter: SceneFilterType?,
    quickFilter: SceneQuickFilter,
    favouriteTagId: String? = null,
): SceneFilterType? {
    val overlay =
        when (quickFilter) {
            SceneQuickFilter.ALL -> return baseFilter

            SceneQuickFilter.UNWATCHED -> {
                SceneFilterType(
                    play_count =
                        Optional.present(
                            IntCriterionInput(
                                modifier = CriterionModifier.EQUALS,
                                value = 0,
                            ),
                        ),
                )
            }

            SceneQuickFilter.WATCHED -> {
                SceneFilterType(
                    play_count =
                        Optional.present(
                            IntCriterionInput(
                                modifier = CriterionModifier.GREATER_THAN,
                                value = 0,
                            ),
                        ),
                )
            }

            SceneQuickFilter.FAVOURITES -> {
                if (!favouriteTagId.isNullOrBlank()) {
                    SceneFilterType(
                        tags =
                            Optional.present(
                                HierarchicalMultiCriterionInput(
                                    value = Optional.present(listOf(favouriteTagId)),
                                    modifier = CriterionModifier.INCLUDES,
                                ),
                            ),
                    )
                } else {
                    SceneFilterType(
                        tags_filter =
                            Optional.present(
                                TagFilterType(
                                    name =
                                        Optional.present(
                                            StringCriterionInput(
                                                value = FAVOURITE_TAG_NAME,
                                                modifier = CriterionModifier.EQUALS,
                                            ),
                                        ),
                                ),
                            ),
                    )
                }
            }

            SceneQuickFilter.MARKERS -> {
                SceneFilterType(
                    has_markers = Optional.present("true"),
                )
            }
        }

    if (baseFilter == null) {
        return overlay
    }
    val existingAnd = baseFilter.AND.getOrNull()
    val combinedAnd =
        if (existingAnd != null) {
            overlay.copy(AND = Optional.present(existingAnd))
        } else {
            overlay
        }
    return baseFilter.copy(AND = Optional.present(combinedAnd))
}

fun isSceneWatched(playCount: Int?): Boolean = (playCount ?: 0) > 0

fun isSceneInProgress(resumeTime: Double?): Boolean = (resumeTime ?: 0.0) > 0.0

fun hasFavouriteTag(tagNames: Iterable<String>): Boolean =
    tagNames.any { it.equals(FAVOURITE_TAG_NAME, ignoreCase = true) }

fun isSubtitlesTagName(tagName: String): Boolean =
    tagName.equals(SUBTITLES_TAG_NAME, ignoreCase = true) ||
        tagName.equals("Subtitle", ignoreCase = true)

fun hasSceneCaptions(
    captionCount: Int?,
    tagNames: Iterable<String> = emptyList(),
): Boolean = (captionCount ?: 0) > 0 || tagNames.any(::isSubtitlesTagName)

fun formatCompactCardRating(
    rating100: Int?,
    ratingAsStars: Boolean,
): String? {
    if (rating100 == null || rating100 <= 0) {
        return null
    }
    val score = getRatingAsDecimalString(rating100, ratingAsStars)
    return if (ratingAsStars) "★ $score" else score
}

val SlimSceneData.isWatched: Boolean
    get() = isSceneWatched(play_count)

val SlimSceneData.isInProgress: Boolean
    get() = isSceneInProgress(resume_time)

val SlimSceneData.isFavourite: Boolean
    get() = tags.any { it.slimTagData.name.equals(FAVOURITE_TAG_NAME, ignoreCase = true) }

val SlimSceneData.hasCaptions: Boolean
    get() = (captions?.isNotEmpty() == true) || tags.any { isSubtitlesTagName(it.slimTagData.name) }

val FullSceneData.isWatched: Boolean
    get() = isSceneWatched(play_count)

val FullSceneData.isFavourite: Boolean
    get() = tags.any { it.tagData.name.equals(FAVOURITE_TAG_NAME, ignoreCase = true) }

fun isNeedsUpscalingTagName(name: String?): Boolean =
    name?.trim().equals(NEEDS_UPSCALING_TAG_NAME, ignoreCase = true)

val SlimSceneData.needsUpscaling: Boolean
    get() = tags.any { isNeedsUpscalingTagName(it.slimTagData.name) }

val FullSceneData.needsUpscaling: Boolean
    get() = tags.any { isNeedsUpscalingTagName(it.tagData.name) }

suspend fun findTagIdByName(
    server: StashServer,
    tagName: String,
): String? {
    val tags =
        QueryEngine(server).findTags(
            tagFilter =
                TagFilterType(
                    name =
                        Optional.present(
                            StringCriterionInput(
                                value = tagName,
                                modifier = CriterionModifier.EQUALS,
                            ),
                        ),
                ),
        )
    return tags.firstOrNull { it.name.equals(tagName, ignoreCase = true) }?.id
}

suspend fun findFavouriteTagId(server: StashServer): String? =
    findTagIdByName(server, FAVOURITE_TAG_NAME)

/**
 * Toggles [tagName] on [sceneId], creating the tag if needed.
 * Returns `true` if the tag is now present on the scene, `false` if removed.
 */
suspend fun toggleSceneTagByName(
    server: StashServer,
    sceneId: String,
    tagName: String,
): Boolean {
    val queryEngine = QueryEngine(server)
    val mutationEngine = MutationEngine(server)
    val tagId =
        findTagIdByName(server, tagName)
            ?: mutationEngine.createTag(TagCreateInput(name = tagName))?.id
            ?: throw IllegalStateException("Could not resolve $tagName tag")

    val freshScene =
        queryEngine.getScene(sceneId)
            ?: throw IllegalStateException("Scene $sceneId not found")
    val currentTagIds = freshScene.tags.map { it.tagData.id }

    return if (tagId in currentTagIds) {
        mutationEngine.setTagsOnScene(sceneId, currentTagIds.filterNot { it == tagId })
        false
    } else {
        mutationEngine.setTagsOnScene(sceneId, currentTagIds + tagId)
        true
    }
}

/**
 * Toggles the [FAVOURITE_TAG_NAME] tag on [sceneId], creating the tag if needed.
 * Returns `true` if the scene is now favourited, `false` if removed.
 */
suspend fun toggleSceneFavourite(
    server: StashServer,
    sceneId: String,
): Boolean = toggleSceneTagByName(server, sceneId, FAVOURITE_TAG_NAME)

/**
 * Toggles the [NEEDS_UPSCALING_TAG_NAME] tag on [sceneId], creating the tag if needed.
 * Returns `true` if the scene is now queued for upscaling, `false` if removed.
 */
suspend fun toggleSceneNeedsUpscaling(
    server: StashServer,
    sceneId: String,
): Boolean = toggleSceneTagByName(server, sceneId, NEEDS_UPSCALING_TAG_NAME)


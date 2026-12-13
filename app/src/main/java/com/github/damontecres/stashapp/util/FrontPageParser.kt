package com.github.damontecres.stashapp.util

import android.content.Context
import android.util.Log
import com.apollographql.apollo.api.Optional
import com.github.damontecres.stashapp.api.type.CriterionModifier
import com.github.damontecres.stashapp.api.type.FilterMode
import com.github.damontecres.stashapp.api.type.HierarchicalMultiCriterionInput
import com.github.damontecres.stashapp.api.type.IntCriterionInput
import com.github.damontecres.stashapp.api.type.SceneFilterType
import com.github.damontecres.stashapp.api.type.SortDirectionEnum
import com.github.damontecres.stashapp.api.type.StringCriterionInput
import com.github.damontecres.stashapp.api.type.StudioFilterType
import com.github.damontecres.stashapp.api.type.TagFilterType
import com.github.damontecres.stashapp.data.DataType
import com.github.damontecres.stashapp.data.SortAndDirection
import com.github.damontecres.stashapp.data.SortOption
import com.github.damontecres.stashapp.data.StashFindFilter
import com.github.damontecres.stashapp.suppliers.FilterArgs
import com.github.damontecres.stashapp.suppliers.toFilterArgs
import com.github.damontecres.stashapp.util.FrontPageParser.FrontPageRow
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.withContext

/**
 * Parses the front page content from the server into a list of [FrontPageRow]s
 */
class FrontPageParser(
    private val context: Context,
    private val queryEngine: QueryEngine,
    private val filterParser: FilterParser,
    private val pageSize: Int = 25,
    /**
     * Whether the server is presented as a music & events library, which renames the row objects
     * (Groups -> Festivals, Performers -> Artists, ...)
     */
    private val musicEventsMode: Boolean = false,
) {
    companion object {
        const val TAG = "FrontPageParser"
    }

    sealed class FrontPageRow {
        data class Success(
            val name: String,
            val filter: FilterArgs,
            val data: List<*>,
        ) : FrontPageRow() {
            override fun toString(): String = "FrontPageRow.Success(name=$name, dataType=${filter.dataType})"
        }

        data object Error : FrontPageRow()

        data object NotSupported : FrontPageRow()
    }

    suspend fun parse(frontPageContent: List<Map<String, *>>): List<Deferred<FrontPageRow>> =
        frontPageContent.mapIndexed { index, frontPageFilter ->
            when (
                val filterType =
                    frontPageFilter["__typename"]?.toString()?.lowercase()
            ) {
                "customfilter" -> {
                    addCustomFilterRow(frontPageFilter)
                }

                "savedfilter" -> {
                    addSavedFilterRow(frontPageFilter)
                }

                else -> {
                    Log.w(
                        TAG,
                        "Unknown frontPageFilter typename: $filterType",
                    )
                    CompletableDeferred(FrontPageRow.NotSupported)
                }
            }
        }

    private suspend fun addCustomFilterRow(frontPageFilter: Map<String, *>): Deferred<FrontPageRow> =
        withContext(Dispatchers.IO) {
            try {
                val msg = frontPageFilter["message"] as? Map<*, *>
                val msgId = msg?.get("id")?.toString()
                val objType =
                    (msg?.get("values") as? Map<*, *>)?.get("objects")?.toString() ?: HomeRowNaming.DEFAULT_OBJECTS
                val mode = FilterMode.safeValueOf(frontPageFilter["mode"] as String)
                val dataType =
                    DataType.fromFilterMode(mode)
                        ?: return@withContext CompletableDeferred(FrontPageRow.NotSupported)
                val description =
                    HomeRowNaming.title(
                        context = context,
                        messageId = msgId,
                        serverObjects = objType,
                        dataType = dataType,
                        musicEventsMode = musicEventsMode,
                        defaultTitle = objType,
                    )

                val sortBy =
                    (frontPageFilter.getCaseInsensitive("sortBy") as String?)
                        ?: when (msgId) {
                            // Just in case, fall back to a reasonable default
                            HomeBuiltInRowIds.CONTINUE_WATCHING -> SortOption.LastPlayedAt.key
                            HomeBuiltInRowIds.RECENTLY_ADDED -> SortOption.CreatedAt.key
                            HomeBuiltInRowIds.RECENTLY_RELEASED -> SortOption.Date.key
                            HomeBuiltInRowIds.FOR_YOU, HomeBuiltInRowIds.RANDOM, HomeBuiltInRowIds.RANDOM_FOR_YOU ->
                                SortOption.Random.key
                            HomeBuiltInRowIds.FAVORITES -> SortOption.CreatedAt.key
                            else -> null
                        }
                val job =
                    async {
                        try {
                            val direction = frontPageFilter["direction"] as String?
                            when (msgId) {
                                HomeBuiltInRowIds.CONTINUE_WATCHING -> {
                                    val data =
                                        queryEngine.findScenes(
                                            findFilter = ContinueWatching.findFilterType(pageSize),
                                            sceneFilter = ContinueWatching.sceneFilter(),
                                            useRandom = false,
                                        )
                                    ContinueWatching.buildRow(description, data)
                                }

                                HomeBuiltInRowIds.FOR_YOU -> buildForYouRow(description, direction)

                                HomeBuiltInRowIds.FAVORITES -> buildFavoritesRow(description)

                                else -> {
                                    val customFilter =
                                        FilterArgs(
                                            dataType = dataType,
                                            name = description,
                                            findFilter =
                                                StashFindFilter(
                                                    SortAndDirection.create(
                                                        dataType,
                                                        sortBy,
                                                        direction,
                                                    ),
                                                ),
                                        ).withResolvedRandom()
                                    val data =
                                        queryEngine.find(
                                            customFilter.dataType,
                                            customFilter.findFilter!!.toFindFilterType(1, pageSize),
                                            useRandom = false,
                                        )
                                    FrontPageRow.Success(description, customFilter, data)
                                }
                            }
                        } catch (ex: Exception) {
                            Log.e(TAG, "Exception in addCustomFilterRow", ex)
                            FrontPageRow.Error
                        }
                    }
                return@withContext job
            } catch (ex: Exception) {
                Log.e(TAG, "Exception during addCustomFilterRow", ex)
                CompletableDeferred(FrontPageRow.Error)
            }
        }

    private suspend fun buildForYouRow(
        title: String,
        direction: String?,
    ): FrontPageRow {
        val sort = SortAndDirection.create(DataType.SCENE, SortOption.Random.key, direction)
        val baseFilter = FilterArgs(DataType.SCENE, title, StashFindFilter(sort)).withResolvedRandom()
        val findFilterType = baseFilter.findFilter!!.toFindFilterType(1, pageSize)

        val primarySceneFilter = buildForYouSceneFilter()
        val primaryData =
            queryEngine.findScenes(
                findFilter = findFilterType,
                sceneFilter = primarySceneFilter,
                useRandom = false,
            )
        if (primaryData.isNotEmpty()) {
            return FrontPageRow.Success(
                title,
                baseFilter.copy(objectFilter = primarySceneFilter),
                primaryData,
            )
        }

        val ratedSceneFilter =
            SceneFilterType(
                rating100 =
                    Optional.present(
                        IntCriterionInput(
                            value = 59,
                            modifier = CriterionModifier.GREATER_THAN,
                        ),
                    ),
            )
        val ratedData =
            queryEngine.findScenes(
                findFilter = findFilterType,
                sceneFilter = ratedSceneFilter,
                useRandom = false,
            )
        if (ratedData.isNotEmpty()) {
            return FrontPageRow.Success(
                title,
                baseFilter.copy(objectFilter = ratedSceneFilter),
                ratedData,
            )
        }

        val fallbackData =
            queryEngine.findScenes(
                findFilter = findFilterType,
                sceneFilter = null,
                useRandom = false,
            )
        return FrontPageRow.Success(title, baseFilter, fallbackData)
    }

    private suspend fun buildFavoritesRow(rawTitle: String): FrontPageRow {
        // British spelling, even if the saved home layout on the server says "Favorites"
        val title = rawTitle.replace("Favorite", "Favourite").replace("favorite", "favourite")
        // Only the tag the favourite button toggles: also matching "Favorite" pulled in scenes that showed as
        // unfavourited and could never be removed by unfavouriting them
        val favTagNames = listOf(FAVOURITE_TAG_NAME)
        val tagIds =
            favTagNames
                .flatMap { name ->
                    try {
                        queryEngine
                            .findTags(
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
                            ).filter { it.name.equals(name, ignoreCase = true) }
                            .map { it.id }
                    } catch (ex: Exception) {
                        Log.w(TAG, "Failed to look up favourite tag '$name'", ex)
                        emptyList()
                    }
                }.distinct()

        if (tagIds.isNotEmpty()) {
            val tagSceneFilter =
                SceneFilterType(
                    tags =
                        Optional.present(
                            HierarchicalMultiCriterionInput(
                                value = Optional.present(tagIds),
                                modifier = CriterionModifier.INCLUDES,
                            ),
                        ),
                )
            val tagFindFilter =
                StashFindFilter(SortAndDirection(SortOption.CreatedAt, SortDirectionEnum.DESC))
            val tagScenes =
                queryEngine.findScenes(
                    findFilter = tagFindFilter.toFindFilterType(1, pageSize),
                    sceneFilter = tagSceneFilter,
                    useRandom = false,
                )
            if (tagScenes.isNotEmpty()) {
                return FrontPageRow.Success(
                    title,
                    FilterArgs(DataType.SCENE, title, tagFindFilter, tagSceneFilter),
                    tagScenes,
                )
            }
        }

        val highRatedFilter =
            SceneFilterType(
                rating100 =
                    Optional.present(
                        IntCriterionInput(
                            value = 79,
                            modifier = CriterionModifier.GREATER_THAN,
                        ),
                    ),
            )
        val highRatedFindFilter =
            StashFindFilter(SortAndDirection(SortOption.Rating, SortDirectionEnum.DESC))
        val highRatedScenes =
            queryEngine.findScenes(
                findFilter = highRatedFindFilter.toFindFilterType(1, pageSize),
                sceneFilter = highRatedFilter,
                useRandom = false,
            )
        return FrontPageRow.Success(
            title,
            FilterArgs(DataType.SCENE, title, highRatedFindFilter, highRatedFilter),
            highRatedScenes,
        )
    }

    private fun buildForYouSceneFilter(): SceneFilterType =
        SceneFilterType(
            performer_favorite = Optional.present(true),
            OR =
                Optional.present(
                    SceneFilterType(
                        studios_filter =
                            Optional.present(
                                StudioFilterType(favorite = Optional.present(true)),
                            ),
                        OR =
                            Optional.present(
                                SceneFilterType(
                                    tags_filter =
                                        Optional.present(
                                            TagFilterType(favorite = Optional.present(true)),
                                        ),
                                ),
                            ),
                    ),
                ),
        )

    private suspend fun addSavedFilterRow(frontPageFilter: Map<String, *>): Deferred<FrontPageRow> =
        withContext(Dispatchers.IO) {
            return@withContext async {
                val filterId = frontPageFilter.getCaseInsensitive("savedFilterId")
                try {
                    val result = queryEngine.getSavedFilter(filterId.toString())
                    if (result != null) {
                        val filter =
                            result
                                .toFilterArgs(filterParser)
                                .withResolvedRandom()
                        val findFilter =
                            filter.findFilter?.toFindFilterType(page = 1, perPage = pageSize)
                        val objectFilter = filter.objectFilter

                        val data =
                            when (filter.dataType) {
                                DataType.SCENE -> {
                                    val sceneFilter =
                                        filterParser.convertSceneFilterType(objectFilter)
                                    queryEngine.findScenes(
                                        findFilter,
                                        sceneFilter,
                                        useRandom = false,
                                    )
                                }

                                DataType.STUDIO -> {
                                    val studioFilter =
                                        filterParser.convertStudioFilterType(objectFilter)
                                    queryEngine.findStudios(
                                        findFilter,
                                        studioFilter,
                                        useRandom = false,
                                    )
                                }

                                DataType.PERFORMER -> {
                                    val performerFilter =
                                        filterParser.convertPerformerFilterType(objectFilter)

                                    queryEngine.findPerformers(
                                        findFilter,
                                        performerFilter,
                                        useRandom = false,
                                    )
                                }

                                DataType.TAG -> {
                                    val tagFilter =
                                        filterParser.convertTagFilterType(objectFilter)

                                    queryEngine.findTags(findFilter, tagFilter, useRandom = false)
                                }

                                DataType.IMAGE -> {
                                    val imageFilter =
                                        filterParser.convertImageFilterType(objectFilter)
                                    queryEngine.findImages(
                                        findFilter,
                                        imageFilter,
                                        useRandom = false,
                                    )
                                }

                                DataType.GALLERY -> {
                                    val galleryFilter =
                                        filterParser.convertGalleryFilterType(objectFilter)
                                    queryEngine.findGalleries(
                                        findFilter,
                                        galleryFilter,
                                        useRandom = false,
                                    )
                                }

                                DataType.GROUP -> {
                                    val groupFilter =
                                        filterParser.convertGroupFilterType(objectFilter)
                                    queryEngine.findGroups(
                                        findFilter,
                                        groupFilter,
                                        useRandom = false,
                                    )
                                }

                                DataType.MARKER -> {
                                    val markerFilter =
                                        filterParser.convertSceneMarkerFilterType(objectFilter)
                                    queryEngine.findMarkers(
                                        findFilter,
                                        markerFilter,
                                        useRandom = false,
                                    )
                                }
                            }
                        FrontPageRow.Success(result.name, filter, data)
                    } else {
                        Log.w(TAG, "SavedFilter does not exist")
                        FrontPageRow.Error
                    }
                } catch (ex: Exception) {
                    Log.e(TAG, "Exception in addSavedFilterRow filterId=$filterId", ex)
                    FrontPageRow.Error
                }
            }
        }
}

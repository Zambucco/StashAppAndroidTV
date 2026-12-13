package com.github.damontecres.stashapp

import android.content.Context
import com.apollographql.apollo.api.json.BufferedSourceJsonReader
import com.apollographql.apollo.api.parseJsonResponse
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.api.ConfigurationUIQuery
import com.github.damontecres.stashapp.api.fragment.PerformerData
import com.github.damontecres.stashapp.api.fragment.SavedFilter
import com.github.damontecres.stashapp.api.fragment.SlimSceneData
import com.github.damontecres.stashapp.api.type.FilterMode
import com.github.damontecres.stashapp.data.DataType
import com.github.damontecres.stashapp.data.SortOption
import com.github.damontecres.stashapp.ui.pages.MainPageStartupUtils
import com.github.damontecres.stashapp.ui.slimScenePreview
import com.github.damontecres.stashapp.ui.tagPreview
import com.github.damontecres.stashapp.util.ContinueWatching
import com.github.damontecres.stashapp.util.FilterParser
import com.github.damontecres.stashapp.util.FrontPageParser
import com.github.damontecres.stashapp.util.HomeLayoutIds
import com.github.damontecres.stashapp.util.HomeLayoutPresets
import com.github.damontecres.stashapp.util.QueryEngine
import com.github.damontecres.stashapp.util.SavedHomeLayout
import com.github.damontecres.stashapp.util.Version
import com.github.damontecres.stashapp.util.getCaseInsensitive
import kotlinx.coroutines.runBlocking
import okio.FileSystem
import okio.Path.Companion.toPath
import org.junit.Assert
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.junit.MockitoJUnitRunner
import org.mockito.kotlin.any
import org.mockito.kotlin.anyOrNull
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock

@RunWith(MockitoJUnitRunner::class)
class FrontPageFilterTests {
    private val mockedContext =
        mock<Context> {
            on { getString(any()) } doReturn "context_string"
            on { getString(R.string.continue_watching) } doReturn "Continue Watching"
            on { getString(R.string.home_layout_for_you) } doReturn "For You"
            on { getString(R.string.home_layout_favorites) } doReturn "Favorites"
            on { getString(R.string.home_layout_random) } doReturn "Random"
            on { getString(any(), any()) } doReturn "context_string"
        }

    private fun parseFileToFrontPageContent(file: String): List<Map<String, *>> {
        val path = file.toPath()
        FileSystem.RESOURCES.read(path) {
            val jsonReader = BufferedSourceJsonReader(this)
            val response = ConfigurationUIQuery().parseJsonResponse(jsonReader)
            val ui = response.data!!.configuration.ui as Map<String, *>
            return ui.getCaseInsensitive("frontPageContent") as List<Map<String, *>>
        }
    }

    private fun createSavedFilterData(
        id: String,
        mode: FilterMode,
    ): SavedFilter = SavedFilter(id, mode, "savedfilter-$id", null, null, null, "SavedFilterData")

    @Test
    fun basicTest() {
        val mockedQueryEngine =
            mock<QueryEngine> {
                onBlocking { getSavedFilter("1") } doReturn
                    createSavedFilterData(
                        "1",
                        FilterMode.SCENES,
                    )
                onBlocking { getSavedFilter("2") } doReturn
                    createSavedFilterData(
                        "2",
                        FilterMode.PERFORMERS,
                    )
                onBlocking {
                    findScenes(
                        anyOrNull(),
                        anyOrNull(),
                        anyOrNull(),
                        any(),
                    )
                } doReturn listOf()
                onBlocking {
                    findPerformers(
                        anyOrNull(),
                        anyOrNull(),
                        anyOrNull(),
                        any(),
                    )
                } doReturn listOf()
                onBlocking {
                    find(
                        eq(DataType.SCENE),
                        anyOrNull(),
                        any(),
                    )
                } doReturn listOf<SlimSceneData>()
                onBlocking {
                    find(
                        eq(DataType.PERFORMER),
                        anyOrNull(),
                        any(),
                    )
                } doReturn listOf<PerformerData>()
            }
        val frontPageParser =
            FrontPageParser(
                mockedContext,
                mockedQueryEngine,
                FilterParser(Version.MINIMUM_STASH_VERSION),
            )
        val result =
            runBlocking { frontPageParser.parse(parseFileToFrontPageContent("front_page_basic.json")) }
        val rows = result.map { runBlocking { it.await() } }
        Assert.assertEquals(4, rows.size)
        rows.forEach { Assert.assertTrue(it is FrontPageParser.FrontPageRow.Success) }
        rows as List<FrontPageParser.FrontPageRow.Success>
        Assert.assertEquals(DataType.SCENE, rows[0].filter.dataType)
        Assert.assertEquals(DataType.SCENE, rows[1].filter.dataType)
        Assert.assertEquals(DataType.PERFORMER, rows[2].filter.dataType)
        Assert.assertEquals(DataType.PERFORMER, rows[3].filter.dataType)
    }

    @Test
    fun unsupportedTest() {
        val mockedQueryEngine = mock<QueryEngine>()
        val frontPageParser =
            FrontPageParser(
                mockedContext,
                mockedQueryEngine,
                FilterParser(Version.MINIMUM_STASH_VERSION),
            )
        val result = runBlocking { frontPageParser.parse(parseFileToFrontPageContent("front_page_unsupported.json")) }
        val rows = result.map { runBlocking { it.await() } }
        Assert.assertEquals(2, rows.size)
        Assert.assertTrue(rows[0] is FrontPageParser.FrontPageRow.NotSupported)
        Assert.assertTrue(rows[1] is FrontPageParser.FrontPageRow.NotSupported)
    }

    @Test
    fun `MainPageStartupUtils restarts when rows empty after recreate and skips duplicate init`() {
        Assert.assertTrue(
            MainPageStartupUtils.shouldStartInit(
                force = false,
                sameServer = false,
                hasRows = false,
                isJobActive = false,
            ),
        )
        Assert.assertTrue(
            MainPageStartupUtils.shouldStartInit(
                force = false,
                sameServer = true,
                hasRows = false,
                isJobActive = false,
            ),
        )
        Assert.assertFalse(
            MainPageStartupUtils.shouldStartInit(
                force = false,
                sameServer = true,
                hasRows = false,
                isJobActive = true,
            ),
        )
        Assert.assertFalse(
            MainPageStartupUtils.shouldStartInit(
                force = false,
                sameServer = true,
                hasRows = true,
                isJobActive = false,
            ),
        )
        Assert.assertTrue(
            MainPageStartupUtils.shouldStartInit(
                force = true,
                sameServer = true,
                hasRows = true,
                isJobActive = false,
            ),
        )
    }

    @Test
    fun `MainPageStartupUtils defaultFrontPageContent parses into 2 Scene rows`() {
        val mockedQueryEngine =
            mock<QueryEngine> {
                onBlocking {
                    find(
                        eq(DataType.SCENE),
                        anyOrNull(),
                        any(),
                    )
                } doReturn listOf<SlimSceneData>()
            }
        val frontPageParser =
            FrontPageParser(
                mockedContext,
                mockedQueryEngine,
                FilterParser(Version.MINIMUM_STASH_VERSION),
            )
        val result =
            runBlocking { frontPageParser.parse(MainPageStartupUtils.defaultFrontPageContent()) }
        val rows = result.map { runBlocking { it.await() } }
        Assert.assertEquals(2, rows.size)
        rows.forEach { Assert.assertTrue(it is FrontPageParser.FrontPageRow.Success) }
    }

    @Test
    fun `MainPageStartupUtils resolveFrontPageContent resolves Server, Stash UI, and Saved layouts`() {
        val defaultRows = MainPageStartupUtils.resolveFrontPageContent(null, stashUiDefaultHome = false)
        Assert.assertEquals(2, defaultRows.size)

        val stashUiRows = MainPageStartupUtils.resolveFrontPageContent(null, stashUiDefaultHome = true)
        Assert.assertEquals(5, stashUiRows.size)
        Assert.assertEquals(HomeLayoutPresets.stashUiFrontPageContent(), stashUiRows)

        val savedRows = listOf<Map<String, Any?>>(HomeLayoutPresets.favoritesRow())
        val resolvedCustom =
            MainPageStartupUtils.resolveFrontPageContent(
                configuredRows = defaultRows,
                activeLayoutId = "custom-1",
                savedLayouts = listOf(SavedHomeLayout("custom-1", "Custom", savedRows, 1L)),
            )
        Assert.assertEquals(savedRows, resolvedCustom)

        val resolvedServer =
            MainPageStartupUtils.resolveFrontPageContent(
                configuredRows = defaultRows,
                activeLayoutId = HomeLayoutIds.SERVER,
                savedLayouts = emptyList(),
            )
        Assert.assertEquals(defaultRows, resolvedServer)
    }

    @Test
    fun `FrontPageParser parses Stash UI preset into Continue Watching, Recently Added, For You, Favorites, Random`() {
        val favTag = tagPreview.copy(id = "42", name = "Favourite")
        val scene1 = slimScenePreview.copy(id = "101")
        val mockedQueryEngine =
            mock<QueryEngine> {
                onBlocking { findTags(anyOrNull(), anyOrNull(), any()) } doReturn listOf(favTag)
                onBlocking { findScenes(anyOrNull(), anyOrNull(), anyOrNull(), any()) } doReturn listOf(scene1)
                onBlocking { find(eq(DataType.SCENE), anyOrNull(), any()) } doReturn listOf(scene1)
            }
        val frontPageParser =
            FrontPageParser(
                mockedContext,
                mockedQueryEngine,
                FilterParser(Version.MINIMUM_STASH_VERSION),
            )
        val result =
            runBlocking { frontPageParser.parse(HomeLayoutPresets.stashUiFrontPageContent()) }
        val rows = result.map { runBlocking { it.await() } }
        Assert.assertEquals(5, rows.size)
        rows.forEach { Assert.assertTrue(it is FrontPageParser.FrontPageRow.Success) }
        val successRows = rows.filterIsInstance<FrontPageParser.FrontPageRow.Success>()

        Assert.assertEquals("Continue Watching", successRows[0].name)
        Assert.assertTrue(ContinueWatching.isContinueWatchingRow(successRows[0]))

        Assert.assertEquals(SortOption.CreatedAt, successRows[1].filter.sortAndDirection.sort)

        Assert.assertEquals("For You", successRows[2].name)
        Assert.assertEquals(SortOption.Random, successRows[2].filter.sortAndDirection.sort)

        Assert.assertEquals("Favourites", successRows[3].name)
        Assert.assertEquals(SortOption.CreatedAt, successRows[3].filter.sortAndDirection.sort)

        Assert.assertEquals("Random", successRows[4].name)
        Assert.assertEquals(SortOption.Random, successRows[4].filter.sortAndDirection.sort)
    }

    @Test
    fun `FrontPageParser For You and Favorites fall back cleanly when primary filter returns empty`() {
        val fallbackScene = slimScenePreview.copy(id = "202")
        val mockedQueryEngine =
            mock<QueryEngine> {
                onBlocking { findTags(anyOrNull(), anyOrNull(), any()) } doReturn emptyList()
                onBlocking { findScenes(anyOrNull(), anyOrNull(), anyOrNull(), any()) } doReturn emptyList()
                onBlocking {
                    findScenes(
                        anyOrNull(),
                        org.mockito.kotlin.argThat { this != null && this.rating100.getOrNull() != null },
                        anyOrNull(),
                        any(),
                    )
                } doReturn listOf(fallbackScene)
            }
        val frontPageParser =
            FrontPageParser(
                mockedContext,
                mockedQueryEngine,
                FilterParser(Version.MINIMUM_STASH_VERSION),
            )
        val result =
            runBlocking {
                frontPageParser.parse(
                    listOf(
                        HomeLayoutPresets.forYouRow(),
                        HomeLayoutPresets.favoritesRow(),
                    ),
                )
            }
        val rows = result.map { runBlocking { it.await() } }.filterIsInstance<FrontPageParser.FrontPageRow.Success>()
        Assert.assertEquals(2, rows.size)
        Assert.assertEquals(listOf(fallbackScene), rows[0].data)
        Assert.assertEquals(listOf(fallbackScene), rows[1].data)
        Assert.assertEquals(SortOption.Rating, rows[1].filter.sortAndDirection.sort)
    }
}

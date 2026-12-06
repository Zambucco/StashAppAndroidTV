package com.github.damontecres.stashapp

import com.github.damontecres.stashapp.ui.components.DiscoverBreadcrumbStore
import com.github.damontecres.stashapp.ui.components.DiscoverDirectorySnapshot
import com.github.damontecres.stashapp.ui.components.DiscoverSceneBrowserSnapshot
import com.github.damontecres.stashapp.ui.components.PerformerProfileSnapshot
import com.github.damontecres.stashapp.ui.components.StashBoxCatalogBreadcrumb
import com.github.damontecres.stashapp.ui.components.StashBoxCatalogTarget
import com.github.damontecres.stashapp.ui.components.StudioProfileSnapshot
import com.github.damontecres.stashapp.util.DiscoverArtistsMode
import com.github.damontecres.stashapp.util.DiscoverLibraryFilter
import com.github.damontecres.stashapp.util.DiscoverPerformerScope
import com.github.damontecres.stashapp.util.DiscoverScene
import com.github.damontecres.stashapp.util.DiscoverSort
import com.github.damontecres.stashapp.util.DiscoverStudioOption
import com.github.damontecres.stashapp.util.DiscoverStudioScope
import com.github.damontecres.stashapp.util.DiscoverStudiosMode
import com.github.damontecres.stashapp.util.DiscoverTab
import com.github.damontecres.stashapp.util.PerformerStashLink
import com.github.damontecres.stashapp.util.StashBoxConfig
import com.github.damontecres.stashapp.util.StudioStashLink
import org.junit.After
import org.junit.Assert
import org.junit.Before
import org.junit.Test

class DiscoverBreadcrumbStoreTest {
    @Before
    fun setUp() {
        DiscoverBreadcrumbStore.clearAll()
    }

    @After
    fun tearDown() {
        DiscoverBreadcrumbStore.clearAll()
    }

    @Test
    fun `push, pop, and popToBreadcrumbIndex preserve exact trail and isolate revisited targets`() {
        val woodman =
            StashBoxCatalogTarget.Studio(
                name = "Woodman Casting X",
                links = listOf(StudioStashLink("StashDB", "https://stashdb.org/graphql", "st-woodman", "")),
            )
        val performer =
            StashBoxCatalogTarget.Performer(
                name = "Jane Doe",
                links = listOf(PerformerStashLink("StashDB", "https://stashdb.org/graphql", "perf-jane", "")),
            )

        var stack: List<StashBoxCatalogBreadcrumb> = emptyList()
        stack = DiscoverBreadcrumbStore.pushBreadcrumb(stack, woodman)
        stack = DiscoverBreadcrumbStore.pushBreadcrumb(stack, performer)
        stack = DiscoverBreadcrumbStore.pushBreadcrumb(stack, woodman)

        Assert.assertEquals(3, stack.size)
        Assert.assertNotEquals(stack[0].entryId, stack[2].entryId)

        val (afterPop, popped) = DiscoverBreadcrumbStore.popBreadcrumb(stack)
        Assert.assertEquals(2, afterPop.size)
        Assert.assertEquals(stack[2], popped)
        Assert.assertEquals(performer, afterPop.last().target)

        val (afterJump, dropped) = DiscoverBreadcrumbStore.popToBreadcrumbIndex(stack, 0)
        Assert.assertEquals(1, afterJump.size)
        Assert.assertEquals(stack[0], afterJump.first())
        Assert.assertEquals(listOf(stack[1], stack[2]), dropped)
    }

    @Test
    fun `browser and profile snapshots persist scroll, focus, and clean up on removeEntry`() {
        val studio = DiscoverStudioOption(stashId = "st-1", name = "Woodman Casting X")
        val scene =
            DiscoverScene(
                id = "sc-42",
                title = "Scene 42",
                date = "2025-02-01",
                duration = 1200,
                studio = "Woodman Casting X",
                studioId = "st-1",
                endpoint = "https://stashdb.org/graphql",
            )
        val sig =
            DiscoverBreadcrumbStore.buildBrowserParamsSignature(
                boxEndpoint = "https://stashdb.org/graphql",
                performerId = null,
                studioId = null,
                sort = DiscoverSort.TRENDING,
                libraryFilter = DiscoverLibraryFilter.ALL,
                performerScope = DiscoverPerformerScope.ALL,
                studioScope = DiscoverStudioScope.ALL,
                lookbackDays = null,
                selectedStudioId = studio.stashId,
                searchQuery = "",
            )
        val snapshot =
            DiscoverSceneBrowserSnapshot(
                paramsSignature = sig,
                selectedBoxIndex = 0,
                sort = DiscoverSort.TRENDING,
                libraryFilter = DiscoverLibraryFilter.ALL,
                performerScope = DiscoverPerformerScope.ALL,
                studioScope = DiscoverStudioScope.ALL,
                lookbackDays = null,
                selectedStudio = studio,
                searchQuery = "",
                scenes = listOf(scene),
                currentPage = 4,
                totalCount = 320,
                firstVisibleItemIndex = 27,
                firstVisibleItemScrollOffset = 84,
                focusedSceneId = "sc-42",
            )

        DiscoverBreadcrumbStore.saveBrowserSnapshot("catalog:crumb_9:scenes", snapshot)
        DiscoverBreadcrumbStore.saveStudioProfileSnapshot(
            "catalog:crumb_9:studio_profile",
            StudioProfileSnapshot(profile = null, studioTabName = "SCENES", selectedArtist = null),
        )
        DiscoverBreadcrumbStore.savePerformerProfileSnapshot(
            "catalog:crumb_9:perf_profile",
            PerformerProfileSnapshot(
                profile = null,
                imageIndex = 2,
                perfTabName = "SCENES",
                selectedStudioFilter = null,
                studiosGridIndex = 3,
                studiosGridOffset = 12,
                focusedStudioId = "st-1",
            ),
        )
        DiscoverBreadcrumbStore.saveStudioDirectorySnapshot(
            "catalog:crumb_9:studios",
            DiscoverDirectorySnapshot(
                paramsSignature = "sig",
                items = listOf(studio),
                currentPage = 2,
                totalCount = 100,
                searchQuery = "",
                sortName = "NAME",
                scopeName = "ALL",
                firstVisibleItemIndex = 15,
                firstVisibleItemScrollOffset = 20,
                focusedItemId = "st-1",
            ),
        )

        val loaded = DiscoverBreadcrumbStore.getBrowserSnapshot("catalog:crumb_9:scenes")
        Assert.assertEquals(snapshot, loaded)
        Assert.assertEquals(2, DiscoverBreadcrumbStore.getPerformerProfileSnapshot("catalog:crumb_9:perf_profile")?.imageIndex)
        Assert.assertEquals(15, DiscoverBreadcrumbStore.getStudioDirectorySnapshot("catalog:crumb_9:studios")?.firstVisibleItemIndex)

        DiscoverBreadcrumbStore.removeEntry("crumb_9")
        Assert.assertNull(DiscoverBreadcrumbStore.getBrowserSnapshot("catalog:crumb_9:scenes"))
        Assert.assertNull(DiscoverBreadcrumbStore.getStudioProfileSnapshot("catalog:crumb_9:studio_profile"))
        Assert.assertNull(DiscoverBreadcrumbStore.getPerformerProfileSnapshot("catalog:crumb_9:perf_profile"))
        Assert.assertNull(DiscoverBreadcrumbStore.getStudioDirectorySnapshot("catalog:crumb_9:studios"))
    }

    @Test
    fun `hub session stores tab, boxes, and breadcrumb stack per normalized server url`() {
        val boxes = listOf(StashBoxConfig(name = "StashDB", endpoint = "https://stashdb.org/graphql"))
        val crumb =
            DiscoverBreadcrumbStore.pushBreadcrumb(
                emptyList(),
                StashBoxCatalogTarget.Studio(
                    name = "Woodman Casting X",
                    links = listOf(StudioStashLink("StashDB", "https://stashdb.org/graphql", "st-1", "")),
                ),
            )

        DiscoverBreadcrumbStore.updateHubSession("http://192.168.1.172:9999/") {
            it.copy(
                boxes = boxes,
                activeTab = DiscoverTab.STUDIOS,
                artistsMode = DiscoverArtistsMode.DIRECTORY,
                studiosMode = DiscoverStudiosMode.DIRECTORY,
                selectedBoxIndex = 0,
                activeCatalogStack = crumb,
            )
        }

        val session = DiscoverBreadcrumbStore.getHubSession("http://192.168.1.172:9999")
        Assert.assertNotNull(session)
        Assert.assertEquals(DiscoverTab.STUDIOS, session!!.activeTab)
        Assert.assertEquals(1, session.activeCatalogStack.size)
        Assert.assertEquals("Woodman Casting X", session.activeCatalogStack.first().target.title)
    }

    @Test
    fun `buildBrowserParamsSignature detects any filter change and matches identical filters`() {
        val base =
            DiscoverBreadcrumbStore.buildBrowserParamsSignature(
                boxEndpoint = "https://stashdb.org/graphql/",
                performerId = null,
                studioId = null,
                sort = DiscoverSort.DATE,
                libraryFilter = DiscoverLibraryFilter.ALL,
                performerScope = DiscoverPerformerScope.ALL,
                studioScope = DiscoverStudioScope.ALL,
                lookbackDays = null,
                selectedStudioId = "st-woodman",
                searchQuery = "",
            )
        val sameWithTrailingSlash =
            DiscoverBreadcrumbStore.buildBrowserParamsSignature(
                boxEndpoint = "https://stashdb.org/graphql",
                performerId = null,
                studioId = null,
                sort = DiscoverSort.DATE,
                libraryFilter = DiscoverLibraryFilter.ALL,
                performerScope = DiscoverPerformerScope.ALL,
                studioScope = DiscoverStudioScope.ALL,
                lookbackDays = null,
                selectedStudioId = "st-woodman",
                searchQuery = "",
            )
        val differentSort =
            DiscoverBreadcrumbStore.buildBrowserParamsSignature(
                boxEndpoint = "https://stashdb.org/graphql",
                performerId = null,
                studioId = null,
                sort = DiscoverSort.TRENDING,
                libraryFilter = DiscoverLibraryFilter.ALL,
                performerScope = DiscoverPerformerScope.ALL,
                studioScope = DiscoverStudioScope.ALL,
                lookbackDays = null,
                selectedStudioId = "st-woodman",
                searchQuery = "",
            )
        val differentStudio =
            DiscoverBreadcrumbStore.buildBrowserParamsSignature(
                boxEndpoint = "https://stashdb.org/graphql",
                performerId = null,
                studioId = null,
                sort = DiscoverSort.DATE,
                libraryFilter = DiscoverLibraryFilter.ALL,
                performerScope = DiscoverPerformerScope.ALL,
                studioScope = DiscoverStudioScope.ALL,
                lookbackDays = null,
                selectedStudioId = "st-other",
                searchQuery = "",
            )

        Assert.assertEquals(base, sameWithTrailingSlash)
        Assert.assertNotEquals(base, differentSort)
        Assert.assertNotEquals(base, differentStudio)
    }
}

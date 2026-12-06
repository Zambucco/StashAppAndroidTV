package com.github.damontecres.stashapp.ui

import com.apollographql.apollo.api.Optional
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.data.DataType
import com.github.damontecres.stashapp.ui.components.isSceneCurrentlyWatched
import com.github.damontecres.stashapp.ui.pages.resolveBrowseCatalogTypes
import com.github.damontecres.stashapp.ui.pages.sceneQuickFilterLabelRes
import com.github.damontecres.stashapp.util.DiscoverTab
import com.github.damontecres.stashapp.util.GenerateOptions
import com.github.damontecres.stashapp.util.SceneQuickFilter
import com.github.damontecres.stashapp.util.SceneWatchOverlay
import com.github.damontecres.stashapp.util.buildGenerateMetadataInput
import com.github.damontecres.stashapp.util.discoverPrimaryTabLabel
import com.github.damontecres.stashapp.util.normalizeDiscoverTab
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppOverhaulHelpersTest {
    @Test
    fun `normalizeDiscoverTab flattens legacy tabs into 4 primary destinations`() {
        assertEquals(DiscoverTab.OVERVIEW, normalizeDiscoverTab(DiscoverTab.OVERVIEW))
        assertEquals(DiscoverTab.OVERVIEW, normalizeDiscoverTab(DiscoverTab.FOLLOWING))
        assertEquals(DiscoverTab.OVERVIEW, normalizeDiscoverTab(DiscoverTab.LATEST))
        assertEquals(DiscoverTab.OVERVIEW, normalizeDiscoverTab(DiscoverTab.TRENDING))
        assertEquals(DiscoverTab.SEARCH, normalizeDiscoverTab(DiscoverTab.STASHDB))
        assertEquals(DiscoverTab.SEARCH, normalizeDiscoverTab(DiscoverTab.SEARCH))
        assertEquals(DiscoverTab.PERFORMERS, normalizeDiscoverTab(DiscoverTab.PERFORMERS))
        assertEquals(DiscoverTab.STUDIOS, normalizeDiscoverTab(DiscoverTab.STUDIOS))

        assertEquals("For you", discoverPrimaryTabLabel(DiscoverTab.FOLLOWING))
        assertEquals("Scenes", discoverPrimaryTabLabel(DiscoverTab.STASHDB))
        assertEquals("Artists", discoverPrimaryTabLabel(DiscoverTab.PERFORMERS))
        assertEquals("Studios", discoverPrimaryTabLabel(DiscoverTab.STUDIOS))
    }

    @Test
    fun `isSceneCurrentlyWatched reflects base play count and SceneWatchStateStore overlays`() {
        assertFalse(isSceneCurrentlyWatched(null, null))
        assertFalse(isSceneCurrentlyWatched(0, null))
        assertTrue(isSceneCurrentlyWatched(1, null))

        val markedWatched = SceneWatchOverlay(playCount = 1)
        val markedUnwatched = SceneWatchOverlay(playCount = 0)
        assertTrue(isSceneCurrentlyWatched(0, markedWatched))
        assertFalse(isSceneCurrentlyWatched(3, markedUnwatched))
    }

    @Test
    fun `resolveBrowseCatalogTypes filters secondary catalog types using showDataType`() {
        val all = resolveBrowseCatalogTypes { true }
        assertEquals(
            listOf(
                DataType.STUDIO,
                DataType.TAG,
                DataType.GROUP,
                DataType.GALLERY,
                DataType.MARKER,
                DataType.IMAGE,
            ),
            all,
        )

        val filtered = resolveBrowseCatalogTypes { it != DataType.IMAGE && it != DataType.GALLERY }
        assertEquals(
            listOf(
                DataType.STUDIO,
                DataType.TAG,
                DataType.GROUP,
                DataType.MARKER,
            ),
            filtered,
        )
    }

    @Test
    fun `sceneQuickFilterLabelRes covers all 5 quick filters including Watched`() {
        assertEquals(R.string.all, sceneQuickFilterLabelRes(SceneQuickFilter.ALL))
        assertEquals(R.string.filter_unwatched, sceneQuickFilterLabelRes(SceneQuickFilter.UNWATCHED))
        assertEquals(R.string.filter_watched, sceneQuickFilterLabelRes(SceneQuickFilter.WATCHED))
        assertEquals(R.string.filter_favourites, sceneQuickFilterLabelRes(SceneQuickFilter.FAVOURITES))
        assertEquals(R.string.filter_markers, sceneQuickFilterLabelRes(SceneQuickFilter.MARKERS))
    }

    @Test
    fun `buildGenerateMetadataInput enables markerScreenshots and markerImagePreviews with markers`() {
        val input = buildGenerateMetadataInput(emptyList(), GenerateOptions(markers = true))
        assertEquals(Optional.present(true), input.markers)
        assertEquals(Optional.present(true), input.markerScreenshots)
        assertEquals(Optional.present(true), input.markerImagePreviews)

        val disabled = buildGenerateMetadataInput(emptyList(), GenerateOptions(markers = false))
        assertEquals(Optional.present(false), disabled.markers)
        assertEquals(Optional.present(false), disabled.markerScreenshots)
        assertEquals(Optional.present(false), disabled.markerImagePreviews)
    }
}

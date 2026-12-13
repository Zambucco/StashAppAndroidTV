package com.github.damontecres.stashapp

import com.github.damontecres.stashapp.util.HomeBuiltInRowIds
import com.github.damontecres.stashapp.util.HomeLayoutCodec
import com.github.damontecres.stashapp.util.HomeLayoutIds
import com.github.damontecres.stashapp.util.HomeLayoutPresets
import com.github.damontecres.stashapp.util.HomeLayoutState
import com.github.damontecres.stashapp.util.SavedHomeLayout
import org.junit.Assert
import org.junit.Test

class HomeLayoutStoreTest {
    @Test
    fun `stashUiFrontPageContent produces exact 5 Stash UI start page rows in order`() {
        val rows = HomeLayoutPresets.stashUiFrontPageContent()
        Assert.assertEquals(5, rows.size)
        val ids = rows.map { HomeLayoutPresets.customFilterMessageId(it) }
        Assert.assertEquals(
            listOf(
                HomeBuiltInRowIds.CONTINUE_WATCHING,
                HomeBuiltInRowIds.RECENTLY_ADDED,
                HomeBuiltInRowIds.FOR_YOU,
                HomeBuiltInRowIds.FAVORITES,
                HomeBuiltInRowIds.RANDOM,
            ),
            ids,
        )
        Assert.assertTrue(HomeLayoutPresets.containsContinueWatchingRow(rows))
    }

    @Test
    fun `encodeState and decodeState round-trip SavedFilter and CustomFilter rows losslessly`() {
        val savedFilterRow =
            mapOf<String, Any?>(
                "__typename" to "SavedFilter",
                "savedFilterId" to 42,
            )
        val customRow = HomeLayoutPresets.forYouRow()
        val unknownRow =
            mapOf<String, Any?>(
                "__typename" to "FutureRow",
                "nested" to mapOf("flag" to true, "tags" to listOf("a", "b")),
            )
        val state =
            HomeLayoutState(
                activeLayoutId = "layout-1",
                serverSnapshotTaken = true,
                layouts =
                    listOf(
                        SavedHomeLayout(
                            id = "layout-1",
                            name = "My Customisation",
                            rows = listOf(savedFilterRow, customRow, unknownRow),
                            updatedAt = 123456789L,
                        ),
                    ),
            )

        val encoded = HomeLayoutCodec.encodeState(state)
        val decoded = HomeLayoutCodec.decodeState(encoded)

        Assert.assertEquals(state, decoded)
    }

    @Test
    fun `decodeState returns safe empty defaults on blank or corrupt JSON`() {
        Assert.assertEquals(HomeLayoutState(), HomeLayoutCodec.decodeState(null))
        Assert.assertEquals(HomeLayoutState(), HomeLayoutCodec.decodeState(""))
        Assert.assertEquals(HomeLayoutState(), HomeLayoutCodec.decodeState("{not valid json"))
    }

    @Test
    fun `snapshotServerIfNeeded preserves current server customisation once on first switch away from Server`() {
        val serverRows =
            listOf<Map<String, Any?>>(
                mapOf("__typename" to "SavedFilter", "savedFilterId" to 7),
                HomeLayoutPresets.recentlyAddedRow(),
            )
        val initial = HomeLayoutState()

        // Switching to SERVER does not snapshot
        val stayedOnServer =
            HomeLayoutCodec.snapshotServerIfNeeded(
                state = initial,
                targetLayoutId = HomeLayoutIds.SERVER,
                currentServerRows = serverRows,
                defaultSnapshotName = "Saved Customisation",
                nowMs = 100L,
                idGenerator = { "snap-1" },
            )
        Assert.assertFalse(stayedOnServer.serverSnapshotTaken)
        Assert.assertTrue(stayedOnServer.layouts.isEmpty())

        // First switch to STASH_UI automatically saves server customisation
        val afterFirstSwitch =
            HomeLayoutCodec.snapshotServerIfNeeded(
                state = initial,
                targetLayoutId = HomeLayoutIds.STASH_UI,
                currentServerRows = serverRows,
                defaultSnapshotName = "Saved Customisation",
                nowMs = 200L,
                idGenerator = { "snap-1" },
            )
        Assert.assertTrue(afterFirstSwitch.serverSnapshotTaken)
        Assert.assertEquals(1, afterFirstSwitch.layouts.size)
        Assert.assertEquals("snap-1", afterFirstSwitch.layouts[0].id)
        Assert.assertEquals("Saved Customisation", afterFirstSwitch.layouts[0].name)
        Assert.assertEquals(serverRows, afterFirstSwitch.layouts[0].rows)

        // Subsequent switches do not create duplicate snapshots
        val afterSecondSwitch =
            HomeLayoutCodec.snapshotServerIfNeeded(
                state = afterFirstSwitch,
                targetLayoutId = HomeLayoutIds.STASH_UI,
                currentServerRows = serverRows,
                defaultSnapshotName = "Saved Customisation",
                nowMs = 300L,
                idGenerator = { "snap-2" },
            )
        Assert.assertEquals(1, afterSecondSwitch.layouts.size)
    }

    @Test
    fun `resolveActiveLayoutId migrates legacy stashUiDefaultHome when unset and falls back if deleted`() {
        Assert.assertEquals(
            HomeLayoutIds.SERVER,
            HomeLayoutCodec.resolveActiveLayoutId(HomeLayoutState(), legacyStashUiDefaultHome = false),
        )
        Assert.assertEquals(
            HomeLayoutIds.STASH_UI,
            HomeLayoutCodec.resolveActiveLayoutId(HomeLayoutState(), legacyStashUiDefaultHome = true),
        )
        // Explicit choice overrides legacy flag
        Assert.assertEquals(
            HomeLayoutIds.SERVER,
            HomeLayoutCodec.resolveActiveLayoutId(
                HomeLayoutState(activeLayoutId = HomeLayoutIds.SERVER),
                legacyStashUiDefaultHome = true,
            ),
        )
        // Missing/deleted layout id falls back to SERVER
        Assert.assertEquals(
            HomeLayoutIds.SERVER,
            HomeLayoutCodec.resolveActiveLayoutId(
                HomeLayoutState(activeLayoutId = "deleted-id"),
                legacyStashUiDefaultHome = true,
            ),
        )
    }

    @Test
    fun `resolveLayoutRows resolves SERVER, STASH_UI, and saved custom layouts`() {
        val defaultRows = listOf<Map<String, Any?>>(HomeLayoutPresets.recentlyAddedRow())
        val serverRows = listOf<Map<String, Any?>>(mapOf("__typename" to "SavedFilter", "savedFilterId" to 12))
        val customRows = listOf<Map<String, Any?>>(HomeLayoutPresets.favoritesRow(), HomeLayoutPresets.randomRow())
        val saved = listOf(SavedHomeLayout("custom-1", "Weekend", customRows, 1L))

        Assert.assertEquals(
            serverRows,
            HomeLayoutCodec.resolveLayoutRows(HomeLayoutIds.SERVER, saved, serverRows, defaultRows),
        )
        Assert.assertEquals(
            defaultRows,
            HomeLayoutCodec.resolveLayoutRows(HomeLayoutIds.SERVER, saved, null, defaultRows),
        )
        Assert.assertEquals(
            HomeLayoutPresets.stashUiFrontPageContent(),
            HomeLayoutCodec.resolveLayoutRows(HomeLayoutIds.STASH_UI, saved, serverRows, defaultRows),
        )
        Assert.assertEquals(
            customRows,
            HomeLayoutCodec.resolveLayoutRows("custom-1", saved, serverRows, defaultRows),
        )
    }

    @Test
    fun `deduplicateName appends numeric suffix when name collides case-insensitively`() {
        val existing = listOf("Saved Customisation", "saved customisation (2)")
        Assert.assertEquals(
            "Saved Customisation (3)",
            HomeLayoutCodec.deduplicateName("Saved Customisation", existing),
        )
        Assert.assertEquals(
            "Nightly",
            HomeLayoutCodec.deduplicateName(" Nightly ", existing),
        )
    }

    @Test
    fun `encodeState and decodeState round-trip stateUpdatedAt and deletedLayoutIds`() {
        val state =
            HomeLayoutState(
                activeLayoutId = "layout-2",
                serverSnapshotTaken = true,
                layouts =
                    listOf(
                        SavedHomeLayout(
                            id = "layout-2",
                            name = "Stash ui+",
                            rows = listOf(HomeLayoutPresets.forYouRow()),
                            updatedAt = 9001L,
                        ),
                    ),
                stateUpdatedAt = 9500L,
                deletedLayoutIds = mapOf("old-layout" to 8000L),
            )

        val decoded = HomeLayoutCodec.decodeState(HomeLayoutCodec.encodeState(state))
        Assert.assertEquals(state, decoded)
    }

    @Test
    fun `fromServerValue parses JSON strings and Maps with Double timestamps while skipping reserved IDs`() {
        val original =
            HomeLayoutState(
                activeLayoutId = "l1",
                serverSnapshotTaken = true,
                layouts =
                    listOf(
                        SavedHomeLayout("l1", "Main", listOf(HomeLayoutPresets.favoritesRow()), 5000L),
                    ),
                stateUpdatedAt = 6000L,
                deletedLayoutIds = mapOf("dead" to 4000L),
            )
        Assert.assertEquals(original, HomeLayoutCodec.fromServerValue(HomeLayoutCodec.encodeState(original)))

        val mapInput =
            mapOf<String, Any?>(
                "activeLayoutId" to "l1",
                "serverSnapshotTaken" to true,
                "stateUpdatedAt" to 6000.0,
                "deletedLayoutIds" to mapOf("dead" to 4000.0, HomeLayoutIds.SERVER to 9999.0),
                "layouts" to
                    listOf(
                        mapOf(
                            "id" to HomeLayoutIds.STASH_UI,
                            "name" to "Bogus Reserved",
                            "rows" to emptyList<Any>(),
                            "updatedAt" to 9999.0,
                        ),
                        mapOf(
                            "id" to "l1",
                            "name" to "Main",
                            "rows" to listOf(HomeLayoutPresets.favoritesRow()),
                            "updatedAt" to 5000.0,
                        ),
                    ),
            )
        Assert.assertEquals(original, HomeLayoutCodec.fromServerValue(mapInput))
    }

    @Test
    fun `mergeStates merges newer edits, honors deletion tombstones, and sets shouldPushToServer`() {
        val rowA = listOf<Map<String, Any?>>(HomeLayoutPresets.recentlyAddedRow())
        val rowB = listOf<Map<String, Any?>>(HomeLayoutPresets.forYouRow())
        val remote =
            HomeLayoutState(
                activeLayoutId = "a",
                serverSnapshotTaken = true,
                layouts =
                    listOf(
                        SavedHomeLayout("a", "Layout A", rowA, updatedAt = 100L),
                        SavedHomeLayout("b", "Layout B", rowB, updatedAt = 100L),
                        SavedHomeLayout("deleted-on-local", "Gone", rowA, updatedAt = 100L),
                    ),
                stateUpdatedAt = 100L,
            )

        // Identical merge sets shouldPushToServer = false
        val same = HomeLayoutCodec.mergeStates(remote, remote)
        Assert.assertEquals(remote, same.merged)
        Assert.assertFalse(same.shouldPushToServer)

        // Local updates "b", deletes "deleted-on-local", adds "c", switches active to "deleted-on-local" (stale) vs "c"
        val local =
            HomeLayoutState(
                activeLayoutId = "c",
                serverSnapshotTaken = false,
                layouts =
                    listOf(
                        SavedHomeLayout("a", "Old A", rowB, updatedAt = 50L),
                        SavedHomeLayout("b", "Layout B Edited", rowB, updatedAt = 200L),
                        SavedHomeLayout("c", "Layout C", rowA, updatedAt = 250L),
                    ),
                stateUpdatedAt = 250L,
                deletedLayoutIds = mapOf("deleted-on-local" to 150L),
            )

        val result = HomeLayoutCodec.mergeStates(local, remote)
        Assert.assertTrue(result.shouldPushToServer)
        Assert.assertTrue(result.merged.serverSnapshotTaken)
        Assert.assertEquals("c", result.merged.activeLayoutId)
        Assert.assertEquals(250L, result.merged.stateUpdatedAt)
        Assert.assertEquals(mapOf("deleted-on-local" to 150L), result.merged.deletedLayoutIds)
        Assert.assertEquals(listOf("a", "b", "c"), result.merged.layouts.map { it.id })
        Assert.assertEquals("Layout A", result.merged.layouts.first { it.id == "a" }.name)
        Assert.assertEquals("Layout B Edited", result.merged.layouts.first { it.id == "b" }.name)

        // If winning activeLayoutId was deleted, fall back cleanly to valid secondary or SERVER
        val remoteDeletedActive =
            HomeLayoutState(
                activeLayoutId = "deleted-on-local",
                layouts = listOf(SavedHomeLayout("deleted-on-local", "Gone", rowA, updatedAt = 100L)),
                stateUpdatedAt = 300L,
            )
        val deletedFallback = HomeLayoutCodec.mergeStates(local, remoteDeletedActive)
        Assert.assertNull(deletedFallback.merged.layouts.firstOrNull { it.id == "deleted-on-local" })
        Assert.assertEquals("c", deletedFallback.merged.activeLayoutId)

        val bothInvalid =
            HomeLayoutCodec.mergeStates(
                HomeLayoutState(
                    activeLayoutId = "deleted-on-local",
                    stateUpdatedAt = 150L,
                    deletedLayoutIds = mapOf("deleted-on-local" to 150L),
                ),
                HomeLayoutState(
                    activeLayoutId = "deleted-on-local",
                    layouts = listOf(SavedHomeLayout("deleted-on-local", "Gone", rowA, updatedAt = 100L)),
                    stateUpdatedAt = 100L,
                ),
            )
        Assert.assertEquals(HomeLayoutIds.SERVER, bothInvalid.merged.activeLayoutId)
    }
}

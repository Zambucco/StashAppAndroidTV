package com.github.damontecres.stashapp

import com.apollographql.apollo.api.Optional
import com.github.damontecres.stashapp.api.fragment.SavedFilter
import com.github.damontecres.stashapp.api.type.CriterionModifier
import com.github.damontecres.stashapp.api.type.FilterMode
import com.github.damontecres.stashapp.api.type.SortDirectionEnum
import com.github.damontecres.stashapp.data.DataType
import com.github.damontecres.stashapp.data.SortOption
import com.github.damontecres.stashapp.data.StashFindFilter
import com.github.damontecres.stashapp.proto.InterfacePreferences
import com.github.damontecres.stashapp.suppliers.FilterArgs
import com.github.damontecres.stashapp.ui.components.prefs.showContinueWatchingRowOrDefault
import com.github.damontecres.stashapp.ui.pages.CONTINUE_WATCHING_ROW_KEY
import com.github.damontecres.stashapp.ui.pages.homeRowItemKeys
import com.github.damontecres.stashapp.ui.pages.homeRowKeys
import com.github.damontecres.stashapp.ui.pages.remapFocusedIndex
import com.github.damontecres.stashapp.ui.slimScenePreview
import com.github.damontecres.stashapp.util.ContinueWatching
import com.github.damontecres.stashapp.util.FrontPageParser.FrontPageRow
import com.github.damontecres.stashapp.util.buildRenameSaveFilterInput
import com.github.damontecres.stashapp.util.focusIdAfterDelete
import org.junit.Assert
import org.junit.Test

class ContinueWatchingFilterTest {
    private val name = "Continue Watching"

    private fun serverRow(rowName: String) =
        FrontPageRow.Success(
            name = rowName,
            filter = FilterArgs(DataType.SCENE, rowName, StashFindFilter(DataType.SCENE.defaultSort)),
            data = listOf(slimScenePreview),
        )

    private fun scene(
        id: String,
        resumeTime: Double? = 12.5,
    ) = slimScenePreview.copy(id = id, resume_time = resumeTime)

    @Test
    fun `filter sorts by last played descending and requires resume time greater than 0`() {
        val filter = ContinueWatching.filterArgs(name)
        Assert.assertEquals(DataType.SCENE, filter.dataType)
        Assert.assertEquals(name, filter.name)
        Assert.assertEquals(SortOption.LastPlayedAt, filter.sortAndDirection.sort)
        Assert.assertEquals(SortDirectionEnum.DESC, filter.sortAndDirection.direction)

        val resume = ContinueWatching.sceneFilter().resume_time.getOrNull()!!
        Assert.assertEquals(0, resume.value)
        Assert.assertEquals(CriterionModifier.GREATER_THAN, resume.modifier)
        Assert.assertEquals(ContinueWatching.sceneFilter(), filter.objectFilter)

        val findFilter = ContinueWatching.findFilterType(40)
        Assert.assertEquals("last_played_at", findFilter.sort.getOrNull())
        Assert.assertEquals(SortDirectionEnum.DESC, findFilter.direction.getOrNull())
        Assert.assertEquals(40, findFilter.per_page.getOrNull())
        Assert.assertEquals(1, findFilter.page.getOrNull())
    }

    @Test
    fun `row is kept as an empty section when nothing is in progress`() {
        val empty = ContinueWatching.buildRow(name, emptyList())
        Assert.assertTrue(empty.data.isEmpty())
        Assert.assertTrue(ContinueWatching.isContinueWatchingRow(empty))
        val row = ContinueWatching.buildRow(name, listOf(scene("1")))
        Assert.assertTrue(ContinueWatching.isContinueWatchingRow(row))
        Assert.assertFalse(ContinueWatching.isContinueWatchingRow(serverRow("Recently added")))
    }

    @Test
    fun `clearing replaces the row in place with the empty section`() {
        val server = listOf(serverRow("A"))
        val full = ContinueWatching.applyRow(server, ContinueWatching.buildRow(name, listOf(scene("1"), scene("2"))))
        val cleared = ContinueWatching.applyRow(full, ContinueWatching.buildRow(name, emptyList()))
        Assert.assertEquals(listOf(name, "A"), cleared.map { it.name })
        Assert.assertTrue(cleared[0].data.isEmpty())
        Assert.assertEquals(homeRowKeys(full), homeRowKeys(cleared))
    }

    @Test
    fun `focus index covers the Clear all card and the empty state`() {
        val data = listOf(scene("1"), scene("2"))
        // View all = 2, Clear all = 3
        Assert.assertEquals(3, remapFocusedIndex(data, 3, null, trailingCards = 2))
        Assert.assertEquals(2, remapFocusedIndex(data, 3, null))
        // Empty row: only the empty-state card at 0
        Assert.assertEquals(0, remapFocusedIndex(emptyList<Any>(), 3, null, trailingCards = 2))
    }

    @Test
    fun `row is inserted first, replaced in place and removed`() {
        val server = listOf(serverRow("A"), serverRow("B"))
        val cw1 = ContinueWatching.buildRow(name, listOf(scene("1")))
        val inserted = ContinueWatching.applyRow(server, cw1)
        Assert.assertEquals(listOf(name, "A", "B"), inserted.map { it.name })

        val cw2 = ContinueWatching.buildRow(name, listOf(scene("2"), scene("1")))
        val replaced = ContinueWatching.applyRow(inserted, cw2)
        Assert.assertEquals(3, replaced.size)
        Assert.assertSame(cw2, replaced[0])
        Assert.assertEquals(server, replaced.drop(1))

        Assert.assertEquals(server, ContinueWatching.applyRow(replaced, null))
        Assert.assertEquals(server, ContinueWatching.applyRow(server, null))
    }

    @Test
    fun `resume position is in milliseconds`() {
        Assert.assertEquals(12_500L, ContinueWatching.resumePositionMs(scene("cw-test-1", 12.5)))
        Assert.assertEquals(0L, ContinueWatching.resumePositionMs(scene("cw-test-2", null)))
    }

    @Test
    fun `preference defaults to true when unset`() {
        Assert.assertTrue(InterfacePreferences.getDefaultInstance().showContinueWatchingRowOrDefault)
        Assert.assertFalse(
            InterfacePreferences
                .newBuilder()
                .setShowContinueWatchingRow(false)
                .build()
                .showContinueWatchingRowOrDefault,
        )
    }

    @Test
    fun `home row keys are stable and unique when the Continue Watching row is inserted`() {
        val server = listOf(serverRow("A"), serverRow("A"), serverRow("B"))
        val before = homeRowKeys(server)
        Assert.assertEquals(3, before.toSet().size)
        val after = homeRowKeys(ContinueWatching.applyRow(server, ContinueWatching.buildRow(name, listOf(scene("1")))))
        Assert.assertEquals(listOf(CONTINUE_WATCHING_ROW_KEY) + before, after)
    }

    @Test
    fun `focused card follows its scene when the row is reordered`() {
        val old = listOf(scene("1"), scene("2"), scene("3"), scene("4"))
        val new = listOf(scene("4"), scene("1"), scene("2"), scene("3"))
        Assert.assertEquals(0, remapFocusedIndex(new, 3, "4"))
        // Removed item: keep the slot, clamped to the row ("View all" is data.size)
        Assert.assertEquals(2, remapFocusedIndex(old.take(2), 3, "9"))
        Assert.assertEquals(1, remapFocusedIndex(old, 1, null))
        Assert.assertEquals(listOf("id:1", "id:2", "idx:2", "id:1#1"), homeRowItemKeys(listOf(scene("1"), scene("2"), null, scene("1"))))
    }

    @Test
    fun `rename copies every saved filter field unmodified`() {
        val objectFilter = mapOf("rating100" to mapOf("value" to 60, "modifier" to "GREATER_THAN"))
        val uiOptions = mapOf("display_mode" to 0)
        val saved =
            SavedFilter(
                id = "7",
                mode = FilterMode.SCENES,
                name = "Old",
                find_filter = SavedFilter.Find_filter("q", 2, 40, "date", SortDirectionEnum.ASC, "FindFilterType"),
                object_filter = objectFilter,
                ui_options = uiOptions,
                __typename = "SavedFilter",
            )
        val input = buildRenameSaveFilterInput(saved, "New")
        Assert.assertEquals(Optional.present("7"), input.id)
        Assert.assertEquals(FilterMode.SCENES, input.mode)
        Assert.assertEquals("New", input.name)
        val ff = input.find_filter.getOrNull()!!
        Assert.assertEquals("q", ff.q.getOrNull())
        Assert.assertEquals(2, ff.page.getOrNull())
        Assert.assertEquals(40, ff.per_page.getOrNull())
        Assert.assertEquals("date", ff.sort.getOrNull())
        Assert.assertEquals(SortDirectionEnum.ASC, ff.direction.getOrNull())
        Assert.assertSame(objectFilter, input.object_filter.getOrNull())
        Assert.assertSame(uiOptions, input.ui_options.getOrNull())
    }

    @Test
    fun `focus after delete moves to next, then previous, then header`() {
        val ids = listOf("a", "b", "c")
        Assert.assertEquals("b", focusIdAfterDelete(ids, "a"))
        Assert.assertEquals("c", focusIdAfterDelete(ids, "b"))
        Assert.assertEquals("b", focusIdAfterDelete(ids, "c"))
        Assert.assertNull(focusIdAfterDelete(listOf("a"), "a"))
        Assert.assertNull(focusIdAfterDelete(ids, "zzz"))
    }

    @Test
    fun `buildSaveFilterInput creates matching server SavedFilter shape`() {
        val input = ContinueWatching.buildSaveFilterInput(name)
        Assert.assertEquals(FilterMode.SCENES, input.mode)
        Assert.assertEquals(name, input.name)
        val ff = input.find_filter.getOrNull()!!
        Assert.assertEquals("last_played_at", ff.sort.getOrNull())
        Assert.assertEquals(SortDirectionEnum.DESC, ff.direction.getOrNull())

        val obj = input.object_filter.getOrNull()!!
        val saved =
            SavedFilter(
                id = "99",
                mode = input.mode,
                name = input.name,
                find_filter = SavedFilter.Find_filter(null, null, null, ff.sort.getOrNull(), ff.direction.getOrNull(), "FindFilterType"),
                object_filter = obj,
                ui_options = null,
                __typename = "SavedFilter",
            )
        Assert.assertTrue(ContinueWatching.isContinueWatchingSavedFilter(saved))
    }

    @Test
    fun `isContinueWatchingSavedFilter rejects non-matching filters and accepts flat or nested value`() {
        val flat =
            SavedFilter(
                id = "1",
                mode = FilterMode.SCENES,
                name = "Resume watching",
                find_filter = SavedFilter.Find_filter(null, null, null, "last_played_at", SortDirectionEnum.DESC, "FindFilterType"),
                object_filter = mapOf("resume_time" to mapOf("value" to 0, "modifier" to "GREATER_THAN")),
                ui_options = null,
                __typename = "SavedFilter",
            )
        Assert.assertTrue(ContinueWatching.isContinueWatchingSavedFilter(flat))

        val wrongSort =
            flat.copy(
                find_filter = SavedFilter.Find_filter(null, null, null, "date", SortDirectionEnum.DESC, "FindFilterType"),
            )
        Assert.assertFalse(ContinueWatching.isContinueWatchingSavedFilter(wrongSort))

        val wrongMode = flat.copy(mode = FilterMode.IMAGES)
        Assert.assertFalse(ContinueWatching.isContinueWatchingSavedFilter(wrongMode))
    }

    @Test
    fun `applyRow replaces server Continue Watching row at non-zero index and keeps its title`() {
        val serverCw =
            FrontPageRow.Success(
                name = "My Resume Row",
                filter = ContinueWatching.filterArgs("My Resume Row"),
                data = listOf(scene("1")),
            )
        val rows = listOf(serverRow("A"), serverCw, serverRow("B"))
        Assert.assertTrue(ContinueWatching.isContinueWatchingRow(serverCw))

        val refreshed = ContinueWatching.buildRow(name, listOf(scene("2"), scene("1")))
        val updated = ContinueWatching.applyRow(rows, refreshed)
        Assert.assertEquals(listOf("A", "My Resume Row", "B"), updated.map { it.name })
        Assert.assertEquals(listOf("2", "1"), updated[1].data.map { (it as com.github.damontecres.stashapp.api.fragment.SlimSceneData).id })

        val removed = ContinueWatching.applyRow(rows, null)
        Assert.assertEquals(listOf("A", "B"), removed.map { it.name })
    }
}

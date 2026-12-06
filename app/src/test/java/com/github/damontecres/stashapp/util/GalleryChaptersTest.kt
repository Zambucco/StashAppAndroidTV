package com.github.damontecres.stashapp.util

import androidx.compose.ui.input.key.Key
import com.apollographql.apollo.api.Optional
import com.github.damontecres.stashapp.api.type.CriterionModifier
import com.github.damontecres.stashapp.api.type.ImageFilterType
import com.github.damontecres.stashapp.api.type.IntCriterionInput
import com.github.damontecres.stashapp.api.type.MultiCriterionInput
import com.github.damontecres.stashapp.api.type.SortDirectionEnum
import com.github.damontecres.stashapp.data.DataType
import com.github.damontecres.stashapp.data.SortAndDirection
import com.github.damontecres.stashapp.data.SortOption
import com.github.damontecres.stashapp.data.StashFindFilter
import com.github.damontecres.stashapp.suppliers.FilterArgs
import com.github.damontecres.stashapp.ui.pages.chapterKeyDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GalleryChaptersTest {
    private fun chapter(
        title: String,
        imageIndex: Int,
    ) = GalleryChapter(imageIndex.toString(), title, imageIndex)

    private val chapters =
        listOf(
            chapter("Ch1", 5),
            chapter("Ch2", 10),
            chapter("Ch3", 15),
        )

    @Test
    fun chapterToPagerIndex_isOneBasedToZeroBased() {
        assertEquals(0, chapterToPagerIndex(1, 10))
        assertEquals(4, chapterToPagerIndex(5, 10))
        assertEquals(9, chapterToPagerIndex(10, 10))
    }

    @Test
    fun chapterToPagerIndex_clampsToPager() {
        assertEquals(9, chapterToPagerIndex(15, 10))
        assertEquals(0, chapterToPagerIndex(0, 10))
        assertEquals(0, chapterToPagerIndex(-1, 10))
        assertEquals(0, chapterToPagerIndex(5, 0))
        assertEquals(0, chapterToPagerIndex(5, -3))
    }

    @Test
    fun currentChapterIndex_boundaries() {
        assertEquals(-1, currentChapterIndex(0, emptyList()))
        assertEquals(-1, currentChapterIndex(3, chapters))
        // image_index 5 is pager position 4
        assertEquals(0, currentChapterIndex(4, chapters))
        assertEquals(0, currentChapterIndex(8, chapters))
        assertEquals(1, currentChapterIndex(9, chapters))
        assertEquals(2, currentChapterIndex(100, chapters))
    }

    @Test
    fun nextChapterIndex_boundaries() {
        assertEquals(0, nextChapterIndex(0, chapters))
        assertEquals(0, nextChapterIndex(3, chapters))
        assertEquals(1, nextChapterIndex(4, chapters))
        assertEquals(2, nextChapterIndex(9, chapters))
        assertNull(nextChapterIndex(14, chapters))
        assertNull(nextChapterIndex(0, emptyList()))
    }

    @Test
    fun prevChapterIndex_boundaries() {
        assertNull(prevChapterIndex(4, chapters))
        assertEquals(0, prevChapterIndex(5, chapters))
        // On the first image of chapter 2, previous goes to chapter 1
        assertEquals(0, prevChapterIndex(9, chapters))
        assertEquals(1, prevChapterIndex(14, chapters))
        assertEquals(2, prevChapterIndex(100, chapters))
        assertNull(prevChapterIndex(0, emptyList()))
    }

    @Test
    fun chapterKeys_mapToDirection() {
        assertEquals(true, chapterKeyDirection(Key.ChannelDown))
        assertEquals(true, chapterKeyDirection(Key.PageDown))
        assertEquals(true, chapterKeyDirection(Key.MediaNext))
        assertEquals(false, chapterKeyDirection(Key.ChannelUp))
        assertEquals(false, chapterKeyDirection(Key.PageUp))
        assertEquals(false, chapterKeyDirection(Key.MediaPrevious))
        // D-pad stepping is untouched
        assertNull(chapterKeyDirection(Key.DirectionLeft))
        assertNull(chapterKeyDirection(Key.DirectionRight))
        assertNull(chapterKeyDirection(Key.Menu))
    }

    @Test
    fun formatting() {
        assertEquals("Intro (2/5)", formatChapterOsd(chapter("Intro", 5), 1, 5))
        assertEquals("#12 (1/3)", formatChapterOsd(chapter(" ", 12), 0, 3))
        assertEquals("#5 Intro", formatChapterLabel(chapter("Intro", 5)))
        assertEquals("#10", formatChapterLabel(chapter("", 10)))
    }

    @Test
    fun sortedChapters_sortsByImageIndexThenTitle() {
        val sorted =
            listOf(chapter("B", 10), chapter("A", 5), chapter("A", 10), chapter("Z", 1))
                .sortedChapters()
        assertEquals(listOf(1, 5, 10, 10), sorted.map { it.imageIndex })
        assertEquals(listOf("Z", "A", "A", "B"), sorted.map { it.title })
    }

    private fun galleryFilter(
        modifier: CriterionModifier = CriterionModifier.INCLUDES_ALL,
        ids: List<String> = listOf("7"),
    ) = ImageFilterType(
        galleries =
            Optional.present(
                MultiCriterionInput(value = Optional.present(ids), modifier = modifier),
            ),
    )

    @Test
    fun isGalleryDefaultOrder_defaultSortIsAligned() {
        assertTrue(isGalleryDefaultOrder(galleryChapterSlideshowFilter("7")))
        assertTrue(isGalleryDefaultOrder(FilterArgs(DataType.IMAGE, objectFilter = galleryFilter())))
        assertTrue(
            isGalleryDefaultOrder(
                FilterArgs(
                    DataType.IMAGE,
                    findFilter = StashFindFilter(SortAndDirection.PATH_ASC),
                    objectFilter = galleryFilter(CriterionModifier.INCLUDES),
                ),
            ),
        )
    }

    @Test
    fun isGalleryDefaultOrder_otherSortsOrFiltersAreNotAligned() {
        val gallery = galleryFilter()
        assertFalse(
            isGalleryDefaultOrder(
                FilterArgs(
                    DataType.IMAGE,
                    findFilter = StashFindFilter(SortAndDirection(SortOption.Path, SortDirectionEnum.DESC)),
                    objectFilter = gallery,
                ),
            ),
        )
        assertFalse(
            isGalleryDefaultOrder(
                FilterArgs(
                    DataType.IMAGE,
                    findFilter = StashFindFilter(SortAndDirection.random()),
                    objectFilter = gallery,
                ),
            ),
        )
        assertFalse(
            isGalleryDefaultOrder(
                FilterArgs(
                    DataType.IMAGE,
                    findFilter = StashFindFilter(q = "abc"),
                    objectFilter = gallery,
                ),
            ),
        )
        // Extra criterion could remove images
        assertFalse(
            isGalleryDefaultOrder(
                FilterArgs(
                    DataType.IMAGE,
                    objectFilter =
                        gallery.copy(
                            rating100 =
                                Optional.present(
                                    IntCriterionInput(value = 60, modifier = CriterionModifier.GREATER_THAN),
                                ),
                        ),
                ),
            ),
        )
        assertFalse(isGalleryDefaultOrder(FilterArgs(DataType.IMAGE, objectFilter = galleryFilter(CriterionModifier.EXCLUDES))))
        assertFalse(isGalleryDefaultOrder(FilterArgs(DataType.IMAGE, objectFilter = galleryFilter(ids = listOf("1", "2")))))
        assertFalse(isGalleryDefaultOrder(FilterArgs(DataType.IMAGE)))
    }
}

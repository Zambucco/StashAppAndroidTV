package com.github.damontecres.stashapp.ui.components.screensaver

import com.github.damontecres.stashapp.api.type.CriterionModifier
import com.github.damontecres.stashapp.api.type.ImageFilterType
import com.github.damontecres.stashapp.api.type.SortDirectionEnum
import com.github.damontecres.stashapp.data.DataType
import com.github.damontecres.stashapp.data.SortAndDirection
import com.github.damontecres.stashapp.data.SortOption
import com.github.damontecres.stashapp.suppliers.FilterArgs
import com.github.damontecres.stashapp.util.StashJson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreensaverFilterTest {
    @Test
    fun `randomImages builds random image FilterArgs without objectFilter`() {
        val filterArgs = ScreensaverFilterPresets.randomImages()
        assertEquals(DataType.IMAGE, filterArgs.dataType)
        assertEquals(ScreensaverFilterPresets.LABEL_RANDOM_IMAGES, filterArgs.name)
        assertNull(filterArgs.objectFilter)
        assertTrue(filterArgs.sortAndDirection.isRandom)
        assertTrue(ScreensaverFilterPresets.isRandomAllImages(ScreensaverFilter(null, filterArgs)))
    }

    @Test
    fun `forGallery builds gallery image filter with blank title fallback`() {
        val named = ScreensaverFilterPresets.forGallery("42", "Summer Set")
        assertEquals(DataType.IMAGE, named.dataType)
        assertEquals("Set: Summer Set", named.name)
        assertTrue(named.sortAndDirection.isRandom)
        val imageFilter = named.objectFilter as ImageFilterType
        val galleries = imageFilter.galleries.getOrNull()!!
        assertEquals(listOf("42"), galleries.value.getOrNull())
        assertEquals(CriterionModifier.INCLUDES_ALL, galleries.modifier)
        assertFalse(ScreensaverFilterPresets.isRandomAllImages(ScreensaverFilter(null, named)))

        val fallback = ScreensaverFilterPresets.forGallery("42", "   ")
        assertEquals("Set: #42", fallback.name)
    }

    @Test
    fun `forPerformer builds performer image filter`() {
        val filterArgs = ScreensaverFilterPresets.forPerformer("77", "Jane Doe")
        assertEquals(DataType.IMAGE, filterArgs.dataType)
        assertEquals("Performer: Jane Doe", filterArgs.name)
        assertTrue(filterArgs.sortAndDirection.isRandom)
        val imageFilter = filterArgs.objectFilter as ImageFilterType
        val performers = imageFilter.performers.getOrNull()!!
        assertEquals(listOf("77"), performers.value.getOrNull())
        assertEquals(CriterionModifier.INCLUDES_ALL, performers.modifier)
        assertFalse(ScreensaverFilterPresets.isRandomAllImages(ScreensaverFilter(null, filterArgs)))
    }

    @Test
    fun `forStudio builds studio filter with sub-studio depth handling`() {
        val withSubs = ScreensaverFilterPresets.forStudio("15", "MetArt")
        assertEquals("Studio: MetArt", withSubs.name)
        assertTrue(withSubs.sortAndDirection.isRandom)
        val withSubsFilter = (withSubs.objectFilter as ImageFilterType).studios.getOrNull()!!
        assertEquals(listOf("15"), withSubsFilter.value.getOrNull())
        assertEquals(CriterionModifier.INCLUDES, withSubsFilter.modifier)
        assertEquals(-1, withSubsFilter.depth.getOrNull())

        val directOnly = ScreensaverFilterPresets.forStudio("15", "MetArt", includeSubStudios = false)
        val directOnlyFilter = (directOnly.objectFilter as ImageFilterType).studios.getOrNull()!!
        assertEquals(0, directOnlyFilter.depth.getOrNull())
    }

    @Test
    fun `resolveDisplayLabel handles all source states`() {
        assertEquals(
            ScreensaverFilterPresets.LABEL_RANDOM_IMAGES,
            ScreensaverFilterPresets.resolveDisplayLabel(null),
        )
        assertEquals(
            ScreensaverFilterPresets.LABEL_RANDOM_IMAGES,
            ScreensaverFilterPresets.resolveDisplayLabel(ScreensaverFilter.makeDefault()),
        )
        assertEquals(
            "Performer: Jane Doe",
            ScreensaverFilterPresets.resolveDisplayLabel(
                ScreensaverFilter(null, ScreensaverFilterPresets.forPerformer("1", "Jane Doe")),
            ),
        )
        assertEquals(
            "Saved: Favorites",
            ScreensaverFilterPresets.resolveDisplayLabel(
                ScreensaverFilter("saved-1", ScreensaverFilterPresets.randomImages()),
                savedFilterName = "Favorites",
            ),
        )
        assertEquals(
            "Custom filter",
            ScreensaverFilterPresets.resolveDisplayLabel(
                ScreensaverFilter(
                    null,
                    FilterArgs(
                        DataType.IMAGE,
                        objectFilter = ImageFilterType(),
                    ).with(SortAndDirection(SortOption.Rating, SortDirectionEnum.DESC)),
                ),
            ),
        )
    }

    @Test
    fun `ScreensaverFilter serializes and deserializes with StashJson`() {
        val samples =
            listOf(
                ScreensaverFilter.makeDefault(),
                ScreensaverFilter(null, ScreensaverFilterPresets.forGallery("10", "Beach")),
                ScreensaverFilter(null, ScreensaverFilterPresets.forPerformer("20", "Alex")),
                ScreensaverFilter(null, ScreensaverFilterPresets.forStudio("30", "StudioX")),
            )

        samples.forEach { original ->
            val encoded = StashJson.encodeToString(ScreensaverFilter.serializer(), original)
            val decoded = StashJson.decodeFromString(ScreensaverFilter.serializer(), encoded)
            assertEquals(original, decoded)
        }
    }

    @Test
    fun `ScreensaverPreviewUtils steps indices with wrap-around and clamps interval`() {
        assertEquals(0, ScreensaverPreviewUtils.nextIndex(0, 0))
        assertEquals(0, ScreensaverPreviewUtils.prevIndex(0, 0))
        assertEquals(1, ScreensaverPreviewUtils.nextIndex(0, 5))
        assertEquals(0, ScreensaverPreviewUtils.nextIndex(4, 5))
        assertEquals(4, ScreensaverPreviewUtils.prevIndex(0, 5))
        assertEquals(3, ScreensaverPreviewUtils.prevIndex(4, 5))

        assertEquals(ScreensaverPreviewUtils.DEFAULT_INTERVAL_MS, ScreensaverPreviewUtils.resolvePreviewIntervalMs(0L))
        assertEquals(ScreensaverPreviewUtils.MIN_INTERVAL_MS, ScreensaverPreviewUtils.resolvePreviewIntervalMs(1000L))
        assertEquals(12000L, ScreensaverPreviewUtils.resolvePreviewIntervalMs(12000L))
    }
}

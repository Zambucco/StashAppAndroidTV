package com.github.damontecres.stashapp

import com.apollographql.apollo.api.Optional
import com.github.damontecres.stashapp.api.type.CriterionModifier
import com.github.damontecres.stashapp.api.type.SceneFilterType
import com.github.damontecres.stashapp.playback.SubtitleTrackCandidate
import com.github.damontecres.stashapp.playback.chooseDefaultSubtitleIndex
import com.github.damontecres.stashapp.util.SceneQuickFilter
import com.github.damontecres.stashapp.util.applySceneQuickFilter
import com.github.damontecres.stashapp.util.formatCompactCardRating
import com.github.damontecres.stashapp.util.hasFavouriteTag
import com.github.damontecres.stashapp.util.hasSceneCaptions
import com.github.damontecres.stashapp.util.isNeedsUpscalingTagName
import com.github.damontecres.stashapp.util.isSceneInProgress
import com.github.damontecres.stashapp.util.isSceneWatched
import com.github.damontecres.stashapp.util.toReadableString
import org.junit.Assert
import org.junit.Test
import java.util.Locale

class SceneQuickFilterTest {
    @Test
    fun `ALL preserves base filter unchanged`() {
        val base = SceneFilterType(organized = Optional.present(true))
        Assert.assertNull(applySceneQuickFilter(null, SceneQuickFilter.ALL))
        Assert.assertEquals(base, applySceneQuickFilter(base, SceneQuickFilter.ALL))
    }

    @Test
    fun `UNWATCHED and WATCHED build expected play_count filters`() {
        val unwatched = applySceneQuickFilter(null, SceneQuickFilter.UNWATCHED)
        Assert.assertEquals(0, unwatched?.play_count?.getOrNull()?.value)
        Assert.assertEquals(CriterionModifier.EQUALS, unwatched?.play_count?.getOrNull()?.modifier)

        val watched = applySceneQuickFilter(null, SceneQuickFilter.WATCHED)
        Assert.assertEquals(0, watched?.play_count?.getOrNull()?.value)
        Assert.assertEquals(CriterionModifier.GREATER_THAN, watched?.play_count?.getOrNull()?.modifier)
    }

    @Test
    fun `FAVOURITES uses tag id when available and falls back to tags_filter`() {
        val withId = applySceneQuickFilter(null, SceneQuickFilter.FAVOURITES, favouriteTagId = "42")
        Assert.assertEquals(listOf("42"), withId?.tags?.getOrNull()?.value?.getOrNull())
        Assert.assertEquals(CriterionModifier.INCLUDES, withId?.tags?.getOrNull()?.modifier)
        Assert.assertNull(withId?.tags_filter?.getOrNull())

        val withoutId = applySceneQuickFilter(null, SceneQuickFilter.FAVOURITES, favouriteTagId = null)
        Assert.assertEquals("Favourite", withoutId?.tags_filter?.getOrNull()?.name?.getOrNull()?.value)
        Assert.assertEquals(CriterionModifier.EQUALS, withoutId?.tags_filter?.getOrNull()?.name?.getOrNull()?.modifier)
        Assert.assertNull(withoutId?.tags?.getOrNull())
    }

    @Test
    fun `MARKERS sets has_markers true`() {
        val markers = applySceneQuickFilter(null, SceneQuickFilter.MARKERS)
        Assert.assertEquals("true", markers?.has_markers?.getOrNull())
    }

    @Test
    fun `switching quick filters preserves baseFilter without stacking prior quick filters`() {
        val existingAnd = SceneFilterType(rating100 = Optional.present(com.github.damontecres.stashapp.api.type.IntCriterionInput(value = 80, modifier = CriterionModifier.GREATER_THAN)))
        val base =
            SceneFilterType(
                organized = Optional.present(true),
                AND = Optional.present(existingAnd),
            )

        val watched = applySceneQuickFilter(base, SceneQuickFilter.WATCHED)!!
        Assert.assertEquals(true, watched.organized.getOrNull())
        Assert.assertEquals(0, watched.AND.getOrNull()?.play_count?.getOrNull()?.value)
        Assert.assertEquals(existingAnd, watched.AND.getOrNull()?.AND?.getOrNull())

        val markers = applySceneQuickFilter(base, SceneQuickFilter.MARKERS)!!
        Assert.assertEquals("true", markers.AND.getOrNull()?.has_markers?.getOrNull())
        Assert.assertNull(markers.AND.getOrNull()?.play_count?.getOrNull())
        Assert.assertEquals(existingAnd, markers.AND.getOrNull()?.AND?.getOrNull())
    }

    @Test
    fun `scene badge helpers check watched, in-progress, and favourite case-insensitively`() {
        Assert.assertFalse(isSceneWatched(null))
        Assert.assertFalse(isSceneWatched(0))
        Assert.assertTrue(isSceneWatched(1))
        Assert.assertTrue(isSceneWatched(4))

        Assert.assertFalse(isSceneInProgress(null))
        Assert.assertFalse(isSceneInProgress(0.0))
        Assert.assertTrue(isSceneInProgress(12.5))

        Assert.assertFalse(hasFavouriteTag(listOf("Action", "4K")))
        Assert.assertTrue(hasFavouriteTag(listOf("Action", "Favourite")))
        Assert.assertTrue(hasFavouriteTag(listOf("favourite")))
    }

    @Test
    fun `toReadableString formats UNWATCHED and WATCHED SceneFilterType cleanly`() {
        val unwatched = applySceneQuickFilter(null, SceneQuickFilter.UNWATCHED)!!
        val unwatchedStr = unwatched.toReadableString()
        Assert.assertTrue(unwatchedStr.contains("SceneFilterType"))
        Assert.assertTrue(unwatchedStr.contains("play_count=IntCriterionInput"))
        Assert.assertTrue(unwatchedStr.contains("EQUALS"))

        val watched = applySceneQuickFilter(null, SceneQuickFilter.WATCHED)!!
        val watchedStr = watched.toReadableString()
        Assert.assertTrue(watchedStr.contains("SceneFilterType"))
        Assert.assertTrue(watchedStr.contains("play_count=IntCriterionInput"))
        Assert.assertTrue(watchedStr.contains("GREATER_THAN"))
    }

    @Test
    fun `hasSceneCaptions returns true for sidecar captions or Subtitles tags`() {
        Assert.assertFalse(hasSceneCaptions(null))
        Assert.assertFalse(hasSceneCaptions(0))
        Assert.assertFalse(hasSceneCaptions(0, listOf("Action", "4K")))
        Assert.assertTrue(hasSceneCaptions(1))
        Assert.assertTrue(hasSceneCaptions(2))
        Assert.assertTrue(hasSceneCaptions(0, listOf("Subtitles")))
        Assert.assertTrue(hasSceneCaptions(0, listOf("subtitles")))
        Assert.assertTrue(hasSceneCaptions(null, listOf("Subtitle")))
    }

    @Test
    fun `chooseDefaultSubtitleIndex matches 2-letter, 3-letter, regional, label, or falls back`() {
        Assert.assertNull(chooseDefaultSubtitleIndex(emptyList(), Locale.UK))

        val multi =
            listOf(
                SubtitleTrackCandidate("spa", listOf("Spanish")),
                SubtitleTrackCandidate("eng", listOf("English")),
            )
        Assert.assertEquals(1, chooseDefaultSubtitleIndex(multi, Locale.UK))

        val regional =
            listOf(
                SubtitleTrackCandidate("de", listOf("Deutsch")),
                SubtitleTrackCandidate("en-US", listOf("CC")),
            )
        Assert.assertEquals(1, chooseDefaultSubtitleIndex(regional, Locale.US))

        val labelOnly =
            listOf(
                SubtitleTrackCandidate(null, listOf("French")),
                SubtitleTrackCandidate("und", listOf("English SDH")),
            )
        Assert.assertEquals(1, chooseDefaultSubtitleIndex(labelOnly, Locale.US))

        val unknownTracks =
            listOf(
                SubtitleTrackCandidate("und", listOf("Track 1")),
                SubtitleTrackCandidate(null, listOf("Track 2"), selected = true),
            )
        Assert.assertEquals(1, chooseDefaultSubtitleIndex(unknownTracks, Locale.UK))

        val fallbackFirst =
            listOf(
                SubtitleTrackCandidate("jpn", listOf("Japanese")),
                SubtitleTrackCandidate("kor", listOf("Korean")),
            )
        Assert.assertEquals(0, chooseDefaultSubtitleIndex(fallbackFirst, Locale.UK))
    }

    @Test
    fun `formatCompactCardRating formats null, zero, star scale, and decimal scale`() {
        Assert.assertNull(formatCompactCardRating(null, ratingAsStars = true))
        Assert.assertNull(formatCompactCardRating(0, ratingAsStars = false))
        Assert.assertEquals("★ 4.0", formatCompactCardRating(80, ratingAsStars = true))
        Assert.assertEquals("8", formatCompactCardRating(80, ratingAsStars = false))
        Assert.assertEquals("8.5", formatCompactCardRating(85, ratingAsStars = false))
    }

    @Test
    fun `isNeedsUpscalingTagName matches case-insensitively and ignores outer whitespace`() {
        Assert.assertTrue(isNeedsUpscalingTagName("Needs Upscaling"))
        Assert.assertTrue(isNeedsUpscalingTagName("needs upscaling"))
        Assert.assertTrue(isNeedsUpscalingTagName("  NEEDS UPSCALING  "))
        Assert.assertFalse(isNeedsUpscalingTagName("Upscaled"))
        Assert.assertFalse(isNeedsUpscalingTagName(""))
        Assert.assertFalse(isNeedsUpscalingTagName(null))
    }
}

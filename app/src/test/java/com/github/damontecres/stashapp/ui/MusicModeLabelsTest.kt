package com.github.damontecres.stashapp.ui

import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.data.DataType
import com.github.damontecres.stashapp.data.SortOption
import com.github.damontecres.stashapp.data.availableInMusicEventsMode
import com.github.damontecres.stashapp.data.isAvailableInMusicEventsMode
import com.github.damontecres.stashapp.ui.nav.DEFAULT_SIDEBAR_TABS
import com.github.damontecres.stashapp.ui.nav.DrawerPage
import com.github.damontecres.stashapp.ui.nav.SidebarTab
import com.github.damontecres.stashapp.util.HomeRowNaming
import org.junit.Assert
import org.junit.Test

class MusicModeLabelsTest {
    @Test
    fun `music labels map adult data types to library friendly names`() {
        Assert.assertEquals(
            listOf(
                DataType.SCENE to (R.string.stashapp_scene to R.string.stashapp_scenes),
                DataType.GROUP to (R.string.stashapp_group to R.string.stashapp_groups),
                DataType.MARKER to (R.string.stashapp_markers to R.string.stashapp_markers),
                DataType.PERFORMER to (R.string.stashapp_performer to R.string.stashapp_performers),
                DataType.STUDIO to (R.string.stashapp_studio to R.string.stashapp_studios),
                DataType.TAG to (R.string.stashapp_tag to R.string.stashapp_tags),
                DataType.IMAGE to (R.string.stashapp_image to R.string.stashapp_images),
                DataType.GALLERY to (R.string.stashapp_gallery to R.string.stashapp_galleries),
            ),
            DataType.entries.map { it to (it.stringId to it.pluralStringId) },
        )

        Assert.assertEquals(R.string.music_scene, DataType.SCENE.musicStringId)
        Assert.assertEquals(R.string.music_scenes, DataType.SCENE.musicPluralStringId)
        Assert.assertEquals(R.string.music_group, DataType.GROUP.musicStringId)
        Assert.assertEquals(R.string.music_groups, DataType.GROUP.musicPluralStringId)
        Assert.assertEquals(R.string.music_performer, DataType.PERFORMER.musicStringId)
        Assert.assertEquals(R.string.music_performers, DataType.PERFORMER.musicPluralStringId)
        Assert.assertEquals(R.string.music_studio, DataType.STUDIO.musicStringId)
        Assert.assertEquals(R.string.music_studios, DataType.STUDIO.musicPluralStringId)
        Assert.assertEquals(R.string.music_tag, DataType.TAG.musicStringId)
        Assert.assertEquals(R.string.music_tags, DataType.TAG.musicPluralStringId)
        Assert.assertEquals(R.string.music_marker, DataType.MARKER.musicStringId)
        Assert.assertEquals(R.string.music_markers, DataType.MARKER.musicPluralStringId)
    }

    @Test
    fun `images and galleries keep their labels in music mode`() {
        Assert.assertEquals(R.string.stashapp_image, DataType.IMAGE.musicStringId)
        Assert.assertEquals(R.string.stashapp_images, DataType.IMAGE.musicPluralStringId)
        Assert.assertEquals(R.string.stashapp_gallery, DataType.GALLERY.musicStringId)
        Assert.assertEquals(R.string.stashapp_galleries, DataType.GALLERY.musicPluralStringId)
    }

    @Test
    fun `nameRes honors the music events mode flag`() {
        DataType.entries.forEach { dataType ->
            Assert.assertEquals(dataType.stringId, dataType.nameRes(false))
            Assert.assertEquals(dataType.musicStringId, dataType.nameRes(true))
            Assert.assertEquals(dataType.pluralStringId, dataType.pluralNameRes(false))
            Assert.assertEquals(dataType.musicPluralStringId, dataType.pluralNameRes(true))
        }
    }

    @Test
    fun `drawer page display names honor the music events mode flag`() {
        Assert.assertEquals(R.string.stashapp_scenes, DrawerPage.DataTypePage(DataType.SCENE).displayName(false))
        Assert.assertEquals(R.string.music_scenes, DrawerPage.DataTypePage(DataType.SCENE).displayName(true))
        Assert.assertEquals(
            R.string.stashapp_performers,
            DrawerPage.DataTypePage(DataType.PERFORMER).displayName(false),
        )
        Assert.assertEquals(
            R.string.music_performers,
            DrawerPage.DataTypePage(DataType.PERFORMER).displayName(true),
        )
        // Non data type pages are unaffected
        Assert.assertEquals(R.string.home, DrawerPage.HomePage.displayName(true))
        Assert.assertEquals(R.string.discover, DrawerPage.DiscoverPage.displayName(true))
    }

    @Test
    fun `home row objects are resolved to data types`() {
        // The values the server sends in message.values.objects
        Assert.assertEquals(DataType.SCENE, HomeRowNaming.dataTypeForObjects("Scenes"))
        Assert.assertEquals(DataType.GROUP, HomeRowNaming.dataTypeForObjects("Groups"))
        Assert.assertEquals(DataType.PERFORMER, HomeRowNaming.dataTypeForObjects("Performers"))
        Assert.assertEquals(DataType.STUDIO, HomeRowNaming.dataTypeForObjects("Studios"))
        Assert.assertEquals(DataType.TAG, HomeRowNaming.dataTypeForObjects("Tags"))
        Assert.assertEquals(DataType.MARKER, HomeRowNaming.dataTypeForObjects("Markers"))
        Assert.assertEquals(DataType.GALLERY, HomeRowNaming.dataTypeForObjects("Galleries"))
        Assert.assertEquals(DataType.IMAGE, HomeRowNaming.dataTypeForObjects("Images"))
        // Case and whitespace do not matter
        Assert.assertEquals(DataType.SCENE, HomeRowNaming.dataTypeForObjects(" scenes "))
        Assert.assertEquals(DataType.GROUP, HomeRowNaming.dataTypeForObjects("GROUPS"))
        Assert.assertNull(HomeRowNaming.dataTypeForObjects(null))
        Assert.assertNull(HomeRowNaming.dataTypeForObjects("Movies"))
    }

    @Test
    fun `music home row titles use the music plurals`() {
        // Every built-in row that puts the object name in its title has a music mode equivalent
        Assert.assertNotEquals(0, R.string.music_row_recently_added)
        Assert.assertNotEquals(0, R.string.music_row_latest)
        Assert.assertNotEquals(0, R.string.music_row_random)
        // And the plurals they are formatted with
        Assert.assertEquals(R.string.music_scenes, DataType.SCENE.pluralNameRes(true))
        Assert.assertEquals(R.string.music_groups, DataType.GROUP.pluralNameRes(true))
        Assert.assertEquals(R.string.music_performers, DataType.PERFORMER.pluralNameRes(true))
        Assert.assertEquals(R.string.music_studios, DataType.STUDIO.pluralNameRes(true))
        Assert.assertEquals(R.string.music_markers, DataType.MARKER.pluralNameRes(true))
    }

    @Test
    fun `sort options are renamed for a music events library`() {
        Assert.assertEquals(R.string.music_studio, SortOption.Studio.musicNameStringId)
        Assert.assertEquals(R.string.music_sort_artist_count, SortOption.PerformerCount.musicNameStringId)
        Assert.assertEquals(R.string.music_sort_artist_count, SortOption.PerformersCount.musicNameStringId)
        Assert.assertEquals(R.string.music_sort_performance_count, SortOption.ScenesCount.musicNameStringId)
        Assert.assertEquals(R.string.music_sort_track_count, SortOption.SceneMarkersCount.musicNameStringId)
        Assert.assertEquals(R.string.music_sort_genre_count, SortOption.TagCount.musicNameStringId)
        Assert.assertEquals(R.string.music_sort_stage_count, SortOption.ChildCount.musicNameStringId)
        Assert.assertEquals(R.string.music_active_years, SortOption.CareerLength.musicNameStringId)
        // Sorts that are already library neutral keep their name
        Assert.assertNull(SortOption.Name.musicNameStringId)
        Assert.assertNull(SortOption.Date.musicNameStringId)
        Assert.assertNull(SortOption.Rating.musicNameStringId)
    }

    @Test
    fun `adult only sort options are hidden in music events mode`() {
        val hidden =
            listOf(
                SortOption.OCounter,
                SortOption.LastOAt,
                SortOption.Measurements,
                SortOption.PenisLength,
            )
        hidden.forEach { sort ->
            Assert.assertFalse(sort.isAvailableInMusicEventsMode())
        }
        SortOption.PERFORMER_SORT_OPTIONS.forEach { sort ->
            Assert.assertTrue(sort.isAvailableInMusicEventsMode() == (sort !in hidden))
        }
        // Nothing is filtered when the mode is off
        Assert.assertEquals(
            SortOption.PERFORMER_SORT_OPTIONS,
            SortOption.PERFORMER_SORT_OPTIONS.availableInMusicEventsMode(false),
        )
        Assert.assertEquals(
            SortOption.PERFORMER_SORT_OPTIONS - hidden.toSet(),
            SortOption.PERFORMER_SORT_OPTIONS.availableInMusicEventsMode(true),
        )
    }

    @Test
    fun `sort option lists never contain nulls once data types are initialized`() {
        // Regression: a default method on the SortOption interface initialized the interface (and its companion)
        // while a sort option object was still being constructed, so DataType cached a null sort option
        Assert.assertNotNull(DataType.SCENE.defaultSort)
        SortOption.SCENE_SORT_OPTIONS.forEach { Assert.assertNotNull(it) }
        SortOption.GROUP_SORT_OPTIONS.forEach { Assert.assertNotNull(it) }
        SortOption.MARKER_SORT_OPTIONS.forEach { Assert.assertNotNull(it) }
        SortOption.PERFORMER_SORT_OPTIONS.forEach { Assert.assertNotNull(it) }
        SortOption.STUDIO_SORT_OPTIONS.forEach { Assert.assertNotNull(it) }
        SortOption.TAG_SORT_OPTIONS.forEach { Assert.assertNotNull(it) }
        SortOption.IMAGE_SORT_OPTIONS.forEach { Assert.assertNotNull(it) }
        SortOption.GALLERY_SORT_OPTIONS.forEach { Assert.assertNotNull(it) }
        DataType.entries.forEach { dataType ->
            dataType.sortOptions.forEach { Assert.assertNotNull(it) }
        }
    }

    @Test
    fun `band page is the only music only drawer page`() {
        Assert.assertEquals(R.string.music_bands, DrawerPage.BandPage.displayName(false))
        Assert.assertEquals(R.string.music_bands, DrawerPage.BandPage.displayName(true))
        Assert.assertEquals(R.string.fa_tag, DrawerPage.BandPage.iconString)
        Assert.assertEquals(SidebarTab.BANDS, SidebarTab.fromKey("BANDS"))
        Assert.assertFalse(SidebarTab.BANDS in DEFAULT_SIDEBAR_TABS)
    }
}

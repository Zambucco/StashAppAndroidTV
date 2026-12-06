package com.github.damontecres.stashapp.util

import com.apollographql.apollo.api.Optional
import com.github.damontecres.stashapp.api.type.CriterionModifier
import com.github.damontecres.stashapp.api.type.ImageFilterType
import com.github.damontecres.stashapp.api.type.MultiCriterionInput
import com.github.damontecres.stashapp.api.type.SortDirectionEnum
import com.github.damontecres.stashapp.data.DataType
import com.github.damontecres.stashapp.data.SortAndDirection
import com.github.damontecres.stashapp.data.SortOption
import com.github.damontecres.stashapp.data.StashFindFilter
import com.github.damontecres.stashapp.suppliers.FilterArgs

/**
 * A chapter of a gallery.
 *
 * @param imageIndex **1-based** index into the gallery's images in the gallery's default order
 * (path ascending, see `defaultGalleryOrder` in the server's `pkg/sqlite/image.go`)
 */
data class GalleryChapter(
    val id: String,
    val title: String,
    val imageIndex: Int,
)

/**
 * Converts a 1-based chapter [imageIndex] into a 0-based pager position, clamped to the pager.
 * Returns 0 if the pager is empty.
 */
fun chapterToPagerIndex(
    imageIndex: Int,
    pagerSize: Int,
): Int {
    if (pagerSize <= 0) return 0
    return (imageIndex - 1).coerceIn(0, pagerSize - 1)
}

/**
 * List index of the chapter containing the 0-based [position]: the last chapter starting at or
 * before it. Returns -1 if [chapters] is empty or [position] is before the first chapter.
 *
 * [chapters] must be sorted, see [sortedChapters].
 */
fun currentChapterIndex(
    position: Int,
    chapters: List<GalleryChapter>,
): Int = chapters.indexOfLast { it.imageIndex - 1 <= position }

/**
 * List index of the first chapter starting after the 0-based [position], or null if none
 */
fun nextChapterIndex(
    position: Int,
    chapters: List<GalleryChapter>,
): Int? = chapters.indexOfFirst { it.imageIndex - 1 > position }.takeIf { it >= 0 }

/**
 * List index of the last chapter starting before the 0-based [position], or null if none.
 * So "previous" while on a chapter's first image goes to the chapter before it.
 */
fun prevChapterIndex(
    position: Int,
    chapters: List<GalleryChapter>,
): Int? = chapters.indexOfLast { it.imageIndex - 1 < position }.takeIf { it >= 0 }

/**
 * On-screen text for a chapter jump, eg "Title (2/5)"
 */
fun formatChapterOsd(
    chapter: GalleryChapter,
    listIndex: Int,
    total: Int,
): String {
    val title = chapter.title.ifBlank { "#${chapter.imageIndex}" }
    return "$title (${listIndex + 1}/$total)"
}

/**
 * Label for a chapter in lists/cards, eg "#12 Title" or "#12" if the title is blank
 */
fun formatChapterLabel(chapter: GalleryChapter): String {
    val base = "#${chapter.imageIndex}"
    return if (chapter.title.isBlank()) base else "$base ${chapter.title}"
}

fun List<GalleryChapter>.sortedChapters(): List<GalleryChapter> = sortedWith(compareBy({ it.imageIndex }, { it.title }))

/**
 * Slideshow filter for a gallery's images in the gallery's default order, so chapter image indexes
 * map directly onto pager positions regardless of the user's default gallery-images sort
 */
fun galleryChapterSlideshowFilter(galleryId: String): FilterArgs =
    FilterArgs(
        dataType = DataType.IMAGE,
        findFilter = StashFindFilter(SortAndDirection.PATH_ASC),
        objectFilter =
            ImageFilterType(
                galleries =
                    Optional.present(
                        MultiCriterionInput(
                            value = Optional.present(listOf(galleryId)),
                            modifier = CriterionModifier.INCLUDES_ALL,
                        ),
                    ),
            ),
    )

private val SINGLE_GALLERY_MODIFIERS =
    setOf(CriterionModifier.INCLUDES, CriterionModifier.INCLUDES_ALL, CriterionModifier.EQUALS)

/**
 * Whether [filterArgs] lists exactly one gallery's images in the gallery's default order (path
 * ascending, no other criteria and no search query). Only then do chapter image indexes map
 * directly onto slideshow positions; otherwise chapter navigation is disabled.
 */
fun isGalleryDefaultOrder(filterArgs: FilterArgs): Boolean {
    if (filterArgs.dataType != DataType.IMAGE || filterArgs.override != null) return false
    val filter = filterArgs.objectFilter as? ImageFilterType ?: return false
    val galleries = filter.galleries.getOrNull() ?: return false
    if (galleries.value.getOrNull()?.size != 1) return false
    if (galleries.modifier !in SINGLE_GALLERY_MODIFIERS) return false
    if (!galleries.excludes.getOrNull().isNullOrEmpty()) return false
    // Any other criterion could remove images and shift the indexes
    if (filter != ImageFilterType(galleries = filter.galleries)) return false
    if (!filterArgs.findFilter?.q.isNullOrBlank()) return false
    val sort = filterArgs.sortAndDirection
    return sort.sort == SortOption.Path && sort.direction == SortDirectionEnum.ASC
}

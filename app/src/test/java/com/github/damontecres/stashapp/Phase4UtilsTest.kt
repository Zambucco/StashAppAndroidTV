package com.github.damontecres.stashapp

import com.github.damontecres.stashapp.util.DEFAULT_PLUGIN_TASKS
import com.github.damontecres.stashapp.util.GenerateOptions
import com.github.damontecres.stashapp.util.QuickPluginTask
import com.github.damontecres.stashapp.util.ScanOptions
import com.github.damontecres.stashapp.ui.theme.CLASSIC_THEME_NAME
import com.github.damontecres.stashapp.ui.theme.STASH_UI_THEME_NAME
import com.github.damontecres.stashapp.ui.theme.StashMidnightColors
import com.github.damontecres.stashapp.ui.theme.StashUiColors
import com.github.damontecres.stashapp.ui.theme.isDefaultThemeName
import com.github.damontecres.stashapp.ui.theme.isStashUiThemeName
import com.github.damontecres.stashapp.ui.theme.stashUiColorSchemeSet
import com.github.damontecres.stashapp.ui.theme.stashUiMidnightColorSchemeSet
import com.github.damontecres.stashapp.util.buildGenerateMetadataInput
import com.github.damontecres.stashapp.util.buildScanMetadataInput
import com.github.damontecres.stashapp.util.canMakeCardsLarger
import com.github.damontecres.stashapp.util.canMakeCardsSmaller
import com.github.damontecres.stashapp.util.formatMarkerJumpLabel
import com.github.damontecres.stashapp.util.formatPerformerNames
import com.github.damontecres.stashapp.util.mergePluginTasks
import com.github.damontecres.stashapp.util.organizePluginTasks
import com.github.damontecres.stashapp.util.stepCardSize
import org.junit.Assert
import org.junit.Test

class Phase4UtilsTest {
    @Test
    fun `buildScanMetadataInput trims, deduplicates, and omits empty paths`() {
        val scoped =
            buildScanMetadataInput(
                paths = listOf(" /data/videos/(NEW) ", "", "/data/videos/(NEW)", "/data/galleries/(NEW)"),
                options = ScanOptions(covers = true, previews = true, sprites = false, phashes = true, thumbnails = false, rescan = true),
            )
        Assert.assertEquals(
            listOf("/data/videos/(NEW)", "/data/galleries/(NEW)"),
            scoped.paths.getOrNull(),
        )
        Assert.assertEquals(true, scoped.rescan.getOrNull())
        Assert.assertEquals(true, scoped.scanGenerateCovers.getOrNull())
        Assert.assertEquals(true, scoped.scanGeneratePreviews.getOrNull())
        Assert.assertEquals(false, scoped.scanGenerateSprites.getOrNull())
        Assert.assertEquals(true, scoped.scanGeneratePhashes.getOrNull())
        Assert.assertEquals(false, scoped.scanGenerateThumbnails.getOrNull())

        val fullLibrary = buildScanMetadataInput(listOf("  "), ScanOptions())
        Assert.assertNull(fullLibrary.paths.getOrNull())
    }

    @Test
    fun `buildGenerateMetadataInput handles scoped paths and options`() {
        val scoped =
            buildGenerateMetadataInput(
                paths = listOf("/data/videos/(NEW)"),
                options = GenerateOptions(covers = false, previews = true, sprites = false, phashes = true, markers = true, imageThumbnails = false, overwrite = true),
            )
        Assert.assertEquals(listOf("/data/videos/(NEW)"), scoped.paths.getOrNull())
        Assert.assertEquals(false, scoped.covers.getOrNull())
        Assert.assertEquals(true, scoped.previews.getOrNull())
        Assert.assertEquals(false, scoped.sprites.getOrNull())
        Assert.assertEquals(true, scoped.phashes.getOrNull())
        Assert.assertEquals(true, scoped.markers.getOrNull())
        Assert.assertEquals(false, scoped.imageThumbnails.getOrNull())
        Assert.assertEquals(true, scoped.overwrite.getOrNull())

        val fullLibrary = buildGenerateMetadataInput(emptyList(), GenerateOptions())
        Assert.assertNull(fullLibrary.paths.getOrNull())
    }

    @Test
    fun `mergePluginTasks preserves configured priority order, enriches descriptions, and appends extras`() {
        val discovered =
            listOf(
                QuickPluginTask("customPlugin", "Extra Task", "Custom Plugin: Extra Task", "Runs extra work"),
                QuickPluginTask("folderSort", "Run", "folderSort: Run", "Sorts folders"),
                QuickPluginTask("BATCH_PERFORMER_SCRAPE", "Scrape Performers", "Batch: Scrape", "Scrapes performers"),
            )
        val merged = mergePluginTasks(discovered)
        Assert.assertEquals(DEFAULT_PLUGIN_TASKS.size + 1, merged.size)
        Assert.assertEquals("folderSort", merged[0].pluginId)
        Assert.assertEquals("Sorts folders", merged[0].description)
        Assert.assertEquals("Scrapes performers", merged[3].description)
        Assert.assertEquals("customPlugin", merged.last().pluginId)
    }

    @Test
    fun `formatPerformerNames formats empty, within limit, and overflow counts`() {
        Assert.assertEquals("", formatPerformerNames(emptyList()))
        Assert.assertEquals("Alice", formatPerformerNames(listOf(" Alice ", "")))
        Assert.assertEquals("Alice, Bob", formatPerformerNames(listOf("Alice", "Bob"), maxShown = 2))
        Assert.assertEquals("Alice, Bob +2", formatPerformerNames(listOf("Alice", "Bob", "Carol", "Dave"), maxShown = 2))
    }

    @Test
    fun `formatMarkerJumpLabel prefers title, falls back to primary tag, then timestamp only`() {
        Assert.assertEquals("01:23 • Intro", formatMarkerJumpLabel("Intro", "Opening", "01:23"))
        Assert.assertEquals("01:23 • Opening", formatMarkerJumpLabel(" ", "Opening", "01:23"))
        Assert.assertEquals("01:23", formatMarkerJumpLabel("", null, "01:23"))
    }

    @Test
    fun `organizePluginTasks pins defaults plus Gallery Path Tagger and groups remaining plugins alphabetically`() {
        val discovered =
            listOf(
                QuickPluginTask("thenude", "Scrape Missing", "TheNude: Scrape Missing", pluginName = "TheNude"),
                QuickPluginTask("gallery_path_tagger", "Tag Paths", "Gallery Path Tagger: Tag Paths", pluginName = "Gallery Path Tagger"),
                QuickPluginTask("alpha_tool", "Run", "Alpha Tool: Run", pluginName = "Alpha Tool"),
                QuickPluginTask("thenude", "Update Profiles", "TheNude: Update Profiles", pluginName = "TheNude"),
            )
        val organized = organizePluginTasks(mergePluginTasks(discovered))

        Assert.assertEquals(
            listOf("folderSort", "stashTranslator", "coverHealer", "batch_performer_scrape", "gallery_path_tagger"),
            organized.pinnedTasks.map { it.pluginId },
        )
        Assert.assertEquals(2, organized.categories.size)
        Assert.assertEquals("Alpha Tool", organized.categories[0].name)
        Assert.assertEquals(listOf("Run"), organized.categories[0].tasks.map { it.taskName })
        Assert.assertEquals("TheNude", organized.categories[1].name)
        Assert.assertEquals(listOf("Scrape Missing", "Update Profiles"), organized.categories[1].tasks.map { it.taskName })
    }

    @Test
    fun `organizePluginTasks pins Duplicates plugins`() {
        val discovered =
            listOf(
                QuickPluginTask("duplicate_checker", "Find", "Duplicates: Find", pluginName = "Duplicates"),
                QuickPluginTask("other_tool", "Run", "Other Tool: Run", pluginName = "Other Tool"),
            )
        val organized = organizePluginTasks(discovered, defaults = emptyList())
        Assert.assertEquals(listOf("duplicate_checker"), organized.pinnedTasks.map { it.pluginId })
        Assert.assertEquals(listOf("Other Tool"), organized.categories.map { it.name })
    }

    @Test
    fun `stepCardSize steps smoothly between 8 Tiny and 2 Jumbo columns and clamps bounds`() {
        Assert.assertEquals(4, stepCardSize(5, larger = true))
        Assert.assertEquals(2, stepCardSize(2, larger = true))
        Assert.assertEquals(6, stepCardSize(5, larger = false))
        Assert.assertEquals(8, stepCardSize(8, larger = false))
        Assert.assertEquals(3, stepCardSize(1, larger = false))
        Assert.assertEquals(7, stepCardSize(10, larger = true))

        Assert.assertFalse(canMakeCardsLarger(2))
        Assert.assertTrue(canMakeCardsLarger(3))
        Assert.assertFalse(canMakeCardsSmaller(8))
        Assert.assertTrue(canMakeCardsSmaller(7))
    }

    @Test
    fun `stash ui theme resolves defaults and exposes signature palette`() {
        Assert.assertTrue(isDefaultThemeName(null))
        Assert.assertTrue(isDefaultThemeName(""))
        Assert.assertTrue(isDefaultThemeName("default"))
        Assert.assertTrue(isStashUiThemeName(STASH_UI_THEME_NAME))
        Assert.assertTrue(isStashUiThemeName("StashUI"))
        Assert.assertFalse(isStashUiThemeName(CLASSIC_THEME_NAME))
        Assert.assertFalse(isStashUiThemeName("CustomTheme"))

        Assert.assertEquals(StashMidnightColors.Cyan, stashUiMidnightColorSchemeSet.dark.colorScheme.primary)
        Assert.assertEquals(StashMidnightColors.Bg, stashUiMidnightColorSchemeSet.dark.colorScheme.background)
        Assert.assertEquals(StashUiColors.Pink, stashUiColorSchemeSet.dark.colorScheme.primary)
        Assert.assertEquals(StashUiColors.Bg, stashUiColorSchemeSet.dark.colorScheme.background)
        Assert.assertEquals(StashUiColors.Shine, stashUiColorSchemeSet.border)
    }
}

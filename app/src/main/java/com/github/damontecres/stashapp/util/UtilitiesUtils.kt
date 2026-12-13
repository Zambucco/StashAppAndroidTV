package com.github.damontecres.stashapp.util

import com.apollographql.apollo.api.Optional
import com.github.damontecres.stashapp.api.type.GenerateMetadataInput
import com.github.damontecres.stashapp.api.type.ScanMetadataInput

val DEFAULT_STAGING_PATHS =
    listOf(
        "/data/videos/(NEW)",
        "/data/galleries/(NEW)",
    )

data class ScanOptions(
    val covers: Boolean = true,
    val previews: Boolean = false,
    val sprites: Boolean = false,
    val phashes: Boolean = false,
    val thumbnails: Boolean = true,
    val rescan: Boolean = false,
)

data class GenerateOptions(
    val covers: Boolean = true,
    val previews: Boolean = true,
    val sprites: Boolean = true,
    val phashes: Boolean = true,
    val markers: Boolean = true,
    val imageThumbnails: Boolean = true,
    val overwrite: Boolean = false,
)

data class QuickPluginTask(
    val pluginId: String,
    val taskName: String,
    val displayName: String,
    val description: String? = null,
    val pluginName: String = displayName,
)

data class PluginTaskCategory(
    val key: String,
    val name: String,
    val tasks: List<QuickPluginTask>,
)

data class OrganizedPluginTasks(
    val pinnedTasks: List<QuickPluginTask>,
    val categories: List<PluginTaskCategory>,
)

val DEFAULT_PLUGIN_TASKS =
    listOf(
        QuickPluginTask("folderSort", "Run", "Folder Sort"),
        QuickPluginTask("stashTranslator", "Run", "Stash Translator"),
        QuickPluginTask("coverHealer", "Run", "Cover Healer"),
        QuickPluginTask("batch_performer_scrape", "Scrape Performers", "Batch Performer Scrape"),
    )

fun buildScanMetadataInput(
    paths: List<String>,
    options: ScanOptions,
): ScanMetadataInput {
    val cleanPaths =
        paths
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
    return ScanMetadataInput(
        paths = Optional.presentIfNotNull(cleanPaths.ifEmpty { null }),
        rescan = Optional.present(options.rescan),
        scanGenerateCovers = Optional.present(options.covers),
        scanGeneratePreviews = Optional.present(options.previews),
        scanGenerateSprites = Optional.present(options.sprites),
        scanGeneratePhashes = Optional.present(options.phashes),
        scanGenerateThumbnails = Optional.present(options.thumbnails),
    )
}

fun buildGenerateMetadataInput(
    paths: List<String>,
    options: GenerateOptions,
): GenerateMetadataInput {
    val cleanPaths =
        paths
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
    return GenerateMetadataInput(
        paths = Optional.presentIfNotNull(cleanPaths.ifEmpty { null }),
        covers = Optional.present(options.covers),
        previews = Optional.present(options.previews),
        sprites = Optional.present(options.sprites),
        phashes = Optional.present(options.phashes),
        markers = Optional.present(options.markers),
        markerImagePreviews = Optional.present(options.markers),
        markerScreenshots = Optional.present(options.markers),
        imageThumbnails = Optional.present(options.imageThumbnails),
        overwrite = Optional.present(options.overwrite),
    )
}

fun mergePluginTasks(
    discovered: List<QuickPluginTask>,
    defaults: List<QuickPluginTask> = DEFAULT_PLUGIN_TASKS,
): List<QuickPluginTask> {
    val keyOf: (QuickPluginTask) -> Pair<String, String> = {
        it.pluginId.lowercase() to it.taskName.lowercase()
    }
    val discoveredByKey = discovered.associateBy(keyOf)
    val defaultKeys = defaults.map(keyOf).toSet()

    val prioritized =
        defaults.map { def ->
            val match = discoveredByKey[keyOf(def)]
            if (match != null) {
                def.copy(
                    description = match.description?.takeIf { it.isNotBlank() } ?: def.description,
                    pluginName = match.pluginName.ifBlank { def.pluginName },
                )
            } else {
                def
            }
        }
    val extra =
        discovered.filter { keyOf(it) !in defaultKeys }
    return prioritized + extra
}

private fun String.normalizePluginToken(): String =
    lowercase().replace(" ", "").replace("_", "").replace("-", "")

internal fun isGalleryPathTagger(task: QuickPluginTask): Boolean =
    listOf(task.pluginId, task.pluginName, task.displayName).any { raw ->
        val normalized = raw.normalizePluginToken()
        normalized == "gallerypathtagger" || normalized.startsWith("gallerypathtagger:")
    }

internal fun isDuplicatesTask(task: QuickPluginTask): Boolean =
    listOf(task.pluginId, task.pluginName, task.displayName, task.taskName).any { raw ->
        val normalized = raw.normalizePluginToken()
        "duplicate" in normalized
    }

fun organizePluginTasks(
    tasks: List<QuickPluginTask>,
    defaults: List<QuickPluginTask> = DEFAULT_PLUGIN_TASKS,
): OrganizedPluginTasks {
    val defaultKeys =
        defaults.map { it.pluginId.lowercase() to it.taskName.lowercase() }.toSet()
    val (pinnedTasks, categorizedTasks) =
        tasks.partition { task ->
            (task.pluginId.lowercase() to task.taskName.lowercase()) in defaultKeys ||
                isGalleryPathTagger(task) ||
                isDuplicatesTask(task)
        }
    val categories =
        categorizedTasks
            .groupBy { task ->
                task.pluginName.trim().ifBlank { task.pluginId }.lowercase()
            }.map { (key, groupTasks) ->
                val categoryName =
                    groupTasks
                        .firstNotNullOfOrNull { it.pluginName.trim().ifBlank { null } }
                        ?: groupTasks.first().pluginId
                PluginTaskCategory(
                    key = key,
                    name = categoryName,
                    tasks = groupTasks,
                )
            }.sortedBy { it.name.lowercase() }
    return OrganizedPluginTasks(
        pinnedTasks = pinnedTasks,
        categories = categories,
    )
}

fun formatPerformerNames(
    names: List<String>,
    maxShown: Int = 2,
): String {
    val clean = names.map { it.trim() }.filter { it.isNotEmpty() }
    if (clean.isEmpty()) {
        return ""
    }
    if (maxShown <= 0 || clean.size <= maxShown) {
        return clean.joinToString(", ")
    }
    val shown = clean.take(maxShown).joinToString(", ")
    val remaining = clean.size - maxShown
    return "$shown +$remaining"
}

fun formatMarkerJumpLabel(
    title: String?,
    primaryTagName: String?,
    timestamp: String,
): String {
    val label =
        title?.trim().orEmpty().ifBlank {
            primaryTagName?.trim().orEmpty()
        }
    return if (label.isNotBlank()) {
        "$timestamp • $label"
    } else {
        timestamp
    }
}

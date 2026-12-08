package com.github.damontecres.stashapp.ui.components.scene

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.api.fragment.FullSceneData
import com.github.damontecres.stashapp.playback.displayString
import com.github.damontecres.stashapp.ui.components.CreatedTimestamp
import com.github.damontecres.stashapp.ui.components.ScrollableDialog
import com.github.damontecres.stashapp.ui.components.TitleValueText
import com.github.damontecres.stashapp.ui.components.UpdatedTimestamp
import com.github.damontecres.stashapp.util.bitRateString
import com.github.damontecres.stashapp.util.isNotNullOrBlank
import com.github.damontecres.stashapp.util.joinNotNullOrBlank
import com.github.damontecres.stashapp.util.resolutionName
import com.github.damontecres.stashapp.util.titleOrFilename
import com.github.damontecres.stashapp.views.formatBytes
import java.util.Locale

@Composable
fun SceneDescriptionDialog(
    show: Boolean,
    scene: FullSceneData,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (show) {
        ScrollableDialog(
            onDismissRequest = onDismissRequest,
            modifier = modifier,
        ) {
            item {
                Text(
                    text = stringResource(R.string.description),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            scene.titleOrFilename?.let {
                item {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            item {
                HorizontalDivider()
            }
            scene.details?.let {
                item {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SceneTechnicalDetailsDialog(
    show: Boolean,
    scene: FullSceneData,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (show) {
        val context = LocalContext.current
        ScrollableDialog(
            onDismissRequest = onDismissRequest,
            modifier = modifier,
        ) {
            item {
                Text(
                    text = stringResource(R.string.stashapp_details),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            scene.titleOrFilename?.let {
                item {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            item {
                HorizontalDivider()
            }
            item {
                val file = scene.files.firstOrNull()?.videoFile
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    CreatedTimestamp(scene.created_at)
                    UpdatedTimestamp(scene.updated_at)
                    TitleValueText(stringResource(R.string.stashapp_scene_id), scene.id)
                    if (file != null) {
                        TitleValueText(
                            stringResource(R.string.stashapp_video_codec),
                            file.video_codec.ifBlank { stringResource(R.string.stashapp_none) },
                        )
                        TitleValueText(
                            stringResource(R.string.stashapp_audio_codec),
                            file.audio_codec.ifBlank { stringResource(R.string.stashapp_none) },
                        )
                        TitleValueText(
                            stringResource(R.string.format),
                            file.format,
                        )
                        val res = file.resolutionName()?.toString()
                        if (res.isNotNullOrBlank()) {
                            TitleValueText(stringResource(R.string.stashapp_resolution), res)
                        }
                        TitleValueText(
                            stringResource(R.string.stashapp_bitrate),
                            file.bitRateString().toString(),
                        )
                        TitleValueText(
                            stringResource(R.string.stashapp_framerate),
                            String.format(Locale.getDefault(), "%.2f", file.frame_rate),
                        )
                        TitleValueText(
                            stringResource(R.string.stashapp_filesize),
                            file.size
                                .toString()
                                .toLongOrNull()
                                ?.let(::formatBytes)
                                ?: file.size.toString(),
                        )
                    }
                    if (!scene.captions.isNullOrEmpty()) {
                        val str =
                            buildString {
                                append(
                                    scene.captions
                                        .first()
                                        .caption
                                        .displayString(context),
                                )
                                if (scene.captions.size > 1) {
                                    append(", +${scene.captions.size - 1} more")
                                }
                            }
                        TitleValueText(stringResource(R.string.stashapp_captions), str)
                    }
                    TitleValueText(
                        stringResource(R.string.stashapp_organized),
                        scene.organized.toString(),
                    )
                }
            }
            if (scene.files.isNotEmpty()) {
                item {
                    HorizontalDivider()
                    Text(
                        text = stringResource(R.string.stashapp_files) + ":",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
            items(scene.files.map { it.videoFile }) {
                val size =
                    it.size
                        .toString()
                        .toLongOrNull()
                        ?.let(::formatBytes)
                Text(
                    text = listOf(it.path, size).joinNotNullOrBlank(" - "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

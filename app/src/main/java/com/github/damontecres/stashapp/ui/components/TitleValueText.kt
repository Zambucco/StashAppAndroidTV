/*
 * Copyright 2023 Google LLC
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.github.damontecres.stashapp.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.ui.theme.LocalAppDesignTokens
import com.github.damontecres.stashapp.ui.theme.TABULAR_NUMS
import com.github.damontecres.stashapp.ui.util.ifElse
import com.github.damontecres.stashapp.ui.util.playOnClickSound

@Composable
fun TitleValueText(
    title: String,
    value: String,
    modifier: Modifier = Modifier,
    playSoundOnFocus: Boolean = false,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
) {
    MaybeClickColumn(
        onClick = onClick,
        onLongClick = onLongClick,
        playSoundOnFocus = playSoundOnFocus,
        modifier = modifier,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Normal),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style =
                MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Medium,
                    fontFeatureSettings = TABULAR_NUMS,
                ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun MaybeClickColumn(
    playSoundOnFocus: Boolean,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (onClick != null || onLongClick != null) {
        val context = LocalContext.current
        val tokens = LocalAppDesignTokens.current
        val interactionSource = remember { MutableInteractionSource() }
        val isFocused by interactionSource.collectIsFocusedAsState()
        if (playSoundOnFocus) {
            LaunchedEffect(isFocused) {
                if (isFocused) playOnClickSound(context)
            }
        }
        val focusShape = RoundedCornerShape(tokens.buttonCornerRadius)
        val bgColor =
            if (isFocused) {
                tokens.elevatedSurface
            } else {
                Color.Transparent
            }

        Column(
            content = content,
            modifier =
                modifier
                    .background(bgColor, shape = focusShape)
                    .ifElse(
                        isFocused,
                        Modifier
                            .border(1.5.dp, tokens.focusBorder, focusShape)
                            .scale(1.04f),
                    ).padding(horizontal = 6.dp, vertical = 3.dp)
                    .combinedClickable(
                        enabled = true,
                        interactionSource = interactionSource,
                        indication = LocalIndication.current,
                        onClick = {
                            if (playSoundOnFocus) playOnClickSound(context)
                            onClick?.invoke()
                        },
                        onLongClick = {
                            if (playSoundOnFocus) playOnClickSound(context)
                            onLongClick?.invoke()
                        },
                    ),
        )
    } else {
        Column(content = content, modifier = modifier)
    }
}

@Composable
fun TimestampValueText(
    @StringRes title: Int,
    timestamp: Any?,
    modifier: Modifier = Modifier,
) {
    val value =
        if (timestamp != null && timestamp.toString().length >= 10) {
            timestamp.toString().substring(0..<10)
        } else {
            stringResource(R.string.stashapp_unknown_date)
        }
    TitleValueText(stringResource(title), value, modifier)
}

@Composable
fun CreatedTimestamp(
    timestamp: Any?,
    modifier: Modifier = Modifier,
) = TimestampValueText(R.string.stashapp_created_at, timestamp, modifier)

@Composable
fun UpdatedTimestamp(
    timestamp: Any?,
    modifier: Modifier = Modifier,
) = TimestampValueText(R.string.stashapp_updated_at, timestamp, modifier)

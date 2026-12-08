package com.github.damontecres.stashapp.ui.components.prefs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.material3.surfaceColorAtElevation
import com.github.damontecres.stashapp.ui.compat.isTvDevice
import com.github.damontecres.stashapp.ui.components.SliderBar
import com.github.damontecres.stashapp.ui.theme.LocalAppDesignTokens
import kotlin.math.roundToInt

@Composable
fun SliderPreference(
    preference: StashSliderPreference,
    title: String,
    summary: String?,
    value: Int,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    summaryBelow: Boolean = false,
    heightAdjustment: Dp = 0.dp,
    additionalSummary: @Composable (ColumnScope.() -> Unit)? = null,
) {
    val tokens = LocalAppDesignTokens.current
    val focused by interactionSource.collectIsFocusedAsState()
    val cardShape = RoundedCornerShape(tokens.cardCornerRadius)
    val background =
        if (focused) {
            MaterialTheme.colorScheme.surfaceColorAtElevation(4.dp)
        } else {
            tokens.cardContainer
        }
    val borderWidth = if (focused) tokens.focusBorderWidth else 1.dp
    val borderColor = if (focused) tokens.focusBorder else tokens.subtleBorder
    val titleColor = MaterialTheme.colorScheme.onSurface
    val summaryColor = if (focused) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
    val baseHeight = if (isTvDevice) 84.dp else 72.dp

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier =
            modifier
                .height(baseHeight + heightAdjustment)
                .fillMaxWidth()
                .clip(cardShape)
                .background(background, shape = cardShape)
                .border(width = borderWidth, color = borderColor, shape = cardShape)
                .padding(PaddingValues(horizontal = 14.dp, vertical = 10.dp)),
    ) {
        PreferenceTitle(title, color = titleColor)

        ProvideTextStyle(PreferenceSummaryStyle.copy(color = summaryColor, fontFeatureSettings = "tnum")) {
            additionalSummary?.invoke(this)
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier =
                Modifier
                    .fillMaxSize(),
        ) {
            if (isTvDevice) {
                SliderBar(
                    value = value,
                    min = preference.min,
                    max = preference.max,
                    interval = preference.interval,
                    onChange = onChange,
                    color = tokens.accent,
                    interactionSource = interactionSource,
                    modifier = Modifier.weight(1f),
                )
            } else {
                Slider(
                    value = value.toFloat(),
                    valueRange = preference.min.toFloat()..preference.max.toFloat(),
                    steps = (preference.max - preference.min) / preference.interval - 1,
                    onValueChange = { onChange.invoke(it.roundToInt()) },
                    onValueChangeFinished = { onChange.invoke(value) },
                    colors =
                        SliderDefaults
                            .colors()
                            .copy(
                                activeTrackColor = tokens.accent,
                                inactiveTrackColor = tokens.accent.copy(alpha = 0.2f),
                            ),
                    interactionSource = interactionSource,
                    modifier = Modifier.weight(1f),
                )
            }
            if (!summaryBelow) {
                summary?.let {
                    Text(
                        text = it,
                        style = PreferenceSummaryStyle.copy(fontFeatureSettings = "tnum"),
                        color = summaryColor,
                    )
                }
            }
        }
        if (summaryBelow) {
            summary?.let {
                Text(
                    text = it,
                    style = PreferenceSummaryStyle.copy(fontFeatureSettings = "tnum"),
                    color = summaryColor,
                )
            }
        }
    }
}

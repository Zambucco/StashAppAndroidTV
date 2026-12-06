package com.github.damontecres.stashapp.ui.compat

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button as MaterialButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.Button as TvButton
import androidx.tv.material3.ButtonBorder
import androidx.tv.material3.ButtonColors
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.ButtonGlow
import androidx.tv.material3.ButtonScale
import androidx.tv.material3.ButtonShape
import androidx.tv.material3.Glow
import androidx.tv.material3.Icon
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.github.damontecres.stashapp.ui.DeviceType
import com.github.damontecres.stashapp.ui.LocalDeviceType
import com.github.damontecres.stashapp.ui.theme.LocalAppDesignTokens

val DefaultButtonColors: androidx.compose.material3.ButtonColors
    @Composable
    get() =
        androidx.compose.material3.ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
            contentColor = MaterialTheme.colorScheme.onSurface,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
            disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
        )

@Composable
private fun focusedDisabledBorder(shape: androidx.compose.ui.graphics.Shape): Border =
    Border(
        BorderStroke(2.dp, LocalAppDesignTokens.current.focusBorder.copy(alpha = 0.35f)),
        shape = shape,
    )

@Composable
fun Button(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    scale: ButtonScale? = null,
    glow: ButtonGlow? = null,
    shape: ButtonShape? = null,
    colors: ButtonColors? = null,
    border: ButtonBorder? = null,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val tokens = LocalAppDesignTokens.current
    val resolvedCornerShape = RoundedCornerShape(tokens.buttonCornerRadius)
    val resolvedShape =
        shape
            ?: ButtonDefaults.shape(
                shape = resolvedCornerShape,
                focusedShape = resolvedCornerShape,
                pressedShape = resolvedCornerShape,
                disabledShape = resolvedCornerShape,
                focusedDisabledShape = resolvedCornerShape,
            )
    val resolvedScale =
        scale
            ?: ButtonDefaults.scale(
                focusedScale = tokens.focusScale.coerceAtMost(1.04f),
            )
    val resolvedGlow =
        glow
            ?: ButtonDefaults.glow(
                focusedGlow =
                    Glow(
                        elevationColor = tokens.focusGlow,
                        elevation = (tokens.focusGlowElevation * 0.7f),
                    ),
            )
    val resolvedBorder =
        border
            ?: run {
                val restBorder =
                    Border(BorderStroke(1.dp, tokens.subtleBorder.copy(alpha = 0.75f)), shape = resolvedCornerShape)
                ButtonDefaults.border(
                    border = restBorder,
                    focusedBorder = Border(BorderStroke(tokens.focusBorderWidth, tokens.focusBorder), shape = resolvedCornerShape),
                    disabledBorder = restBorder,
                    // TV Material defaults this one to a CircleShape outline, which leaves a ring on focused disabled buttons
                    focusedDisabledBorder = focusedDisabledBorder(resolvedCornerShape),
                )
            }
    val resolvedColors =
        colors
            ?: ButtonDefaults.colors(
                containerColor = tokens.cardContainer,
                contentColor = MaterialTheme.colorScheme.onSurface,
                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                focusedContentColor = MaterialTheme.colorScheme.onSurface,
            )

    if (LocalDeviceType.current == DeviceType.TV) {
        TvButton(
            onClick = onClick,
            modifier = modifier,
            onLongClick = onLongClick,
            enabled = enabled,
            scale = resolvedScale,
            glow = resolvedGlow,
            shape = resolvedShape,
            colors = resolvedColors,
            border = resolvedBorder,
            contentPadding = contentPadding,
            interactionSource = interactionSource,
            content = content,
        )
    } else {
        CompositionLocalProvider(
            LocalContentColor provides MaterialTheme.colorScheme.onSurface,
        ) {
            MaterialButton(
                onClick = onClick,
                modifier = modifier,
                enabled = enabled,
                shape = resolvedCornerShape,
                colors = DefaultButtonColors,
                contentPadding = contentPadding,
                interactionSource = interactionSource,
                content = content,
            )
        }
    }
}

@Composable
fun PrimaryActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    contentPadding: PaddingValues = ButtonDefaults.ButtonWithIconContentPadding,
    content: @Composable RowScope.() -> Unit,
) {
    val tokens = LocalAppDesignTokens.current
    val resolvedCornerShape = RoundedCornerShape(tokens.buttonCornerRadius)
    Button(
        onClick = onClick,
        onLongClick = onLongClick,
        enabled = enabled,
        modifier = modifier,
        contentPadding = contentPadding,
        shape =
            ButtonDefaults.shape(
                shape = resolvedCornerShape,
                focusedShape = resolvedCornerShape,
                pressedShape = resolvedCornerShape,
                disabledShape = resolvedCornerShape,
                focusedDisabledShape = resolvedCornerShape,
            ),
        colors =
            ButtonDefaults.colors(
                containerColor = tokens.accent,
                contentColor = tokens.onAccent,
                focusedContainerColor = tokens.accent,
                focusedContentColor = tokens.onAccent,
            ),
        border =
            ButtonDefaults.border(
                border = Border(BorderStroke(1.dp, tokens.accent.copy(alpha = 0.85f)), shape = resolvedCornerShape),
                focusedBorder = Border(BorderStroke(tokens.focusBorderWidth, tokens.focusBorder), shape = resolvedCornerShape),
                focusedDisabledBorder = focusedDisabledBorder(resolvedCornerShape),
            ),
        glow =
            ButtonDefaults.glow(
                focusedGlow = Glow(elevationColor = tokens.accent.copy(alpha = 0.45f), elevation = 12.dp),
            ),
        content = content,
    )
}

@Composable
fun FilterChipButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val tokens = LocalAppDesignTokens.current
    val chipShape = RoundedCornerShape(tokens.buttonCornerRadius)
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        shape =
            ButtonDefaults.shape(
                shape = chipShape,
                focusedShape = chipShape,
                pressedShape = chipShape,
                disabledShape = chipShape,
                focusedDisabledShape = chipShape,
            ),
        colors =
            if (selected) {
                ButtonDefaults.colors(
                    containerColor = tokens.accentMuted,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    focusedContainerColor = tokens.accent,
                    focusedContentColor = tokens.onAccent,
                )
            } else {
                ButtonDefaults.colors(
                    containerColor = tokens.cardContainer,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    focusedContentColor = MaterialTheme.colorScheme.onSurface,
                )
            },
        border =
            ButtonDefaults.border(
                border =
                    Border(
                        BorderStroke(
                            1.dp,
                            if (selected) tokens.accent.copy(alpha = 0.7f) else tokens.subtleBorder,
                        ),
                        shape = chipShape,
                    ),
                focusedBorder = Border(BorderStroke(tokens.focusBorderWidth, tokens.focusBorder), shape = chipShape),
                focusedDisabledBorder = focusedDisabledBorder(chipShape),
            ),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
            )
        }
    }
}

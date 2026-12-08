package com.github.damontecres.stashapp.ui.compat

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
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
private fun CompatMaterialButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    containerColor: Color,
    focusedContainerColor: Color,
    contentColor: Color,
    focusedContentColor: Color,
    borderColor: Color,
    contentPadding: PaddingValues = androidx.compose.material3.ButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val tokens = LocalAppDesignTokens.current
    val resolvedInteractionSource = interactionSource ?: remember { MutableInteractionSource() }
    val focused by resolvedInteractionSource.collectIsFocusedAsState()
    val scale = if (focused && enabled) tokens.focusScale.coerceAtMost(1.04f) else 1f
    val resolvedCornerShape = RoundedCornerShape(tokens.buttonCornerRadius)
    val resolvedContainerColor =
        when {
            !enabled -> containerColor.copy(alpha = 0.4f)
            focused -> focusedContainerColor
            else -> containerColor
        }
    val resolvedContentColor =
        when {
            !enabled -> contentColor.copy(alpha = 0.4f)
            focused -> focusedContentColor
            else -> contentColor
        }
    val resolvedBorder =
        when {
            focused && !enabled -> BorderStroke(2.dp, tokens.focusBorder.copy(alpha = 0.35f))
            focused -> BorderStroke(tokens.focusBorderWidth, tokens.focusBorder)
            else -> BorderStroke(1.dp, borderColor)
        }

    Surface(
        shape = resolvedCornerShape,
        color = resolvedContainerColor,
        contentColor = resolvedContentColor,
        border = resolvedBorder,
        modifier =
            modifier
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }.clip(resolvedCornerShape)
                .combinedClickable(
                    enabled = enabled,
                    role = Role.Button,
                    interactionSource = resolvedInteractionSource,
                    indication = null,
                    onClick = onClick,
                    onLongClick = onLongClick,
                ),
    ) {
        CompositionLocalProvider(
            LocalContentColor provides resolvedContentColor,
        ) {
            Row(
                modifier = Modifier.padding(contentPadding),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                content = content,
            )
        }
    }
}

@Composable
fun Button(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    colors: ButtonColors? = null,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val tokens = LocalAppDesignTokens.current
    CompatMaterialButton(
        onClick = onClick,
        modifier = modifier,
        onLongClick = onLongClick,
        enabled = enabled,
        containerColor = colors?.containerColor ?: tokens.cardContainer,
        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = colors?.contentColor ?: MaterialTheme.colorScheme.onSurface,
        focusedContentColor = MaterialTheme.colorScheme.onSurface,
        borderColor = tokens.subtleBorder.copy(alpha = 0.75f),
        contentPadding = contentPadding,
        interactionSource = interactionSource,
        content = content,
    )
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
    CompatMaterialButton(
        onClick = onClick,
        modifier = modifier,
        onLongClick = onLongClick,
        enabled = enabled,
        containerColor = tokens.accent,
        focusedContainerColor = tokens.accent,
        contentColor = tokens.onAccent,
        focusedContentColor = tokens.onAccent,
        borderColor = tokens.accent.copy(alpha = 0.85f),
        contentPadding = contentPadding,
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
    CompatMaterialButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        containerColor = if (selected) tokens.accentMuted else tokens.cardContainer,
        focusedContainerColor = if (selected) tokens.accent else MaterialTheme.colorScheme.surfaceVariant,
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        focusedContentColor = if (selected) tokens.onAccent else MaterialTheme.colorScheme.onSurface,
        borderColor = if (selected) tokens.accent.copy(alpha = 0.7f) else tokens.subtleBorder,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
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

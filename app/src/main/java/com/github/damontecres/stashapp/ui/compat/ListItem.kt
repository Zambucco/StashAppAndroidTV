package com.github.damontecres.stashapp.ui.compat

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.github.damontecres.stashapp.ui.theme.LocalAppDesignTokens

@Composable
fun ListItem(
    selected: Boolean,
    onClick: () -> Unit,
    headlineContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onLongClick: (() -> Unit)? = null,
    overlineContent: (@Composable () -> Unit)? = null,
    supportingContent: (@Composable () -> Unit)? = null,
    leadingContent: (@Composable BoxScope.() -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    interactionSource: MutableInteractionSource? = null,
    dense: Boolean = false,
) {
    val tokens = LocalAppDesignTokens.current
    val resolvedInteractionSource = interactionSource ?: remember { MutableInteractionSource() }
    val focused by resolvedInteractionSource.collectIsFocusedAsState()
    val itemShape = RoundedCornerShape(tokens.buttonCornerRadius)
    val containerColor =
        when {
            focused -> MaterialTheme.colorScheme.inverseSurface
            selected -> MaterialTheme.colorScheme.secondaryContainer
            else -> Color.Transparent
        }
    val contentColor =
        when {
            focused -> MaterialTheme.colorScheme.inverseOnSurface
            selected -> MaterialTheme.colorScheme.onSecondaryContainer
            else -> MaterialTheme.colorScheme.onSurface
        }
    val borderModifier =
        if (focused) {
            Modifier.border(BorderStroke(tokens.focusBorderWidth, tokens.focusBorder), itemShape)
        } else {
            Modifier
        }

    CompositionLocalProvider(
        LocalContentColor provides contentColor,
    ) {
        androidx.compose.material3.ListItem(
            headlineContent = headlineContent,
            modifier =
                modifier
                    .clip(itemShape)
                    .then(borderModifier)
                    .combinedClickable(
                        enabled = enabled,
                        onClick = onClick,
                        onLongClick = onLongClick,
                        indication = LocalIndication.current,
                        interactionSource = resolvedInteractionSource,
                    ),
            overlineContent = overlineContent,
            supportingContent = supportingContent,
            leadingContent =
                leadingContent?.let { content ->
                    {
                        Box(contentAlignment = Alignment.Center) {
                            content.invoke(this)
                        }
                    }
                },
            trailingContent = trailingContent,
            colors =
                ListItemDefaults.colors(
                    containerColor = containerColor,
                    headlineColor = contentColor,
                    leadingIconColor = contentColor,
                    overlineColor = contentColor,
                    supportingColor = contentColor,
                    trailingIconColor = contentColor,
                    disabledHeadlineColor = contentColor.copy(alpha = 0.4f),
                    disabledLeadingIconColor = contentColor.copy(alpha = 0.4f),
                    disabledTrailingIconColor = contentColor.copy(alpha = 0.4f),
                ),
        )
    }
}

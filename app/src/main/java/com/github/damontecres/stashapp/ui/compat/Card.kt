package com.github.damontecres.stashapp.ui.compat

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.github.damontecres.stashapp.ui.theme.LocalAppDesignTokens

@Composable
fun Card(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    shape: Shape? = null,
    containerColor: Color? = null,
    unfocusedBorder: BorderStroke? = null,
    focusedBorder: BorderStroke? = null,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val tokens = LocalAppDesignTokens.current
    val resolvedInteractionSource = interactionSource ?: remember { MutableInteractionSource() }
    val focused by resolvedInteractionSource.collectIsFocusedAsState()
    val scale = if (focused) tokens.focusScale else 1f
    val cardShape = shape ?: RoundedCornerShape(tokens.cardCornerRadius)
    val cardBorder =
        if (focused) {
            focusedBorder ?: BorderStroke(tokens.focusBorderWidth, tokens.focusBorder)
        } else {
            unfocusedBorder ?: BorderStroke(1.dp, tokens.cardBorderUnfocused)
        }

    CompositionLocalProvider(
        LocalContentColor provides MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            modifier =
                modifier
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }.clip(cardShape)
                    .background(containerColor ?: tokens.cardContainer, cardShape)
                    .border(cardBorder, cardShape)
                    .combinedClickable(
                        interactionSource = resolvedInteractionSource,
                        indication = null,
                        onClick = onClick,
                        onLongClick = onLongClick,
                    ),
            content = content,
        )
    }
}

package com.github.damontecres.stashapp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.github.damontecres.stashapp.ui.theme.LocalAppDesignTokens

/**
 * Small pill showing a count, used for unread/unsaved markers in the rails and settings.
 *
 * @param highlighted draw with the theme accent instead of the muted surface style
 */
@Composable
fun CountBadge(
    text: String,
    highlighted: Boolean,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalAppDesignTokens.current
    val bg =
        if (highlighted) {
            tokens.accentMuted
        } else {
            MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp)
        }
    val fg =
        if (highlighted) {
            MaterialTheme.colorScheme.onSurface
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        }
    val borderColor =
        if (highlighted) {
            tokens.accent.copy(alpha = 0.55f)
        } else {
            tokens.subtleBorder
        }
    Box(
        modifier =
            modifier
                .clip(RoundedCornerShape(999.dp))
                .background(bg)
                .border(1.dp, borderColor, RoundedCornerShape(999.dp))
                .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.SemiBold,
            color = fg,
        )
    }
}

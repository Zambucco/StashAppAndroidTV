package com.github.damontecres.stashapp.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.material3.MaterialTheme
import com.github.damontecres.stashapp.ui.Material3AppTheme
import com.github.damontecres.stashapp.ui.util.ifElse

@Composable
fun CircularProgress(
    modifier: Modifier = Modifier,
    fillMaxSize: Boolean = true,
) {
    Material3AppTheme {
        Box(modifier = modifier.ifElse(fillMaxSize, Modifier.fillMaxSize())) {
            CircularProgressIndicator(
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.align(Alignment.Center),
            )
        }
    }
}

package com.github.damontecres.stashapp.ui.pages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.data.DataType
import com.github.damontecres.stashapp.navigation.Destination
import com.github.damontecres.stashapp.navigation.NavigationManagerCompose
import com.github.damontecres.stashapp.ui.compat.Button
import com.github.damontecres.stashapp.ui.components.CircularProgress
import com.github.damontecres.stashapp.ui.components.DiscoverBreadcrumbStore
import com.github.damontecres.stashapp.ui.components.DiscoverHub
import com.github.damontecres.stashapp.util.DiscoverEngine
import com.github.damontecres.stashapp.util.StashBoxConfig
import com.github.damontecres.stashapp.util.StashServer

@Composable
fun DiscoverPage(
    server: StashServer,
    navigationManager: NavigationManagerCompose,
    modifier: Modifier = Modifier,
    onUpdateTitle: ((AnnotatedString) -> Unit)? = null,
) {
    val pageTitle = stringResource(R.string.discover)
    LaunchedEffect(pageTitle) {
        onUpdateTitle?.invoke(AnnotatedString(pageTitle))
    }

    val engine = remember(server) { DiscoverEngine(server) }
    val cachedBoxes = remember(server.url) { DiscoverBreadcrumbStore.getHubSession(server.url)?.boxes.orEmpty() }
    var boxes by remember(server.url) { mutableStateOf(cachedBoxes) }
    var loading by remember(server.url) { mutableStateOf(cachedBoxes.isEmpty()) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var reloadKey by remember { mutableStateOf(0) }

    LaunchedEffect(server, reloadKey) {
        if (boxes.isNotEmpty() && reloadKey == 0) {
            loading = false
            return@LaunchedEffect
        }
        loading = true
        errorMessage = null
        runCatching { engine.listStashBoxes() }
            .onSuccess { list ->
                boxes = list
                DiscoverBreadcrumbStore.updateHubSession(server.url) { it.copy(boxes = list) }
                loading = false
            }.onFailure { err ->
                errorMessage = err.localizedMessage ?: "Failed loading Stash-Box settings"
                loading = false
            }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier =
            modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 14.dp),
    ) {
        if (onUpdateTitle == null) {
            Text(
                text = pageTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        when {
            loading -> {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.weight(1f).fillMaxSize(),
                ) {
                    CircularProgress()
                }
            }

            errorMessage != null -> {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f).fillMaxSize(),
                ) {
                    Text(
                        text = errorMessage!!,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error,
                    )
                    Button(onClick = { reloadKey++ }) {
                        Text(stringResource(R.string.refresh))
                    }
                }
            }

            boxes.isEmpty() -> {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.weight(1f).fillMaxSize(),
                ) {
                    Text(
                        text = stringResource(R.string.discover_no_boxes),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            else -> {
                DiscoverHub(
                    server = server,
                    boxes = boxes,
                    onOpenLocalScene = { localSceneId ->
                        navigationManager.navigate(Destination.Item(DataType.SCENE, localSceneId))
                    },
                    modifier = Modifier.weight(1f).fillMaxSize(),
                )
            }
        }
    }
}

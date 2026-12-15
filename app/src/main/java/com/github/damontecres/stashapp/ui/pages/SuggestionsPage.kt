package com.github.damontecres.stashapp.ui.pages

import android.text.format.DateUtils
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Email
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.StashApplication
import com.github.damontecres.stashapp.data.room.TitleSuggestion
import com.github.damontecres.stashapp.ui.compat.Button
import com.github.damontecres.stashapp.ui.theme.LocalAppDesignTokens
import com.github.damontecres.stashapp.ui.tryRequestFocus
import com.github.damontecres.stashapp.util.StashCoroutineExceptionHandler
import com.github.damontecres.stashapp.util.StashServer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield

/**
 * Shows the locally stored title suggestions submitted through the share/invite flow.
 *
 * Everything here is local-only: suggestions are never sent to the Stash server, so this page just
 * lists the inbox, marks items read (which clears the rail badge) and deletes them.
 */

@Composable
fun SuggestionsPage(
    server: StashServer,
    modifier: Modifier = Modifier,
    onUpdateTitle: ((AnnotatedString) -> Unit)? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pageTitle = stringResource(R.string.suggestions)
    val dao = remember { StashApplication.getDatabase().titleSuggestionsDao() }
    val suggestions by remember(server.url) { dao.observeAll(server.url) }.collectAsState(initial = emptyList())
    val unreadCount = suggestions.count { it.readAt == null }
    val markedAllRead = stringResource(R.string.suggestions_all_read)
    val deleted = stringResource(R.string.suggestion_deleted)

    val listState = rememberLazyListState()
    val firstFocus = remember { FocusRequester() }
    var focusRequested by remember { mutableStateOf(false) }

    LaunchedEffect(pageTitle) {
        onUpdateTitle?.invoke(AnnotatedString(pageTitle))
    }
    LaunchedEffect(suggestions.size) {
        // The list is empty on the first frames, so wait for the Room flow to emit before focusing
        if (!focusRequested) {
            yield()
            focusRequested = firstFocus.tryRequestFocus()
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
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(R.string.suggestions_unread, unreadCount),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.weight(1f))
            Button(
                onClick = {
                    scope.launch(StashCoroutineExceptionHandler()) {
                        withContext(Dispatchers.IO) { dao.markAllRead(server.url) }
                        Toast.makeText(context, markedAllRead, Toast.LENGTH_SHORT).show()
                    }
                },
                enabled = unreadCount > 0,
            ) {
                Text(stringResource(R.string.suggestions_mark_all_read))
            }
        }

        if (suggestions.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .focusRequester(firstFocus)
                        .focusable(),
            ) {
                Text(
                    text = stringResource(R.string.suggestions_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                state = listState,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
                modifier = Modifier.weight(1f).fillMaxSize(),
            ) {
                itemsIndexed(
                    suggestions,
                    key = { _, suggestion -> suggestion.id },
                ) { index, suggestion ->
                    SuggestionRow(
                        suggestion = suggestion,
                        onMarkRead = {
                            if (suggestion.readAt == null) {
                                scope.launch(StashCoroutineExceptionHandler()) {
                                    withContext(Dispatchers.IO) { dao.markRead(server.url, suggestion.id) }
                                }
                            }
                        },
                        onDelete = {
                            scope.launch(StashCoroutineExceptionHandler()) {
                                withContext(Dispatchers.IO) { dao.delete(server.url, suggestion.id) }
                                Toast.makeText(context, deleted, Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = if (index == 0) Modifier.focusRequester(firstFocus) else Modifier,
                    )
                }
            }
        }
    }
}

@Composable
private fun SuggestionRow(
    suggestion: TitleSuggestion,
    onMarkRead: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalAppDesignTokens.current
    var isFocused by remember { mutableStateOf(false) }
    val unread = suggestion.readAt == null
    val containerColor =
        if (isFocused) {
            MaterialTheme.colorScheme.inverseSurface
        } else {
            tokens.cardContainer
        }
    val submitted =
        remember(suggestion.createdAt) {
            // Recompute only when the row's timestamp changes, not on every recomposition
            DateUtils
                .getRelativeTimeSpanString(
                    suggestion.createdAt,
                    System.currentTimeMillis(),
                    DateUtils.MINUTE_IN_MILLIS,
                ).toString()
        }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        contentColor =
            if (isFocused) {
                MaterialTheme.colorScheme.inverseOnSurface
            } else {
                MaterialTheme.colorScheme.onSurface
            },
        border =
            BorderStroke(
                1.dp,
                if (isFocused) tokens.focusBorder else tokens.subtleBorder.copy(alpha = 0.6f),
            ),
        modifier =
            modifier
                .fillMaxWidth()
                .onFocusChanged { isFocused = it.isFocused }
                .clickable(onClick = onMarkRead),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            if (unread) {
                Icon(
                    imageVector = Icons.Default.Email,
                    contentDescription = stringResource(R.string.suggestion_unread),
                    tint = tokens.accent,
                    modifier = Modifier.size(18.dp),
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = LocalContentColor.current.copy(alpha = 0.6f),
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = suggestion.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (unread) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (suggestion.note.isNotBlank()) {
                    Text(
                        text = suggestion.note,
                        style = MaterialTheme.typography.bodyMedium,
                        color = LocalContentColor.current.copy(alpha = 0.8f),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = stringResource(R.string.suggestions_scene, suggestion.sceneTitle) + " · " + submitted,
                    style = MaterialTheme.typography.bodySmall,
                    color = LocalContentColor.current.copy(alpha = 0.65f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(12.dp))
            Button(
                onClick = onDelete,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = stringResource(R.string.suggestion_delete),
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}


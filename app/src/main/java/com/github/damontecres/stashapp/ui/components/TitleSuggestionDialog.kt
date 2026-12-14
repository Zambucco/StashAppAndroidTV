package com.github.damontecres.stashapp.ui.components

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.StashApplication
import com.github.damontecres.stashapp.data.room.TitleSuggestion
import com.github.damontecres.stashapp.ui.compat.Button
import com.github.damontecres.stashapp.ui.tryRequestFocus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

/**
 * Lets the viewer suggest a better title (plus an optional note) for the scene that is playing.
 *
 * The suggestion is written to the local [TitleSuggestion] inbox only; nothing is sent to the
 * Stash server. Restoring playback after the dialog closes is the caller's responsibility.
 *
 * @param serverUrl the URL of the server the scene belongs to
 * @param sceneId the ID of the scene the suggestion applies to
 * @param sceneTitle the scene's current title, shown for context
 * @param onDismissRequest invoked after a successful submit and when the dialog is cancelled
 */
@Composable
fun TitleSuggestionDialog(
    serverUrl: String,
    sceneId: String,
    sceneTitle: String,
    onDismissRequest: () -> Unit,
) {
    var title by remember(sceneId) { mutableStateOf("") }
    var note by remember(sceneId) { mutableStateOf("") }
    var submitting by remember { mutableStateOf(false) }
    val titleFocusRequester = remember { FocusRequester() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    LaunchedEffect(sceneId) {
        titleFocusRequester.tryRequestFocus()
    }

    val canSubmit = title.isNotBlank() && !submitting
    val submit: () -> Unit = {
        val newTitle = title.trim()
        if (newTitle.isNotEmpty() && !submitting) {
            submitting = true
            val newNote = note.trim()
            scope.launch {
                withContext(Dispatchers.IO) {
                    StashApplication.getDatabase().titleSuggestionsDao().insert(
                        TitleSuggestion(
                            serverUrl = serverUrl,
                            id = UUID.randomUUID().toString(),
                            sceneId = sceneId,
                            sceneTitle = sceneTitle,
                            title = newTitle,
                            note = newNote,
                        ),
                    )
                }
                submitting = false
                Toast.makeText(context, R.string.suggest_title_saved, Toast.LENGTH_SHORT).show()
                onDismissRequest.invoke()
            }
        }
    }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = true),
    ) {
        LazyColumn(
            modifier =
                Modifier
                    .widthIn(min = 380.dp, max = 640.dp)
                    .background(
                        color = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp),
                        shape = RoundedCornerShape(16.dp),
                    ),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Text(
                    text = stringResource(R.string.suggest_title),
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            item {
                Text(
                    text = stringResource(R.string.suggest_title_current, sceneTitle),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            item {
                EditTextBox(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .focusRequester(titleFocusRequester),
                    value = title,
                    onValueChange = { title = it },
                    placeholder = {
                        Text(text = stringResource(R.string.suggest_title_new_hint))
                    },
                    keyboardOptions =
                        KeyboardOptions(
                            imeAction = ImeAction.Next,
                            keyboardType = KeyboardType.Text,
                        ),
                )
            }
            item {
                EditTextBox(
                    modifier = Modifier.fillMaxWidth(),
                    value = note,
                    onValueChange = { note = it },
                    placeholder = {
                        Text(text = stringResource(R.string.suggest_title_note_hint))
                    },
                    height = 88.dp,
                    keyboardOptions =
                        KeyboardOptions(
                            imeAction = ImeAction.Done,
                            keyboardType = KeyboardType.Text,
                        ),
                    singleLine = false,
                )
            }
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Button(
                        onClick = onDismissRequest,
                    ) {
                        Text(text = stringResource(R.string.stashapp_actions_cancel))
                    }
                    Button(
                        enabled = canSubmit,
                        onClick = { submit.invoke() },
                    ) {
                        Text(text = stringResource(R.string.stashapp_actions_submit))
                    }
                }
            }
        }
    }
}


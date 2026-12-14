package com.github.damontecres.stashapp.data.room

import androidx.room.Entity

/**
 * A title (plus an optional note) suggested for a scene.
 *
 * Suggestions are stored locally only: they are never sent to the Stash server, they simply
 * form the local inbox that the suggestions screen lists and the rail badge counts.
 *
 * Must be identified by server & ID
 *
 * @param id locally generated unique ID for this suggestion
 * @param sceneId the ID of the scene the suggestion applies to
 * @param sceneTitle snapshot of the scene's title when the suggestion was submitted
 * @param title the suggested title
 * @param note optional free-form note explaining the suggestion
 * @param createdAt when the suggestion was created (milliseconds since epoch)
 * @param readAt when the suggestion was marked read, or `null` if it is still unread
 */
@Entity(tableName = "title_suggestions", primaryKeys = ["serverUrl", "id"])
data class TitleSuggestion(
    val serverUrl: String,
    val id: String,
    val sceneId: String,
    val sceneTitle: String,
    val title: String,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val readAt: Long? = null,
)

package com.github.damontecres.stashapp.util

import android.content.Context
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.data.DataType
import com.github.damontecres.stashapp.ui.dataTypePluralName

/**
 * Resolves the title of a home screen row.
 *
 * The server describes its built-in rows with an English object name ("Scenes", "Groups", "Performers", ...) in
 * `message.values.objects` and formats that name with its own strings
 * (`stashapp_recently_added_objects`, `stashapp_recently_released_objects`).
 *
 * When the server is in [musicEventsMode] those objects are renamed (Groups are Festivals, Performers are Artists,
 * Studios are Venues, ...), so the title is rebuilt from the app's music aware plurals instead of the server's
 * wording. Everything is left untouched when the mode is off.
 */
object HomeRowNaming {
    const val DEFAULT_OBJECTS = "Scenes"

    /**
     * The `objects` value the server sends for a row, mapped to its [DataType]
     */
    private val OBJECTS_TO_TYPE =
        mapOf(
            "scenes" to DataType.SCENE,
            "groups" to DataType.GROUP,
            "performers" to DataType.PERFORMER,
            "studios" to DataType.STUDIO,
            "tags" to DataType.TAG,
            "markers" to DataType.MARKER,
            "galleries" to DataType.GALLERY,
            "images" to DataType.IMAGE,
        )

    /**
     * The [DataType] for the server's `objects` value, or `null` if it is not recognized
     */
    fun dataTypeForObjects(objects: String?): DataType? =
        objects?.trim()?.lowercase()?.let(OBJECTS_TO_TYPE::get)

    /**
     * The title for a home row.
     *
     * @param messageId the built-in row id (`HomeBuiltInRowIds`) or `null` for a user provided row
     * @param serverObjects the English object name sent by the server, ex. "Scenes"
     * @param dataType the row's type, if already known (takes precedence over [serverObjects])
     * @param defaultTitle the title to use for rows that are not built-in, defaults to [serverObjects]
     */
    fun title(
        context: Context,
        messageId: String?,
        serverObjects: String?,
        dataType: DataType?,
        musicEventsMode: Boolean,
        defaultTitle: String? = null,
    ): String {
        val dataType = dataType ?: dataTypeForObjects(serverObjects)
        val objects = serverObjects ?: DEFAULT_OBJECTS
        val plural =
            if (musicEventsMode && dataType != null) {
                dataTypePluralName(dataType, context, true)
            } else {
                objects
            }
        return when (messageId) {
            HomeBuiltInRowIds.CONTINUE_WATCHING -> context.getString(R.string.continue_watching)
            HomeBuiltInRowIds.RECENTLY_ADDED ->
                if (musicEventsMode) {
                    context.getString(R.string.music_row_recently_added, plural)
                } else {
                    context.getString(R.string.stashapp_recently_added_objects, plural)
                }

            HomeBuiltInRowIds.RECENTLY_RELEASED ->
                if (musicEventsMode) {
                    context.getString(R.string.music_row_latest, plural)
                } else {
                    context.getString(R.string.stashapp_recently_released_objects, plural)
                }

            HomeBuiltInRowIds.FOR_YOU -> context.getString(R.string.home_layout_for_you)
            HomeBuiltInRowIds.FAVORITES -> context.getString(R.string.home_layout_favorites)
            HomeBuiltInRowIds.RANDOM ->
                if (musicEventsMode && dataType != null) {
                    context.getString(R.string.music_row_random, plural)
                } else {
                    context.getString(R.string.home_layout_random)
                }

            HomeBuiltInRowIds.RANDOM_FOR_YOU -> context.getString(R.string.random_for_you)
            else -> defaultTitle ?: plural
        }
    }
}

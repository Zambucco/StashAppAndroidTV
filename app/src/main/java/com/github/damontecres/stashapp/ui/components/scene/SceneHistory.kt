package com.github.damontecres.stashapp.ui.components.scene

import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.FormatStyle
import java.util.Locale

/**
 * Read-only play and O history of a scene, as raw server `Time` values sorted newest first
 */
data class SceneHistory(
    val plays: List<String>,
    val os: List<String>,
) {
    val isEmpty: Boolean
        get() = plays.isEmpty() && os.isEmpty()

    companion object {
        val EMPTY = SceneHistory(listOf(), listOf())
    }
}

/**
 * Build a [SceneHistory] from the server's `play_history`/`o_history` lists (Apollo maps the `Time` scalar to [Any]).
 *
 * Blank values are dropped. Entries are sorted newest first; unparsable values go last in their original order.
 */
fun sceneHistoryOf(
    plays: List<Any?>,
    os: List<Any?>,
): SceneHistory = SceneHistory(sortNewestFirst(plays), sortNewestFirst(os))

private fun sortNewestFirst(values: List<Any?>): List<String> =
    values
        .mapNotNull { it?.toString()?.takeIf(String::isNotBlank) }
        .map { it to parseHistoryInstant(it) }
        // sortedWith is stable, so unparsable entries keep their relative order
        .sortedWith(compareBy(nullsLast(reverseOrder())) { it.second })
        .map { it.first }

internal fun parseHistoryInstant(ts: String): Instant? =
    try {
        OffsetDateTime.parse(ts, DateTimeFormatter.ISO_DATE_TIME).toInstant()
    } catch (ex: DateTimeParseException) {
        try {
            // Fallback for values with a zone id, e.g. "2024-05-01T19:13:05Z[UTC]"
            ZonedDateTime.parse(ts, DateTimeFormatter.ISO_DATE_TIME).toInstant()
        } catch (ex: DateTimeParseException) {
            null
        }
    }

/**
 * Format a history timestamp for display in [zone] with a localized medium date and short time,
 * or return [ts] unchanged if it can't be parsed
 */
fun formatHistoryTimestamp(
    ts: String,
    locale: Locale,
    zone: ZoneId,
): String {
    val instant = parseHistoryInstant(ts) ?: return ts
    return DateTimeFormatter
        .ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
        .withLocale(locale)
        .format(instant.atZone(zone))
}

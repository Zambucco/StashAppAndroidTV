package com.github.damontecres.stashapp.util

/**
 * Convert the raw `custom_fields` value (GraphQL `Map` scalar) into a sorted list of displayable key/value pairs.
 *
 * - Non-map input returns an empty list
 * - Entries are sorted by key, case-insensitive
 * - Null or blank values are dropped
 * - Lists are joined with ", ", booleans become Yes/No, whole-number doubles drop the trailing ".0"
 */
fun customFieldEntries(raw: Any?): List<Pair<String, String>> {
    val map = raw as? Map<*, *> ?: return emptyList()
    return map.entries
        .mapNotNull { (key, value) ->
            val keyStr = key?.toString()
            val valueStr = formatCustomFieldValue(value)
            if (keyStr.isNullOrBlank() || valueStr.isNullOrBlank() || keyStr == VenueTools.LOCATION_FIELD) {
                // Location gets its own detail row (see VenueTools), so don't repeat it under "More info"
                null
            } else {
                keyStr to valueStr
            }
        }.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.first })
}

private fun formatCustomFieldValue(value: Any?): String? =
    when (value) {
        null -> null
        is String -> value.trim()
        is Boolean -> if (value) "Yes" else "No"
        is Double -> formatDecimal(value)
        is Float -> formatDecimal(value.toDouble())
        is Iterable<*> ->
            value
                .mapNotNull { formatCustomFieldValue(it) }
                .filter { it.isNotBlank() }
                .joinToString(", ")
        is Array<*> -> formatCustomFieldValue(value.asList())
        else -> value.toString()
    }

private fun formatDecimal(value: Double): String =
    if (value.isFinite() && value % 1.0 == 0.0 && value >= Long.MIN_VALUE && value <= Long.MAX_VALUE) {
        value.toLong().toString()
    } else {
        value.toString()
    }

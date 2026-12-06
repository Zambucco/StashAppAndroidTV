package com.github.damontecres.stashapp.util

val CARD_SIZE_COLUMNS = listOf(8, 7, 6, 5, 4, 3, 2)
const val DEFAULT_CARD_SIZE_COLUMNS = 5

fun stepCardSize(
    currentColumns: Int,
    larger: Boolean,
): Int {
    val minCols = CARD_SIZE_COLUMNS.last()
    val maxCols = CARD_SIZE_COLUMNS.first()
    val clamped = currentColumns.coerceIn(minCols, maxCols)
    return if (larger) {
        (clamped - 1).coerceAtLeast(minCols)
    } else {
        (clamped + 1).coerceAtMost(maxCols)
    }
}

fun canMakeCardsSmaller(currentColumns: Int): Boolean = currentColumns < CARD_SIZE_COLUMNS.first()

fun canMakeCardsLarger(currentColumns: Int): Boolean = currentColumns > CARD_SIZE_COLUMNS.last()

fun resolveHomeCardColumns(
    homeCardSize: Int,
    fallbackCardSize: Int,
): Int =
    when {
        homeCardSize in CARD_SIZE_COLUMNS -> homeCardSize
        fallbackCardSize in CARD_SIZE_COLUMNS -> fallbackCardSize
        else -> DEFAULT_CARD_SIZE_COLUMNS
    }

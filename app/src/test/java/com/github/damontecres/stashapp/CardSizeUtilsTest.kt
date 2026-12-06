package com.github.damontecres.stashapp

import com.github.damontecres.stashapp.util.DEFAULT_CARD_SIZE_COLUMNS
import com.github.damontecres.stashapp.util.resolveHomeCardColumns
import org.junit.Assert
import org.junit.Test

class CardSizeUtilsTest {
    @Test
    fun `resolveHomeCardColumns uses valid homeCardSize independently of fallback`() {
        Assert.assertEquals(8, resolveHomeCardColumns(homeCardSize = 8, fallbackCardSize = 3))
        Assert.assertEquals(2, resolveHomeCardColumns(homeCardSize = 2, fallbackCardSize = 7))
    }

    @Test
    fun `resolveHomeCardColumns falls back to fallbackCardSize when homeCardSize is unset`() {
        Assert.assertEquals(3, resolveHomeCardColumns(homeCardSize = 0, fallbackCardSize = 3))
        Assert.assertEquals(7, resolveHomeCardColumns(homeCardSize = -1, fallbackCardSize = 7))
    }

    @Test
    fun `resolveHomeCardColumns falls back to default when both sizes are invalid`() {
        Assert.assertEquals(
            DEFAULT_CARD_SIZE_COLUMNS,
            resolveHomeCardColumns(homeCardSize = 0, fallbackCardSize = 0),
        )
        Assert.assertEquals(
            DEFAULT_CARD_SIZE_COLUMNS,
            resolveHomeCardColumns(homeCardSize = 99, fallbackCardSize = 1),
        )
    }
}

package com.github.damontecres.stashapp.ui.components.scene

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProductionDateTest {
    @Test
    fun hiddenWhenNullOrBlank() {
        assertNull(productionDateToShow("2024-01-01", null))
        assertNull(productionDateToShow("2024-01-01", ""))
        assertNull(productionDateToShow("2024-01-01", "   "))
    }

    @Test
    fun hiddenWhenSameAsDate() {
        assertNull(productionDateToShow("2024-01-01", "2024-01-01"))
        assertNull(productionDateToShow("2024-01-01", " 2024-01-01 "))
    }

    @Test
    fun shownWhenDifferentOrNoDate() {
        assertEquals("2023-06-15", productionDateToShow("2024-01-01", "2023-06-15"))
        assertEquals("2023-06-15", productionDateToShow(null, "2023-06-15"))
        assertEquals("2023-06-15", productionDateToShow("", " 2023-06-15"))
    }
}

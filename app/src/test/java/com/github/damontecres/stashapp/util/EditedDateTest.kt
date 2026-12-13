package com.github.damontecres.stashapp.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EditedDateTest {
    @Test
    fun `accepts ISO and day-first dates`() {
        assertEquals("2024-07-16", normalizeEditedDate("2024-07-16"))
        assertEquals("2024-07-06", normalizeEditedDate("2024-7-6"))
        assertEquals("2024-07-16", normalizeEditedDate("16/07/2024"))
        assertEquals("2024-07-16", normalizeEditedDate(" 16.07.2024 "))
        assertEquals("2024-07-06", normalizeEditedDate("6-7-2024"))
    }

    @Test
    fun `blank clears and invalid is rejected`() {
        assertEquals("", normalizeEditedDate("   "))
        assertEquals("", normalizeEditedDate(null))
        assertNull(normalizeEditedDate("2024-02-30"))
        assertNull(normalizeEditedDate("31/13/2024"))
        assertNull(normalizeEditedDate("July 2024"))
        assertTrue(isValidEditedDate(""))
        assertFalse(isValidEditedDate("abc"))
    }
}

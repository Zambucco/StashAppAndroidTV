package com.github.damontecres.stashapp.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EditNameValidationTest {
    @Test
    fun `normalizeEditedName returns null for null empty and whitespace`() {
        assertNull(normalizeEditedName(null))
        assertNull(normalizeEditedName(""))
        assertNull(normalizeEditedName("   "))
        assertNull(normalizeEditedName("\n\r\t "))
    }

    @Test
    fun `normalizeEditedName trims surrounding whitespace and flattens newlines`() {
        assertEquals("My Scene Title", normalizeEditedName("  My Scene Title  "))
        assertEquals("Jane Doe", normalizeEditedName("Jane\nDoe"))
        assertEquals("Jane Doe", normalizeEditedName("  Jane\r\nDoe  "))
    }

    @Test
    fun `isValidEditedName reflects normalized non-empty names`() {
        assertFalse(isValidEditedName(null))
        assertFalse(isValidEditedName(""))
        assertFalse(isValidEditedName("   \n "))
        assertTrue(isValidEditedName("Valid Performer"))
        assertTrue(isValidEditedName(" Valid Title "))
    }
}

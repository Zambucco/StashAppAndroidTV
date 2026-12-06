package com.github.damontecres.stashapp.util

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DiscoverGenderFilterTest {
    @Test
    fun femaleOnlyMatchesFemale() {
        assertTrue(DiscoverGenderFilter.FEMALE.matches("FEMALE"))
        assertTrue(DiscoverGenderFilter.FEMALE.matches("female"))
        assertFalse(DiscoverGenderFilter.FEMALE.matches("MALE"))
        assertFalse(DiscoverGenderFilter.FEMALE.matches("TRANSGENDER_FEMALE"))
        assertFalse(DiscoverGenderFilter.FEMALE.matches(null))
    }

    @Test
    fun otherMatchesNonBinaryAndTrans() {
        assertTrue(DiscoverGenderFilter.OTHER.matches("NON_BINARY"))
        assertTrue(DiscoverGenderFilter.OTHER.matches("TRANSGENDER_MALE"))
        assertFalse(DiscoverGenderFilter.OTHER.matches("FEMALE"))
    }

    @Test
    fun allMatchesEverythingIncludingUnknown() {
        assertTrue(DiscoverGenderFilter.ALL.matches(null))
        assertTrue(DiscoverGenderFilter.ALL.matches("MALE"))
    }
}

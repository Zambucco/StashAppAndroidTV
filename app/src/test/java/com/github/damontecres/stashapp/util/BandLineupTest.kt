package com.github.damontecres.stashapp.util

import org.junit.Assert
import org.junit.Test

class BandLineupTest {
    @Test
    fun `members must appear in at least half of the sampled performances`() {
        // 10 performances: 6 and 5 are in the line-up, 4 is a guest
        val appearances = mapOf("regular" to 6, "half" to 5, "guest" to 4)
        Assert.assertEquals(
            listOf("regular" to 6, "half" to 5),
            BandLineup.selectMembers(appearances, performanceCount = 10),
        )
    }

    @Test
    fun `a single appearance is never a line-up member`() {
        // One performance with three performers: 100% of the sample, but still just a one-off
        val appearances = mapOf("one-off" to 1)
        Assert.assertEquals(
            emptyList<Pair<String, Int>>(),
            BandLineup.selectMembers(appearances, performanceCount = 1),
        )
        // Two performances together is enough
        Assert.assertEquals(
            listOf("duo" to 2),
            BandLineup.selectMembers(mapOf("duo" to 2), performanceCount = 2),
        )
    }

    @Test
    fun `lowering the threshold includes more members`() {
        val appearances = mapOf("core" to 8, "often" to 4, "sometimes" to 2)
        Assert.assertEquals(
            listOf("core" to 8),
            BandLineup.selectMembers(appearances, performanceCount = 10, thresholdPercent = 70),
        )
        Assert.assertEquals(
            listOf("core" to 8, "often" to 4),
            BandLineup.selectMembers(appearances, performanceCount = 10, thresholdPercent = 40),
        )
        Assert.assertEquals(
            listOf("core" to 8, "often" to 4, "sometimes" to 2),
            BandLineup.selectMembers(appearances, performanceCount = 10, thresholdPercent = 0),
        )
    }

    @Test
    fun `members are ranked by performances and limited`() {
        val appearances = mapOf("a" to 5, "b" to 9, "c" to 7, "d" to 6)
        Assert.assertEquals(
            listOf("b" to 9, "c" to 7, "d" to 6, "a" to 5),
            BandLineup.selectMembers(appearances, performanceCount = 10, limit = 10),
        )
        Assert.assertEquals(
            listOf("b" to 9, "c" to 7),
            BandLineup.selectMembers(appearances, performanceCount = 10, limit = 2),
        )
    }

    @Test
    fun `no performances means no line-up`() {
        Assert.assertEquals(
            emptyList<Pair<String, Int>>(),
            BandLineup.selectMembers(mapOf("anybody" to 5), performanceCount = 0),
        )
        Assert.assertEquals(
            emptyList<Pair<String, Int>>(),
            BandLineup.selectMembers(emptyMap(), performanceCount = 10),
        )
    }
}

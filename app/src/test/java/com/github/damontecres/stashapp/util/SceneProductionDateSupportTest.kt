package com.github.damontecres.stashapp.util

import org.junit.Assert
import org.junit.Test

class SceneProductionDateSupportTest {
    @Test
    fun `production date is only requested from v0_32_0 servers`() {
        Assert.assertFalse(supportsSceneProductionDate(null))
        Assert.assertFalse(supportsSceneProductionDate(Version.fromString("v0.30.0")))
        Assert.assertFalse(supportsSceneProductionDate(Version.fromString("v0.31.1")))
        Assert.assertFalse(supportsSceneProductionDate(Version.fromString("v0.31.1-120-gabc1234")))
        Assert.assertTrue(supportsSceneProductionDate(Version.fromString("v0.32.0")))
        Assert.assertTrue(supportsSceneProductionDate(Version.fromString("v0.32.1-5-gdef5678")))
        Assert.assertTrue(supportsSceneProductionDate(Version.fromString("v1.0.0")))
    }
}

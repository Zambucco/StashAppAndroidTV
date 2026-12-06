package com.github.damontecres.stashapp.ui.cards

import com.github.damontecres.stashapp.proto.InterfacePreferences
import com.github.damontecres.stashapp.ui.components.prefs.showInteractiveHeatmapsOrDefault
import org.junit.Assert
import org.junit.Test

class CardGlyphsHeatmapTest {
    private val url = "http://server/scene/1/interactive_heatmap"

    @Test
    fun `heatmap shown only for interactive scenes with speed, url and pref on`() {
        Assert.assertEquals(url, interactiveHeatmapUrlForCard(true, 120, url, true))
    }

    @Test
    fun `heatmap hidden when any condition fails`() {
        Assert.assertNull(interactiveHeatmapUrlForCard(false, 120, url, true))
        Assert.assertNull(interactiveHeatmapUrlForCard(null, 120, url, true))
        Assert.assertNull(interactiveHeatmapUrlForCard(true, null, url, true))
        Assert.assertNull(interactiveHeatmapUrlForCard(true, 120, null, true))
        Assert.assertNull(interactiveHeatmapUrlForCard(true, 120, "  ", true))
        Assert.assertNull(interactiveHeatmapUrlForCard(true, 120, url, false))
    }

    @Test
    fun `show interactive heatmaps pref defaults to true when unset`() {
        Assert.assertTrue(InterfacePreferences.getDefaultInstance().showInteractiveHeatmapsOrDefault)
        Assert.assertFalse(
            InterfacePreferences
                .newBuilder()
                .setShowInteractiveHeatmaps(false)
                .build()
                .showInteractiveHeatmapsOrDefault,
        )
        Assert.assertTrue(
            InterfacePreferences
                .newBuilder()
                .setShowInteractiveHeatmaps(true)
                .build()
                .showInteractiveHeatmapsOrDefault,
        )
    }
}

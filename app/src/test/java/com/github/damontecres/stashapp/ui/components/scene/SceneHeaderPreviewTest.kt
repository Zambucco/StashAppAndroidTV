package com.github.damontecres.stashapp.ui.components.scene

import com.github.damontecres.stashapp.proto.InterfacePreferences
import com.github.damontecres.stashapp.ui.components.prefs.playSceneDetailsPreviewOrDefault
import org.junit.Assert
import org.junit.Test

class SceneHeaderPreviewTest {
    @Test
    fun `playSceneDetailsPreviewOrDefault defaults to true and respects explicit values`() {
        Assert.assertTrue(InterfacePreferences.getDefaultInstance().playSceneDetailsPreviewOrDefault)
        Assert.assertFalse(
            InterfacePreferences
                .newBuilder()
                .setPlaySceneDetailsPreview(false)
                .build()
                .playSceneDetailsPreviewOrDefault,
        )
        Assert.assertTrue(
            InterfacePreferences
                .newBuilder()
                .setPlaySceneDetailsPreview(true)
                .build()
                .playSceneDetailsPreviewOrDefault,
        )
    }

    @Test
    fun `shouldPlaySceneHeaderPreview returns true only when enabled, URL present, at top, no body focus, and no dialog`() {
        Assert.assertTrue(
            shouldPlaySceneHeaderPreview(
                settingEnabled = true,
                previewUrl = "http://stash/scene/1/preview",
                isHeaderAtTop = true,
                hasBodyCardFocus = false,
                isOverlayDialogOpen = false,
            ),
        )
        Assert.assertFalse(
            shouldPlaySceneHeaderPreview(
                settingEnabled = false,
                previewUrl = "http://stash/scene/1/preview",
                isHeaderAtTop = true,
                hasBodyCardFocus = false,
                isOverlayDialogOpen = false,
            ),
        )
        Assert.assertFalse(
            shouldPlaySceneHeaderPreview(
                settingEnabled = true,
                previewUrl = " ",
                isHeaderAtTop = true,
                hasBodyCardFocus = false,
                isOverlayDialogOpen = false,
            ),
        )
        Assert.assertFalse(
            shouldPlaySceneHeaderPreview(
                settingEnabled = true,
                previewUrl = "http://stash/scene/1/preview",
                isHeaderAtTop = false,
                hasBodyCardFocus = false,
                isOverlayDialogOpen = false,
            ),
        )
        Assert.assertFalse(
            shouldPlaySceneHeaderPreview(
                settingEnabled = true,
                previewUrl = "http://stash/scene/1/preview",
                isHeaderAtTop = true,
                hasBodyCardFocus = true,
                isOverlayDialogOpen = false,
            ),
        )
        Assert.assertFalse(
            shouldPlaySceneHeaderPreview(
                settingEnabled = true,
                previewUrl = "http://stash/scene/1/preview",
                isHeaderAtTop = true,
                hasBodyCardFocus = false,
                isOverlayDialogOpen = true,
            ),
        )
    }
}

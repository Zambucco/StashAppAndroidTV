package com.github.damontecres.stashapp.playback

import com.github.damontecres.stashapp.util.SceneWatchStateStore
import org.junit.After
import org.junit.Assert
import org.junit.Before
import org.junit.Test

class PlaybackCompletionPolicyTest {
    @Before
    fun setUp() {
        SceneWatchStateStore.clearAll()
    }

    @After
    fun tearDown() {
        SceneWatchStateStore.clearAll()
    }

    @Test
    fun `shouldIncrementPlayCount marks watched on reachedEnd regardless of watch duration or null duration`() {
        Assert.assertTrue(
            PlaybackCompletionPolicy.shouldIncrementPlayCount(
                reachedEnd = true,
                totalPlayDurationMs = 5_000L,
                sceneDurationSec = 600.0,
                minimumPlayPercent = 75,
                alreadyIncremented = false,
            ),
        )
        Assert.assertTrue(
            PlaybackCompletionPolicy.shouldIncrementPlayCount(
                reachedEnd = true,
                totalPlayDurationMs = 0L,
                sceneDurationSec = null,
                minimumPlayPercent = 90,
                alreadyIncremented = false,
            ),
        )
        Assert.assertFalse(
            PlaybackCompletionPolicy.shouldIncrementPlayCount(
                reachedEnd = true,
                totalPlayDurationMs = 600_000L,
                sceneDurationSec = 600.0,
                minimumPlayPercent = 0,
                alreadyIncremented = true,
            ),
        )
        Assert.assertFalse(
            PlaybackCompletionPolicy.shouldIncrementPlayCount(
                reachedEnd = false,
                totalPlayDurationMs = 60_000L,
                sceneDurationSec = 600.0,
                minimumPlayPercent = 50,
                alreadyIncremented = false,
            ),
        )
        Assert.assertTrue(
            PlaybackCompletionPolicy.shouldIncrementPlayCount(
                reachedEnd = false,
                totalPlayDurationMs = 300_000L,
                sceneDurationSec = 600.0,
                minimumPlayPercent = 50,
                alreadyIncremented = false,
            ),
        )
    }

    @Test
    fun `shouldClearResumeOnSave clears resume on reachedEnd or 98 percent threshold`() {
        Assert.assertTrue(
            PlaybackCompletionPolicy.shouldClearResumeOnSave(
                reachedEnd = true,
                positionMs = 0L,
                sceneDurationSec = null,
            ),
        )
        Assert.assertTrue(
            PlaybackCompletionPolicy.shouldClearResumeOnSave(
                reachedEnd = false,
                positionMs = 98_000L,
                sceneDurationSec = 100.0,
            ),
        )
        Assert.assertFalse(
            PlaybackCompletionPolicy.shouldClearResumeOnSave(
                reachedEnd = false,
                positionMs = 90_000L,
                sceneDurationSec = 100.0,
            ),
        )
    }

    @Test
    fun `SceneWatchStateStore merges play count and resume overrides and clears properly`() {
        SceneWatchStateStore.recordProgress("scene-1", 42.5)
        var overlay = SceneWatchStateStore.get("scene-1")
        Assert.assertEquals(42.5, SceneWatchStateStore.resolveResumeTime(10.0, overlay) ?: 0.0, 0.001)
        Assert.assertEquals(0, SceneWatchStateStore.resolvePlayCount(0, overlay))

        SceneWatchStateStore.recordPlayCount("scene-1", 1)
        overlay = SceneWatchStateStore.get("scene-1")
        Assert.assertEquals(1, SceneWatchStateStore.resolvePlayCount(0, overlay))
        Assert.assertEquals(42.5, SceneWatchStateStore.resolveResumeTime(10.0, overlay) ?: 0.0, 0.001)

        SceneWatchStateStore.recordResumeCleared("scene-1")
        overlay = SceneWatchStateStore.get("scene-1")
        Assert.assertEquals(1, SceneWatchStateStore.resolvePlayCount(0, overlay))
        Assert.assertNull(SceneWatchStateStore.resolveResumeTime(42.5, overlay))

        SceneWatchStateStore.clearAll()
        Assert.assertNull(SceneWatchStateStore.get("scene-1"))
        Assert.assertEquals(0, SceneWatchStateStore.resolvePlayCount(0, SceneWatchStateStore.get("scene-1")))
        Assert.assertEquals(12.0, SceneWatchStateStore.resolveResumeTime(12.0, SceneWatchStateStore.get("scene-1")) ?: 0.0, 0.001)
    }
}

package com.github.damontecres.stashapp.ui.components

import com.github.damontecres.stashapp.ui.components.playback.MoreButtonOptions
import com.github.damontecres.stashapp.ui.components.playback.PlaybackAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DialogDefaultFocusTest {
    private fun item(
        name: String,
        enabled: Boolean = true,
        destructive: Boolean = false,
        column: DialogActionColumn = DialogActionColumn.LEFT,
    ): DialogItem = DialogItem(name) {}.copy(enabled = enabled, isDestructive = destructive, column = column)

    @Test
    fun `destructive first item is skipped`() {
        val items = listOf(item("Delete", destructive = true), item("Play"), item("Go to"))
        assertEquals(1, defaultFocusIndex(items))
    }

    @Test
    fun `first item is used when it is safe`() {
        assertEquals(0, defaultFocusIndex(listOf(item("Play"), item("Delete", destructive = true))))
    }

    @Test
    fun `all disabled returns -1`() {
        val items = listOf(item("Play", enabled = false), item("Delete", enabled = false, destructive = true))
        assertEquals(-1, defaultFocusIndex(items))
        assertEquals(-1, defaultFocusIndex(emptyList()))
        assertEquals(-1, defaultFocusIndex(listOf(DialogItemDivider)))
    }

    @Test
    fun `divider first is skipped`() {
        val items = listOf(DialogItemDivider, item("Play"), item("Delete", destructive = true))
        assertEquals(1, defaultFocusIndex(items))
    }

    @Test
    fun `disabled safe item is skipped`() {
        val items = listOf(item("Play", enabled = false), item("Delete", destructive = true), item("Go to"))
        assertEquals(2, defaultFocusIndex(items))
    }

    @Test
    fun `only destructive enabled falls back to first enabled`() {
        val items = listOf(item("Play", enabled = false), item("Delete", destructive = true), item("Remove", destructive = true))
        assertEquals(1, defaultFocusIndex(items))
    }

    @Test
    fun `two columns prefer a safe item on the left`() {
        val left = listOf(item("Delete", destructive = true), item("Play"))
        val right = listOf(item("Edit", column = DialogActionColumn.RIGHT))
        assertEquals(DialogActionColumn.LEFT to 1, defaultFocusTarget(left, right))
    }

    @Test
    fun `two columns use the right column when the left only has destructive items`() {
        val left = listOf(item("Delete", destructive = true))
        val right =
            listOf(
                item("Disabled", enabled = false, column = DialogActionColumn.RIGHT),
                item("Edit", column = DialogActionColumn.RIGHT),
            )
        assertEquals(DialogActionColumn.RIGHT to 1, defaultFocusTarget(left, right))
    }

    @Test
    fun `two columns fall back to an enabled destructive item, left first`() {
        val left = listOf(item("Delete", destructive = true))
        val right = listOf(item("Remove", destructive = true, column = DialogActionColumn.RIGHT))
        assertEquals(DialogActionColumn.LEFT to 0, defaultFocusTarget(left, right))
        assertEquals(DialogActionColumn.RIGHT to 0, defaultFocusTarget(emptyList(), right))
    }

    @Test
    fun `two columns with nothing enabled returns null`() {
        assertNull(defaultFocusTarget(listOf(item("Play", enabled = false)), emptyList()))
        assertNull(defaultFocusTarget(emptyList(), emptyList()))
    }

    @Test
    fun `explicit initial focus index overrides the default when valid`() {
        val items = listOf(item("Ch1"), item("Ch2"), item("Ch3", enabled = false), DialogItemDivider)
        assertEquals(1, resolveFocusIndex(items, 1))
        assertEquals(0, resolveFocusIndex(items, null))
        // disabled, divider and out-of-range fall back to the default
        assertEquals(0, resolveFocusIndex(items, 2))
        assertEquals(0, resolveFocusIndex(items, 3))
        assertEquals(0, resolveFocusIndex(items, 9))
        assertEquals(0, resolveFocusIndex(items, -1))
    }

    @Test
    fun `player more menu never focuses delete scene by default`() {
        val options =
            MoreButtonOptions(
                linkedMapOf(
                    "Delete scene" to PlaybackAction.DeleteScene,
                    "Create marker" to PlaybackAction.CreateMarker,
                    "Details" to PlaybackAction.ShowSceneDetails,
                ),
            )
        val choices = options.options.keys.toList() + "Show transcode info"
        assertEquals(1, options.defaultFocusIndex(choices))
        assertEquals(0, options.defaultFocusIndex(listOf("Details")))
        assertEquals(0, options.defaultFocusIndex(listOf("Delete scene")))
        assertEquals(-1, options.defaultFocusIndex(emptyList()))
    }
}

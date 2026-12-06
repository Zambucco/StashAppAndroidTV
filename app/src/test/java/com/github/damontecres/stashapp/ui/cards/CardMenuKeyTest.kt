package com.github.damontecres.stashapp.ui.cards

import android.view.KeyEvent
import org.junit.Assert.assertEquals
import org.junit.Test

class CardMenuKeyTest {
    @Test
    fun nonMenuKeysAreIgnored() {
        assertEquals(CardMenuKeyResult.IGNORE, resolveCardMenuKey(KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.ACTION_DOWN, false))
        assertEquals(CardMenuKeyResult.IGNORE, resolveCardMenuKey(KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.ACTION_UP, true))
        assertEquals(CardMenuKeyResult.IGNORE, resolveCardMenuKey(KeyEvent.KEYCODE_BACK, KeyEvent.ACTION_UP, true))
    }

    @Test
    fun menuDownIsConsumedIncludingRepeats() {
        assertEquals(CardMenuKeyResult.CONSUME, resolveCardMenuKey(KeyEvent.KEYCODE_MENU, KeyEvent.ACTION_DOWN, false))
        assertEquals(CardMenuKeyResult.CONSUME, resolveCardMenuKey(KeyEvent.KEYCODE_MENU, KeyEvent.ACTION_DOWN, true))
    }

    @Test
    fun menuUpAfterDownTriggers() {
        assertEquals(CardMenuKeyResult.TRIGGER, resolveCardMenuKey(KeyEvent.KEYCODE_MENU, KeyEvent.ACTION_UP, true))
    }

    @Test
    fun orphanMenuUpIsConsumedWithoutTriggering() {
        assertEquals(CardMenuKeyResult.CONSUME, resolveCardMenuKey(KeyEvent.KEYCODE_MENU, KeyEvent.ACTION_UP, false))
    }

    @Suppress("DEPRECATION")
    @Test
    fun otherActionsAreIgnored() {
        assertEquals(CardMenuKeyResult.IGNORE, resolveCardMenuKey(KeyEvent.KEYCODE_MENU, KeyEvent.ACTION_MULTIPLE, true))
    }
}

/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.inputTracing;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.testTags.TestSpeed;

import javax.swing.JPanel;
import java.awt.KeyboardFocusManager;
import java.awt.event.KeyEvent;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Once started, the tracker follows a key pressed anywhere in the application, and starting it again does not make
 * it follow each key twice.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class TheTrackerFollowsTheKeysFromItsStartTest {

    private static void send(int id, int key) {
        KeyboardFocusManager.getCurrentKeyboardFocusManager().dispatchEvent(
                new KeyEvent(new JPanel(), id, System.currentTimeMillis(), 0, key, KeyEvent.CHAR_UNDEFINED));
    }

    @Test void aPressedKeyIsHeldUntilItIsReleased() {
        GlobalInputTracker.start();
        GlobalInputTracker.start();

        send(KeyEvent.KEY_PRESSED, KeyEvent.VK_CONTROL);
        assertTrue(GlobalInputTracker.getHeldKeyCodes().contains(KeyEvent.VK_CONTROL));
        send(KeyEvent.KEY_RELEASED, KeyEvent.VK_CONTROL);
        assertFalse(GlobalInputTracker.getHeldKeyCodes().contains(KeyEvent.VK_CONTROL));
    }
}

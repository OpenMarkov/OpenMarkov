/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.learning.gui;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIf;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.configuration.UserPreference;
import org.openmarkov.gui.toolplugin.ToolContext;

import javax.swing.JFrame;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The learning window closes with the key Escape, and Enter presses «Learn».
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The learning window needs a screen")
class TheLearningWindowClosesWithEscapeTest {

    private static boolean ignoreStorage;

    @BeforeAll static void doNotTouchThePreferences() {
        ignoreStorage = UserPreference.IGNORE_STORAGE;
        UserPreference.IGNORE_STORAGE = true;
    }

    @AfterAll static void restoreThePreferences() {
        UserPreference.IGNORE_STORAGE = ignoreStorage;
    }

    @Test void escapeClosesTheWindow() throws Exception {
        JFrame owner = new JFrame();
        AtomicReference<LearningDialog> dialog = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> dialog.set(new LearningDialog(new ToolContext(owner, null, learned -> null))));
        // The window is modal: it is shown without waiting for it
        SwingUtilities.invokeLater(() -> dialog.get().setVisible(true));
        for (long end = System.currentTimeMillis() + 10_000;
             !dialog.get().isShowing() && System.currentTimeMillis() < end; ) {
            Thread.sleep(20);
        }
        SwingUtilities.invokeAndWait(() -> {
            try {
                var root = dialog.get().getRootPane();
                assertTrue(dialog.get().isShowing());
                assertEquals("Learn", root.getDefaultButton().getText());
                root.getActionForKeyStroke(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0))
                    .actionPerformed(new ActionEvent(root, ActionEvent.ACTION_PERFORMED, ""));
                assertFalse(dialog.get().isVisible());
            } finally {
                dialog.get().dispose();
                owner.dispose();
            }
        });
    }
}

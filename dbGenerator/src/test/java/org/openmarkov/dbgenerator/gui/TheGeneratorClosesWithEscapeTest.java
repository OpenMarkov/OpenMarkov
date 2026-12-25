/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.dbgenerator.gui;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIf;
import org.openmarkov.core.testTags.TestSpeed;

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
 * The case database generator closes with the key Escape, and Enter presses «Generate».
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The generator needs a screen")
class TheGeneratorClosesWithEscapeTest {

    @Test void escapeClosesTheWindow() throws Exception {
        JFrame owner = new JFrame();
        AtomicReference<DBGeneratorGUI> dialog = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> dialog.set(new DBGeneratorGUI(owner, null)));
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
                assertEquals("Generate", root.getDefaultButton().getText());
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

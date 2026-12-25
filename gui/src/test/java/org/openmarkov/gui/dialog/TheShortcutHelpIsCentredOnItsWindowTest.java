/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.dialog;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIf;
import org.openmarkov.core.testTags.TestSpeed;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import java.awt.Rectangle;
import java.awt.Window;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * «Shortcuts» opens in the centre of the main window, wherever that window is.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The help needs a screen")
class TheShortcutHelpIsCentredOnItsWindowTest {

    @Test void theHelpHasTheCentreOfTheMainWindow() throws Exception {
        AtomicReference<Rectangle> main = new AtomicReference<>();
        AtomicReference<Rectangle> help = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            JFrame frame = new JFrame();
            frame.setUndecorated(true);
            // Almost as high as the help, so that the help fits in the screen around it
            frame.setBounds(500, 150, 700, 600);
            frame.setVisible(true);
            SwingUtilities.invokeLater(() -> Stream.of(Window.getWindows())
                                                   .filter(ShortcutsBox.class::isInstance)
                                                   .filter(Window::isShowing)
                                                   .forEach(window -> {
                                                       main.set(frame.getBounds());
                                                       help.set(window.getBounds());
                                                       window.dispose();
                                                   }));
            new ShortcutsBox(frame); // returns when the help is closed
            frame.dispose();
        });
        assertEquals(main.get().getCenterX(), help.get().getCenterX(), 1.0);
        assertEquals(main.get().getCenterY(), help.get().getCenterY(), 1.0);
    }
}

/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.dialog;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIf;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.configuration.UserPreference;
import org.openmarkov.gui.window.MainGUI;
import org.openmarkov.gui.window.edition.networkEditorPanel.NetworkEditorPanel;
import org.openmarkov.gui.window.settings.SettingsDialog;

import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * «Propagation options» and «Settings» close with the key Escape; Enter presses «OK» in the first one, which opens in
 * the centre of the main window.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.MEDIUM)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The main window needs a screen")
class TheDialogsCloseWithEscapeTest {

    private static boolean ignoreStorage;

    @BeforeAll static void doNotTouchThePreferences() {
        ignoreStorage = UserPreference.IGNORE_STORAGE;
        UserPreference.IGNORE_STORAGE = true;
    }

    @AfterAll static void restoreThePreferences() {
        UserPreference.IGNORE_STORAGE = ignoreStorage;
    }

    @Test void theSettings() throws Exception {
        assertClosesWithEscape(() -> new SettingsDialog(MainGUI.INSTANCE));
    }

    @Test void thePropagationOptions() throws Exception {
        AtomicReference<NetworkEditorPanel> tab = new AtomicReference<>();
        ProbNet network = new ProbNet(BayesianNetworkType.getUniqueInstance());
        network.setName("network");
        SwingUtilities.invokeAndWait(() -> tab.set(
                MainGUI.INSTANCE.mainPanel.getMainPanelListenerAssistant().createNewFrame(network)));
        try {
            Supplier<JDialog> options = () -> new PropagationOptionsDialog(
                    MainGUI.INSTANCE, tab.get(), MainGUI.INSTANCE.mainPanel.getInferenceToolBar());
            assertClosesWithEscape(options);
            SwingUtilities.invokeAndWait(() -> {
                JDialog dialog = options.get();
                assertEquals("OK", dialog.getRootPane().getDefaultButton().getText());
                Point expected = new JDialog(MainGUI.INSTANCE) {{
                    setSize(dialog.getSize());
                    setLocationRelativeTo(MainGUI.INSTANCE);
                }}.getLocation();
                assertEquals(new Rectangle(expected, dialog.getSize()), dialog.getBounds());
                dialog.dispose();
            });
        } finally {
            SwingUtilities.invokeAndWait(() -> tab.get().close());
        }
    }

    private static void assertClosesWithEscape(Supplier<JDialog> window) throws Exception {
        AtomicReference<JDialog> dialog = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> dialog.set(window.get()));
        // The window is modal: it is shown without waiting for it
        SwingUtilities.invokeLater(() -> dialog.get().setVisible(true));
        for (long end = System.currentTimeMillis() + 10_000;
             !dialog.get().isShowing() && System.currentTimeMillis() < end; ) {
            Thread.sleep(20);
        }
        SwingUtilities.invokeAndWait(() -> {
            try {
                assertTrue(dialog.get().isShowing());
                var escape = KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0);
                var root = dialog.get().getRootPane();
                Object name = root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).get(escape);
                assertTrue(name != null, "Escape does nothing");
                root.getActionForKeyStroke(escape).actionPerformed(new ActionEvent(root, ActionEvent.ACTION_PERFORMED, ""));
                assertFalse(dialog.get().isVisible());
            } finally {
                dialog.get().dispose();
            }
        });
    }
}

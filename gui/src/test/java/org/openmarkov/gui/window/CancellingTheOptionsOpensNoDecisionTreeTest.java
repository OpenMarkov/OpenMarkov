/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.window;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIf;
import org.junit.jupiter.api.io.TempDir;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.configuration.UserPreference;
import org.openmarkov.gui.dialog.inference.common.InferenceOptionsDialog;
import org.openmarkov.gui.window.edition.networkEditorPanel.NetworkEditorPanel;

import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.Window;
import java.awt.event.WindowEvent;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Closing without OK the options of inference shown before the decision tree opens no tab.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.MEDIUM)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The main window needs a screen")
class CancellingTheOptionsOpensNoDecisionTreeTest {

    @Test void noTabIsOpened(@TempDir Path folder) throws Exception {
        boolean ignoreStorage = UserPreference.IGNORE_STORAGE;
        UserPreference.IGNORE_STORAGE = true;
        Path file = folder.resolve("MID-decision-in-a-cycle.pgmx");
        try (InputStream network = getClass().getResourceAsStream("/MID-decision-in-a-cycle.pgmx")) {
            Files.copy(network, file);
        }
        int[] cancelled = {0};
        try {
            SwingUtilities.invokeAndWait(() -> {
                Timer user = new Timer(50, _ -> cancelled[0] += cancelTheOptions());
                MainPanel mainPanel = MainGUI.INSTANCE.mainPanel;
                NetworkEditorPanel tab = null;
                try {
                    mainPanel.openNetwork(file.toString());
                    tab = mainPanel.getMainPanelListenerAssistant().getCurrentNetworkEditorPanel();
                    int tabs = mainPanel.getTabPanels().getTabCount();
                    user.start();

                    new InferenceHandler(mainPanel, null).showDecisionTree(tab);

                    assertEquals(tabs, mainPanel.getTabPanels().getTabCount());
                } catch (Exception e) {
                    throw new IllegalStateException(e);
                } finally {
                    user.stop();
                    if (tab != null) {
                        tab.close();
                    }
                }
            });
        } finally {
            UserPreference.IGNORE_STORAGE = ignoreStorage;
        }
        assertEquals(1, cancelled[0], "the options did not show");
    }

    /** Closes the options of inference, if they are open, with the cross of the window. */
    private static int cancelTheOptions() {
        for (Window window : Window.getWindows()) {
            if (window instanceof InferenceOptionsDialog && window.isShowing()) {
                window.dispatchEvent(new WindowEvent(window, WindowEvent.WINDOW_CLOSING));
                return 1;
            }
        }
        return 0;
    }
}

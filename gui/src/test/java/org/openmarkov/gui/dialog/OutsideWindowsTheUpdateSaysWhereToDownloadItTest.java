/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.dialog;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.DisabledIf;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.configuration.OperatingSystem;
import org.openmarkov.gui.configuration.UserPreference;
import org.openmarkov.java.swing.ComponentUtilities;

import javax.swing.JDialog;
import javax.swing.JEditorPane;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.Window;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * On a system other than Windows, an update found is announced with one window, which has a link to download it.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.MEDIUM)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The main window needs a screen")
class OutsideWindowsTheUpdateSaysWhereToDownloadItTest {

    @ParameterizedTest @EnumSource(value = OperatingSystem.class, mode = EnumSource.Mode.EXCLUDE, names = "WINDOWS")
    @Timeout(value = 1, unit = TimeUnit.MINUTES)
    void oneWindowWithTheLink(OperatingSystem system) throws Exception {
        boolean ignoreStorage = UserPreference.IGNORE_STORAGE;
        UserPreference.IGNORE_STORAGE = true;
        List<String> texts = new ArrayList<>();
        Timer closing = new Timer(50, _ -> closeTheDialog(texts));
        try {
            SwingUtilities.invokeAndWait(() -> {
                closing.start();
                UpdateHandler.askAndUpdate(system);
            });
        } finally {
            closing.stop();
            UserPreference.IGNORE_STORAGE = ignoreStorage;
        }

        assertEquals(1, texts.size(), texts.toString());
        assertTrue(texts.getFirst().contains("href=\"https://openmarkov.github.io/OpenMarkov/OpenMarkov.jar\""),
                   texts.getFirst());
    }

    private static void closeTheDialog(List<String> texts) {
        for (Window window : Window.getWindows()) {
            if (window instanceof JDialog dialog && dialog.isShowing()) {
                JEditorPane text = ComponentUtilities.findComponent(dialog, JEditorPane.class, _ -> true);
                texts.add(text == null ? dialog.getTitle() : text.getText());
                dialog.dispose();
                return;
            }
        }
    }
}

/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.window.decisiontree;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIf;
import org.junit.jupiter.api.io.TempDir;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.configuration.UserPreference;
import org.openmarkov.gui.localize.LocalizedMenuItem;
import org.openmarkov.gui.window.MainGUI;
import org.openmarkov.gui.window.edition.networkEditorPanel.NetworkEditorPanel;

import javax.swing.JMenuItem;
import javax.swing.SwingUtilities;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Each entry of the menu of the decision tree outside its rows can be chosen with a letter of its text, different from
 * those of the other entries. An entry without a letter in the string database has none.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.MEDIUM)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The main window needs a screen")
class EveryEntryOfTheTreeMenuHasItsLetterTest {

    private static boolean ignoreStorage;

    @BeforeAll static void doNotTouchThePreferences() {
        ignoreStorage = UserPreference.IGNORE_STORAGE;
        UserPreference.IGNORE_STORAGE = true;
    }

    @AfterAll static void restoreThePreferences() {
        UserPreference.IGNORE_STORAGE = ignoreStorage;
    }

    @Test void theLettersAreInTheTextsAndDifferent(@TempDir Path folder) throws Exception {
        Path file = folder.resolve("ID-decide-test.pgmx");
        try (InputStream network = getClass().getResourceAsStream("/ID-decide-test.pgmx")) {
            Files.copy(network, file);
        }
        SwingUtilities.invokeAndWait(() -> {
            NetworkEditorPanel tab = null;
            try {
                MainGUI.INSTANCE.mainPanel.openNetwork(file.toString());
                tab = MainGUI.INSTANCE.mainPanel.getMainPanelListenerAssistant().getCurrentNetworkEditorPanel();
                assertLettersAreInTheTextsAndDifferent(
                        new TreeContextualMenu(new DecisionTreeEditor(tab), null, null, false));
            } catch (Exception e) {
                throw new IllegalStateException(e);
            } finally {
                if (tab != null) {
                    tab.close();
                }
            }
        });
    }

    @Test void anEntryWithNoLetterInTheDatabaseHasNone() {
        assertEquals(0, new LocalizedMenuItem("An entry that nobody has written").getMnemonic());
    }

    private static void assertLettersAreInTheTextsAndDifferent(TreeContextualMenu menu) {
        Set<Integer> letters = new HashSet<>();
        for (var component : menu.getComponents()) {
            JMenuItem entry = (JMenuItem) component;
            assertTrue(entry.getText().toUpperCase().indexOf(entry.getMnemonic()) >= 0,
                       entry.getText() + ": " + (char) entry.getMnemonic());
            assertTrue(letters.add(entry.getMnemonic()), "repeated letter in " + entry.getText());
        }
        assertEquals(5, letters.size());
    }
}

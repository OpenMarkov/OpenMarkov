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
import org.junit.jupiter.api.io.TempDir;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.configuration.UserPreference;
import org.openmarkov.gui.window.MainGUI;
import org.openmarkov.gui.window.edition.networkEditorPanel.NetworkEditorPanel;

import javax.swing.JCheckBox;
import javax.swing.SwingUtilities;
import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * With the open network as model network, only its variables are learned; going back to «Do not use any model
 * network», all those of the database.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.MEDIUM)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The learning window needs a screen")
class WithoutModelNetworkEveryVariableIsLearnedTest {

    private static boolean ignoreStorage;

    @BeforeAll static void doNotTouchThePreferences() {
        ignoreStorage = UserPreference.IGNORE_STORAGE;
        UserPreference.IGNORE_STORAGE = true;
    }

    @AfterAll static void restoreThePreferences() {
        UserPreference.IGNORE_STORAGE = ignoreStorage;
    }

    @Test void theVariablesThatTheModelLacksAreLearnedAgain(@TempDir Path folder) throws Exception {
        File dataset = Files.writeString(folder.resolve("dataset.csv"), "A,B,C\nyes,no,yes\nno,yes,no\n").toFile();
        ProbNet model = new ProbNet(BayesianNetworkType.getUniqueInstance());
        model.setName("model");
        model.addNode(new Variable("A", "yes", "no"), NodeType.CHANCE);
        model.addNode(new Variable("B", "yes", "no"), NodeType.CHANCE);
        SwingUtilities.invokeAndWait(() -> {
            NetworkEditorPanel tab = MainGUI.INSTANCE.mainPanel.getMainPanelListenerAssistant().createNewFrame(model);
            LearningDialog dialog = new LearningDialog(MainGUI.INSTANCE.mainPanel.toolContext());
            try {
                Field databasePath = LearningDialog.class.getDeclaredField("databasePath");
                databasePath.setAccessible(true);
                databasePath.set(dialog, dataset.getAbsolutePath());
                Method loadCaseFile = LearningDialog.class.getDeclaredMethod("loadCaseFile", File.class);
                loadCaseFile.setAccessible(true);
                loadCaseFile.invoke(dialog, dataset);
                ModelNetTabPanel modelNetTab = (ModelNetTabPanel) LearningInTheWindow.field(dialog, "modelNetTabPanel");

                modelNetTab.fromOpenMarkovRadioButton.doClick();
                assertEquals(List.of("A", "B"), variablesToLearn(dialog));

                modelNetTab.noModelNetRadioButton.doClick();
                assertEquals(List.of("A", "B", "C"), variablesToLearn(dialog));
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            } finally {
                dialog.dispose();
                tab.closeWithoutAsking();
            }
        });
    }

    @SuppressWarnings("unchecked")
    private static List<String> variablesToLearn(LearningDialog dialog) {
        return ((List<JCheckBox>) LearningInTheWindow.field(dialog, "varSelectionCheckBoxes")).stream()
                .filter(JCheckBox::isSelected).map(JCheckBox::getText).toList();
    }
}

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
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.configuration.UserPreference;
import org.openmarkov.gui.window.MainGUI;
import org.openmarkov.gui.window.edition.networkEditorPanel.NetworkEditorPanel;
import org.openmarkov.learning.algorithm.em.EMAlgorithm;
import org.openmarkov.learning.gui.interactive.InteractiveLearningDialog;

import javax.swing.JButton;
import javax.swing.SwingUtilities;
import java.awt.Window;
import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * EM proposes no links, so «Learn» learns the tables at once, although «Interactive learning» is the option chosen when
 * the window opens.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.MEDIUM)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The learning window needs a screen")
class EMLearnsWithoutTheInteractiveWindowTest {

    private static boolean ignoreStorage;

    @BeforeAll static void doNotTouchThePreferences() {
        ignoreStorage = UserPreference.IGNORE_STORAGE;
        UserPreference.IGNORE_STORAGE = true;
    }

    @AfterAll static void restoreThePreferences() {
        UserPreference.IGNORE_STORAGE = ignoreStorage;
    }

    @Test void learnLearnsTheTables(@TempDir Path folder) throws Exception {
        File dataset = Files.writeString(folder.resolve("dataset.csv"), "A\nyes\nno\nno\nno\n").toFile();
        ProbNet model = new ProbNet();
        model.setName("model");
        Variable a = new Variable("A", "no", "yes");
        model.addNode(a, NodeType.CHANCE).setPotential(
                new TablePotential(List.of(a), PotentialRole.CONDITIONAL_PROBABILITY, new double[] {0.5, 0.5}));
        AtomicReference<double[]> learned = new AtomicReference<>();
        AtomicBoolean interactiveWindow = new AtomicBoolean();
        SwingUtilities.invokeAndWait(() -> {
            NetworkEditorPanel modelTab = MainGUI.INSTANCE.mainPanel.getMainPanelListenerAssistant().createNewFrame(model);
            LearningDialog dialog = new LearningDialog(MainGUI.INSTANCE.mainPanel.toolContext());
            try {
                load(dialog, dataset);
                ModelNetTabPanel modelNetTab = (ModelNetTabPanel) field(dialog, "modelNetTabPanel");
                modelNetTab.fromOpenMarkovRadioButton.doClick();
                modelNetTab.startFromModelNetCheckBox.setSelected(true);
                ((GeneralTabPanel) field(dialog, "generalTabPanel")).algorithmComboBox.setSelectedItem(EMAlgorithm.class);
                ((JButton) field(dialog, "learnButton")).doClick();
                NetworkEditorPanel learnedTab = MainGUI.INSTANCE.mainPanel.getMainPanelMenuAssistant()
                                                                          .getCurrentNetworkEditorPanel();
                learned.set(((TablePotential) learnedTab.getProbNet().getNode("A").getPotential()).getValues());
                interactiveWindow.set(Arrays.stream(Window.getWindows()).anyMatch(
                        window -> window instanceof InteractiveLearningDialog && window.isVisible()));
                learnedTab.close();
                modelTab.close();
            } catch (ReflectiveOperationException e) {
                throw new RuntimeException(e);
            } finally {
                dialog.dispose();
            }
        });
        assertFalse(interactiveWindow.get());
        // Three and one cases, plus the alpha of the window, 0.5, shared by the two states
        assertArrayEquals(new double[] {3.25 / 4.5, 1.25 / 4.5}, learned.get(), 1e-12);
    }

    /** Loads the dataset as the window does once the user has chosen its file. */
    private static void load(LearningDialog dialog, File dataset) throws ReflectiveOperationException {
        for (var entry : List.of(List.of("databasePath", dataset.getAbsolutePath()),
                                 List.of("databaseName", dataset.getName()))) {
            Field field = LearningDialog.class.getDeclaredField(entry.getFirst());
            field.setAccessible(true);
            field.set(dialog, entry.getLast());
        }
        Method loadCaseFile = LearningDialog.class.getDeclaredMethod("loadCaseFile", File.class);
        loadCaseFile.setAccessible(true);
        loadCaseFile.invoke(dialog, dataset);
    }

    private static Object field(LearningDialog dialog, String name) throws ReflectiveOperationException {
        Field field = LearningDialog.class.getDeclaredField(name);
        field.setAccessible(true);
        return field.get(dialog);
    }
}

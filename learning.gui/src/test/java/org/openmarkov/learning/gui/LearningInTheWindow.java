/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.learning.gui;

import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.gui.toolplugin.ToolContext;
import org.openmarkov.gui.window.MainGUI;
import org.openmarkov.gui.window.edition.networkEditorPanel.NetworkEditorPanel;
import org.openmarkov.learning.algorithm.hillclimbing.HillClimbingAlgorithm;
import org.openmarkov.learning.core.algorithm.LearningAlgorithm;
import org.openmarkov.java.swing.ComponentUtilities;
import org.openmarkov.learning.gui.interactive.InteractiveLearningDialog;
import org.openmarkov.learning.metric.Metric;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.SwingUtilities;
import java.awt.Window;
import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Learns with hill climbing in the learning window, as a user does, for the tests of the interactive learning.
 *
 * @author Manuel Arias
 */
final class LearningInTheWindow {
    private LearningInTheWindow() {
    }

    /** Writes 1000 cases of A, B, C and D, where B depends on A and C on B, and shows the main window. */
    static File prepare(Path folder) throws Exception {
        Random random = new Random(1);
        StringBuilder cases = new StringBuilder("A,B,C,D\n");
        for (int i = 0; i < 1000; i++) {
            boolean a = random.nextDouble() < 0.3;
            boolean b = random.nextDouble() < (a ? 0.9 : 0.2);
            boolean c = random.nextDouble() < (b ? 0.8 : 0.1);
            boolean d = random.nextDouble() < 0.5;
            cases.append(a ? "yes" : "no").append(',').append(b ? "yes" : "no").append(',')
                 .append(c ? "yes" : "no").append(',').append(d ? "yes" : "no").append('\n');
        }
        // The dialog of the proposals is placed beside the main window
        SwingUtilities.invokeAndWait(() -> MainGUI.INSTANCE.setVisible(true));
        return Files.writeString(folder.resolve("dataset.csv"), cases).toFile();
    }

    /** Writes 10,000 cases of the given number of variables, each of which is usually equal to the one before. */
    static File aChainOf(int variables, Path folder) throws Exception {
        Random random = new Random(1);
        StringBuilder cases = new StringBuilder("V0");
        for (int i = 1; i < variables; i++) {
            cases.append(",V").append(i);
        }
        for (int row = 0; row < 10_000; row++) {
            boolean value = random.nextBoolean();
            cases.append('\n').append(value ? "yes" : "no");
            for (int i = 1; i < variables; i++) {
                value ^= random.nextDouble() < 0.1;
                cases.append(value ? ",yes" : ",no");
            }
        }
        return Files.writeString(folder.resolve("chain.csv"), cases.append('\n')).toFile();
    }

    /** Presses «Stop» in the window with the progress, if it is shown. */
    static boolean pressStop() {
        for (Window window : Window.getWindows()) {
            if (window instanceof JDialog dialog && dialog.isShowing() && "longTaskDialog".equals(dialog.getName())) {
                ComponentUtilities.findComponent(dialog.getContentPane(), JButton.class,
                                                 button -> "stopLongTaskButton".equals(button.getName())).doClick();
                return true;
            }
        }
        return false;
    }

    /** Learns in the window with no model network and returns the learned network. */
    static ProbNet learn(File dataset, boolean automatic) throws Exception {
        AtomicReference<ProbNet> learned = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            NetworkEditorPanel tab = startLearning(dataset, automatic);
            learned.set(tab.getProbNet());
            close(tab);
        });
        return learned.get();
    }

    /** Presses «Learn» in a new learning window and returns the tab of the learned network. */
    static NetworkEditorPanel startLearning(File dataset, boolean automatic) {
        return startLearning(dataset, automatic, HillClimbingAlgorithm.class, MainGUI.INSTANCE.mainPanel.toolContext());
    }

    /** Presses «Learn» in a new learning window, opened with {@code context}, and returns the tab of the network. */
    static NetworkEditorPanel startLearning(File dataset, boolean automatic,
                                            Class<? extends LearningAlgorithm> algorithm, ToolContext context) {
        LearningDialog dialog = new LearningDialog(context);
        try {
            for (var entry : List.of(List.of("databasePath", dataset.getAbsolutePath()),
                                     List.of("databaseName", dataset.getName()))) {
                Field field = LearningDialog.class.getDeclaredField(entry.getFirst());
                field.setAccessible(true);
                field.set(dialog, entry.getLast());
            }
            Method loadCaseFile = LearningDialog.class.getDeclaredMethod("loadCaseFile", File.class);
            loadCaseFile.setAccessible(true);
            loadCaseFile.invoke(dialog, dataset);
            ((ModelNetTabPanel) field(dialog, "modelNetTabPanel")).noModelNetRadioButton.doClick();
            GeneralTabPanel general = (GeneralTabPanel) field(dialog, "generalTabPanel");
            general.algorithmComboBox.setSelectedItem(algorithm);
            (automatic ? general.automaticLearningRadioButton : general.interactiveLearningRadioButton).doClick();
            ((JButton) field(dialog, "learnButton")).doClick();
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        } finally {
            dialog.dispose();
        }
        return MainGUI.INSTANCE.mainPanel.getMainPanelMenuAssistant().getCurrentNetworkEditorPanel();
    }

    /** Closes the tab without asking whether to save the learned network. */
    static void close(NetworkEditorPanel tab) {
        tab.closeWithoutAsking();
    }

    /** The dialog of the proposals opened last. */
    static InteractiveLearningDialog interactiveDialog() {
        return (InteractiveLearningDialog) Arrays.stream(Window.getWindows())
                                                 .filter(w -> w instanceof InteractiveLearningDialog && w.isVisible())
                                                 .reduce((first, second) -> second).orElseThrow();
    }

    static JButton button(InteractiveLearningDialog dialog, String name) {
        return (JButton) field(dialog, name);
    }

    static Object field(Object object, String name) {
        try {
            Field field = object.getClass().getDeclaredField(name);
            field.setAccessible(true);
            return field.get(object);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }

    /** The listeners of the network that belong to the learning: the algorithm, its metric and the dialog. */
    static String learningListeners(ProbNet net) {
        return net.getPNESupport().getListeners().stream()
                  .filter(listener -> listener instanceof Metric || listener instanceof LearningAlgorithm
                                      || listener instanceof InteractiveLearningDialog)
                  .map(listener -> listener.getClass().getSimpleName()).toList().toString();
    }

    static String links(ProbNet net) {
        return net.getLinks().stream().map(link -> link.getFrom().getName() + "->" + link.getTo().getName())
                  .sorted().toList().toString();
    }

    /** The links and the tables of the network, by node, in a fixed order. */
    static String describe(ProbNet net) {
        return links(net) + net.getNodes().stream().sorted(Comparator.comparing(Node::getName))
                               .map(node -> node.getName() + Arrays.toString(
                                       ((TablePotential) node.getPotentials().getFirst()).getValues()))
                               .toList();
    }
}

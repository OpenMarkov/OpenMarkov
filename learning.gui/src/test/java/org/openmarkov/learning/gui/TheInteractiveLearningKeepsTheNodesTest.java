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
import org.openmarkov.core.action.base.linkEdits.AddLinkEdit;
import org.openmarkov.core.action.base.linkEdits.RemoveLinkEdit;
import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.exception.UnrecoverableException;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.Point2D;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.constraint.FixedNodes;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.configuration.UserPreference;
import org.openmarkov.gui.window.MainGUI;
import org.openmarkov.gui.window.edition.networkEditorPanel.EditorInputHandler;
import org.openmarkov.gui.window.edition.networkEditorPanel.NetworkEditorPanel;
import org.openmarkov.learning.gui.interactive.InteractiveLearningDialog;

import javax.swing.JTable;
import javax.swing.SwingUtilities;
import java.io.File;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.openmarkov.learning.gui.LearningInTheWindow.button;
import static org.openmarkov.learning.gui.LearningInTheWindow.close;
import static org.openmarkov.learning.gui.LearningInTheWindow.field;
import static org.openmarkov.learning.gui.LearningInTheWindow.interactiveDialog;
import static org.openmarkov.learning.gui.LearningInTheWindow.startLearning;

/**
 * While the dialog of the interactive learning is open, the editor refuses to add nodes to the network and to remove
 * them from it, with a message that says why, and admits changes in the links. Once it is closed, it admits both.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.MEDIUM)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The learning window needs a screen")
class TheInteractiveLearningKeepsTheNodesTest {
    private static boolean ignoreStorage;
    private static boolean mainWindowShown;
    private static File dataset;

    @BeforeAll static void prepare(@TempDir Path folder) throws Exception {
        ignoreStorage = UserPreference.IGNORE_STORAGE;
        UserPreference.IGNORE_STORAGE = true;
        mainWindowShown = MainGUI.INSTANCE.isVisible();
        dataset = LearningInTheWindow.prepare(folder);
    }

    @AfterAll static void restore() throws Exception {
        UserPreference.IGNORE_STORAGE = ignoreStorage;
        SwingUtilities.invokeAndWait(() -> MainGUI.INSTANCE.setVisible(mainWindowShown));
    }

    @Test void nodesAreNeitherAddedNorRemovedUntilTheDialogIsClosed() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            NetworkEditorPanel tab = startLearning(dataset, false);
            try {
                ProbNet net = tab.getProbNet();
                InteractiveLearningDialog dialog = interactiveDialog();
                apply(dialog);
                Node withParents = net.getNodes().stream().filter(node -> !node.getParents().isEmpty()).findFirst()
                                      .orElseThrow();
                List<String> names = names(net);
                int links = net.getLinks().size();

                assertInstanceOf(ConstraintViolatedException.CannotRemoveNodeWhileLearning.class,
                                 refusal(() -> remove(tab, withParents)));
                assertInstanceOf(ConstraintViolatedException.CannotAddNodeWhileLearning.class,
                                 refusal(() -> create(tab)));
                assertEquals(names, names(net));
                assertEquals(links, net.getLinks().size());

                changeALink(net);
                apply(dialog);
                button(dialog, "btnRun").doClick();

                assertFalse(net.hasConstraintOfClass(FixedNodes.class));
                create(tab);
                remove(tab, withParents);
                assertEquals(names.size(), net.getNumNodes());
                assertFalse(names(net).contains(withParents.getName()));
            } finally {
                close(tab);
            }
        });
    }

    private static void apply(InteractiveLearningDialog dialog) {
        ((JTable) field(dialog, "editionsTable")).setRowSelectionInterval(0, 0);
        button(dialog, "btnEdit").doClick();
    }

    private static void changeALink(ProbNet net) {
        try {
            new AddLinkEdit(net, net.getVariable("A"), net.getVariable("D"), true).executeEdit();
            new RemoveLinkEdit(net, net.getVariable("A"), net.getVariable("D"), true).executeEdit();
        } catch (DoEditException e) {
            throw new AssertionError(e);
        }
    }

    private static void create(NetworkEditorPanel tab) {
        EditorInputHandler.createNode(tab.getProbNet(), NodeType.CHANCE, new Point2D.Double(300, 300), tab);
    }

    private static void remove(NetworkEditorPanel tab, Node node) {
        tab.getVisualNetwork().setSelectedAllObjects(false);
        tab.getVisualNetwork().setSelectionOfElement(tab.getVisualNetwork().getVisualNodeOf(node), true);
        tab.getVisualNetwork().removeSelectedObjects();
    }

    /** The constraint that refuses {@code edit}, which the user sees as an expected error. */
    private static Throwable refusal(Runnable edit) {
        Throwable failure = assertThrows(UnrecoverableException.class, edit::run).getCause();
        assertTrue(failure instanceof DoEditException.CannotDoEditException, failure.toString());
        return failure.getCause();
    }

    private static List<String> names(ProbNet net) {
        return net.getNodes().stream().map(Node::getName).toList();
    }
}

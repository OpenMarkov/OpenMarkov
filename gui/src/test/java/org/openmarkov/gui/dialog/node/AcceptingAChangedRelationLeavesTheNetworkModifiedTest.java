/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.dialog.node;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIf;
import org.openmarkov.core.action.base.PNESupport;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.configuration.UserPreference;

import javax.swing.JFrame;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.text.JTextComponent;
import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * After a number of the table of a relation is changed and the editor is accepted, the network is modified until the
 * change is undone.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The editor of a relation needs a screen")
class AcceptingAChangedRelationLeavesTheNetworkModifiedTest {

    @Test void theNetworkIsModifiedAfterOkAndNotAfterUndoingIt() throws Exception {
        ProbNet net = new ProbNet(BayesianNetworkType.getUniqueInstance());
        Variable x = new Variable("X", "no", "yes");
        Node node = net.addNode(x, NodeType.CHANCE);
        node.setPotential(new TablePotential(List.of(x), PotentialRole.CONDITIONAL_PROBABILITY, new double[] { 0.9, 0.1 }));
        PNESupport history = net.getPNESupport();
        assertFalse(history.networkIsModified());

        writeInTheTableAndAccept("0.5", node);

        assertArrayEquals(new double[] { 0.5, 0.5 }, ((TablePotential) node.getPotential()).getValues(), 1e-9);
        assertTrue(history.networkIsModified());

        history.undo();
        assertArrayEquals(new double[] { 0.9, 0.1 }, ((TablePotential) node.getPotential()).getValues(), 1e-9);
        assertFalse(history.networkIsModified());

        history.redo();
        assertTrue(history.networkIsModified());
    }

    /** Writes {@code number} in the first cell of the editor of the relation of {@code node} and accepts it. */
    private static void writeInTheTableAndAccept(String number, Node node) throws Exception {
        boolean ignoreStorage = UserPreference.IGNORE_STORAGE;
        UserPreference.IGNORE_STORAGE = true;
        AtomicReference<Exception> failure = new AtomicReference<>();
        try {
            SwingUtilities.invokeAndWait(() -> {
                JFrame frame = new JFrame();
                try {
                    PotentialEditPanel editor = new PotentialEditPanel(node, false, true);
                    frame.add(editor);
                    frame.pack();
                    writeInTheFirstNumber(number, editor);
                    editor.commitChanges();
                } catch (Exception e) {
                    failure.set(e);
                } finally {
                    frame.dispose();
                }
            });
        } finally {
            UserPreference.IGNORE_STORAGE = ignoreStorage;
        }
        assertNull(failure.get());
    }

    private static void writeInTheFirstNumber(String number, Container editor) {
        for (JTable table : tablesOf(editor)) {
            for (int row = 0; row < table.getRowCount(); row++) {
                for (int column = 0; column < table.getColumnCount(); column++) {
                    if (table.isCellEditable(row, column) && table.editCellAt(row, column)) {
                        ((JTextComponent) table.getEditorComponent()).setText(number);
                        table.getCellEditor().stopCellEditing();
                        return;
                    }
                }
            }
        }
        throw new AssertionError("The editor has no cell to write in");
    }

    private static List<JTable> tablesOf(Container container) {
        List<JTable> tables = new ArrayList<>();
        for (Component component : container.getComponents()) {
            if (component instanceof JTable table) {
                tables.add(table);
            }
            if (component instanceof Container inner) {
                tables.addAll(tablesOf(inner));
            }
        }
        return tables;
    }
}

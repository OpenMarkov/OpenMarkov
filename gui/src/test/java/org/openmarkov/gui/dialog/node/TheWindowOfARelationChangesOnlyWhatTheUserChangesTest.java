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
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.DeltaPotential;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.WeibullHazardPotential;
import org.openmarkov.core.model.network.type.MIDType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.dialog.common.PotentialPanel;

import javax.swing.AbstractButton;
import javax.swing.JComboBox;
import javax.swing.JScrollBar;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.text.JTextComponent;
import java.awt.Component;
import java.awt.Container;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The window of a relation that can only be seen lets the user change nothing and leaves nothing behind when it closes,
 * and the one that edits it changes nothing by itself.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The window needs a screen")
class TheWindowOfARelationChangesOnlyWhatTheUserChangesTest {

    private final ProbNet net = new ProbNet(MIDType.getUniqueInstance());
    private final Variable age = new Variable("Age", false, 40, 100, true, 0.01);
    private final Variable failure = new Variable("Failure", "no", "yes");
    private final Variable cough = new Variable("Cough", "no", "yes");
    private final Node ageNode = net.addNode(age, NodeType.CHANCE);
    private final Node failureNode = net.addNode(failure, NodeType.CHANCE);
    private final Node coughNode = net.addNode(cough, NodeType.CHANCE);

    TheWindowOfARelationChangesOnlyWhatTheUserChangesTest() {
        net.addLink(failureNode, coughNode, true);
        net.addLink(ageNode, failureNode, true);
        failureNode.setPotential(new WeibullHazardPotential(new ArrayList<>(List.of(failure, age)),
                                                            PotentialRole.CONDITIONAL_PROBABILITY));
        coughNode.setPotential(new TablePotential(List.of(cough, failure), PotentialRole.CONDITIONAL_PROBABILITY,
                                                  new double[]{0.9, 0.1, 0.6, 0.4}));
        ageNode.setPotential(new DeltaPotential(List.of(age), PotentialRole.CONDITIONAL_PROBABILITY, 70));
        net.getPNESupport().setWithUndo(true);
    }

    @Test void theControlsOfAReadOnlyWindowAreTurnedOff() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            PotentialEditDialog window = open(failureNode, true);
            Container panel = relationIn(window);
            assertFalse(all(JTable.class, panel).isEmpty());
            for (JTable table : all(JTable.class, panel)) {
                for (int row = 0; row < table.getRowCount(); row++) {
                    for (int column = 0; column < table.getColumnCount(); column++) {
                        doubleClick(table, row, column);
                        assertFalse(table.isEditing());
                    }
                }
                assertEquals(-1, table.getSelectedRow());
            }
            assertTrue(all(AbstractButton.class, panel).stream().anyMatch(button -> button.getText().equals("Add")));
            all(AbstractButton.class, panel).forEach(button -> assertFalse(button.isEnabled(), button.toString()));
            all(JComboBox.class, panel).forEach(list -> assertFalse(list.isEnabled(), list.toString()));
            all(JSpinner.class, panel).forEach(number -> assertFalse(number.isEnabled(), number.toString()));
            all(JTextComponent.class, panel).forEach(text -> assertFalse(text.isEditable() && text.isEnabled(), text.toString()));
            window.dispose();

            PotentialEditDialog editor = open(failureNode, false);
            Container edited = relationIn(editor);
            all(JTable.class, edited).forEach(table -> assertTrue(table.isEnabled()));
            assertTrue(all(AbstractButton.class, edited).stream()
                               .anyMatch(button -> button.getText().equals("Add") && button.isEnabled()));
            editor.getPotentialEditPanel().uncommitChanges();
            editor.dispose();
        });
    }

    @Test void aClosedWindowDoesNotListenToTheEditsOfTheNetwork() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var listeners = List.copyOf(net.getPNESupport().getListeners());
            for (boolean readOnly : new boolean[]{true, false}) {
                PotentialEditDialog window = open(coughNode, readOnly);
                assertEquals(listeners.size() + 1, net.getPNESupport().getListeners().size());
                window.getOKButton().doClick();
                assertEquals(listeners, List.copyOf(net.getPNESupport().getListeners()));
            }
        });
    }

    @Test void aFixedValueOutsideItsIntervalIsKept() throws Exception {
        Potential neverDiagnosed = new DeltaPotential(List.of(age), PotentialRole.CONDITIONAL_PROBABILITY, 0);
        ageNode.setPotential(neverDiagnosed);
        SwingUtilities.invokeAndWait(() -> {
            PotentialEditDialog window = open(ageNode, false);
            assertEquals(0.0, all(JSpinner.class, relationIn(window)).getFirst().getValue());
            window.getOKButton().doClick();

            assertSame(neverDiagnosed, ageNode.getPotentials().getFirst());
            assertFalse(net.getPNESupport().getCanUndo());

            window = open(ageNode, false);
            all(JSpinner.class, relationIn(window)).getFirst().setValue(55.0);
            window.getOKButton().doClick();

            assertEquals(55, ((DeltaPotential) ageNode.getPotentials().getFirst()).getNumericValue());
            assertTrue(net.getPNESupport().getCanUndo());
        });
    }

    private static PotentialEditDialog open(Node node, boolean readOnly) {
        try {
            PotentialEditDialog window = new PotentialEditDialog(null, node, readOnly);
            window.addNotify();
            return window;
        } catch (Exception failure) {
            throw new IllegalStateException(failure);
        }
    }

    private static void doubleClick(JTable table, int row, int column) {
        var cell = table.getCellRect(row, column, false);
        for (int id : new int[]{MouseEvent.MOUSE_PRESSED, MouseEvent.MOUSE_RELEASED, MouseEvent.MOUSE_CLICKED}) {
            table.dispatchEvent(new MouseEvent(table, id, 0, MouseEvent.BUTTON1_DOWN_MASK, cell.x + 2, cell.y + 2, 2,
                                               false, MouseEvent.BUTTON1));
        }
    }

    private static Container relationIn(PotentialEditDialog window) {
        return all(PotentialPanel.class, window.getPotentialEditPanel()).getFirst();
    }

    private static <T> List<T> all(Class<T> type, Component component) {
        List<T> found = new ArrayList<>();
        if (type.isInstance(component)) {
            found.add(type.cast(component));
        }
        if (component instanceof Container container && !(component instanceof JComboBox) && !(component instanceof JSpinner)) {
            for (Component inner : container.getComponents()) {
                if (!(inner instanceof JScrollBar)) {
                    found.addAll(all(type, inner));
                }
            }
        }
        return found;
    }
}

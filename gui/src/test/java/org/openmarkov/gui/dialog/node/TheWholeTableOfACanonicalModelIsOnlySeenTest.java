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
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.canonical.MaxPotential;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.component.ValuesTable;
import org.openmarkov.gui.dialog.common.ICIPotentialsTablePanel;

import javax.swing.JFrame;
import javax.swing.JTable;
import javax.swing.MenuSelectionManager;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Container;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The relation of a canonical model shows its parameters or its whole table, one at a time and filling the panel. The
 * whole table is only seen: it has no menu of the uncertainty and its cells are not edited.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The window needs a screen")
class TheWholeTableOfACanonicalModelIsOnlySeenTest {

    private final ProbNet net = new ProbNet(BayesianNetworkType.getUniqueInstance());
    private JFrame window;
    private ICIPotentialsTablePanel panel;
    private ICIOptionsPanel options;

    private void open() {
        Variable fever = new Variable("Fever", "no", "yes");
        Variable flu = new Variable("Flu", "no", "yes");
        Node feverNode = net.addNode(fever, NodeType.CHANCE);
        Node fluNode = net.addNode(flu, NodeType.CHANCE);
        net.addLink(fluNode, feverNode, true);
        fluNode.setPotential(new TablePotential(List.of(flu), PotentialRole.CONDITIONAL_PROBABILITY, new double[]{0.9, 0.1}));
        MaxPotential max = new MaxPotential(List.of(fever, flu));
        max.setNoisyParameters(flu, new double[]{1, 0, 0.2, 0.8});
        max.setLeakyParameters(new double[]{0.99, 0.01});
        feverNode.setPotential(max);
        panel = new ICIPotentialsTablePanel(feverNode);
        options = all(ICIOptionsPanel.class, panel).getFirst();
        window = new JFrame();
        window.add(panel);
        window.setSize(600, 300);
        window.setVisible(true);
    }

    @Test void theTwoViewsTakeTurnsInTheCentreOfThePanel() throws Exception {
        inTheWindow(() -> {
            Component parameters = panel.getValuesTableScrollPane();
            int listeners = net.getPNESupport().getListeners().size();
            for (int turn = 0; turn < 3; turn++) {
                options.getJRadioButtonTPC().doClick();
                assertTrue(centre() instanceof ValuesTable && centre() != parameters);
                assertEquals(2, panel.getComponentCount());

                options.getJRadioButtonCanonical().doClick();
                assertSame(parameters, centre());
                assertEquals(2, panel.getComponentCount());
                assertEquals(listeners, net.getPNESupport().getListeners().size());
            }

            for (int height : new int[]{500, 350}) {
                window.setSize(600, height);
                window.validate();
                assertEquals(panel.getHeight() - options.getHeight(), parameters.getHeight());
            }
        });
    }

    @Test void theWholeTableHasNoMenuAndItsCellsAreNotEdited() throws Exception {
        inTheWindow(() -> {
            options.getJRadioButtonTPC().doClick();
            window.validate();

            List<JTable> tables = all(JTable.class, centre());
            assertFalse(tables.isEmpty());
            for (JTable table : tables) {
                for (int row = 0; row < table.getRowCount(); row++) {
                    for (int column = 0; column < table.getColumnCount(); column++) {
                        assertFalse(table.editCellAt(row, column), row + " " + column);
                        rightClick(table, row, column);
                        assertEquals(List.of(), Arrays.asList(MenuSelectionManager.defaultManager().getSelectedPath()));
                    }
                }
            }
        });
    }

    private Component centre() {
        return ((BorderLayout) panel.getLayout()).getLayoutComponent(BorderLayout.CENTER);
    }

    private static void rightClick(JTable table, int row, int column) {
        var cell = table.getCellRect(row, column, false);
        for (int id : new int[]{MouseEvent.MOUSE_PRESSED, MouseEvent.MOUSE_RELEASED, MouseEvent.MOUSE_CLICKED}) {
            table.dispatchEvent(new MouseEvent(table, id, 0, MouseEvent.BUTTON3_DOWN_MASK, cell.x + 2, cell.y + 2, 1,
                                               true, MouseEvent.BUTTON3));
        }
    }

    private void inTheWindow(Runnable check) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            open();
            try {
                window.validate();
                check.run();
            } finally {
                MenuSelectionManager.defaultManager().clearSelectedPath();
                window.dispose();
            }
        });
    }

    private static <T> List<T> all(Class<T> type, Component component) {
        List<T> found = new ArrayList<>();
        if (type.isInstance(component)) {
            found.add(type.cast(component));
        }
        if (component instanceof Container container) {
            for (Component inner : container.getComponents()) {
                found.addAll(all(type, inner));
            }
        }
        return found;
    }
}

/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.dialog.common;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.action.core.UncertainValuesEdit;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.modelUncertainty.UncertainValue;
import org.openmarkov.core.model.network.potential.ExactDistrPotential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.testTags.TestSpeed;

import javax.swing.JTable;
import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The panel of a numeric chance node with parents whose relation is a table of values shows a number for each
 * configuration of the parents, which can be changed, and knows which of them have uncertainty.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class TheTableOfValuesOfANumericChanceNodeOpensTest {

    private final Variable x = new Variable("X");
    private final Variable p = new Variable("P", "p0", "p1");
    private final Variable q = new Variable("Q", "q0", "q1", "q2");
    private Node node;

    @BeforeEach void aNodeWithTwoParents() {
        ProbNet net = new ProbNet(BayesianNetworkType.getUniqueInstance());
        node = net.addNode(x, NodeType.CHANCE);
        net.addLink(net.addNode(p, NodeType.CHANCE), node, true);
        net.addLink(net.addNode(q, NodeType.CHANCE), node, true);
        node.setPotential(new ExactDistrPotential(List.of(x, p, q), PotentialRole.CONDITIONAL_PROBABILITY,
                                                  new double[] { 100, 101, 102, 103, 104, 105 }));
    }

    @Test void eachColumnIsOneConfigurationOfTheParents() throws Exception {
        TablePotentialPanel panel = new TablePotentialPanel(node, null);

        JTable values = values(panel);
        assertEquals(6, values.getColumnCount());
        for (int column = 0; column < 6; column++) {
            EvidenceCase configuration = panel.getConfiguration(column + 1);
            assertEquals(List.of(p, q), configuration.getVariables());
            assertEquals(values.getValueAt(0, column), configuration.getFinding(p).getState());
            assertEquals(values.getValueAt(1, column), configuration.getFinding(q).getState());
            assertEquals(100.0 + configuration.getState(p) + 2 * configuration.getState(q), values.getValueAt(2, column));
        }
    }

    @Test void aNumberCanBeChanged() throws Exception {
        values(new TablePotentialPanel(node, null)).setValueAt("-7.5", 2, 1);

        assertArrayEquals(new double[] { 100, 101, -7.5, 103, 104, 105 },
                          ((ExactDistrPotential) node.getPotential()).getValues());
    }

    @Test void theColumnWithUncertaintyIsMarked() throws Exception {
        new UncertainValuesEdit(node, List.of(new UncertainValue(102.0)), List.of(102.0), 2, 2, false).executeEdit();

        assertArrayEquals(new boolean[] { false, true, false, false, false, false },
                          new TablePotentialPanel(node, null).uncertaintyInColumns);
    }

    /** The part of the table with the states of the parents and the numbers. */
    private static JTable values(TablePotentialPanel panel) {
        return tables(panel.getValuesTable(), new ArrayList<>()).stream()
                .filter(table -> table.getColumnCount() == 6).findFirst().orElseThrow();
    }

    private static List<JTable> tables(Container container, List<JTable> found) {
        for (Component component : container.getComponents()) {
            if (component instanceof JTable table) {
                found.add(table);
            } else if (component instanceof Container inner) {
                tables(inner, found);
            }
        }
        return found;
    }
}

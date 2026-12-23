/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.integrationTests.gui;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIf;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.dialog.node.PotentialEditPanel;
import org.openmarkov.io.probmodel.reader.PGMXReader;

import javax.swing.JComboBox;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.net.URL;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

/**
 * In a node of finite states whose relation is a «Cycle length shift», choosing «Table of probabilities» in the
 * selector of the relation type gives the node a uniform table on itself and its parent.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The panel needs a display")
class ChoosingATableForACycleLengthShiftGivesAUniformTableTest {

    private static JComboBox<?> relationType(Container container) {
        for (Component component : container.getComponents()) {
            if (component instanceof JComboBox<?> comboBox && "jComboBoxRelationType".equals(comboBox.getName())) {
                return comboBox;
            }
            if (component instanceof Container inner) {
                JComboBox<?> comboBox = relationType(inner);
                if (comboBox != null) {
                    return comboBox;
                }
            }
        }
        return null;
    }

    @Test void theNodeGetsAUniformTable() throws Exception {
        URL url = getClass().getResource("/networks_for_every_potential/Dynamic-LIMID-every-potential.pgmx");
        Node node = new PGMXReader().read(url).probNet().getNode("CycleLengthShift [1]");

        SwingUtilities.invokeAndWait(() -> {
            try {
                relationType(new PotentialEditPanel(node, false, false)).setSelectedItem(TablePotential.class);
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        });

        TablePotential table = assertInstanceOf(TablePotential.class, node.getPotential());
        assertEquals(List.of("CycleLengthShift [1]", "CycleLengthShift_Parent1 [0]"),
                     table.getVariables().stream().map(Variable::getName).toList());
        assertArrayEquals(new double[]{0.5, 0.5, 0.5, 0.5}, table.getValues());
    }
}

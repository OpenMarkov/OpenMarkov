/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.integrationTests.gui;

import networks.Networks;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIf;
import org.openmarkov.core.action.core.SetPotentialVariablesEdit;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.UniformPotential;
import org.openmarkov.core.model.network.potential.UnivariateDistrPotential;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.action.AugmentedPotentialValueEdit;
import org.openmarkov.gui.dialog.node.PotentialEditPanel;
import org.openmarkov.io.probmodel.reader.PGMXReader;

import javax.swing.JComboBox;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * In the editor of the relation of a node, the user chooses another relation type, makes one more change and
 * presses «Cancel»: the node keeps the relation it had, with its numbers, and no other.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The panel needs a display")
class CancellingTheRelationEditorGivesTheRelationBackTest {

    private interface Steps {
        void on(PotentialEditPanel panel, JComboBox<?> relationType) throws Exception;
    }

    private static Node node(String file, String name) throws Exception {
        URL url = Networks.getNetworks().filter(network -> network.getPath().endsWith(file)).findFirst().orElseThrow();
        return new PGMXReader().read(url).probNet().getNode(name);
    }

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

    private static void choose(JComboBox<?> relationType, Class<? extends Potential> type) {
        relationType.setSelectedItem(type);
        assertSame(type, relationType.getSelectedItem());
    }

    /** Opens the editor of the relation of {@code node}, does {@code steps} and presses «Cancel». */
    private static void editAndCancel(Node node, Steps steps) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            try {
                PotentialEditPanel panel = new PotentialEditPanel(node, false, false);
                steps.on(panel, relationType(panel));
                panel.uncommitChanges();
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        });
    }

    @Test void afterChoosingAnotherTypeAndReorderingTheParents() throws Exception {
        Node dyspnea = node("/bn/BN-asia.pgmx", "Dyspnea");
        Potential before = dyspnea.getPotential();
        double[] numbers = ((TablePotential) before).getValues().clone();

        editAndCancel(dyspnea, (panel, relationType) -> {
            choose(relationType, UniformPotential.class);
            choose(relationType, TablePotential.class);
            List<Variable> reordered = new ArrayList<>(dyspnea.getPotential().getVariables());
            Collections.swap(reordered, 1, 2);
            new SetPotentialVariablesEdit(dyspnea, reordered).executeEdit();
        });

        assertEquals(1, dyspnea.getPotentials().size());
        assertSame(before, dyspnea.getPotential());
        assertArrayEquals(numbers, ((TablePotential) dyspnea.getPotential()).getValues());
    }

    @Test void afterChoosingADistributionForAUtility() throws Exception {
        Node cost = node("/ID-CEA-minimal-1-0.pgmx", "Cost");
        Potential before = cost.getPotential();

        editAndCancel(cost, (panel, relationType) -> {
            choose(relationType, UnivariateDistrPotential.class);
            new AugmentedPotentialValueEdit(cost, "Gamma").executeEdit();
        });

        assertEquals(1, cost.getPotentials().size());
        assertSame(before, cost.getPotential());
    }
}

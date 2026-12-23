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
import org.openmarkov.core.model.network.modelUncertainty.ComplementFunction;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.UnivariateDistrPotential;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.configuration.UserPreference;

import javax.swing.JComboBox;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The window of a numeric node whose relation is a probability distribution offers the distributions that are valid
 * for a number; one that is not is in the list only while the node has it.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The panel needs a screen")
class ANumberIsOfferedOnlyTheDistributionsForANumberTest {

    private static JComboBox<?> distributions(Container container) {
        for (Component component : container.getComponents()) {
            if (component instanceof JComboBox<?> comboBox && "jComboBoxDistr".equals(comboBox.getName())) {
                return comboBox;
            }
            if (component instanceof Container inner) {
                JComboBox<?> comboBox = distributions(inner);
                if (comboBox != null) {
                    return comboBox;
                }
            }
        }
        return null;
    }

    /** The distributions offered for a numeric node Y, child of A, and after them the one that is selected. */
    private static List<Object> offeredFor(boolean withAComplement) throws Exception {
        boolean ignoreStorage = UserPreference.IGNORE_STORAGE;
        UserPreference.IGNORE_STORAGE = true;
        try {
            Variable a = new Variable("A", "no", "yes");
            Variable y = new Variable("Y", true, 0, 100, true, 0.01);
            ProbNet net = new ProbNet(BayesianNetworkType.getUniqueInstance());
            Node nodeA = net.addNode(a, NodeType.CHANCE);
            Node nodeY = net.addNode(y, NodeType.CHANCE);
            net.addLink(nodeA, nodeY, true);
            nodeA.setPotential(new TablePotential(List.of(a), PotentialRole.CONDITIONAL_PROBABILITY));
            Potential relation = withAComplement ?
                    new UnivariateDistrPotential(List.of(y, a), ComplementFunction.class,
                                                 PotentialRole.CONDITIONAL_PROBABILITY) :
                    new UnivariateDistrPotential(List.of(y, a), PotentialRole.CONDITIONAL_PROBABILITY);
            nodeY.setPotential(relation);
            List<Object> offered = new ArrayList<>();
            SwingUtilities.invokeAndWait(() -> {
                try {
                    PotentialEditPanel panel = new PotentialEditPanel(nodeY, false, true);
                    JComboBox<?> list = distributions(panel);
                    for (int index = 0; index < list.getItemCount(); index++) {
                        offered.add(list.getItemAt(index));
                    }
                    offered.add(list.getSelectedItem());
                    panel.uncommitChanges();
                } catch (Exception e) {
                    throw new IllegalStateException(e);
                }
            });
            return offered;
        } finally {
            UserPreference.IGNORE_STORAGE = ignoreStorage;
        }
    }

    @Test void complementAndDirichletAreNotOffered() throws Exception {
        assertEquals(List.of("Beta", "Exact", "Exponential", "Gamma", "Gamma-mv", "LogNormal", "Normal", "Range",
                             "Triangular", "Exact"), offeredFor(false));
    }

    @Test void theDistributionTheNodeAlreadyHasIsStillThere() throws Exception {
        assertEquals(List.of("Beta", "Complement", "Exact", "Exponential", "Gamma", "Gamma-mv", "LogNormal", "Normal",
                             "Range", "Triangular", "Complement"), offeredFor(true));
    }
}

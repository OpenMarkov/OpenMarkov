/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.dialog.common;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.ConditionalGaussianPotential;
import org.openmarkov.core.model.network.potential.DiscretizedCauchyPotential;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.testTags.TestSpeed;

import javax.swing.JButton;
import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

/**
 * The panel of a «Conditional Gaussian» or a «Discretized Cauchy» offers to edit its two parameters if the node has
 * parents; without them the parameters have no table, and the panel is accepted and closed all the same.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class ThePanelOfAGaussianOrCauchyWithoutParentsIsAcceptedTest {

    @ParameterizedTest @ValueSource(booleans = {true, false})
    void aConditionalGaussian(boolean withParent) throws Exception {
        List<Variable> variables = variables(withParent);
        Node node = node(variables, new ConditionalGaussianPotential(variables, PotentialRole.CONDITIONAL_PROBABILITY));

        assertButtonsAndAccept(new ConditionalGaussianPotentialPanel(node), withParent);
        assertInstanceOf(ConditionalGaussianPotential.class, node.getPotentials().getFirst());
    }

    @ParameterizedTest @ValueSource(booleans = {true, false})
    void aDiscretizedCauchy(boolean withParent) throws Exception {
        List<Variable> variables = variables(withParent);
        Node node = node(variables, new DiscretizedCauchyPotential(variables, PotentialRole.CONDITIONAL_PROBABILITY));

        assertButtonsAndAccept(new DiscretizedCauchyPotentialPanel(node), withParent);
        assertInstanceOf(DiscretizedCauchyPotential.class, node.getPotentials().getFirst());
    }

    private static List<Variable> variables(boolean withParent) {
        Variable child = new Variable("X", "low", "medium", "high");
        return withParent ? List.of(child, new Variable("P", "no", "yes")) : List.of(child);
    }

    private static Node node(List<Variable> variables, Potential relation) {
        ProbNet net = new ProbNet(BayesianNetworkType.getUniqueInstance());
        variables.forEach(variable -> net.addNode(variable, NodeType.CHANCE));
        return net.addPotential(relation);
    }

    private static void assertButtonsAndAccept(PotentialPanel panel, boolean enabled) throws Exception {
        List<JButton> buttons = buttons(panel, new ArrayList<>());
        assertEquals(List.of(enabled, enabled), buttons.stream().map(Component::isEnabled).toList());
        panel.saveChanges();
        panel.close();
    }

    private static List<JButton> buttons(Container container, List<JButton> found) {
        for (Component component : container.getComponents()) {
            if (component instanceof JButton button) {
                found.add(button);
            } else if (component instanceof Container child) {
                buttons(child, found);
            }
        }
        return found;
    }
}

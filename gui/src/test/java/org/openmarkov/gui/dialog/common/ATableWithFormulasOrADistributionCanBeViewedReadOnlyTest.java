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
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.AugmentedProbTablePotential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.UnivariateDistrPotential;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In a Bayesian network A → X, the relation of X is shown read-only, as the window does in inference mode, when it
 * is a table with formulas and when it is a univariate distribution.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class ATableWithFormulasOrADistributionCanBeViewedReadOnlyTest {

    private ProbNet net;
    private Variable a;

    @BeforeEach void aParent() {
        net = new ProbNet(BayesianNetworkType.getUniqueInstance());
        a = new Variable("A", "a0", "a1");
        Node parent = net.addNode(a, NodeType.CHANCE);
        parent.setPotential(new TablePotential(List.of(a), PotentialRole.CONDITIONAL_PROBABILITY, new double[] {0.4, 0.6}));
    }

    private Node child(Variable x) {
        Node node = net.addNode(x, NodeType.CHANCE);
        net.addLink(net.getNode(a), node, true);
        return node;
    }

    @Test void aTableWithFormulas() throws Exception {
        Variable x = new Variable("X", "x0", "x1");
        Node node = child(x);
        node.setPotential(new AugmentedProbTablePotential(List.of(x, a), PotentialRole.CONDITIONAL_PROBABILITY));
        AugmentedProbTablePotentialPanel panel = new AugmentedProbTablePotentialPanel(node);

        panel.setReadOnly(true);

        assertTrue(panel.isReadOnly());
    }

    @Test void aUnivariateDistribution() throws Exception {
        Variable x = new Variable("X", true, 0.0, Double.POSITIVE_INFINITY, false, 1.0);
        Node node = child(x);
        node.setPotential(new UnivariateDistrPotential(List.of(x, a), PotentialRole.CONDITIONAL_PROBABILITY));
        UnivariateDistrPotentialPanel panel = new UnivariateDistrPotentialPanel(node);

        panel.setReadOnly(true);

        assertTrue(panel.isReadOnly());
    }
}

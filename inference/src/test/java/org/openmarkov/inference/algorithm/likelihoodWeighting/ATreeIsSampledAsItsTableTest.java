/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.inference.algorithm.likelihoodWeighting;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDBranch;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDPotential;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

/**
 * In the network A → X, the relation of X as a tree on A gives both sampling algorithms the same numbers as the same
 * relation as a table, with and without the finding X = x1 (error 681).
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class ATreeIsSampledAsItsTableTest {

    private final Variable a = new Variable("A", "a0", "a1");
    private final Variable x = new Variable("X", "x0", "x1");

    private ProbNet network(boolean xAsATree) {
        ProbNet net = new ProbNet(BayesianNetworkType.getUniqueInstance());
        net.addNode(a, NodeType.CHANCE);
        net.addNode(x, NodeType.CHANCE);
        net.addLink(a, x, true);
        net.getNode(a).setPotential(new TablePotential(List.of(a), PotentialRole.CONDITIONAL_PROBABILITY,
                                                       new double[] {0.3, 0.7}));
        Potential relationOfX = xAsATree
                ? new TreeADDPotential(List.of(x, a), a, PotentialRole.CONDITIONAL_PROBABILITY,
                                       List.of(new TreeADDBranch(List.of(a.getStates()[0]), leaf(0.9, 0.1)),
                                               new TreeADDBranch(List.of(a.getStates()[1]), leaf(0.2, 0.8))))
                : new TablePotential(List.of(x, a), PotentialRole.CONDITIONAL_PROBABILITY,
                                     new double[] {0.9, 0.1, 0.2, 0.8});
        net.getNode(x).setPotential(relationOfX);
        return net;
    }

    private TablePotential leaf(double... values) {
        return new TablePotential(List.of(x), PotentialRole.CONDITIONAL_PROBABILITY, values);
    }

    private double[] posteriorOfA(boolean xAsATree, boolean likelihoodWeighting, boolean withFinding) throws Exception {
        ProbNet net = network(xAsATree);
        StochasticPropagation algorithm = likelihoodWeighting ? new LikelihoodWeighting(net) : new LogicSampling(net);
        EvidenceCase evidence = new EvidenceCase();
        if (withFinding) {
            evidence.addFinding(new Finding(net.getVariable("X"), 1));
        }
        algorithm.setPostResolutionEvidence(evidence);
        algorithm.setSampleSize(2000);
        algorithm.setSeed(17L);
        return algorithm.getPosteriorValues().get(net.getVariable("A")).getValues();
    }

    @ParameterizedTest(name = "likelihood weighting {0}, finding X = x1 {1}")
    @CsvSource({"true, false", "true, true", "false, false", "false, true"})
    void theTreeGivesWhatTheTableGives(boolean likelihoodWeighting, boolean withFinding) throws Exception {
        assertArrayEquals(posteriorOfA(false, likelihoodWeighting, withFinding),
                          posteriorOfA(true, likelihoodWeighting, withFinding), 1e-12);
    }
}

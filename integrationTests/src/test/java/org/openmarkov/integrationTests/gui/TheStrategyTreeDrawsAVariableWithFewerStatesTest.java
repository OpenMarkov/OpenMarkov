/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.integrationTests.gui;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.StrategyTree;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.dialog.network.StrategyTreePanel;
import org.openmarkov.inference.algorithm.decompositionIntoSymmetricDANs.evaluation.DANDecompositionIntoSymmetricDANsEvaluation;
import org.openmarkov.integrationTests.IntegrationTest;
import org.openmarkov.io.probmodel.reader.PGMXReader;

import java.awt.Dimension;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The tree of a strategy may carry a variable with the name of one of the network and fewer states. The panel of
 * «Show optimal strategy» draws it as the node of the network with that name.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.SLOW)
class TheStrategyTreeDrawsAVariableWithFewerStatesTest {

    private static ProbNet load(String network) throws Exception {
        return new PGMXReader().read(IntegrationTest.class.getResource("/networks/dan/" + network)).probNet();
    }

    /** The size of the tree of the panel, which makes it draw every row. */
    private static Dimension sizeOfTheTree(StrategyTreePanel panel) {
        return panel.getViewport().getView().getPreferredSize();
    }

    @Test void aVariableWithOneStateLess() throws Exception {
        ProbNet probNet = load("DAN-test-4.pgmx");
        Variable therapy = probNet.getVariable("Therapy");
        State[] states = therapy.getStates();
        Variable withFewerStates = new Variable(therapy.getName(), states[0].getName(), states[1].getName());

        StrategyTreePanel panel = new StrategyTreePanel(probNet, new StrategyTree(withFewerStates,
                                                                                  withFewerStates.getStates()[0]));

        assertThat(sizeOfTheTree(panel).height).isPositive();
    }

    /** The strategy of each of these networks carries a variable with fewer states than in the network. */
    @ParameterizedTest
    @ValueSource(strings = { "DAN-mediastinet-ce.pgmx", "DAN-reactor.pgmx", "DAN-simplified-used-car-buyer.pgmx",
            "DAN-test-4.pgmx", "DAN-used-car-buyer.pgmx" })
    void theStrategyOfTheNetwork(String network) throws Exception {
        ProbNet probNet = load(network);
        StrategyTree strategy = new DANDecompositionIntoSymmetricDANsEvaluation(probNet, new EvidenceCase())
                .getOptimalStrategyTree();
        strategy.pruneAndGraftNode("OD");

        StrategyTreePanel panel = new StrategyTreePanel(probNet, strategy);

        assertThat(sizeOfTheTree(panel).height).isPositive();
    }
}

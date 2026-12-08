/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.integrationTests.action;

import networks.Networks;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.action.base.linkEdits.InvertLinkAndUpdatePotentialsEdit;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.PartitionedInterval;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.io.probmodel.reader.PGMXReader;

import java.net.URL;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * In ID-decide-test.pgmx, the menu of the link from «Disease» to «Result of test» asks the edit whether the
 * network would meet its constraints with the link inverted. Asking leaves the three utilities of the network with
 * the interval and the state they had.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class AskingWhetherALinkCanBeInvertedLeavesTheUtilitiesAsTheyWereTest {

    @Test void theIntervalAndTheStateOfEveryUtility() throws Exception {
        URL file = Networks.getNetworks()
                           .filter(network -> network.getPath().endsWith("/id/ID-decide-test.pgmx"))
                           .findFirst().orElseThrow();
        ProbNet network = new PGMXReader().read(file).probNet();
        Map<Variable, State> states = new HashMap<>();
        for (Node utility : network.getNodes(NodeType.UTILITY)) {
            utility.getVariable().setPartitionedInterval(new PartitionedInterval(true, -7, 13, true));
            states.put(utility.getVariable(), utility.getVariable().getStates()[0]);
        }
        assertEquals(3, states.size());

        new InvertLinkAndUpdatePotentialsEdit(network, network.getVariable("Disease"),
                                              network.getVariable("Result of test")).tryConstraintsWillBeMet();

        for (Node utility : network.getNodes(NodeType.UTILITY)) {
            assertEquals(-7, utility.getVariable().getPartitionedInterval().getMin());
            assertEquals(13, utility.getVariable().getPartitionedInterval().getMax());
            assertSame(states.get(utility.getVariable()), utility.getVariable().getStates()[0]);
        }
    }
}

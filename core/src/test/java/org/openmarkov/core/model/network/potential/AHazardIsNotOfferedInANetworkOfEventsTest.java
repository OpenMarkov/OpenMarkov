/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.model.network.potential;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.core.model.network.potential.plugin.PotentialUtils;
import org.openmarkov.core.model.network.type.DESNetworkType;
import org.openmarkov.core.model.network.type.MIDType;
import org.openmarkov.core.model.network.type.NetworkType;
import org.openmarkov.core.testTags.TestSpeed;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * «Hazard (Weibull)» gives the probability that something happens in a cycle: it is offered to a temporal node with two
 * states of a Markov influence diagram, and to no node of a network of events, even if it is temporal.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class AHazardIsNotOfferedInANetworkOfEventsTest {

    private static Variable failure(VariableType type) {
        Variable failure = new Variable("Failure", "no", "yes");
        failure.setVariableType(type);
        return failure;
    }

    private static boolean offered(NetworkType networkType, Variable variable, NodeType nodeType) throws Exception {
        Node node = new ProbNet(networkType).addNode(variable, nodeType);
        return PotentialUtils.getFilteredPotentialClasses(node).contains(WeibullHazardPotential.class);
    }

    @Test void toATemporalNodeOfAMarkovInfluenceDiagramItIs() throws Exception {
        Variable failure = failure(VariableType.FINITE_STATES);
        failure.setTimeSlice(1);

        assertTrue(offered(MIDType.getUniqueInstance(), failure, NodeType.CHANCE));
    }

    @Test void toTheNodesOfANetworkOfEventsItIsNot() throws Exception {
        NetworkType events = DESNetworkType.getUniqueInstance();
        Variable temporal = failure(VariableType.FINITE_STATES);
        temporal.setTimeSlice(1);

        assertFalse(offered(events, failure(VariableType.EVENT), NodeType.EVENT));
        assertFalse(offered(events, failure(VariableType.FINITE_STATES), NodeType.CHANCE));
        assertFalse(offered(events, temporal, NodeType.CHANCE));
        assertFalse(offered(events, new Variable("Cost"), NodeType.UTILITY));
    }
}

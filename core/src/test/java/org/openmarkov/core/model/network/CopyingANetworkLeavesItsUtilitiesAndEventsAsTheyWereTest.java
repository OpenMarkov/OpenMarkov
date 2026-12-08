/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.model.network;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.model.network.type.DESNetworkType;
import org.openmarkov.core.model.network.type.InfluenceDiagramType;
import org.openmarkov.core.testTags.TestSpeed;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The shallow copy of a network shares the variables with it. Copying leaves the interval and the state of a
 * utility, and the states of an event, as they were.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class CopyingANetworkLeavesItsUtilitiesAndEventsAsTheyWereTest {

    @Test void theIntervalAndTheStateOfAUtility() {
        ProbNet net = new ProbNet(InfluenceDiagramType.getUniqueInstance());
        Variable cost = net.addNode(new Variable("Cost"), NodeType.UTILITY).getVariable();
        cost.setPartitionedInterval(new PartitionedInterval(true, -10, 50, true));
        State state = cost.getStates()[0];
        NetworkSnapshot before = NetworkSnapshot.of(net);

        ProbNet copy = net.copy();

        assertSame(cost, copy.getNode("Cost").getVariable());
        assertEquals(-10, cost.getPartitionedInterval().getMin());
        assertEquals(50, cost.getPartitionedInterval().getMax());
        assertSame(state, cost.getStates()[0]);
        assertTrue(before.takeAgain().changeSince(before).isEmpty());
    }

    @Test void theStatesOfAnEvent() {
        ProbNet net = new ProbNet(DESNetworkType.getUniqueInstance());
        Variable death = net.addNode(new Variable("Death"), NodeType.EVENT).getVariable();
        State state = death.getStates()[0];
        NetworkSnapshot before = NetworkSnapshot.of(net);

        ProbNet copy = net.copy();

        assertSame(death, copy.getNode("Death").getVariable());
        assertSame(state, death.getStates()[0]);
        assertTrue(before.takeAgain().changeSince(before).isEmpty());
    }
}

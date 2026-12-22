/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.inference.algorithm.variableElimination.tasks;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.type.DESNetworkType;
import org.openmarkov.core.testTags.TestSpeed;

import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Variable elimination, which gives the optimal strategy and the cost-effectiveness plot, refuses a network of events
 * because of its type.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class ANetworkOfEventsIsNotForVariableEliminationTest {

    @Test void theRefusalIsForTheTypeOfTheNetwork() {
        ProbNet network = new ProbNet(DESNetworkType.getUniqueInstance());
        network.addNode(new Variable("Therapy", "no", "yes"), NodeType.DECISION);

        assertThrows(NotEvaluableNetworkException.NotApplicableNetwork.class, () -> new VEOptimalIntervention(network));
        assertThrows(NotEvaluableNetworkException.NotApplicableNetwork.class, () -> new VECEPSA(network));
    }
}

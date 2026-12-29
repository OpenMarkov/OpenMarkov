/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.integrationTests.inference;

import networks.NetworkPredicate;
import networks.Networks;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.model.decisiontree.EvaluationType;
import org.openmarkov.core.model.decisiontree.ProbAndUtilityAndStrategy;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.inference.algorithm.DecisionTreeExpansion;
import org.openmarkov.inference.algorithm.decompositionIntoSymmetricDANs.evaluation.DANDecompositionIntoSymmetricDANsEvaluation;
import org.openmarkov.io.probmodel.reader.PGMXReader;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * In {@code DAN-delayed-result-of-test}, the decision to do the test reveals a result that also depends on the therapy
 * of today. Its utilities are all zero.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.MEDIUM)
class ANetworkWithADelayedResultIsEvaluatedTest {

    private final ProbNet net = new PGMXReader().read(
            Networks.findNetwork(new NetworkPredicate.Named("DAN-delayed-result-of-test.pgmx"))).probNet();

    ANetworkWithADelayedResultIsEvaluatedTest() throws Exception {
    }

    @Test void theOptimalStrategy() throws Exception {
        assertEquals(0, new DANDecompositionIntoSymmetricDANsEvaluation(net).getUtility().getValues()[0]);
    }

    @Test void theTreeOfAnyDepth() throws Exception {
        for (int depth : new int[] { 0, 1, 2, 5 }) {
            assertEquals(0, ((ProbAndUtilityAndStrategy) new DecisionTreeExpansion(EvaluationType.UNICRITERION)
                    .expandTree(net, new EvidenceCase(), depth).getEvaluation()).getUtility(), "depth " + depth);
        }
    }
}

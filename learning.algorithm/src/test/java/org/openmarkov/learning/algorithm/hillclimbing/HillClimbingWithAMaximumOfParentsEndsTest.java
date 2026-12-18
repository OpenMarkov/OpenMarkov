/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.learning.algorithm.hillclimbing;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.openmarkov.core.model.database.CaseDatabase;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.learning.algorithm.pc.PCAlgorithmIntegrationTest;
import org.openmarkov.learning.core.LearningManager;
import org.openmarkov.learning.core.algorithm.LearningAlgorithm;
import org.openmarkov.learning.metric.annotation.MetricManager;

import java.util.ArrayList;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Hill climbing with a maximum number of parents ends, both with «Learn» and with «Complete phase», and no node of
 * the learned network has more parents than the maximum: an inversion that would give a node one parent too many is
 * not proposed.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class HillClimbingWithAMaximumOfParentsEndsTest {

    @ParameterizedTest(name = "{0}, {1}, at most {2} parents, complete phase {3}")
    @CsvSource({"HeadToHead2.csv, K2, 1, false", "HeadToHead2.csv, K2, 1, true",
                "BN-asia10k.csv, Entropy, 5, false", "learnTestDataBase.csv, K2, 2, false"})
    @Timeout(value = 60, unit = TimeUnit.SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
    void itEnds(String file, String metric, int maximum, boolean completePhase) throws Exception {
        CaseDatabase database = PCAlgorithmIntegrationTest.loadCsvDatabase("network/" + file, new ArrayList<Variable>());
        LearningManager manager = new LearningManager(database, LearningAlgorithm.class, null, null);
        HillClimbingAlgorithm algorithm = new HillClimbingAlgorithm(
                manager.getLearnedNet(), database, 0.5, new MetricManager().createInstance(metric, 0.5), maximum);
        manager.init(algorithm);
        if (completePhase) {
            algorithm.runTillNextPhase();
        } else {
            manager.learn();
        }
        ProbNet net = manager.getLearnedNet();
        for (Node node : net.getNodes()) {
            assertTrue(node.getParents().size() <= maximum, node.getName() + " has " + node.getParents().size());
        }
    }
}

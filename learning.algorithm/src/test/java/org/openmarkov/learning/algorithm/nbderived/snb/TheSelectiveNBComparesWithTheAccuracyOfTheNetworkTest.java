/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.learning.algorithm.nbderived.snb;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openmarkov.core.model.database.CaseDatabase;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.learning.algorithm.pc.PCAlgorithmIntegrationTest;
import org.openmarkov.learning.core.LearningManager;
import org.openmarkov.learning.core.algorithm.LearningAlgorithm;
import org.openmarkov.learning.core.util.LearningEditProposal;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * With «Only positive edits», the selective naive Bayes proposes only edits that do not lower the accuracy of the
 * network as it is, whatever it proposed before.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.MEDIUM)
class TheSelectiveNBComparesWithTheAccuracyOfTheNetworkTest {

    private LearningManager manager;

    private LearningAlgorithm open(String file, String classVariable, boolean forward) throws Exception {
        CaseDatabase database = PCAlgorithmIntegrationTest.loadCsvDatabase("network/" + file, new ArrayList<Variable>());
        manager = new LearningManager(database, LearningAlgorithm.class, null, null);
        LearningAlgorithm algorithm = new SelectiveNBDescription().create(manager.getLearnedNet(), database,
                                                                          new SelectiveNBParameters(0.5, forward));
        algorithm.setClassVariableName(classVariable);
        manager.init(algorithm);
        return algorithm;
    }

    /** What the dialog shows: the best proposal and the next ones, up to 50. */
    private static List<LearningEditProposal> table(LearningAlgorithm algorithm, boolean onlyPositiveEdits) {
        List<LearningEditProposal> table = new ArrayList<>();
        LearningEditProposal proposal = algorithm.getBestEdit(true, onlyPositiveEdits);
        while (table.size() < 50 && proposal != null) {
            table.add(proposal);
            proposal = algorithm.getNextEdit(true, onlyPositiveEdits);
        }
        return table;
    }

    @ParameterizedTest(name = "forward {0}")
    @ValueSource(booleans = {true, false})
    void uncheckingAndCheckingOnlyPositiveEditsLeavesAnEmptyTableEmpty(boolean forward) throws Exception {
        LearningAlgorithm algorithm = open("BN-asia10k.csv", "Bronchitis", forward);
        for (int step = 0; step < 50 && !table(algorithm, true).isEmpty(); step++) {
            manager.applyEdit(algorithm.getBestEdit(true, true).getEdit());
        }
        assertNull(algorithm.getBestEdit(true, true));

        assertFalse(table(algorithm, false).isEmpty());
        assertTrue(table(algorithm, true).isEmpty());
    }

    @Test
    void theBackwardSearchDoesNotRemoveALinkThatLowersTheAccuracy() throws Exception {
        open("HeadToHead1.csv", "C", false);
        manager.learn();
        assertEquals("[C->A, C->B]", manager.getLearnedNet().getLinks().stream()
                                            .map(link -> link.getFrom().getName() + "->" + link.getTo().getName())
                                            .sorted().toList().toString());
    }
}

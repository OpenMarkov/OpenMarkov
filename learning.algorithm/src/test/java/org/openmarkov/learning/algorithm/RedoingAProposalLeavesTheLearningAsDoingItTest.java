/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.learning.algorithm;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.action.core.COrientLinksEdit;
import org.openmarkov.core.model.database.CaseDatabase;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.learning.algorithm.hillclimbing.HillClimbingAlgorithm;
import org.openmarkov.learning.algorithm.pc.PCAlgorithm;
import org.openmarkov.learning.algorithm.pc.PCAlgorithmIntegrationTest;
import org.openmarkov.learning.algorithm.pc.independencetester.ANMCausalDirectionTester;
import org.openmarkov.learning.algorithm.pc.independencetester.CrossEntropyIndependenceTester;
import org.openmarkov.learning.core.LearningManager;
import org.openmarkov.learning.core.algorithm.LearningAlgorithm;
import org.openmarkov.learning.core.util.LearningEditProposal;
import org.openmarkov.learning.metric.annotation.MetricManager;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * In the interactive learning, undoing a proposal and redoing it leaves the proposals, the phase and «Finish» as
 * applying it once: for hill climbing, whose metric keeps the score of each link, and for PC.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.MEDIUM)
class RedoingAProposalLeavesTheLearningAsDoingItTest {

    private LearningManager manager;

    private LearningAlgorithm openHillClimbing() throws Exception {
        CaseDatabase database = PCAlgorithmIntegrationTest.loadCsvDatabase("network/HeadToHead2.csv", new ArrayList<Variable>());
        manager = new LearningManager(database, LearningAlgorithm.class, null, null);
        LearningAlgorithm algorithm = new HillClimbingAlgorithm(manager.getLearnedNet(), database, 0.5,
                                                                new MetricManager().createInstance("K2", 0.5));
        manager.init(algorithm);
        // As the dialog of the interactive learning does
        manager.getLearnedNet().getPNESupport().setWithUndo(true);
        return algorithm;
    }

    private LearningAlgorithm openPC() throws Exception {
        CaseDatabase database = PCAlgorithmIntegrationTest.loadCsvDatabase("network/HeadToHead2.csv", new ArrayList<Variable>());
        manager = new LearningManager(database, LearningAlgorithm.class, null, null);
        LearningAlgorithm algorithm = new PCAlgorithm(manager.getLearnedNet(), database, 0.5,
                                                      new CrossEntropyIndependenceTester(), 0.05,
                                                      new ANMCausalDirectionTester());
        manager.init(algorithm);
        // As the dialog of the interactive learning does
        manager.getLearnedNet().getPNESupport().setWithUndo(true);
        return algorithm;
    }

    /** What the dialog shows: the phase and the proposals, up to 50. */
    private static List<String> table(LearningAlgorithm algorithm, boolean onlyPositive) {
        List<String> table = new ArrayList<>(List.of("phase " + algorithm.getPhase()));
        LearningEditProposal proposal = algorithm.getBestEdit(true, onlyPositive);
        while (table.size() <= 50 && proposal != null) {
            table.add(proposal.toString());
            proposal = algorithm.getNextEdit(true, onlyPositive);
        }
        return table;
    }

    private static String links(ProbNet net) {
        return net.getLinks().stream().map(link -> link.getFrom().getName() + (link.isDirected() ? "->" : "--")
                                                    + link.getTo().getName()).sorted().toList().toString();
    }

    /** Applies the first proposal; then the proposals and «Finish», after undoing and redoing it or not. */
    private List<String> applyTheFirst(LearningAlgorithm algorithm, boolean undoAndRedo, boolean onlyPositive)
            throws Exception {
        manager.applyEdit(algorithm.getBestEdit(true, true).getEdit());
        return afterwards(algorithm, undoAndRedo, onlyPositive);
    }

    private List<String> afterwards(LearningAlgorithm algorithm, boolean undoAndRedo, boolean onlyPositive)
            throws Exception {
        if (undoAndRedo) {
            manager.getLearnedNet().getPNESupport().undo();
            manager.getLearnedNet().getPNESupport().redo();
        }
        List<String> result = table(algorithm, onlyPositive);
        manager.learnFromTheCurrentState();
        result.add(links(manager.getLearnedNet()));
        return result;
    }

    /** Applies the proposals up to the first collider, as the dialog with «Only positive edits». */
    private List<String> applyTheFirstCollider(LearningAlgorithm algorithm, boolean undoAndRedo) throws Exception {
        LearningEditProposal proposal = algorithm.getBestEdit(true, true);
        while (!(proposal.getEdit() instanceof COrientLinksEdit)) {
            manager.applyEdit(proposal.getEdit());
            proposal = algorithm.getBestEdit(true, true);
        }
        manager.applyEdit(proposal.getEdit());
        return afterwards(algorithm, undoAndRedo, false);
    }

    @Test void hillClimbingAfterTheFirstProposal() throws Exception {
        List<String> once = applyTheFirst(openHillClimbing(), false, true);
        assertEquals(once, applyTheFirst(openHillClimbing(), true, true));
    }

    @Test void pcAfterACollider() throws Exception {
        List<String> once = applyTheFirstCollider(openPC(), false);
        assertEquals(once, applyTheFirstCollider(openPC(), true));
    }
}

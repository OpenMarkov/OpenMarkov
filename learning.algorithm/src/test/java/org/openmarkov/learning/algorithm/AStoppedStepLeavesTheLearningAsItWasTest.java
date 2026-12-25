/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.learning.algorithm;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.exception.InferenceStoppedException;
import org.openmarkov.core.inference.InferenceProgress;
import org.openmarkov.core.model.database.CaseDatabase;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.learning.algorithm.nbderived.kdb.KDBDescription;
import org.openmarkov.learning.algorithm.nbderived.kdb.KDBParameters;
import org.openmarkov.learning.core.LearningManager;
import org.openmarkov.learning.core.algorithm.AlphaParameters;
import org.openmarkov.learning.core.algorithm.ConfiguredLearningAlgorithm;
import org.openmarkov.learning.core.algorithm.LearningAlgorithm;
import org.openmarkov.learning.core.algorithm.LearningAlgorithmDescription;
import org.openmarkov.learning.core.algorithm.LearningAlgorithmManager;
import org.openmarkov.learning.core.util.LearningEditProposal;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import java.util.TreeSet;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * When a step of the learning is stopped, at any moment, the network and the algorithm go back to where they were:
 * the algorithm proposes the same edits, and the step can be run again as if it had not been stopped.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.MEDIUM)
class AStoppedStepLeavesTheLearningAsItWasTest {

    /** Asks to stop when the algorithm checks it for the {@code moment}-th time. */
    private static class StopAt extends InferenceProgress {
        private final int moment;
        private int checks;

        StopAt(int moment) {
            this.moment = moment;
        }

        @Override public void checkNotStopped() {
            if (++checks == moment) {
                stop();
            }
            super.checkNotStopped();
        }
    }

    /** Every algorithm that learns the links; KDB also with k = 2, because with its default value it is naive Bayes. */
    static Stream<ConfiguredLearningAlgorithm<?>> algorithms() {
        Stream<ConfiguredLearningAlgorithm<?>> withDefaults = LearningAlgorithmManager.INSTANCE.getLearningAlgorithms()
                .map(LearningAlgorithmManager::info).filter(LearningAlgorithmDescription::learnsStructure)
                .map(ConfiguredLearningAlgorithm::withDefaults);
        return Stream.concat(withDefaults, Stream.of(new ConfiguredLearningAlgorithm<>(
                new KDBDescription(), new KDBParameters(AlphaParameters.DEFAULT_ALPHA, 2))));
    }

    @ParameterizedTest @MethodSource("algorithms")
    void finishCanBeStoppedAtAnyMoment(ConfiguredLearningAlgorithm<?> algorithm) throws Exception {
        check(algorithm, manager -> () -> {
            manager.learnFromTheCurrentState();
            return null;
        });
    }

    @ParameterizedTest @MethodSource("algorithms")
    void completePhaseCanBeStoppedAtAnyMoment(ConfiguredLearningAlgorithm<?> algorithm) throws Exception {
        check(algorithm, manager -> () -> {
            manager.getLearningAlgorithm().runTillNextPhase();
            return manager.runParametricLearning();
        });
    }

    private interface StepOf {
        LearningManager.Step<Object> with(LearningManager manager);
    }

    private static void check(ConfiguredLearningAlgorithm<?> algorithm, StepOf step) throws Exception {
        LearningManager notStopped = learningWithOneEdit(algorithm);
        // Finding the proposals does some of the checks of the step
        proposals(notStopped);
        StopAt never = new StopAt(-1);
        notStopped.runOrGoBack(never, step.with(notStopped));
        String learned = describe(notStopped.getLearnedNet());
        int checks = never.checks;
        assertTrue(checks > 0);

        for (int moment : new TreeSet<>(List.of(1, 1 + checks / 4, 1 + checks / 2, 1 + 3 * checks / 4, checks))) {
            LearningManager manager = learningWithOneEdit(algorithm);
            ProbNet net = manager.getLearnedNet();
            String before = describe(net);
            List<PNEdit> editsBefore = net.getPNESupport().getCurrentEditHistory().getDoneEdits();
            List<String> proposalsBefore = proposals(manager);
            String when = "stopped at check " + moment + " of " + checks;

            assertThrows(InferenceStoppedException.class,
                         () -> manager.runOrGoBack(new StopAt(moment), step.with(manager)), when);

            assertEquals(before, describe(net), when);
            assertEquals(editsBefore, net.getPNESupport().getCurrentEditHistory().getDoneEdits(), when);
            assertFalse(net.getPNESupport().getCanRedo(), when);
            assertEquals(proposalsBefore, proposals(manager), when);

            manager.runOrGoBack(new InferenceProgress(), step.with(manager));
            assertEquals(learned, describe(net), when);
        }
    }

    /** A learning whose first proposal, if there is one, has been applied. */
    private static LearningManager learningWithOneEdit(ConfiguredLearningAlgorithm<?> configured) throws Exception {
        CaseDatabase database = chainOfVariables();
        LearningManager manager = new LearningManager(database, configured.description(), null, null);
        LearningAlgorithm algorithm = configured.create(manager.getLearnedNet(), database);
        algorithm.setClassVariableName("V0");
        manager.init(algorithm);
        manager.getLearnedNet().getPNESupport().setWithUndo(true);
        manager.runParametricLearning();
        LearningEditProposal first = algorithm.getBestEdit(true, true);
        if (first != null) {
            manager.applyEdit(first.getEdit());
        }
        return manager;
    }

    /** 400 cases of six variables, each of which is usually equal to the one before. */
    private static CaseDatabase chainOfVariables() {
        List<Variable> variables = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            variables.add(new Variable("V" + i, "no", "yes"));
        }
        Random random = new Random(1);
        int[][] cases = new int[400][variables.size()];
        for (int[] row : cases) {
            row[0] = random.nextInt(2);
            for (int i = 1; i < row.length; i++) {
                row[i] = random.nextDouble() < 0.2 ? 1 - row[i - 1] : row[i - 1];
            }
        }
        return new CaseDatabase(variables, cases);
    }

    private static List<String> proposals(LearningManager manager) {
        List<String> proposals = new ArrayList<>();
        LearningAlgorithm algorithm = manager.getLearningAlgorithm();
        for (LearningEditProposal proposal = algorithm.getBestEdit(true, true); proposal != null && proposals.size() < 50;
             proposal = algorithm.getNextEdit(true, true)) {
            proposals.add(proposal.getEdit() + " " + proposal.getMotivation());
        }
        return proposals;
    }

    /** The links and the tables of the network, in a fixed order. */
    private static String describe(ProbNet net) {
        return net.getLinks().stream().map(link -> link.getFrom().getName() + (link.isDirected() ? "->" : "--")
                          + link.getTo().getName()).sorted().toList()
                + " " + net.getNodes().stream().sorted(Comparator.comparing(Node::getName))
                     .map(node -> node.getPotentials().stream().map(table -> table.getVariables().stream()
                             .map(Variable::getName).toList() + Arrays.toString(((TablePotential) table).getValues()))
                                      .toList()).toList();
    }
}

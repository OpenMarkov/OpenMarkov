/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.learning.algorithm;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.openmarkov.core.model.database.CaseDatabase;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.constraint.MaxNumParents;
import org.openmarkov.core.model.network.constraint.ModelNetworkConstraint;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.learning.algorithm.hillclimbing.HillClimbingAlgorithm;
import org.openmarkov.learning.algorithm.pc.PCAlgorithmIntegrationTest;
import org.openmarkov.learning.core.LearningManager;
import org.openmarkov.learning.core.algorithm.ConfiguredLearningAlgorithm;
import org.openmarkov.learning.core.algorithm.LearningAlgorithm;
import org.openmarkov.learning.core.algorithm.LearningAlgorithmDescription;
import org.openmarkov.learning.core.algorithm.LearningAlgorithmManager;
import org.openmarkov.learning.core.util.ModelNetUse;

import java.util.ArrayList;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Once the learning is over, the network has the constraints of its type: not the maximum number of parents of the
 * algorithm nor the links that the model network keeps.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class TheLearnedNetworkKeepsNoRuleOfTheLearningTest {

    static Stream<Arguments> algorithms() {
        return LearningAlgorithmManager.INSTANCE.getLearningAlgorithms().map(LearningAlgorithmManager::info)
                                                .filter(LearningAlgorithmDescription::learnsStructure)
                                                .flatMap(description -> Stream.of(Arguments.of(description, false),
                                                                                  Arguments.of(description, true)));
    }

    @ParameterizedTest(name = "{0}, finish {1}") @MethodSource("algorithms")
    void itHasTheConstraintsOfItsType(LearningAlgorithmDescription<?> description, boolean finish) throws Exception {
        LearningManager manager = learning(description, null, null);

        if (finish) {
            manager.learnFromTheCurrentState();
        } else {
            manager.learn();
        }

        assertEquals(new ProbNet().getConstraints(), manager.getLearnedNet().getConstraints());
    }

    @Test void theLinksOfTheModelNetworkAreNoLongerKept() throws Exception {
        LearningManager first = hillClimbing(null, null);
        first.learn();
        LearningManager manager = hillClimbing(first.getLearnedNet(), new ModelNetUse(true, false, true, false, false, false));
        assertTrue(manager.getLearnedNet().hasConstraintOfClass(ModelNetworkConstraint.class));

        manager.learn();

        assertFalse(manager.getLearnedNet().hasConstraintOfClass(ModelNetworkConstraint.class));
        assertFalse(manager.getLearnedNet().hasConstraintOfClass(MaxNumParents.class));
    }

    @Test void undoingAStepAfterFinishingDoesNotBringThemBack() throws Exception {
        LearningManager manager = hillClimbing(null, null);
        ProbNet net = manager.getLearnedNet();
        net.getPNESupport().setWithUndo(true);
        manager.applyEdit(manager.getLearningAlgorithm().getBestEdit(true, true).getEdit());
        assertTrue(net.hasConstraintOfClass(MaxNumParents.class));
        manager.learnFromTheCurrentState();

        while (net.getPNESupport().getCanUndo()) {
            net.getPNESupport().undo();
            assertFalse(net.hasConstraintOfClass(MaxNumParents.class));
        }

        assertEquals(0, net.getLinks().size());
    }

    private static LearningManager hillClimbing(ProbNet model, ModelNetUse use) throws Exception {
        return learning(LearningAlgorithmManager.info(HillClimbingAlgorithm.class), model, use);
    }

    private static LearningManager learning(LearningAlgorithmDescription<?> description, ProbNet model, ModelNetUse use)
            throws Exception {
        CaseDatabase database = PCAlgorithmIntegrationTest.loadCsvDatabase("network/HeadToHead2.csv",
                                                                           new ArrayList<Variable>());
        LearningManager manager = new LearningManager(database, description, model, use);
        LearningAlgorithm algorithm = ConfiguredLearningAlgorithm.withDefaults(description)
                                                                 .create(manager.getLearnedNet(), database);
        algorithm.setClassVariableName("C");
        manager.init(algorithm);
        return manager;
    }
}

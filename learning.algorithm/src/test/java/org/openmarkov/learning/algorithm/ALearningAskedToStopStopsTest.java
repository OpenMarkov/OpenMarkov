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
import org.junit.jupiter.params.provider.MethodSource;
import org.openmarkov.core.exception.InferenceStoppedException;
import org.openmarkov.core.inference.InferenceProgress;
import org.openmarkov.core.model.database.CaseDatabase;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.learning.algorithm.em.EMAlgorithm;
import org.openmarkov.learning.algorithm.pc.PCAlgorithmIntegrationTest;
import org.openmarkov.learning.core.LearningManager;
import org.openmarkov.learning.core.algorithm.ConfiguredLearningAlgorithm;
import org.openmarkov.learning.core.algorithm.LearningAlgorithm;
import org.openmarkov.learning.core.algorithm.LearningAlgorithmDescription;
import org.openmarkov.learning.core.algorithm.LearningAlgorithmManager;
import org.openmarkov.learning.core.util.ModelNetUse;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Every learning algorithm stops when it is asked to.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class ALearningAskedToStopStopsTest {

    static Stream<LearningAlgorithmDescription<?>> algorithmsThatLearnTheLinks() {
        return LearningAlgorithmManager.INSTANCE.getLearningAlgorithms().map(LearningAlgorithmManager::info)
                                                .filter(LearningAlgorithmDescription::learnsStructure);
    }

    @ParameterizedTest @MethodSource("algorithmsThatLearnTheLinks")
    void anAlgorithmThatLearnsTheLinksStops(LearningAlgorithmDescription<?> description) throws Exception {
        CaseDatabase database = PCAlgorithmIntegrationTest.loadCsvDatabase("network/HeadToHead2.csv",
                                                                           new ArrayList<Variable>());
        learningStops(description, database, null, null);
    }

    @Test void expectationMaximizationStops() throws Exception {
        Variable a = new Variable("A", "no", "yes");
        ProbNet model = new ProbNet();
        model.addNode(a, NodeType.CHANCE).setPotential(
                new TablePotential(List.of(a), PotentialRole.CONDITIONAL_PROBABILITY, new double[]{0.5, 0.5}));
        learningStops(LearningAlgorithmManager.info(EMAlgorithm.class),
                      new CaseDatabase(List.of(new Variable("A", "no", "yes")), new int[][]{{0}, {1}, {1}}), model,
                      new ModelNetUse(true, true, true, true, true, true));
    }

    private static void learningStops(LearningAlgorithmDescription<?> description, CaseDatabase database, ProbNet model,
                                      ModelNetUse use) throws Exception {
        LearningManager manager = new LearningManager(database, description, model, use);
        LearningAlgorithm algorithm = ConfiguredLearningAlgorithm.withDefaults(description)
                                                                 .create(manager.getLearnedNet(), database);
        InferenceProgress progress = new InferenceProgress();
        algorithm.setProgress(progress);
        algorithm.setClassVariableName("C");
        manager.init(algorithm);

        progress.stop();

        assertThrows(InferenceStoppedException.class, manager::learn);
    }
}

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
import org.openmarkov.core.exception.InvalidArgumentException;
import org.openmarkov.core.model.database.CaseDatabase;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.learning.algorithm.naivebayes.NaiveBayesDescription;
import org.openmarkov.learning.algorithm.hillclimbing.HillClimbingParameters;
import org.openmarkov.learning.algorithm.nbderived.kdb.KDBParameters;
import org.openmarkov.learning.algorithm.pc.PCAlgorithmIntegrationTest;
import org.openmarkov.learning.algorithm.pc.PCParameters;
import org.openmarkov.learning.core.LearningManager;
import org.openmarkov.learning.core.algorithm.AlphaParameters;
import org.openmarkov.learning.core.algorithm.ConfiguredLearningAlgorithm;
import org.openmarkov.learning.core.algorithm.LearningAlgorithm;
import org.openmarkov.learning.core.algorithm.LearningAlgorithmDescription;
import org.openmarkov.learning.core.algorithm.LearningAlgorithmManager;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Each learning algorithm is created by its description, with its default parameters or with others, and learns
 * without any window.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class EachAlgorithmLearnsWithoutAWindowTest {

    static Stream<LearningAlgorithmDescription<?>> descriptions() {
        return LearningAlgorithmManager.INSTANCE.getLearningAlgorithms().map(LearningAlgorithmManager::info);
    }

    /** Learns the network of the cases of {@code HeadToHead2.csv}, whose class variable is C. */
    private static ProbNet learn(ConfiguredLearningAlgorithm<?> configured) throws Exception {
        CaseDatabase database = PCAlgorithmIntegrationTest.loadCsvDatabase("network/HeadToHead2.csv",
                                                                           new ArrayList<Variable>());
        LearningManager manager = new LearningManager(database, configured.description(), null, null);
        LearningAlgorithm algorithm = configured.create(manager.getLearnedNet(), database);
        assertInstanceOf(configured.description().algorithm(), algorithm);
        algorithm.setClassVariableName("C");
        manager.init(algorithm);
        manager.learn();
        return manager.getLearnedNet();
    }

    @ParameterizedTest @MethodSource("descriptions")
    void eachAlgorithmLearnsWithItsDefaultParameters(LearningAlgorithmDescription<?> description) throws Exception {
        ConfiguredLearningAlgorithm<?> configured = ConfiguredLearningAlgorithm.withDefaults(description);
        if (description.learnsStructure()) {
            assertFalse(learn(configured).getNodes().isEmpty());
        } else {
            CaseDatabase database = PCAlgorithmIntegrationTest.loadCsvDatabase("network/HeadToHead2.csv",
                                                                               new ArrayList<Variable>());
            assertInstanceOf(description.algorithm(), configured.create(new ProbNet(), database));
        }
    }

    /** The tables of the learned network, by node, in a fixed order. */
    private static String tables(ProbNet probNet) {
        return probNet.getNodes().stream().sorted(Comparator.comparing(Node::getName))
                      .map(node -> node.getName() + Arrays.toString(
                              ((TablePotential) node.getPotentials().getFirst()).getValues()))
                      .toList().toString();
    }

    @Test void theParametersReachTheAlgorithm() throws Exception {
        NaiveBayesDescription description = new NaiveBayesDescription();

        String withDefaults = tables(learn(ConfiguredLearningAlgorithm.withDefaults(description)));
        String withAnotherAlpha = tables(learn(new ConfiguredLearningAlgorithm<>(description, new AlphaParameters(1))));

        assertNotEquals(withDefaults, withAnotherAlpha);
    }

    @Test void invalidParametersAreRefused() {
        assertThrows(InvalidArgumentException.class, () -> new AlphaParameters(1.5));
        assertThrows(InvalidArgumentException.class, () -> new HillClimbingParameters(0.5, "K2", -1));
        assertThrows(InvalidArgumentException.class, () -> new KDBParameters(0.5, -1));
        assertThrows(InvalidArgumentException.class,
                     () -> new PCParameters(0.5, PCParameters.IndependenceTest.G2, 2, true));
    }
}

/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.learning.algorithm;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.openmarkov.core.action.base.linkEdits.AddLinkEdit;
import org.openmarkov.core.action.core.AddNodeEdit;
import org.openmarkov.core.action.core.CRemoveNodeEdit;
import org.openmarkov.core.model.database.CaseDatabase;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.learning.algorithm.pc.PCAlgorithmIntegrationTest;
import org.openmarkov.learning.core.LearningManager;
import org.openmarkov.learning.core.algorithm.LearningAlgorithm;
import org.openmarkov.learning.core.algorithm.LearningAlgorithmDescription;
import org.openmarkov.learning.core.algorithm.LearningAlgorithmManager;
import org.openmarkov.learning.core.algorithm.ConfiguredLearningAlgorithm;
import org.openmarkov.learning.metric.Metric;

import java.util.ArrayList;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Once the learning is over, neither the algorithm nor its metrics follow the edits of the learned network, which can
 * then be edited as any other: a link can be drawn to a new node and a node with parents can be removed.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class TheLearnedNetworkCanBeEditedTest {

    static Stream<Arguments> algorithms() {
        return LearningAlgorithmManager.INSTANCE.getLearningAlgorithms().map(LearningAlgorithmManager::info)
                                                .filter(LearningAlgorithmDescription::learnsStructure)
                                                .flatMap(description -> Stream.of(Arguments.of(description, false),
                                                                                  Arguments.of(description, true)));
    }

    @ParameterizedTest(name = "{0}, finish {1}") @MethodSource("algorithms")
    void theLearnedNetworkCanBeEdited(LearningAlgorithmDescription<?> description, boolean finish) throws Exception {
        CaseDatabase database = PCAlgorithmIntegrationTest.loadCsvDatabase("network/HeadToHead2.csv",
                                                                           new ArrayList<Variable>());
        ConfiguredLearningAlgorithm<?> configured = ConfiguredLearningAlgorithm.withDefaults(description);
        LearningManager manager = new LearningManager(database, description, null, null);
        LearningAlgorithm algorithm = configured.create(manager.getLearnedNet(), database);
        algorithm.setClassVariableName("C");
        manager.init(algorithm);
        if (finish) {
            manager.learnFromTheCurrentState();
        } else {
            manager.learn();
        }
        ProbNet net = manager.getLearnedNet();

        assertFalse(net.getPNESupport().getListeners().stream()
                       .anyMatch(listener -> listener instanceof Metric || listener instanceof LearningAlgorithm),
                    net.getPNESupport().getListeners().toString());
        Node withParents = net.getNodes().stream().filter(node -> !node.getParents().isEmpty()).findFirst()
                              .orElse(null);
        assertNotNull(withParents);
        Variable n = new Variable("N", "no", "yes");
        new AddNodeEdit(net, n, NodeType.CHANCE, null).executeEdit();
        new AddLinkEdit(net, net.getVariable("A"), n, true).executeEdit();
        new CRemoveNodeEdit(net, withParents).executeEdit();
        assertEquals(database.getVariables().size(), net.getNumNodes());
    }
}

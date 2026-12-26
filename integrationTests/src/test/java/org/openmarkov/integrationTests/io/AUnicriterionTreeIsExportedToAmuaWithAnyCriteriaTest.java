/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.integrationTests.io;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.openmarkov.core.inference.MulticriteriaOptions;
import org.openmarkov.core.model.network.Criterion;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.ExactDistrPotential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.inference.algorithm.decompositionIntoSymmetricDANs.DecompositionGenerateDecisionTree;
import org.openmarkov.integrationTests.IntegrationTest;
import org.openmarkov.io.amua.AmuaExporter;
import org.openmarkov.io.probmodel.reader.PGMXReader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The decision tree of a network evaluated in one criterion has one number in each node, so it is exported to Amua
 * whatever the criteria of the network are. In cost-effectiveness, the message names the criteria.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class AUnicriterionTreeIsExportedToAmuaWithAnyCriteriaTest {

    @TempDir Path folder;

    @Test void withTwoCriteriaOfCostTheFileIsTheSame() throws Exception {
        ProbNet net = networkEvaluatedIn(MulticriteriaOptions.Type.UNICRITERION);
        String withACostAndAnEffectiveness = exported(net);

        net.getDecisionCriteria().forEach(criterion -> criterion.setCECriterion(Criterion.CECriterion.Cost));

        assertEquals(withACostAndAnEffectiveness, exported(net));
    }

    @Test void aThirdCriterionIsAddedToTheNumberOfItsOption() throws Exception {
        ProbNet net = withFollowUpCost(networkEvaluatedIn(MulticriteriaOptions.Type.UNICRITERION));

        Set<Double> payoffs = Pattern.compile("<payoff>(.*?)</payoff>").matcher(exported(net)).results()
                                     .map(result -> Double.valueOf(result.group(1))).collect(Collectors.toSet());
        assertEquals(Set.of(0.0, 10.0, 1.2, 20_509.9, 20_504.0, 70_909.3, 70_906.5), payoffs);
    }

    @Test void inCostEffectivenessTheMessageNamesTheCriteria() throws Exception {
        ProbNet net = withFollowUpCost(networkEvaluatedIn(MulticriteriaOptions.Type.COST_EFFECTIVENESS));

        String refusal = assertThrows(IllegalStateException.class, () -> exported(net)).getMessage();
        assertTrue(refusal.contains("Follow-up cost (Cost)"), refusal);
    }

    /** Its tree begins with its only decision, «Therapy», with three options. */
    private static ProbNet networkEvaluatedIn(MulticriteriaOptions.Type type) throws Exception {
        ProbNet net = new PGMXReader().read(IntegrationTest.class.getResource(
                "/networks/decision-tree-examples/04.4-ID-CEA-disease-uncertain.pgmx")).probNet();
        net.getInferenceOptions().getMultiCriteriaOptions().setMulticriteriaType(type);
        return net;
    }

    /** Adds a cost of 0, 500 or 900 that depends on the therapy, in a criterion of its own. */
    private static ProbNet withFollowUpCost(ProbNet net) throws Exception {
        Criterion followUp = new Criterion("Follow-up cost", net.getDecisionCriteria().getFirst().getCriterionUnit());
        List<Criterion> criteria = new ArrayList<>(net.getDecisionCriteria());
        criteria.add(followUp);
        net.setDecisionCriteria(criteria);
        Variable cost = new Variable("Follow-up");
        cost.setDecisionCriterion(followUp);
        Node therapy = net.getNode("Therapy");
        Node node = net.addNode(cost, NodeType.UTILITY);
        net.addLink(therapy, node, true);
        node.setPotential(new ExactDistrPotential(List.of(cost, therapy.getVariable()),
                                                  PotentialRole.CONDITIONAL_PROBABILITY, new double[]{0, 500, 900}));
        return net;
    }

    private String exported(ProbNet net) throws Exception {
        Path file = folder.resolve("tree.amua");
        new AmuaExporter(new DecompositionGenerateDecisionTree(net).getDecisionTree()).writeAmuaDT(file.toFile());
        return Files.readString(file);
    }
}

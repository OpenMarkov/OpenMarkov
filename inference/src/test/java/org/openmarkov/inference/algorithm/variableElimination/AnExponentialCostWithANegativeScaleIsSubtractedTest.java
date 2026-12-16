/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.inference.algorithm.variableElimination;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openmarkov.core.expression.VariableExpression;
import org.openmarkov.core.inference.MulticriteriaOptions;
import org.openmarkov.core.model.network.Criterion;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.ExactDistrPotential;
import org.openmarkov.core.model.network.potential.ExponentialPotential;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDBranch;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDPotential;
import org.openmarkov.core.model.network.type.InfluenceDiagramType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.inference.algorithm.variableElimination.tasks.VEEvaluation;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The decision D gives a benefit of 50 if it is yes, and the cost, 10, is an exponential whose criterion has scale -1,
 * as the standard cost-benefit criteria give it. Evaluated with a single criterion, the expected utility is 50 - 10,
 * with the cost as an exponential and as a tree with that leaf (error 683).
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class AnExponentialCostWithANegativeScaleIsSubtractedTest {

    @ParameterizedTest(name = "cost in a tree: {0}")
    @ValueSource(booleans = {false, true})
    void theExpectedUtilityIsTheBenefitMinusTheCost(boolean costInATree) throws Exception {
        Variable d = new Variable("D", "no", "yes");
        Variable benefit = new Variable("Benefit");
        Variable cost = new Variable("Cost");
        ProbNet net = new ProbNet(InfluenceDiagramType.getUniqueInstance());
        net.addNode(d, NodeType.DECISION);
        net.addNode(benefit, NodeType.UTILITY);
        net.addNode(cost, NodeType.UTILITY);
        net.addLink(d, benefit, true);
        net.addLink(d, cost, true);

        Criterion benefitCriterion = new Criterion("Benefit", "euro");
        Criterion costCriterion = new Criterion("Cost", "euro");
        costCriterion.setUnicriterizationScale(-1);
        net.setDecisionCriteria(List.of(benefitCriterion, costCriterion));
        benefit.setDecisionCriterion(benefitCriterion);
        cost.setDecisionCriterion(costCriterion);
        net.getInferenceOptions().getMultiCriteriaOptions().setMulticriteriaType(MulticriteriaOptions.Type.UNICRITERION);

        net.getNode(benefit).setPotential(new ExactDistrPotential(List.of(benefit, d), PotentialRole.UNSPECIFIED,
                                                                  new double[] {0, 50}));
        net.getNode(cost).setPotential(costInATree
                ? new TreeADDPotential(List.of(cost, d), d, PotentialRole.UNSPECIFIED,
                                       List.of(new TreeADDBranch(List.of(d.getStates()[0]), ten(List.of(cost))),
                                               new TreeADDBranch(List.of(d.getStates()[1]), ten(List.of(cost)))))
                : ten(List.of(cost, d)));

        assertEquals(40, new VEEvaluation(net).getUtility().getValues()[0], 1e-9);
    }

    /** exp(ln 10), over {@code variables}. */
    private static Potential ten(List<Variable> variables) {
        return new ExponentialPotential(variables, PotentialRole.UNSPECIFIED,
                                        new VariableExpression[] {VariableExpression.Common.CONSTANT},
                                        new double[] {Math.log(10)});
    }
}

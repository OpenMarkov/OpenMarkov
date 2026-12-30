/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.inference.algorithm;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.openmarkov.core.expression.VariableExpression;
import org.openmarkov.core.inference.TemporalOptions;
import org.openmarkov.core.model.network.CEP;
import org.openmarkov.core.model.network.Criterion;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.TemporalNetOperations;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.FunctionPotential;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.ProductPotential;
import org.openmarkov.core.model.network.potential.SumPotential;
import org.openmarkov.core.model.network.type.DecisionAnalysisNetworkType;
import org.openmarkov.core.model.network.type.InfluenceDiagramType;
import org.openmarkov.core.model.network.type.MIDType;
import org.openmarkov.core.model.network.type.NetworkType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.inference.algorithm.decompositionIntoSymmetricDANs.ceanalysis.DANDecompositionIntoSymmetricDANsCEA;
import org.openmarkov.inference.algorithm.variableElimination.tasks.VECEAnalysis;
import org.openmarkov.inference.algorithm.variableElimination.tasks.VEEvaluation;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * A utility that a sum and a product use at once counts in both with the scale, the discount and the half-cycle
 * correction of its criterion. Cost is 10 and Factor is 2, «Extra» is Cost x Factor and «Total» is Cost + Extra:
 * 30 before any scale.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class AUtilitySharedByASumAndAProductIsScaledForEachTest {

    @ParameterizedTest @ValueSource(doubles = { 1, 2, -1, 0.5 })
    void inAnInfluenceDiagram(double scale) throws Exception {
        Example diagram = costAndExtra(InfluenceDiagramType.getUniqueInstance(), false);
        diagram.cost.setUnicriterizationScale(scale);

        assertEquals(30 * scale, diagram.utility(), HandMadeNetwork.DELTA);
    }

    @ParameterizedTest @ValueSource(doubles = { 1, 2, -1, 0.5 })
    void inADecisionAnalysisNetworkAndItsTrees(double scale) throws Exception {
        Example dan = costAndExtra(DecisionAnalysisNetworkType.getUniqueInstance(), false);
        dan.cost.setUnicriterizationScale(scale);

        dan.assertUtility(30 * scale);
    }

    @Test void whenAFormulaTakesThePlaceOfTheProduct() throws Exception {
        Example diagram = costAndExtra(InfluenceDiagramType.getUniqueInstance(), true);
        diagram.cost.setUnicriterizationScale(2);

        assertEquals(60, diagram.utility(), HandMadeNetwork.DELTA);
    }

    /** The sum counts 10 with the scale 2 of the cost, and the product, 20 with the scale 3 of its own criterion. */
    @Test void eachUseTakesTheScaleOfItsCriterion() throws Exception {
        Example diagram = new Example(InfluenceDiagramType.getUniqueInstance());
        diagram.table("Cost", 10).table("Factor", 2).product("Extra", diagram.health, "Cost", "Factor")
               .sum("Total", "Cost", "Extra");
        diagram.cost.setUnicriterizationScale(2);
        diagram.health.setUnicriterizationScale(3);

        assertEquals(2 * 10 + 3 * 20, diagram.utility(), HandMadeNetwork.DELTA);
    }

    /** «Both» is 10 + 5, «Extra» is Both x 2 and «Total» is Both + Extra: 45. */
    @ParameterizedTest @ValueSource(doubles = { 1, 2, -1, 0.5 })
    void whenWhatIsSharedIsASum(double scale) throws Exception {
        Example diagram = new Example(InfluenceDiagramType.getUniqueInstance());
        diagram.table("Cost", 10).table("Fee", 5).table("Factor", 2).sum("Both", "Cost", "Fee")
               .product("Extra", diagram.cost, "Both", "Factor").sum("Total", "Both", "Extra");
        diagram.cost.setUnicriterizationScale(scale);

        assertEquals(45 * scale, diagram.utility(), HandMadeNetwork.DELTA);
    }

    /** As above, with «Both» written as a formula. */
    @Test void whenWhatIsSharedIsAFormula() throws Exception {
        Example diagram = new Example(InfluenceDiagramType.getUniqueInstance());
        diagram.table("Cost", 10).table("Fee", 5).table("Factor", 2).formula("Both", "{Cost}+{Fee}", "Cost", "Fee")
               .product("Extra", diagram.cost, "Both", "Factor").sum("Total", "Both", "Extra");
        diagram.cost.setUnicriterizationScale(2);

        assertEquals(90, diagram.utility(), HandMadeNetwork.DELTA);
    }

    /** Another cost has the name that the copy of «Cost» for the sum would take. */
    @Test void theCopyThatTheExpandedNetworkShowsHasANameOfItsOwn() throws Exception {
        Example temporal = costAndExtra(MIDType.getUniqueInstance(), false).table("Cost (in sums)", 1);

        List<String> names = TemporalNetOperations.expandNetwork(temporal.net, new EvidenceCase(), "Expanded")
                                                  .probNet().getNodes().stream().map(Node::getName).toList();

        assertEquals(names.stream().distinct().toList(), names);
    }

    @Test void inTheCostOfACostEffectivenessAnalysis() throws Exception {
        Example diagram = costAndExtra(InfluenceDiagramType.getUniqueInstance(), false);
        diagram.cost.setCeScale(2);
        VECEAnalysis analysis = new VECEAnalysis(diagram.net);
        analysis.setDecisionVariable(diagram.parent);
        analysis.setPreResolutionEvidence(new EvidenceCase());
        Example dan = costAndExtra(DecisionAnalysisNetworkType.getUniqueInstance(), false);
        dan.cost.setCeScale(2);

        for (Object ofAnOption : analysis.getUtility().elementTable) {
            assertEquals(60, ((CEP) ofAnOption).getCost(0), HandMadeNetwork.DELTA);
        }
        assertEquals(60, ((CEP) new DANDecompositionIntoSymmetricDANsCEA(dan.net).getUtility().elementTable.get(0))
                .getCost(0), HandMadeNetwork.DELTA);
    }

    /**
     * Three cycles of 30, with a scale of 2 and a discount of 10 % each cycle; the last cycle counts whole, half or
     * nothing.
     */
    @ParameterizedTest @CsvSource({ "BEGINNING, 1", "HALF, 0.5", "END, 0" })
    void inATemporalNetworkWithADiscount(TemporalOptions.TransitionTime transition, double ofTheLastCycle)
            throws Exception {
        Example temporal = costAndExtra(MIDType.getUniqueInstance(), false);
        temporal.cost.setUnicriterizationScale(2);
        temporal.cost.setDiscount(0.1);
        temporal.net.getInferenceOptions().getTemporalOptions().setTransition(transition);

        assertEquals(60 / 1.1 + 60 / (1.1 * 1.1) + ofTheLastCycle * 60 / (1.1 * 1.1 * 1.1), temporal.utility(), 1e-6);
    }

    @Test void theNetworkEvaluatedIsLeftAsItWas() throws Exception {
        Example diagram = costAndExtra(InfluenceDiagramType.getUniqueInstance(), false);
        diagram.cost.setUnicriterizationScale(2);
        String before = diagram.utilityNodesAndTheirParents();
        diagram.utility();

        assertEquals(before, diagram.utilityNodesAndTheirParents());
        assertEquals(60, diagram.utility(), HandMadeNetwork.DELTA);
    }

    private static Example costAndExtra(NetworkType type, boolean extraIsAFormula) {
        Example example = new Example(type).table("Cost", 10).table("Factor", 2);
        if (extraIsAFormula) {
            example.formula("Extra", "{Cost}*{Factor}", "Cost", "Factor");
        } else {
            example.product("Extra", example.cost, "Cost", "Factor");
        }
        return example.sum("Total", "Cost", "Extra");
    }

    /** A network whose utilities depend on a decision, or on the state of the cycle if it is temporal. */
    private static final class Example extends HandMadeNetwork {

        final Criterion cost = new Criterion("Cost", "euro");
        final Criterion health = new Criterion("Health", "QALY");
        final Variable parent;
        /** What follows the name of each utility: its cycle, in a temporal network. */
        private final String cycle;

        Example(NetworkType type) {
            super(type);
            cost.setCECriterion(Criterion.CECriterion.Cost);
            health.setCECriterion(Criterion.CECriterion.Effectiveness);
            net.setDecisionCriteria(new ArrayList<>(List.of(cost, health)));
            if (type instanceof MIDType) {
                cycle = " [1]";
                Variable first = new Variable("State [0]", "well", "ill");
                parent = new Variable("State [1]", "well", "ill");
                addChance(first, List.of(), 1, 0);
                addChance(parent, List.of(first), 1, 0, 0, 1);
                net.getInferenceOptions().getTemporalOptions().setHorizon(3);
            } else {
                cycle = "";
                parent = new Variable("Treat?", "no", "yes");
                net.addNode(parent, NodeType.DECISION);
            }
        }

        /** A cost that is {@code value} whatever the parent. */
        Example table(String name, double value) {
            addUtility(name + cycle, cost, List.of(parent), value, value);
            return this;
        }

        Example sum(String name, String... added) {
            return combination(name, cost, added, variables -> new SumPotential(variables, PotentialRole.UNSPECIFIED));
        }

        Example product(String name, Criterion criterion, String... multiplied) {
            return combination(name, criterion, multiplied,
                               variables -> new ProductPotential(variables, PotentialRole.UNSPECIFIED));
        }

        Example formula(String name, String formula, String... used) {
            return combination(name, cost, used, variables -> new FunctionPotential(
                    variables, PotentialRole.UNSPECIFIED,
                    new VariableExpression(variables.subList(1, variables.size()), formula)));
        }

        private Example combination(String name, Criterion criterion, String[] combined,
                                    java.util.function.Function<List<Variable>, Potential> relation) {
            Variable utility = new Variable(name + cycle);
            utility.setDecisionCriterion(criterion);
            net.addNode(utility, NodeType.UTILITY);
            List<Variable> parents = Stream.of(combined).map(parent -> net.getVariable(parent + cycle)).toList();
            net.getNode(utility).setPotential(relation.apply(family(utility, parents)));
            return this;
        }

        double utility() throws Exception {
            return new VEEvaluation(net).getUtility().getValues()[0];
        }

        String utilityNodesAndTheirParents() {
            return net.getNodes(NodeType.UTILITY).stream().map(node -> node.getName() + " of " + Stream.concat(
                    node.getParents().stream().map(Node::getName),
                    node.getPotential().getVariables().stream().map(Variable::getName)).toList())
                      .collect(Collectors.joining("; "));
        }
    }
}

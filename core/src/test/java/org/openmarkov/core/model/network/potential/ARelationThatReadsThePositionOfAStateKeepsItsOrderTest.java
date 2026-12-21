/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.model.network.potential;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openmarkov.core.action.base.StateAction;
import org.openmarkov.core.action.core.NodeStateEdit;
import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.exception.NotSupportedOperationException;
import org.openmarkov.core.expression.VariableExpression;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.model.network.type.InfluenceDiagramType;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In a regression, an exponential or a hazard, a state of a parent that is not named with a number is worth its
 * position, and a hazard gives the probability of the event to the second state of its variable. Moving one of
 * those states would change the numbers, so it is refused with the reason, and the network stays as it was. A
 * parent whose states are all named with numbers is still moved, because its values do not depend on their order. A
 * formula takes the position of a state whatever its name is, so the parents that it names are not moved.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class ARelationThatReadsThePositionOfAStateKeepsItsOrderTest {

    private static List<String> statesOf(Variable variable) {
        return Arrays.stream(variable.getStates()).map(State::getName).toList();
    }

    private static double[] values(Node node) throws Exception {
        return node.getPotentials().getFirst().tableProject(new EvidenceCase(), null).getValues();
    }

    /** The utility Cost = 10 · X, in an influence diagram with the chance node X. */
    private static Node[] costTenTimes(Variable x) {
        ProbNet net = new ProbNet(InfluenceDiagramType.getUniqueInstance());
        Variable cost = new Variable("Cost");
        Node nodeOfX = net.addNode(x, NodeType.CHANCE);
        Node nodeOfCost = net.addNode(cost, NodeType.UTILITY);
        net.addLink(x, cost, true);
        nodeOfX.setPotential(new TablePotential(List.of(x), PotentialRole.CONDITIONAL_PROBABILITY,
                                                new double[]{ 0.5, 0.5 }));
        nodeOfCost.setPotential(new LinearCombinationPotential(
                List.of(cost, x), PotentialRole.UNSPECIFIED,
                new VariableExpression[]{ VariableExpression.Common.CONSTANT, new VariableExpression(List.of(x), "{X}") },
                new double[]{ 0, 10 }));
        return new Node[]{ nodeOfX, nodeOfCost };
    }

    private static String whyTheMoveIsRefused(Node node) {
        DoEditException refused = assertThrows(DoEditException.class,
                                               new NodeStateEdit(node, StateAction.DOWN, 0, "")::executeEdit);
        return refused.getExceptionMessage();
    }

    @Test void aParentOfARegressionWithNamedStatesIsNotMoved() throws Exception {
        Variable x = new Variable("X", "absent", "present");
        Node[] nodes = costTenTimes(x);

        String why = whyTheMoveIsRefused(nodes[0]);

        assertTrue(why.contains("Cost has a relation of type Linear combination") && why.contains("position"), why);
        assertEquals(List.of("absent", "present"), statesOf(x));
        assertArrayEquals(new double[]{ 0, 10 }, values(nodes[1]));
    }

    @Test void aParentWhoseStatesAreNumbersIsStillMoved() throws Exception {
        Variable x = new Variable("X", "0", "1");
        Node[] nodes = costTenTimes(x);

        new NodeStateEdit(nodes[0], StateAction.DOWN, 0, "").executeEdit();

        assertEquals(List.of("1", "0"), statesOf(x));
        assertArrayEquals(new double[]{ 10, 0 }, values(nodes[1]));
    }

    @Test void theVariableOfAHazardIsNotMoved() {
        ProbNet net = new ProbNet(BayesianNetworkType.getUniqueInstance());
        Variable y = new Variable("Y", "no", "yes");
        Node nodeOfY = net.addNode(y, NodeType.CHANCE);
        nodeOfY.setPotential(new ExponentialHazardPotential(List.of(y), PotentialRole.CONDITIONAL_PROBABILITY));

        String why = whyTheMoveIsRefused(nodeOfY);

        assertTrue(why.contains("it has a relation of type Hazard (Exponential)") && why.contains("second state of Y"), why);
        assertEquals(List.of("no", "yes"), statesOf(y));
    }

    @Test void aParentOfAHazardWithNamedStatesIsNotMoved() {
        Variable y = new Variable("Y", "no", "yes");
        Variable x = new Variable("X", "absent", "present");
        WeibullHazardPotential hazard = new WeibullHazardPotential(List.of(y, x), PotentialRole.CONDITIONAL_PROBABILITY);

        NotSupportedOperationException refused = assertThrows(
                NotSupportedOperationException.class,
                () -> hazard.reorder(x, new State[]{ x.getStates()[1], x.getStates()[0] }));

        assertTrue(refused.getMessage().contains("Y has a relation of type Hazard (Weibull)"), refused.getMessage());
    }

    @Test void aParentOfAnExponentialWithNamedStatesIsNotMoved() {
        Variable cost = new Variable("Cost");
        Variable x = new Variable("X", "absent", "present");
        ExponentialPotential exponential = new ExponentialPotential(List.of(cost, x), PotentialRole.UNSPECIFIED);

        NotSupportedOperationException refused = assertThrows(
                NotSupportedOperationException.class,
                () -> exponential.reorder(x, new State[]{ x.getStates()[1], x.getStates()[0] }));

        assertTrue(refused.getMessage().contains("Cost has a relation of type Exponential"), refused.getMessage());
    }

    /** Y = 2 · A + 1, with a parent B that the formula does not name. */
    private static Node[] formulaOnA(Variable a, Variable b) {
        ProbNet net = new ProbNet(InfluenceDiagramType.getUniqueInstance());
        Variable y = new Variable("Y");
        Node nodeOfA = net.addNode(a, NodeType.CHANCE);
        Node nodeOfB = net.addNode(b, NodeType.CHANCE);
        Node nodeOfY = net.addNode(y, NodeType.UTILITY);
        net.addLink(a, y, true);
        net.addLink(b, y, true);
        nodeOfA.setPotential(new UniformPotential(List.of(a), PotentialRole.CONDITIONAL_PROBABILITY));
        nodeOfB.setPotential(new UniformPotential(List.of(b), PotentialRole.CONDITIONAL_PROBABILITY));
        nodeOfY.setPotential(new FunctionPotential(List.of(y, a, b), PotentialRole.UNSPECIFIED,
                                                   new VariableExpression(List.of(a, b), "2*{A}+1")));
        return new Node[]{ nodeOfA, nodeOfB, nodeOfY };
    }

    /** What the formula gives in the simulation for each state of A, in the order of {@code states}. */
    private static double[] simulated(Node nodeOfY, Variable a, String... states) throws Exception {
        double[] values = new double[states.length];
        for (int i = 0; i < states.length; i++) {
            EvidenceCase parents = new EvidenceCase();
            parents.addFinding(new Finding(a, a.getStateIndex(states[i])));
            values[i] = ((FunctionPotential) nodeOfY.getPotentials().getFirst())
                    .sampleConditionedVariable(new double[]{ 0 }, parents);
        }
        return values;
    }

    @ParameterizedTest @ValueSource(strings = { "a0,a1,a2", "0,1,2" })
    void aParentNamedByAFormulaIsNotMovedWhateverItsStatesAreCalled(String names) throws Exception {
        String[] states = names.split(",");
        Variable a = new Variable("A", states);
        Node[] nodes = formulaOnA(a, new Variable("B", "b0", "b1"));

        String why = whyTheMoveIsRefused(nodes[0]);

        assertTrue(why.contains("Y has a relation of type Function that names A"), why);
        assertEquals(List.of(states), statesOf(a));
        assertArrayEquals(new double[]{ 1, 3, 5 }, simulated(nodes[2], a, states));
    }

    @Test void aParentThatTheFormulaDoesNotNameIsStillMoved() throws Exception {
        Variable a = new Variable("A", "a0", "a1");
        Variable b = new Variable("B", "b0", "b1");
        Node[] nodes = formulaOnA(a, b);

        new NodeStateEdit(nodes[1], StateAction.DOWN, 0, "").executeEdit();

        assertEquals(List.of("b1", "b0"), statesOf(b));
        assertArrayEquals(new double[]{ 1, 3 }, simulated(nodes[2], a, "a0", "a1"));
    }
}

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
import org.junit.jupiter.params.provider.MethodSource;
import org.openmarkov.core.action.core.SetPotentialVariablesEdit;
import org.openmarkov.core.action.base.StateAction;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableStateOperations;
import org.openmarkov.core.model.network.type.InfluenceDiagramType;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The comment of a relation is still there after putting its parents in another order, and the comment of a delta,
 * after moving the states of its variable.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class AReorderedRelationKeepsItsCommentTest {

    private static final Variable A = new Variable("A", "a0", "a1");
    private static final Variable B = new Variable("B", "b0", "b1");
    private static final Variable K = new Variable("K", "k0", "k1");
    private static final Variable NUMERIC = new Variable("N");

    static Stream<Potential> relationsOnAAndB() {
        double[] probabilities = {0.1, 0.9, 0.2, 0.8, 0.3, 0.7, 0.4, 0.6};
        UnivariateDistrPotential normal = new UnivariateDistrPotential(new ArrayList<>(List.of(NUMERIC, A, B)),
                                                                       PotentialRole.CONDITIONAL_PROBABILITY);
        normal.setProbDensFunctionClass(normal.getProbDensFunction("Normal", "mu, sigma"));
        normal.setDistributionTable();
        return Stream.of(
                new TablePotential(List.of(K, A, B), PotentialRole.CONDITIONAL_PROBABILITY, probabilities),
                new UncertainTablePotential(List.of(K, A, B), PotentialRole.CONDITIONAL_PROBABILITY, probabilities),
                new ExactDistrPotential(List.of(NUMERIC, A, B), PotentialRole.CONDITIONAL_PROBABILITY,
                                        new double[] {1, 2, 3, 4}),
                normal);
    }

    @ParameterizedTest @MethodSource("relationsOnAAndB")
    void afterPuttingItsParentsInAnotherOrder(Potential relation) throws Exception {
        ProbNet net = new ProbNet(InfluenceDiagramType.getUniqueInstance());
        net.addNode(A, NodeType.CHANCE);
        net.addNode(B, NodeType.CHANCE);
        Variable child = relation.getVariable(0);
        Node node = net.addNode(child, NodeType.CHANCE);
        net.addLink(A, child, true);
        net.addLink(B, child, true);
        relation.setComment("said");
        node.setPotential(relation);

        // The relation of exact values takes only its parents
        List<Variable> order = new ArrayList<>(relation instanceof ExactDistrPotential ? List.of(B, A) : List.of(child, B, A));
        new SetPotentialVariablesEdit(node, order).executeEdit();

        Potential reordered = node.getPotentials().getFirst();
        assertAll(() -> assertEquals(List.of(child, B, A), reordered.getVariables()),
                  () -> assertEquals("said", reordered.getComment()));
    }

    @Test void ofADeltaAfterMovingTheStatesOfItsVariable() {
        ProbNet net = new ProbNet(InfluenceDiagramType.getUniqueInstance());
        Variable x = new Variable("X", "x0", "x1", "x2");
        Node node = net.addNode(x, NodeType.CHANCE);
        DeltaPotential delta = new DeltaPotential(List.of(x), PotentialRole.CONDITIONAL_PROBABILITY, x.getStates()[1]);
        delta.setComment("said");
        node.setPotential(delta);

        // The position counts from the last state, as in the table of states of the window
        VariableStateOperations.modifyState(x, node, StateAction.UP, 2, "");

        DeltaPotential moved = (DeltaPotential) node.getPotentials().getFirst();
        assertAll(() -> assertEquals("x1", x.getStates()[0].getName()),
                  () -> assertEquals("x1", moved.getState().getName()),
                  () -> assertEquals(0.0, moved.sampleConditionedVariable(new double[] {0.5}, null)),
                  () -> assertEquals("said", moved.getComment()));
    }
}

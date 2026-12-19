/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.model.network.potential;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.expression.VariableExpression;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.TemporalNetOperations;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.type.MIDType;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * When a temporal model is expanded, the «Probability distribution» of a numeric node is copied to the next cycle.
 * The copy has to be worked out on the variables of that cycle: the two lists it sorts its parents into, its table
 * of parameters and the names in its formulas.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class ADistributionCopiedToTheNextCycleFollowsItsVariablesTest {

    private static Variable inCycle(int cycle, String name, String... states) {
        Variable variable = states.length == 0 ? new Variable(name) : new Variable(name, states);
        variable.setTimeSlice(cycle);
        return variable;
    }

    private static List<String> names(List<Variable> variables) {
        return variables.stream().map(Variable::getName).toList();
    }

    private static UnivariateDistrPotential ofXInCycle2(ProbNet net) throws Exception {
        net.getInferenceOptions().getTemporalOptions().setHorizon(2);
        ProbNet expanded = TemporalNetOperations.expandNetwork(net);
        return (UnivariateDistrPotential) expanded.getNode(expanded.getVariable("X [2]")).getPotentials().getFirst();
    }

    /** X is 10 when S is s0 and 20 when it is s1. */
    @Test void aParentWithStates() throws Exception {
        ProbNet net = new ProbNet(MIDType.getUniqueInstance());
        Variable s0 = inCycle(0, "S", "s0", "s1");
        Variable s1 = inCycle(1, "S", "s0", "s1");
        Variable x1 = inCycle(1, "X");
        net.addNode(s0, NodeType.CHANCE);
        net.addNode(s1, NodeType.CHANCE);
        Node nodeOfX = net.addNode(x1, NodeType.CHANCE);
        net.addLink(s0, s1, true);
        net.addLink(s1, x1, true);
        UnivariateDistrPotential distribution =
                new UnivariateDistrPotential(new ArrayList<>(List.of(x1, s1)), PotentialRole.CONDITIONAL_PROBABILITY);
        distribution.setParameters(new double[]{ 10, 20 });
        nodeOfX.setPotential(distribution);

        UnivariateDistrPotential next = ofXInCycle2(net);

        assertEquals(List.of("X [2]", "S [2]"), names(next.getVariables()));
        assertEquals(List.of("S [2]"), names(next.getFiniteStatesVariables()));
        assertEquals(List.of(UnivariateDistrPotential.PSEUDO_VARIABLE, "S [2]"),
                     names(next.getDistributionTable().getVariables()));
        assertEquals(List.of("X [2]", "S [2]"), names(next.exactRelation().getVariables()));
    }

    /** X is twice K, a numeric parent of its cycle. */
    @Test void aFormulaWithANumericParent() throws Exception {
        ProbNet net = new ProbNet(MIDType.getUniqueInstance());
        Variable z0 = inCycle(0, "Z", "z0", "z1");
        Variable k1 = inCycle(1, "K");
        Variable x1 = inCycle(1, "X");
        net.addNode(z0, NodeType.CHANCE).setPotential(new TablePotential(
                List.of(z0), PotentialRole.CONDITIONAL_PROBABILITY, new double[]{ 0.5, 0.5 }));
        net.addNode(k1, NodeType.CHANCE);
        Node nodeOfX = net.addNode(x1, NodeType.CHANCE);
        net.addLink(k1, x1, true);
        net.getNode(k1).setPotential(new ExactDistrPotential(List.of(k1), PotentialRole.CONDITIONAL_PROBABILITY,
                                                             new double[]{ 3 }));
        UnivariateDistrPotential distribution =
                new UnivariateDistrPotential(new ArrayList<>(List.of(x1, k1)), PotentialRole.CONDITIONAL_PROBABILITY);
        distribution.setParameter(0, new VariableExpression(List.of(x1, k1), "2*{K [1]}"));
        nodeOfX.setPotential(distribution);

        UnivariateDistrPotential next = ofXInCycle2(net);

        assertEquals(List.of("K [2]"), names(next.getParameterVariables()));
        assertEquals("2*{K [2]}", next.getDistributionTable().getFunctionValues()[0].asStringExpression());
        EvidenceCase values = new EvidenceCase();
        values.addFinding(new Finding(next.getParameterVariables().getFirst(), 5.0));
        assertArrayEquals(new double[]{ 10 }, next.probDensFunction(values).getParameters());
    }
}

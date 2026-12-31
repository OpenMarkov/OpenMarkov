/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.inference.algorithm.temporalevaluation;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.model.network.Criterion;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.ExactDistrPotential;
import org.openmarkov.core.model.network.potential.ExponentialPotential;
import org.openmarkov.core.model.network.potential.LinearCombinationPotential;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.ProductPotential;
import org.openmarkov.core.model.network.potential.SumPotential;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.type.MIDType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.inference.algorithm.temporalevaluation.tasks.MIDTemporalEvolution;

import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleUnaryOperator;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

/**
 * A Markov model in which a patient is healthy or ill in each cycle: healthy at the start with probability 0.8; a
 * healthy patient stays healthy with probability 0.9 and an ill one stays ill. «X» is 10 for a healthy patient and 4
 * for an ill one, and the utility «U» is given from it by each kind of relation in turn: a regression on «X», or
 * the sum or the product of two other utilities, «U1», which is «X», and «U2», which is a constant.
 * <p>
 * The temporal evolution of «U», asked for the node and for its criterion, is its expected value in each cycle.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class TheTemporalEvolutionOfEachKindOfUtilityTest {

    /** The probability of being healthy in each of the cycles 0 to 4. */
    private static final double[] HEALTHY = { 0.8, 0.72, 0.648, 0.5832, 0.52488 };

    private static Variable inCycle(int cycle, String name, String... states) {
        Variable variable = states.length == 0 ? new Variable(name) : new Variable(name, states);
        variable.setBaseName(name);
        variable.setTimeSlice(cycle);
        return variable;
    }

    private static void add(ProbNet net, NodeType type, Potential relation) {
        List<Variable> variables = relation.getVariables();
        net.addNode(variables.getFirst(), type);
        for (Variable parent : variables.subList(1, variables.size())) {
            net.addLink(parent, variables.getFirst(), true);
        }
        net.getNode(variables.getFirst()).setPotential(relation);
    }

    /** The relation of «U» over «X», or over «U1» and «U2» when it is asked with them. */
    @FunctionalInterface private interface RelationOfU {
        Potential over(Variable u, List<Variable> parents);
    }

    /**
     * The model, drawn in cycles 0 and 1 and with four cycles asked, whose «U» is given by {@code relation} from «X»
     * or, if {@code constant} is not {@code null}, from «U1» and from «U2», which is that constant.
     */
    private static ProbNet modelWith(RelationOfU relation, Double constant) {
        ProbNet net = new ProbNet(MIDType.getUniqueInstance());
        Criterion criterion = new Criterion("Cost", "euro");
        net.setDecisionCriteria(new ArrayList<>(List.of(criterion)));
        for (int cycle = 0; cycle <= 1; cycle++) {
            Variable state = inCycle(cycle, "State", "healthy", "ill");
            Variable x = inCycle(cycle, "X");
            Variable u = inCycle(cycle, "U");
            u.setDecisionCriterion(criterion);
            add(net, NodeType.CHANCE, cycle == 0
                    ? new TablePotential(List.of(state), PotentialRole.CONDITIONAL_PROBABILITY, new double[]{ 0.8, 0.2 })
                    : new TablePotential(List.of(state, net.getVariable("State", 0)),
                                         PotentialRole.CONDITIONAL_PROBABILITY, new double[]{ 0.9, 0.1, 0, 1 }));
            add(net, NodeType.CHANCE, new ExactDistrPotential(List.of(x, state), PotentialRole.CONDITIONAL_PROBABILITY,
                                                              new double[]{ 10, 4 }));
            List<Variable> parents = List.of(x);
            if (constant != null) {
                Variable u1 = inCycle(cycle, "U1");
                Variable u2 = inCycle(cycle, "U2");
                u1.setDecisionCriterion(criterion);
                u2.setDecisionCriterion(criterion);
                LinearCombinationPotential ofU1 = new LinearCombinationPotential(List.of(u1, x),
                                                                                 PotentialRole.UNSPECIFIED);
                ofU1.setCoefficients(new double[]{ 0, 1 });
                add(net, NodeType.UTILITY, ofU1);
                add(net, NodeType.UTILITY, new ExactDistrPotential(List.of(u2, state), PotentialRole.UNSPECIFIED,
                                                                   new double[]{ constant, constant }));
                parents = List.of(u1, u2);
            }
            add(net, NodeType.UTILITY, relation.over(u, parents));
        }
        net.getInferenceOptions().getTemporalOptions().setHorizon(4);
        return net;
    }

    private static double[] inEachCycle(MIDTemporalEvolution evolution) throws Exception {
        evolution.setPreResolutionEvidence(new EvidenceCase());
        evolution.setDecisionVariable(null);
        double[] values = new double[HEALTHY.length];
        evolution.getTemporalEvolution().forEach(
                (variable, table) -> values[variable.getTimeSlice()] = table.getValues()[0]);
        return values;
    }

    /** Checks the evolution of «U», for the node and for its criterion, when it is {@code ofX} of «X». */
    private static void assertTheEvolutionIsTheExpectedValue(RelationOfU relation, Double constant,
                                                             DoubleUnaryOperator ofX) throws Exception {
        double[] expected = new double[HEALTHY.length];
        for (int cycle = 0; cycle < expected.length; cycle++) {
            expected[cycle] = HEALTHY[cycle] * ofX.applyAsDouble(10) + (1 - HEALTHY[cycle]) * ofX.applyAsDouble(4);
        }
        ProbNet net = modelWith(relation, constant);
        assertArrayEquals(expected, inEachCycle(new MIDTemporalEvolution(net, net.getVariable("U", 0))), 1e-9,
                          "for the node");
        net = modelWith(relation, constant);
        MIDTemporalEvolution ofTheCriterion = new MIDTemporalEvolution(net, net.getNodes(NodeType.UTILITY));
        ofTheCriterion.forceUnicriterion();
        assertArrayEquals(expected, inEachCycle(ofTheCriterion), 1e-9, "for the criterion");
    }

    /** «U» is «X». */
    @Test void aLinearCombination() throws Exception {
        assertTheEvolutionIsTheExpectedValue((u, parents) -> {
            LinearCombinationPotential linear = new LinearCombinationPotential(List.of(u, parents.getFirst()),
                                                                               PotentialRole.UNSPECIFIED);
            linear.setCoefficients(new double[]{ 0, 1 });
            return linear;
        }, null, x -> x);
    }

    /** «U» is the exponential of a tenth of «X». */
    @Test void anExponential() throws Exception {
        assertTheEvolutionIsTheExpectedValue((u, parents) -> {
            ExponentialPotential exponential = new ExponentialPotential(List.of(u, parents.getFirst()),
                                                                        PotentialRole.UNSPECIFIED);
            exponential.setCoefficients(new double[]{ 0, 0.1 });
            return exponential;
        }, null, x -> Math.exp(0.1 * x));
    }

    private static List<Variable> with(Variable u, List<Variable> parents) {
        List<Variable> variables = new ArrayList<>(List.of(u));
        variables.addAll(parents);
        return variables;
    }

    /** «U» is «X» plus 1. */
    @Test void aSum() throws Exception {
        assertTheEvolutionIsTheExpectedValue(
                (u, parents) -> new SumPotential(with(u, parents), PotentialRole.UNSPECIFIED), 1.0, x -> x + 1);
    }

    /** «U» is twice «X». */
    @Test void aProduct() throws Exception {
        assertTheEvolutionIsTheExpectedValue(
                (u, parents) -> new ProductPotential(with(u, parents), PotentialRole.UNSPECIFIED), 2.0, x -> 2 * x);
    }
}

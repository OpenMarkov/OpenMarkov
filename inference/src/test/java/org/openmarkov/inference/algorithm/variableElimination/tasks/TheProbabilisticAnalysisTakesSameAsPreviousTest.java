/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.inference.algorithm.variableElimination.tasks;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openmarkov.core.model.network.CEP;
import org.openmarkov.core.model.network.Criterion;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.modelUncertainty.UncertainValue;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.modelUncertainty.BetaFunction;
import org.openmarkov.core.model.network.modelUncertainty.ComplementFunction;
import org.openmarkov.core.model.network.potential.ExactDistrPotential;
import org.openmarkov.core.model.network.potential.GTablePotential;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.SameAsPrevious;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.UncertainTablePotential;
import org.openmarkov.core.model.network.type.MIDType;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

/**
 * A Markov model with a therapy that costs 100 and in which a patient is healthy or ill in each cycle. The
 * probabilities of the transition have a Beta distribution, so the probabilistic cost-effectiveness analysis draws
 * them in each simulation.
 * <p>
 * Drawing cycle 2 with the relation «Same as previous» gives, with the same seed, the numbers of the model drawn up
 * to cycle 1: the relation stands for the one of cycle 1, which is the one the expansion copies.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class TheProbabilisticAnalysisTakesSameAsPreviousTest {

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

    private static ProbNet model(boolean withCycle2) {
        ProbNet net = new ProbNet(MIDType.getUniqueInstance());
        Criterion cost = new Criterion("Cost", "euro");
        Criterion effectiveness = new Criterion("Effectiveness", "QALY");
        net.setDecisionCriteria(new ArrayList<>(List.of(cost, effectiveness)));
        Variable therapy = new Variable("Therapy", "no", "yes");
        net.addNode(therapy, NodeType.DECISION);
        for (int cycle = 0; cycle <= 1; cycle++) {
            Variable state = inCycle(cycle, "State", "healthy", "ill");
            if (cycle == 0) {
                add(net, NodeType.CHANCE, new TablePotential(List.of(state), PotentialRole.CONDITIONAL_PROBABILITY,
                                                             new double[]{ 0.8, 0.2 }));
            } else {
                UncertainTablePotential transition = new UncertainTablePotential(
                        List.of(state, net.getVariable("State", 0), therapy), PotentialRole.CONDITIONAL_PROBABILITY,
                        new double[]{ 0.9, 0.1, 0.1, 0.9, 0.95, 0.05, 0.2, 0.8 });
                transition.setUncertainValues(new UncertainValue[]{
                        new UncertainValue(new BetaFunction(90, 10)), new UncertainValue(new ComplementFunction(1)),
                        new UncertainValue(new BetaFunction(10, 90)), new UncertainValue(new ComplementFunction(1)),
                        new UncertainValue(new BetaFunction(95, 5)), new UncertainValue(new ComplementFunction(1)),
                        new UncertainValue(new BetaFunction(20, 80)), new UncertainValue(new ComplementFunction(1)) });
                add(net, NodeType.CHANCE, transition);
            }
            Variable c = inCycle(cycle, "C");
            Variable e = inCycle(cycle, "E");
            c.setDecisionCriterion(cost);
            e.setDecisionCriterion(effectiveness);
            add(net, NodeType.UTILITY, new ExactDistrPotential(List.of(c, therapy), PotentialRole.UNSPECIFIED,
                                                               new double[]{ 0, 100 }));
            add(net, NodeType.UTILITY, new ExactDistrPotential(List.of(e, state), PotentialRole.UNSPECIFIED,
                                                               new double[]{ 1, 0.5 }));
        }
        if (withCycle2) {
            add(net, NodeType.CHANCE, new SameAsPrevious(
                    List.of(inCycle(2, "State", "healthy", "ill"), net.getVariable("State", 1), therapy)));
        }
        net.getInferenceOptions().getTemporalOptions().setHorizon(3);
        return net;
    }

    /** The cost and the effectiveness of each option in each of five simulations. */
    @SuppressWarnings("rawtypes")
    private static List<Double> numbers(ProbNet net, boolean severalThreads) throws Exception {
        VECEPSA analysis = new VECEPSA(net);
        analysis.setDecisionVariable(net.getVariable("Therapy"));
        analysis.setPreResolutionEvidence(new EvidenceCase());
        analysis.setNumSimulations(5);
        analysis.setUseMultithreading(severalThreads);
        analysis.setSeed(2026L);
        List<Double> numbers = new ArrayList<>();
        for (GTablePotential<?> simulation : analysis.getCEPPotentials()) {
            for (Object option : simulation.elementTable) {
                numbers.add(((CEP) option).getCost(0));
                numbers.add(((CEP) option).getEffectiveness(0));
            }
        }
        return numbers;
    }

    @ParameterizedTest @ValueSource(booleans = { false, true })
    void theSameNumbersAsWithoutDrawingTheCycle(boolean severalThreads) throws Exception {
        List<Double> upToCycle1 = numbers(model(false), severalThreads);

        assertEquals(upToCycle1, numbers(model(true), severalThreads));
        assertNotEquals(upToCycle1.subList(0, 4), upToCycle1.subList(4, 8), "each simulation draws its numbers");
    }
}

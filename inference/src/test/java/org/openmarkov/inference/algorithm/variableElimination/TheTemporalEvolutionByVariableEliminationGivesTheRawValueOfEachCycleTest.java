/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.inference.algorithm.variableElimination;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.inference.TemporalOptions;
import org.openmarkov.core.model.network.Criterion;
import org.openmarkov.core.model.network.CycleLength;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.ExactDistrPotential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.type.MIDType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.inference.algorithm.variableElimination.tasks.VETemporalEvolution;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * A Markov influence diagram, evaluated up to cycle 2, in which a patient is healthy or ill in each cycle: healthy
 * with probability 0.6 in cycle 0; with the option «cure», healthy in the next cycle; with «wait», a healthy
 * patient falls ill with probability 0.2 and an ill one recovers with probability 0.1. Each cycle, being ill costs
 * 100, with a discount of 10 % per cycle and the transitions at the half of the cycle.
 * <p>
 * The temporal evolution by variable elimination gives the raw value of each cycle: neither the discount nor the
 * moment of the transitions are applied to it, so that whoever shows it can apply afterwards the ones chosen.
 *
 * @author jperez-martin
 */
@Tag(TestSpeed.FAST)
class TheTemporalEvolutionByVariableEliminationGivesTheRawValueOfEachCycleTest {

    private ProbNet network;
    private Variable patientInCycle1;
    private Variable therapy;

    private static Variable inCycle(Variable variable, int cycle) {
        variable.setBaseName(variable.getName());
        variable.setTimeSlice(cycle);
        return variable;
    }

    @BeforeEach void buildTheNetwork() {
        network = new ProbNet(MIDType.getUniqueInstance());
        TemporalOptions options = network.getInferenceOptions().getTemporalOptions();
        options.setHorizon(2);
        options.setTransition(TemporalOptions.TransitionTime.HALF);
        Criterion costCriterion = new Criterion("Cost", "euro");
        costCriterion.setDiscount(0.1);
        costCriterion.setDiscountUnit(CycleLength.DiscountUnit.CYCLE);
        network.setDecisionCriteria(List.of(costCriterion));

        Variable patientInCycle0 = inCycle(new Variable("Patient", "healthy", "ill"), 0);
        patientInCycle1 = inCycle(new Variable("Patient", "healthy", "ill"), 1);
        therapy = new Variable("Therapy", "cure", "wait");
        network.addNode(patientInCycle0, NodeType.CHANCE);
        network.addNode(patientInCycle1, NodeType.CHANCE);
        network.addNode(therapy, NodeType.DECISION);
        network.addLink(patientInCycle0, patientInCycle1, true);
        network.addLink(therapy, patientInCycle1, true);
        network.getNode(patientInCycle0).setPotential(new TablePotential(
                List.of(patientInCycle0), PotentialRole.CONDITIONAL_PROBABILITY, new double[] {0.6, 0.4}));
        network.getNode(patientInCycle1).setPotential(new TablePotential(
                List.of(patientInCycle1, patientInCycle0, therapy), PotentialRole.CONDITIONAL_PROBABILITY,
                new double[] {1, 0, 1, 0, 0.8, 0.2, 0.1, 0.9}));

        for (Variable patient : List.of(patientInCycle0, patientInCycle1)) {
            Variable cost = inCycle(new Variable("Cost"), patient.getTimeSlice());
            cost.setDecisionCriterion(costCriterion);
            network.addNode(cost, NodeType.UTILITY);
            network.addLink(patient, cost, true);
            network.getNode(cost).setPotential(new ExactDistrPotential(List.of(cost, patient),
                                                                       PotentialRole.UNSPECIFIED,
                                                                       new double[] {0, 100}));
        }
    }

    private static double[] inCycle(Map<Variable, TablePotential> values, int cycle) {
        return values.entrySet().stream()
                     .filter(entry -> entry.getKey().getTimeSlice() == cycle)
                     .findFirst().orElseThrow().getValue().getValues();
    }

    /** Cost of each cycle, with «cure» and then with «wait». */
    @Test void theCostOfEachCycleIsNeitherDiscountedNorCorrectedForTheMomentOfTheTransitions() throws Exception {
        VETemporalEvolution evolution = new VETemporalEvolution(network, network.getVariable("Cost", 0));
        evolution.setDecisionVariable(therapy);
        Map<Variable, TablePotential> values = evolution.getTemporalEvolution();

        assertArrayEquals(new double[] {40, 40}, inCycle(values, 0), 1E-9);
        assertArrayEquals(new double[] {0, 48}, inCycle(values, 1), 1E-9);
        assertArrayEquals(new double[] {0, 53.6}, inCycle(values, 2), 1E-9);
    }

    @Test void theDiscountOfTheCriterionOfTheCostIsAppliedOnlyWhenAskedFor() throws Exception {
        VETemporalEvolution evolution = new VETemporalEvolution(network, network.getVariable("Cost", 0));
        evolution.setDecisionVariable(therapy);
        Map<Variable, TablePotential> values = evolution.getTemporalEvolutionWithDiscount();

        assertArrayEquals(new double[] {40, 40}, inCycle(values, 0), 1E-9);
        assertArrayEquals(new double[] {0, 48 / 1.1}, inCycle(values, 1), 1E-9);
        assertArrayEquals(new double[] {0, 53.6 / 1.21}, inCycle(values, 2), 1E-9);
        assertArrayEquals(new double[] {0, 48}, inCycle(evolution.getTemporalEvolution(), 1), 1E-9);
    }

    /**
     * The patient is ill in cycle 1, which cannot happen with «cure»: that option is left at zero, and each column
     * of «wait» adds up to one, also in cycle 0, which the finding tells about.
     */
    @Test void withAFindingTheProbabilitiesOfEachOptionAddUpToOne() throws Exception {
        EvidenceCase evidence = new EvidenceCase();
        evidence.addFinding(new Finding(patientInCycle1, patientInCycle1.getStateIndex("ill")));
        VETemporalEvolution evolution = new VETemporalEvolution(network, network.getVariable("Patient", 0));
        evolution.setPreResolutionEvidence(evidence);
        evolution.setDecisionVariable(therapy);
        Map<Variable, TablePotential> values = evolution.getTemporalEvolution();

        assertArrayEquals(new double[] {0, 0, 0.25, 0.75}, inCycle(values, 0), 1E-9);
        assertArrayEquals(new double[] {0, 0, 0.1, 0.9}, inCycle(values, 2), 1E-9);
        for (Map.Entry<Variable, TablePotential> cycle : values.entrySet()) {
            assertEquals(List.of(cycle.getKey(), therapy), cycle.getValue().getVariables(),
                         "variables of " + cycle.getKey());
        }
    }
}

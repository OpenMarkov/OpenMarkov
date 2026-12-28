/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.inference.algorithm.temporalevaluation;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.model.network.Criterion;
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
import org.openmarkov.inference.algorithm.temporalevaluation.tasks.MIDTemporalEvolution;
import org.openmarkov.inference.algorithm.variableElimination.tasks.VETemporalEvolution;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

/**
 * A Markov influence diagram, evaluated up to cycle 3, in which a patient is healthy or ill in each cycle: healthy
 * with probability 0.6 in cycle 0; with the option «cure», healthy in the next cycle; with «wait», a healthy patient
 * falls ill with probability 0.2 and an ill one stays ill with probability 0.9. Each cycle, being ill costs 100. The
 * patient is ill in cycle 1, which cannot happen with «cure».
 * <p>
 * The temporal evolution of a MID builds the network cycle by cycle, so each cycle had only the findings up to it:
 * in cycle 0 the patient was ill with the probability before the finding, 0.4, instead of 0.75, and the option «cure»
 * was not left at zero in cycles 0 and 1. A pass backwards from the last cycle with a finding brings the later
 * findings in, and the evolution is that of the whole expanded network.
 *
 * @author jperez-martin
 */
@Tag(TestSpeed.FAST)
class TheTemporalEvolutionOfAMIDTakesIntoAccountTheFindingsOfLaterCyclesTest {

    private ProbNet network;
    private Variable therapy;
    private EvidenceCase illInCycle1;

    private static Variable inCycle(Variable variable, int cycle) {
        variable.setBaseName(variable.getName());
        variable.setTimeSlice(cycle);
        return variable;
    }

    @BeforeEach void buildTheNetwork() throws Exception {
        network = new ProbNet(MIDType.getUniqueInstance());
        network.getInferenceOptions().getTemporalOptions().setHorizon(3);
        Criterion costCriterion = new Criterion("Cost", "euro");
        network.setDecisionCriteria(List.of(costCriterion));

        Variable patientInCycle0 = inCycle(new Variable("Patient", "healthy", "ill"), 0);
        Variable patientInCycle1 = inCycle(new Variable("Patient", "healthy", "ill"), 1);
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
        illInCycle1 = new EvidenceCase();
        illInCycle1.addFinding(new Finding(patientInCycle1, patientInCycle1.getStateIndex("ill")));
    }

    private Map<Variable, TablePotential> byMID(String name) throws Exception {
        MIDTemporalEvolution evolution = new MIDTemporalEvolution(network, network.getVariable(name, 0));
        evolution.setPreResolutionEvidence(illInCycle1);
        evolution.setDecisionVariable(therapy);
        return evolution.getTemporalEvolution();
    }

    private Map<Variable, TablePotential> byVariableElimination(String name) throws Exception {
        VETemporalEvolution evolution = new VETemporalEvolution(network, network.getVariable(name, 0));
        evolution.setPreResolutionEvidence(illInCycle1);
        evolution.setDecisionVariable(therapy);
        return evolution.getTemporalEvolution();
    }

    private static double[] inCycle(Map<Variable, TablePotential> values, int cycle) {
        return values.entrySet().stream()
                     .filter(entry -> entry.getKey().getTimeSlice() == cycle)
                     .findFirst().orElseThrow().getValue().getValues();
    }

    /** Each column is an option of the therapy: «cure», impossible, at zero, and then «wait». */
    @Test void theProbabilitiesOfEachCycleAreConditionedOnTheLaterFindings() throws Exception {
        Map<Variable, TablePotential> patient = byMID("Patient");

        assertArrayEquals(new double[] {0, 0, 0.25, 0.75}, inCycle(patient, 0), 1E-9);
        assertArrayEquals(new double[] {0, 0, 0, 1}, inCycle(patient, 1), 1E-9);
        assertArrayEquals(new double[] {0, 0, 0.1, 0.9}, inCycle(patient, 2), 1E-9);
        assertArrayEquals(new double[] {0, 0, 0.17, 0.83}, inCycle(patient, 3), 1E-9);
    }

    @Test void theUtilityOfEachCycleIsConditionedOnTheLaterFindings() throws Exception {
        Map<Variable, TablePotential> cost = byMID("Cost");

        assertArrayEquals(new double[] {0, 75}, inCycle(cost, 0), 1E-9);
        assertArrayEquals(new double[] {0, 100}, inCycle(cost, 1), 1E-9);
        assertArrayEquals(new double[] {0, 90}, inCycle(cost, 2), 1E-9);
        assertArrayEquals(new double[] {0, 83}, inCycle(cost, 3), 1E-9);
    }

    @Test void theEvolutionIsThatOfTheWholeExpandedNetwork() throws Exception {
        for (String name : List.of("Patient", "Cost")) {
            Map<Variable, TablePotential> byMID = byMID(name);
            Map<Variable, TablePotential> byVariableElimination = byVariableElimination(name);
            for (int cycle = 0; cycle <= 3; cycle++) {
                assertArrayEquals(inCycle(byVariableElimination, cycle), inCycle(byMID, cycle), 1E-9,
                                  name + " in cycle " + cycle);
            }
        }
    }
}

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
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.ExactDistrPotential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.SumPotential;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.type.MIDType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.inference.algorithm.temporalevaluation.tasks.MIDTemporalEvolution;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

/**
 * A Markov influence diagram, evaluated up to cycle 3, in which a patient is healthy or ill in each cycle: healthy
 * with probability 0.6 in cycle 0; with the option «cure», healthy in the next cycle; with «wait», a healthy patient
 * falls ill with probability 0.2 and an ill one stays ill with probability 0.9. Each cycle, the cost of the drugs is
 * 100 if ill, the cost of the visits is 10 if healthy and 20 if ill, and the total cost adds both up.
 * <p>
 * The temporal evolution of a MID removed every utility node but the one asked for before expanding the network, so
 * the evolution of the total cost lost the two it adds up, and the expansion failed.
 *
 * @author jperez-martin
 */
@Tag(TestSpeed.FAST)
class TheTemporalEvolutionOfAUtilityThatAddsOthersTest {

    private ProbNet network;
    private Variable therapy;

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
            int cycle = patient.getTimeSlice();
            Variable drugs = utility("Drugs", cycle, costCriterion, patient, new double[] {0, 100});
            Variable visits = utility("Visits", cycle, costCriterion, patient, new double[] {10, 20});
            Variable total = inCycle(new Variable("Total cost"), cycle);
            total.setDecisionCriterion(costCriterion);
            network.addNode(total, NodeType.UTILITY);
            network.addLink(drugs, total, true);
            network.addLink(visits, total, true);
            network.getNode(total).setPotential(new SumPotential(List.of(total, drugs, visits),
                                                                 PotentialRole.UNSPECIFIED));
        }
    }

    private Variable utility(String name, int cycle, Criterion criterion, Variable patient, double[] values)
            throws Exception {
        Variable utility = inCycle(new Variable(name), cycle);
        utility.setDecisionCriterion(criterion);
        network.addNode(utility, NodeType.UTILITY);
        network.addLink(patient, utility, true);
        network.getNode(utility).setPotential(new ExactDistrPotential(List.of(utility, patient),
                                                                      PotentialRole.UNSPECIFIED, values));
        return utility;
    }

    private double[] inCycle(String name, int cycle) throws Exception {
        MIDTemporalEvolution evolution = new MIDTemporalEvolution(network, network.getVariable(name, 0));
        evolution.setPreResolutionEvidence(new EvidenceCase());
        evolution.setDecisionVariable(therapy);
        Map<Variable, TablePotential> values = evolution.getTemporalEvolution();
        double[] inTheCycle = values.entrySet().stream()
                                    .filter(entry -> entry.getKey().getTimeSlice() == cycle)
                                    .findFirst().orElseThrow().getValue().getValues();
        // a value equal for both options may come without the therapy
        return inTheCycle.length == 1 ? new double[] {inTheCycle[0], inTheCycle[0]} : inTheCycle;
    }

    /** One value per option of the therapy, «cure» and «wait»: in cycle 0, 0.4 ill with both. */
    @Test void theTotalCostOfEachCycleIsTheSumOfTheCostsItAddsUp() throws Exception {
        assertArrayEquals(new double[] {54, 54}, inCycle("Total cost", 0), 1E-9);
        assertArrayEquals(new double[] {10, 0.48 * 120 + 0.52 * 10}, inCycle("Total cost", 1), 1E-9);
        for (int cycle = 0; cycle <= 3; cycle++) {
            double[] drugs = inCycle("Drugs", cycle);
            double[] visits = inCycle("Visits", cycle);
            assertArrayEquals(new double[] {drugs[0] + visits[0], drugs[1] + visits[1]}, inCycle("Total cost", cycle),
                              1E-9, "cycle " + cycle);
        }
    }
}

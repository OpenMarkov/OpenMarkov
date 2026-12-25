/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.inference.algorithm.variableElimination;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.model.network.CycleLength;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.CycleLengthShift;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.type.MIDType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.inference.algorithm.variableElimination.tasks.VEPropagation;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

/**
 * With a cycle length shift, a variable with states takes in each cycle the state that follows the one of the
 * previous cycle, and the last state stays as it is.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class ACycleLengthShiftMovesEachStateToTheNextTest {

    private final Variable before = new Variable("S", "a", "b", "c");
    private final Variable after = new Variable("S", "a", "b", "c");
    private final ProbNet network = network();

    @Test void eachProbabilityMovesToTheNextState() throws Exception {
        assertArrayEquals(new double[]{0, 0.2, 0.8}, probabilitiesOf(after, new EvidenceCase()), 1e-12);
    }

    @Test void aFindingInACycleSaysTheStateOfTheOther() throws Exception {
        assertArrayEquals(new double[]{0, 0, 1}, probabilitiesOf(after, new EvidenceCase(List.of(new Finding(before, 1)))), 1e-12);
        assertArrayEquals(new double[]{0, 0, 1}, probabilitiesOf(after, new EvidenceCase(List.of(new Finding(before, 2)))), 1e-12);
        assertArrayEquals(new double[]{1, 0, 0}, probabilitiesOf(before, new EvidenceCase(List.of(new Finding(after, 1)))), 1e-12);
        assertArrayEquals(new double[]{0, 0.375, 0.625}, probabilitiesOf(before, new EvidenceCase(List.of(new Finding(after, 2)))), 1e-12);
    }

    private double[] probabilitiesOf(Variable variable, EvidenceCase evidence) throws Exception {
        VEPropagation propagation = new VEPropagation(network);
        propagation.setPreResolutionEvidence(evidence.extendedWith(network));
        propagation.setVariablesOfInterest(List.of(variable));
        return propagation.getPosteriorValues().get(variable).getValues();
    }

    /** «S [0]», with probabilities 0.2, 0.3 and 0.5, and «S [1]», its cycle length shift. */
    private ProbNet network() {
        ProbNet network = new ProbNet(MIDType.getUniqueInstance());
        before.setTimeSlice(0);
        after.setTimeSlice(1);
        TablePotential first = new TablePotential(List.of(before), PotentialRole.CONDITIONAL_PROBABILITY);
        first.setValues(new double[]{0.2, 0.3, 0.5});
        network.addNode(before, NodeType.CHANCE).setPotential(first);
        network.addNode(after, NodeType.CHANCE);
        network.addLink(before, after, true);
        network.getNode(after).setPotential(
                new CycleLengthShift(List.of(after, before), new CycleLength(CycleLength.Unit.YEAR, 1)));
        return network;
    }
}

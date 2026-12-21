/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.inference.algorithm.temporalevaluation;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.UnrecoverableException;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.UniformPotential;
import org.openmarkov.core.model.network.type.MIDType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.inference.algorithm.temporalevaluation.tasks.MIDTemporalEvolution;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * If a numeric variable with a uniform distribution has no finding, the temporal evolution says so as an expected
 * error, whose message is for the user.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class TheTemporalEvolutionAsksForTheFindingOfANumericVariableTest {

    @Test void theMessageNamesTheVariable() {
        ProbNet probNet = new ProbNet(MIDType.getUniqueInstance());
        Variable age = new Variable("Age");
        age.setTimeSlice(0);
        Variable state = new Variable("State", "ill", "healthy");
        state.setTimeSlice(0);
        Node ageNode = probNet.addNode(age, NodeType.CHANCE);
        Node stateNode = probNet.addNode(state, NodeType.CHANCE);
        ageNode.setPotentials(List.of(new UniformPotential(List.of(age), PotentialRole.CONDITIONAL_PROBABILITY)));
        stateNode.setPotentials(List.of(new TablePotential(List.of(state), PotentialRole.CONDITIONAL_PROBABILITY,
                                                           new double[] { 0.3, 0.7 })));
        probNet.getInferenceOptions().getTemporalOptions().setHorizon(1);

        UnrecoverableException refused = assertThrows(UnrecoverableException.class,
                                                      () -> new MIDTemporalEvolution(probNet, state).getTemporalEvolution());
        assertEquals("Age",
                     assertInstanceOf(NonProjectablePotentialException.NumericVariableNeedsAFinding.class,
                                      refused.getCause()).variable.getBaseName());
    }
}

/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.model.network.potential;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.exception.NotSupportedOperationException;
import org.openmarkov.core.expression.VariableExpression;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.core.model.network.type.DESNetworkType;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * The formula of the starting time of a piecewise exponential relation is on the parents of the relation: it goes on
 * to those of the copy of the network, and stops the change of the order of the states whose position it uses.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class TheStartingTimeOfAPiecewiseExponentialFollowsItsParentsTest {

    private static final double[] RANDOM = {0.5};

    private final Variable death = death();
    private final Variable age = new Variable("Age");
    private final Variable group = new Variable("Group", "g0", "g1", "g2");
    private final Variable sex = new Variable("Sex", "man", "woman");

    /** What copying and pasting the event and its parent do: a copy of the network whose variables get other names. */
    @Test void aPastedEventStartsAtTheTimeOfThePastedParent() throws Exception {
        ProbNet network = network("{Age}", age);
        double expected = sample(network.getNode(death).getPotential(), new Finding(age, 50.0));

        ProbNet copy = network.deepCopy();
        PiecewiseExponentialPotential pasted = (PiecewiseExponentialPotential) copy.getNode("Death").getPotential();
        Variable copiedAge = pasted.getVariable(1);
        assertSame(copiedAge, pasted.getNumericVariables().getFirst());
        Variable pastedAge = new Variable(copiedAge);
        pastedAge.setName("Age'");
        pasted.replaceVariable(1, pastedAge);

        assertEquals("{Age'}", pasted.getInitTimeFunction().getFunction().asStringExpression());
        assertSame(pastedAge, pasted.getNumericVariables().getFirst());
        assertEquals(expected, sample(pasted, new Finding(pastedAge, 50.0)), 1e-12);
        assertEquals("{Age}", ((PiecewiseExponentialPotential) network.getNode(death).getPotential())
                .getInitTimeFunction().getFunction().asStringExpression());
    }

    @Test void theStatesOfTheParentThatGivesTheTimeKeepTheirOrder() {
        Potential relation = network("{Group}*10", group, sex).getNode(death).getPotential();

        assertNotNull(relation.whyStatesCannotBeReordered(group));
        assertThrows(NotSupportedOperationException.class, () -> relation.reorder(group, group.getStates()));
        assertNull(relation.whyStatesCannotBeReordered(sex));
        assertNotNull(relation.reorder(sex, sex.getStates()));
    }

    private static double sample(Potential relation, Finding finding) throws Exception {
        return ((PiecewiseExponentialPotential) relation).sampleConditionedVariable(RANDOM,
                                                                                   new EvidenceCase(List.of(finding)));
    }

    /** An event, with a table of three stretches, that starts at the time given by the formula. */
    private ProbNet network(String startingTime, Variable... parents) {
        ProbNet network = new ProbNet(DESNetworkType.getUniqueInstance());
        network.addNode(death, NodeType.EVENT);
        for (Variable parent : parents) {
            network.addNode(parent, NodeType.CHANCE);
            network.addLink(parent, death, true);
        }
        List<Variable> variables = new ArrayList<>(List.of(parents));
        variables.addFirst(death);
        PotentialRole role = PotentialRole.CONDITIONAL_PROBABILITY;
        network.getNode(death).setPotential(new PiecewiseExponentialPotential(
                variables, role, new TreeMap<>(Map.of(0.0, 0.1, 20.0, 0.2, 60.0, 0.5)),
                new FunctionPotential(variables, role, new VariableExpression(variables, startingTime)), false));
        return network;
    }

    private static Variable death() {
        Variable death = new Variable("Death", "no", "yes");
        death.setVariableType(VariableType.EVENT);
        return death;
    }
}

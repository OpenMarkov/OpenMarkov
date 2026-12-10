/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.model.network.potential.treeADD;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDPotential;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * The tree of Y asks for D and has a numeric parent, N. A copy of the tree in which N is made discrete, as an
 * evaluation does, has the discrete variable, and the tree keeps the numeric one.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class MakingACopyOfATreeDiscreteLeavesTheTreeAsItWasTest {

    @Test void theTreeKeepsTheNumericVariable() {
        Variable y = new Variable("Y", "no", "yes");
        Variable d = new Variable("D", "d1", "d2");
        Variable n = new Variable("N");
        Variable discreteN = new Variable("N", "low", "high");
        discreteN.setVariableType(VariableType.DISCRETIZED);
        TreeADDPotential tree = new TreeADDPotential(new ArrayList<>(List.of(y, d, n)), d,
                                                     PotentialRole.CONDITIONAL_PROBABILITY);
        String treeBefore = tree.toString();

        TreeADDPotential copy = (TreeADDPotential) tree.copy();
        copy.replaceNumericVariable(discreteN);

        assertSame(discreteN, copy.getVariables().get(2));
        assertSame(n, tree.getVariables().get(2));
        assertEquals(treeBefore, tree.toString());
    }
}

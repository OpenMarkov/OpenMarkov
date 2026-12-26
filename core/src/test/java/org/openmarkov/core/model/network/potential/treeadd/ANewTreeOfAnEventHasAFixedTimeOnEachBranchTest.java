/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.model.network.potential.treeadd;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.model.network.Configuration;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.core.model.network.potential.DeltaPotential;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

/**
 * The branches of a new tree of an event end in the fixed time that a new event has, instead of in a table.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class ANewTreeOfAnEventHasAFixedTimeOnEachBranchTest {

    private static final PotentialRole ROLE = PotentialRole.CONDITIONAL_PROBABILITY;

    private final Variable sex = new Variable("Sex", "male", "female");
    private final Variable onset = new Variable("Onset", "no", "yes");
    private final Variable relapse = new Variable("Relapse", "no", "yes");

    ANewTreeOfAnEventHasAFixedTimeOnEachBranchTest() {
        onset.setVariableType(VariableType.EVENT);
        relapse.setVariableType(VariableType.EVENT);
    }

    @Test void ofAnEventWithAChanceParent() throws Exception {
        TreeADDPotential tree = new TreeADDPotential(new ArrayList<>(List.of(onset, sex)), ROLE);

        assertFixedTimes(2, tree);
        Configuration man = new Configuration();
        man.addFinding(sex, 0);
        assertEquals(0.02, tree.sampleConditionedVariable(new double[]{0.5}, man));
    }

    @Test void ofAnEventWithAnotherEventAsParent() {
        TreeWithEventsPotential trees = new TreeWithEventsPotential(new ArrayList<>(List.of(relapse, onset, sex)), ROLE);

        trees.getTrees().values().forEach(tree -> assertFixedTimes(tree.getBranches().size(), tree));
    }

    private static void assertFixedTimes(int branches, TreeADDPotential tree) {
        assertEquals(branches, tree.getLeaves().size());
        for (Potential leaf : tree.getLeaves()) {
            assertEquals(0.02, assertInstanceOf(DeltaPotential.class, leaf).getNumericValue());
        }
    }
}

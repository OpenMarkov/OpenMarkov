/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.model.network.potential.treeadd;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.core.model.network.modelUncertainty.RangeFunction;
import org.openmarkov.core.model.network.modelUncertainty.UncertainValue;
import org.openmarkov.core.model.network.potential.DESSimulablePotential;
import org.openmarkov.core.model.network.potential.ExactDistrPotential;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The value of «Cost» is 1, with an uncertainty from 100 to 200, in every branch of its tree. A sample of a tree with
 * events, or with excluded events, gives a value of that interval, and the tree sampled still gives 1.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class ATreeOfANetworkOfEventsIsSampledTest {

    private static final Variable COST = new Variable("Cost");
    private static final Variable EVENT = event();
    private static final Variable SEX = new Variable("Sex", "male", "female");

    private static Variable event() {
        Variable event = new Variable("Event", "no", "yes");
        event.setVariableType(VariableType.EVENT);
        return event;
    }

    private static void putUncertainLeaves(TreeADDPotential tree) {
        for (TreeADDBranch branch : tree.getBranches()) {
            ExactDistrPotential leaf = new ExactDistrPotential(List.of(COST), PotentialRole.UNSPECIFIED,
                                                               new double[] { 1 });
            leaf.setUncertainValues(new UncertainValue[] { new UncertainValue(new RangeFunction(100, 200)) });
            branch.setLeaf(leaf);
        }
    }

    private static double valueOf(Potential relation) throws Exception {
        EvidenceCase parents = new EvidenceCase();
        parents.addFinding(new Finding(EVENT, 1));
        parents.addFinding(new Finding(SEX, 0));
        return ((DESSimulablePotential) relation).sampleConditionedVariable(new double[] { 0.5 }, parents);
    }

    private static void assertIsSampled(Potential relation) throws Exception {
        double sampled = valueOf(relation.sample(new Random(1)));
        assertTrue(sampled >= 100 && sampled <= 200, "sampled " + sampled);
        assertEquals(1, valueOf(relation));
    }

    @Test void aTreeWithEvents() throws Exception {
        TreeWithEventsPotential relation =
                new TreeWithEventsPotential(List.of(COST, EVENT, SEX), PotentialRole.UNSPECIFIED);
        putUncertainLeaves(relation.getTree(EVENT));
        assertIsSampled(relation);
    }

    @Test void aTreeWithExcludedEvents() throws Exception {
        TreeWithExcludedEventsPotential relation =
                new TreeWithExcludedEventsPotential(List.of(COST, EVENT, SEX), PotentialRole.UNSPECIFIED);
        putUncertainLeaves(relation.getNoEventTree());
        assertIsSampled(relation);
    }
}

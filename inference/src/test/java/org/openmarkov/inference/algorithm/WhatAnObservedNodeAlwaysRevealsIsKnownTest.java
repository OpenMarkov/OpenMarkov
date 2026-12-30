/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.inference.algorithm;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.model.network.Criterion;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In an asymmetric network too, what an always-observed node reveals in all its states is known as soon as it can be:
 * from the start or, if it depends on a decision, once that decision is made. «Symptom» is always observed and
 * reveals «Sign».
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class WhatAnObservedNodeAlwaysRevealsIsKnownTest extends HandMadeNetwork {

    private final Variable symptom = new Variable("Symptom", "absent", "present");
    private final Variable sign = new Variable("Sign", "negative", "positive");
    private final Variable treat = new Variable("Treat?", "no", "yes");
    private final Criterion criterion = net.getDecisionCriteria().getFirst();

    /** The treatment is worth 10 when it matches «Sign», which is known. */
    @Test void theDecisionCountsOnIt() throws Exception {
        addObserved(symptom, List.of(), 0.5, 0.5);
        addSign(List.of(symptom), 0.8, 0.2, 0.2, 0.8);
        addTreatmentThatRevealsItsEffect();
        addUtility("Utility", criterion, List.of(treat, sign), 10, 0, 0, 10);

        assertUtility(10);
        assertFalse(net.getNode(sign).isAlwaysObserved(), "the network evaluated has changed");
    }

    /** To treat is worth 10, and «Sign» forbids it when it is negative, half of the times. */
    @Test void whatItForbidsIsNotChosen() throws Exception {
        addObserved(symptom, List.of(), 0.5, 0.5);
        addSign(List.of(symptom), 0.8, 0.2, 0.2, 0.8);
        net.addNode(treat, NodeType.DECISION);
        net.addLink(sign, treat, true);
        forbid(sign, 0, treat, 1);
        addUtility("Utility", criterion, List.of(treat), 0, 10);

        assertUtility(5);
    }

    /** «Sign» reveals «Mark», which the treatment has to match. */
    @Test void whatItRevealsInTurnIsKnownToo() throws Exception {
        Variable mark = new Variable("Mark", "low", "high");
        addObserved(symptom, List.of(), 0.5, 0.5);
        addSign(List.of(symptom), 0.8, 0.2, 0.2, 0.8);
        addChance(mark, List.of(sign), 0.9, 0.1, 0.1, 0.9);
        reveal(sign, mark, 0, 1);
        addTreatmentThatRevealsItsEffect();
        addUtility("Utility", criterion, List.of(treat, mark), 10, 0, 0, 10);

        assertUtility(10);
    }

    /** «Sign» depends on «Test?», which can be made before the treatment or after it: the best is before. */
    @Test void ifItDependsOnADecisionItIsKnownOnceThatDecisionIsMade() throws Exception {
        Variable test = new Variable("Test?", "no", "yes");
        addObserved(symptom, List.of(), 0.5, 0.5);
        net.addNode(test, NodeType.DECISION);
        addSign(List.of(symptom, test), 0.5, 0.5, 0.5, 0.5, 0.8, 0.2, 0.2, 0.8);
        addTreatmentThatRevealsItsEffect();
        addUtility("Utility", criterion, List.of(treat, sign), 10, 0, 0, 10);

        assertUtility(10);
        assertTrue(net.getLink(net.getNode(test), net.getNode(sign), true).getRevealingStates().isEmpty(),
                   "the network evaluated has changed");
    }

    private void addSign(List<Variable> parents, double... probabilities) {
        addChance(sign, parents, probabilities);
        reveal(symptom, sign, 0, 1);
    }

    /** The effect is revealed only if the treatment is given: this makes the network asymmetric. */
    private void addTreatmentThatRevealsItsEffect() {
        Variable effect = new Variable("Effect", "none", "some");
        net.addNode(treat, NodeType.DECISION);
        addChance(effect, List.of(treat), 0.5, 0.5, 0.5, 0.5);
        reveal(treat, effect, 1);
    }
}

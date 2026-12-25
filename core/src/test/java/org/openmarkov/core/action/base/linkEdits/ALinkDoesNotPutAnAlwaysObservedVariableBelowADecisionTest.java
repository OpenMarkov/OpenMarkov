/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.action.base.linkEdits;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.exception.ConstraintViolatedException.AlwaysObservedVariableIsDescendantOfDecisionNode;
import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.constraint.ConstraintChecker;
import org.openmarkov.core.model.network.type.DecisionAnalysisNetworkType;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * A directed link is refused when it would put an always observed variable below a decision, and only then. The
 * network has the decision «Therapy», «Disease» with its always observed «Symptom», and the always observed «Age».
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class ALinkDoesNotPutAnAlwaysObservedVariableBelowADecisionTest {

    private ProbNet net;
    private Node therapy;
    private Node disease;
    private Node symptom;
    private Node age;

    @BeforeEach void aDecisionAndTwoAlwaysObservedVariables() {
        net = new ProbNet(DecisionAnalysisNetworkType.getUniqueInstance());
        therapy = net.addNode(new Variable("Therapy", "no", "yes"), NodeType.DECISION);
        disease = net.addNode(new Variable("Disease", "absent", "present"), NodeType.CHANCE);
        symptom = net.addNode(new Variable("Symptom", "absent", "present"), NodeType.CHANCE);
        age = net.addNode(new Variable("Age", "young", "old"), NodeType.CHANCE);
        symptom.setAlwaysObserved(true);
        age.setAlwaysObserved(true);
        net.addLink(disease, symptom, true);
    }

    private AddLinkEdit link(Node from, Node to) {
        return new AddLinkEdit(net, from.getVariable(), to.getVariable(), true);
    }

    private List<ConstraintViolatedException> refusals(Node from, Node to) {
        ConstraintChecker checker = new ConstraintChecker(net);
        link(from, to).checkConstraints(checker);
        return checker.getViolations();
    }

    private void assertRefusedBecauseOfSymptomBelowTherapy(Node from, Node to) {
        List<ConstraintViolatedException> refusals = refusals(from, to);
        assertEquals(1, refusals.size());
        var refusal = assertInstanceOf(AlwaysObservedVariableIsDescendantOfDecisionNode.class, refusals.getFirst());
        assertSame(symptom, refusal.alwaysObservedNode);
        assertSame(therapy, refusal.decisionNode);
        assertThrows(DoEditException.class, () -> link(from, to).executeEdit());
        assertNull(net.getLink(from, to, true));
    }

    @Test void aLinkFromADecisionToAnAncestorOfTheVariableIsRefused() {
        assertRefusedBecauseOfSymptomBelowTherapy(therapy, disease);
    }

    @Test void aLinkFromADecisionToTheVariableIsRefused() {
        assertRefusedBecauseOfSymptomBelowTherapy(therapy, symptom);
    }

    @Test void aLinkFromADescendantOfADecisionIsRefused() {
        Node result = net.addNode(new Variable("Result of test", "negative", "positive"), NodeType.CHANCE);
        net.addLink(therapy, result, true);

        assertRefusedBecauseOfSymptomBelowTherapy(result, disease);
    }

    @Test void aLinkBetweenTwoAlwaysObservedVariablesIsAccepted() {
        assertEquals(List.of(), refusals(age, symptom));
        assertEquals(List.of(), refusals(symptom, age));
    }

    @Test void aLinkIsNotBlamedForWhatTheNetworkAlreadyBroke() {
        net.addLink(therapy, symptom, true);

        assertEquals(List.of(), refusals(therapy, disease));
    }
}

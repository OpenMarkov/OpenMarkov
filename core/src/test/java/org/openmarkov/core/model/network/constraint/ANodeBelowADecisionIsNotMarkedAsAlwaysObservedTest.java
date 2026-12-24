/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.model.network.constraint;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.action.base.ConstraintChecker;
import org.openmarkov.core.action.core.NodeAlwaysObservedEdit;
import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A node that is below a decision is not marked as always observed.
 *
 * @author Manuel Arias
 */
class ANodeBelowADecisionIsNotMarkedAsAlwaysObservedTest {
    
    private ProbNet probNet;
    private Node decision;
    private Node below;
    private Node apart;
    
    @BeforeEach void aDecisionWithAGrandchild() {
        probNet = new ProbNet();
        probNet.removeConstraints(probNet.getConstraints());
        probNet.addConstraint(new NoAlwaysObservedDescendantOfDecision());
        decision = probNet.addNode(new Variable("Therapy", "no", "yes"), NodeType.DECISION);
        Node child = probNet.addNode(new Variable("Effect", "no", "yes"), NodeType.CHANCE);
        below = probNet.addNode(new Variable("Symptom", "no", "yes"), NodeType.CHANCE);
        apart = probNet.addNode(new Variable("Age", "young", "old"), NodeType.CHANCE);
        probNet.addLink(decision, child, true);
        probNet.addLink(child, below, true);
    }
    
    private List<ConstraintViolatedException> refusals(Node node, boolean alwaysObserved) {
        ConstraintChecker checker = new ConstraintChecker(probNet);
        new NodeAlwaysObservedEdit(node, alwaysObserved).checkConstraints(checker);
        return checker.getViolations();
    }
    
    @Test void markingADescendantOfADecisionIsRefused() {
        List<ConstraintViolatedException> refusals = refusals(below, true);
        
        assertEquals(1, refusals.size());
        var refusal = assertInstanceOf(
                ConstraintViolatedException.AlwaysObservedVariableIsDescendantOfDecisionNode.class, refusals.getFirst());
        assertSame(below, refusal.alwaysObservedNode);
        assertSame(decision, refusal.decisionNode);
    }
    
    @Test void markingANodeThatIsNotBelowADecisionIsAccepted() {
        assertTrue(refusals(apart, true).isEmpty());
    }
    
    @Test void unmarkingIsAccepted() {
        assertTrue(refusals(below, false).isEmpty());
    }
    
    @Test void aNetworkWithoutTheConstraintAcceptsTheMark() {
        probNet.removeConstraints(probNet.getConstraints());
        
        assertTrue(refusals(below, true).isEmpty());
    }
}

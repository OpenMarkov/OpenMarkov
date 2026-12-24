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
import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.action.base.StateAction;
import org.openmarkov.core.action.core.RevelationIntervalEdit;
import org.openmarkov.core.action.core.RevelationStateEdit;
import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.model.graph.Link;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Where revelation is not admitted, no state and no interval is added to those with which a link reveals; removing
 * them is accepted.
 *
 * @author Manuel Arias
 */
class ALinkIsNotMadeToRevealWhereRevelationIsNotAdmittedTest {
    
    private ProbNet probNet;
    private Variable a;
    private Link<Node> link;
    
    @BeforeEach void aLinkInANetworkWithTheConstraint() {
        probNet = new ProbNet();
        probNet.removeConstraints(probNet.getConstraints());
        probNet.addConstraint(new NoRevelationArc());
        a = new Variable("A", "a1", "a2");
        Node from = probNet.addNode(a, NodeType.CHANCE);
        Node to = probNet.addNode(new Variable("B", "b1", "b2"), NodeType.CHANCE);
        probNet.addLink(from, to, true);
        link = probNet.getLink(from, to, true);
    }
    
    private List<ConstraintViolatedException> refusals(PNEdit edit) {
        ConstraintChecker checker = new ConstraintChecker(probNet);
        edit.checkConstraints(checker);
        return checker.getViolations();
    }
    
    private void assertRefused(PNEdit edit) {
        List<ConstraintViolatedException> refusals = refusals(edit);
        
        assertEquals(1, refusals.size());
        assertInstanceOf(ConstraintViolatedException.NetworkCannotHaveRevelationArcs.class, refusals.getFirst());
    }
    
    @Test void addingAStateThatRevealsIsRefused() {
        assertRefused(new RevelationStateEdit(link, a.getStates()[1], true));
    }
    
    @Test void removingAStateThatRevealsIsAccepted() {
        assertTrue(refusals(new RevelationStateEdit(link, a.getStates()[1], false)).isEmpty());
    }
    
    @Test void addingAnIntervalThatRevealsIsRefused() {
        assertRefused(new RevelationIntervalEdit(link, StateAction.ADD, 0, 0, true));
    }
    
    @Test void removingAnIntervalThatRevealsIsAccepted() {
        assertTrue(refusals(new RevelationIntervalEdit(link, StateAction.REMOVE, 0, 0, true)).isEmpty());
    }
    
    @Test void aNetworkWithoutTheConstraintAcceptsBoth() {
        probNet.removeConstraints(probNet.getConstraints());
        
        assertTrue(refusals(new RevelationStateEdit(link, a.getStates()[1], true)).isEmpty());
        assertTrue(refusals(new RevelationIntervalEdit(link, StateAction.ADD, 0, 0, true)).isEmpty());
    }
}

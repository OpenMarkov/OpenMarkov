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
import org.openmarkov.core.action.base.linkEdits.AddLinkEdit;
import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A new directed link from a temporal variable to a temporal variable of an earlier time slice is refused.
 *
 * @author Manuel Arias
 */
class ALinkDoesNotGoBackInTimeTest {
    
    private static final Class<?> REFUSAL = ConstraintViolatedException.CannotAddLinkToAPreviousTimeSlice.class;
    
    private ProbNet probNet;
    
    private Node x0;
    private Node y0;
    private Node x1;
    private Node timeless;
    
    private Node node(String name) {
        return probNet.addNode(new Variable(name, "no", "yes"), NodeType.CHANCE);
    }
    
    private Node node(String name, int timeSlice) {
        Variable variable = new Variable(name, "no", "yes");
        variable.setTimeSlice(timeSlice);
        return probNet.addNode(variable, NodeType.CHANCE);
    }
    
    private List<ConstraintViolatedException> refusals(Node from, Node to, boolean directed) {
        ConstraintChecker checker = new ConstraintChecker(probNet);
        new AddLinkEdit(probNet, from.getVariable(), to.getVariable(), directed).checkConstraints(checker);
        return checker.getViolations();
    }
    
    private boolean refused(Node from, Node to, boolean directed) {
        return refusals(from, to, directed).stream().anyMatch(REFUSAL::isInstance);
    }
    
    @BeforeEach void aNetworkWithTwoTimeSlices() {
        probNet = new ProbNet();
        probNet.removeConstraints(probNet.getConstraints());
        probNet.addConstraint(new NoBackwardLink());
        x0 = node("X", 0);
        y0 = node("Y", 0);
        x1 = node("X", 1);
        timeless = node("Z");
    }
    
    @Test void aLinkToAnEarlierTimeSliceIsRefused() {
        assertTrue(refused(x1, y0, true));
    }
    
    @Test void aLinkForwardOrWithinATimeSliceIsAccepted() {
        assertTrue(refusals(y0, x1, true).isEmpty());
        assertTrue(refusals(x0, y0, true).isEmpty());
        assertTrue(refusals(y0, x0, true).isEmpty());
    }
    
    @Test void aLinkWithAVariableWithoutTimeIsAcceptedBothWays() {
        assertTrue(refusals(x1, timeless, true).isEmpty());
        assertTrue(refusals(timeless, x0, true).isEmpty());
    }
    
    @Test void anUndirectedLinkDoesNotGoBackInTime() {
        assertTrue(refusals(x1, y0, false).isEmpty());
    }
    
    @Test void aNetworkWithoutTheConstraintAcceptsTheLink() {
        probNet.removeConstraints(probNet.getConstraints());
        
        assertTrue(refusals(x1, y0, true).isEmpty());
    }
}

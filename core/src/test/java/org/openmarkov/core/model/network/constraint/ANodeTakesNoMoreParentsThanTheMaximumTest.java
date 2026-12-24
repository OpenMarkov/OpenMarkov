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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A new directed link into a node that already has the maximum number of parents is refused.
 *
 * @author Manuel Arias
 */
class ANodeTakesNoMoreParentsThanTheMaximumTest {
    
    private ProbNet probNet;
    
    private Node node(String name, NodeType type) {
        return probNet.addNode(new Variable(name, "no", "yes"), type);
    }
    
    private List<ConstraintViolatedException> refusals(Node from, Node to, boolean directed) {
        ConstraintChecker checker = new ConstraintChecker(probNet);
        new AddLinkEdit(probNet, from.getVariable(), to.getVariable(), directed).checkConstraints(checker);
        return checker.getViolations();
    }
    
    private boolean refused(Node from, Node to, boolean directed, Class<?> refusal) {
        return refusals(from, to, directed).stream().anyMatch(refusal::isInstance);
    }
    
    private static final Class<?> REFUSAL = ConstraintViolatedException.NodeCannotHaveMoreParents.class;
    
    private Node a;
    private Node b;
    private Node c;
    
    @BeforeEach void aNetworkWhereANodeTakesOneParent() {
        probNet = new ProbNet();
        probNet.removeConstraints(probNet.getConstraints());
        probNet.addConstraint(new MaxNumParents(1));
        a = node("A", NodeType.CHANCE);
        b = node("B", NodeType.CHANCE);
        c = node("C", NodeType.CHANCE);
    }
    
    @Test void theFirstParentIsAcceptedAndTheSecondRefused() {
        assertTrue(refusals(a, c, true).isEmpty());
        probNet.addLink(a, c, true);
        
        assertTrue(refused(b, c, true, REFUSAL));
        assertTrue(refusals(c, b, true).isEmpty());
    }
    
    @Test void anUndirectedLinkIsNotAParent() {
        probNet.addLink(a, c, true);
        
        assertTrue(refusals(b, c, false).isEmpty());
    }
    
    @Test void aNetworkWithoutTheConstraintAcceptsTheSecondParent() {
        probNet.addLink(a, c, true);
        probNet.removeConstraints(probNet.getConstraints());
        
        assertTrue(refusals(b, c, true).isEmpty());
    }
    
    @Test void twoMaximumsAreBothApplied() {
        probNet.addConstraint(new MaxNumParents(2));
        probNet.addLink(a, c, true);
        assertEquals(1, refusals(b, c, true).size());
        probNet.removeConstraints(probNet.getConstraints());
        probNet.addLink(b, c, true);
        probNet.addConstraint(new MaxNumParents(1));
        probNet.addConstraint(new MaxNumParents(2));
        
        assertEquals(2, refusals(a, c, true).size());
    }
}

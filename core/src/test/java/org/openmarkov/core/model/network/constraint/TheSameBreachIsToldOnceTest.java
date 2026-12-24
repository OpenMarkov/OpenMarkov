/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.model.network.constraint;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

/**
 * A breach that a constraint finds several times with the same message is told once; breaches with different
 * messages are all told.
 *
 * @author Manuel Arias
 */
class TheSameBreachIsToldOnceTest {
    
    private ProbNet probNet;
    private Node a;
    private Node b;
    
    @BeforeEach void twoNodes() {
        probNet = new ProbNet();
        probNet.removeConstraints(probNet.getConstraints());
        a = probNet.addNode(new Variable("A", "no", "yes"), NodeType.CHANCE);
        b = probNet.addNode(new Variable("B", "no", "yes"), NodeType.CHANCE);
    }
    
    @Test void aDirectedAndAnUndirectedLinkBetweenTwoNodesAreToldOnce() {
        probNet.addConstraint(new NoMultipleLinks());
        probNet.addLink(a, b, true);
        probNet.addLink(a, b, false);
        
        List<ConstraintViolatedException> violations = probNet.getConstraintViolations();
        
        assertEquals(1, violations.size(), violations.toString());
        assertInstanceOf(ConstraintViolatedException.DirectedLinkCannotMatchAnUndirectedLink.class, violations.getFirst());
    }
    
    @Test void eachLinkOfACycleIsStillTold() {
        probNet.addConstraint(new NoCycle());
        probNet.addLink(a, b, true);
        probNet.addLink(b, a, true);
        
        assertEquals(2, probNet.getConstraintViolations().size());
    }
}

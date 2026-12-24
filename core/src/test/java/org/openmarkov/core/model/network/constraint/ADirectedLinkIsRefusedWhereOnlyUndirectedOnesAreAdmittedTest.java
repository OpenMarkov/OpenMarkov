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

import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A new directed link is refused in a network that admits only undirected links.
 *
 * @author Manuel Arias
 */
class ADirectedLinkIsRefusedWhereOnlyUndirectedOnesAreAdmittedTest {
    
    private static final Class<?> REFUSAL = ConstraintViolatedException.OnlyUndirectedLinksCannotHaveChildren.class;
    
    private ProbNet probNet;
    private Node a;
    private Node b;
    
    @BeforeEach void aNetworkWithTheConstraint() {
        probNet = new ProbNet();
        probNet.removeConstraints(probNet.getConstraints());
        probNet.addConstraint(new OnlyUndirectedLinks());
        a = probNet.addNode(new Variable("A", "no", "yes"), NodeType.CHANCE);
        b = probNet.addNode(new Variable("B", "no", "yes"), NodeType.CHANCE);
    }
    
    private Set<Class<?>> refusals(Node from, Node to, boolean directed) {
        ConstraintChecker checker = new ConstraintChecker(probNet);
        new AddLinkEdit(probNet, from.getVariable(), to.getVariable(), directed).checkConstraints(checker);
        return checker.getViolations().stream().map(Object::getClass).collect(Collectors.toSet());
    }
    
    @Test void aDirectedLinkIsRefused() {
        assertTrue(refusals(a, b, true).contains(REFUSAL));
    }
    
    @Test void anUndirectedLinkIsAccepted() {
        assertTrue(refusals(a, b, false).isEmpty());
    }
    
    @Test void aNetworkWithoutTheConstraintAcceptsADirectedLink() {
        probNet.removeConstraints(probNet.getConstraints());
        
        assertTrue(refusals(a, b, true).isEmpty());
    }
}

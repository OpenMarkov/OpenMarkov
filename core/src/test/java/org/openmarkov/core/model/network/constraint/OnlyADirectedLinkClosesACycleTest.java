/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.model.network.constraint;

import org.junit.jupiter.api.Test;
import org.openmarkov.core.action.base.ConstraintChecker;
import org.openmarkov.core.action.base.linkEdits.AddLinkEdit;
import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.model.network.type.MarkovNetworkType;

import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A new link is refused for closing a cycle only when it is directed and there is a directed path from its
 * destination to its origin.
 *
 * @author Manuel Arias
 */
class OnlyADirectedLinkClosesACycleTest {
    
    private ProbNet probNet;
    
    private Node chance(String name) {
        return probNet.addNode(new Variable(name, "no", "yes"), NodeType.CHANCE);
    }
    
    private Set<Class<?>> refusals(Node from, Node to, boolean directed) {
        ConstraintChecker checker = new ConstraintChecker(probNet);
        new AddLinkEdit(probNet, from.getVariable(), to.getVariable(), directed).checkConstraints(checker);
        return checker.getViolations().stream().map(Object::getClass).collect(Collectors.toSet());
    }
    
    @Test void aDirectedLinkThatClosesACycleIsRefused() {
        probNet = new ProbNet(BayesianNetworkType.getUniqueInstance());
        Node a = chance("A");
        Node b = chance("B");
        Node c = chance("C");
        probNet.addLink(a, b, true);
        probNet.addLink(b, c, true);
        
        assertEquals(Set.of(ConstraintViolatedException.ThereIsACycle.class), refusals(c, a, true));
        assertEquals(Set.of(), refusals(a, c, true));
    }
    
    @Test void aDirectedLinkFromANodeToItselfClosesACycle() {
        probNet = new ProbNet(BayesianNetworkType.getUniqueInstance());
        Node a = chance("A");
        
        assertTrue(refusals(a, a, true).contains(ConstraintViolatedException.ThereIsACycle.class));
    }
    
    @Test void anUndirectedLinkIsRefusedForTheSameReasonsInEitherOrder() {
        probNet = new ProbNet(MarkovNetworkType.getUniqueInstance());
        Node a = chance("A");
        Node b = chance("B");
        Node c = chance("C");
        probNet.addLink(a, b, false);
        probNet.addLink(b, c, true);
        
        Set<Class<?>> fromBToC = refusals(b, c, false);
        
        assertEquals(fromBToC, refusals(c, b, false));
        assertFalse(fromBToC.contains(ConstraintViolatedException.ThereIsACycle.class));
        assertFalse(fromBToC.isEmpty());
    }
    
    @Test void anUndirectedLinkFromANodeToItselfIsRefusedOnlyAsASelfLoop() {
        probNet = new ProbNet(MarkovNetworkType.getUniqueInstance());
        Node a = chance("A");
        
        assertEquals(Set.of(ConstraintViolatedException.CannotSelfLink.class), refusals(a, a, false));
    }
}

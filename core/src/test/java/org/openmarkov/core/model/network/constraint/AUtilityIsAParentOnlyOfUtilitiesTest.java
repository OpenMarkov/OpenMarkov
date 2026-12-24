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
 * A new directed link from a utility node to a node that is not a utility node is refused; an undirected link is not a parent.
 *
 * @author Manuel Arias
 */
class AUtilityIsAParentOnlyOfUtilitiesTest {
    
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
    
    private static final Class<?> REFUSAL = ConstraintViolatedException.CannotHaveUtilityParent.class;
    
    private Node cost;
    private Node total;
    private Node disease;
    
    @BeforeEach void aNetworkWithTheConstraintOnly() {
        probNet = new ProbNet();
        probNet.removeConstraints(probNet.getConstraints());
        probNet.addConstraint(new NoUtilityParent());
        cost = node("Cost", NodeType.UTILITY);
        total = node("Total", NodeType.UTILITY);
        disease = node("Disease", NodeType.CHANCE);
    }
    
    @Test void aUtilityCannotBeTheParentOfAChanceNode() {
        assertTrue(refused(cost, disease, true, REFUSAL));
    }
    
    @Test void aUtilityCanBeTheParentOfAUtilityAndTheChildOfAChanceNode() {
        assertTrue(refusals(cost, total, true).isEmpty());
        assertTrue(refusals(disease, cost, true).isEmpty());
    }
    
    @Test void anUndirectedLinkIsAcceptedInEitherOrder() {
        assertTrue(refusals(cost, disease, false).isEmpty());
        assertTrue(refusals(disease, cost, false).isEmpty());
    }
    
    @Test void aNetworkWithoutTheConstraintAcceptsTheLink() {
        probNet.removeConstraints(probNet.getConstraints());
        
        assertTrue(refusals(cost, disease, true).isEmpty());
    }
}

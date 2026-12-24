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
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.core.model.network.type.DESNetworkType;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In a network of events, a new directed link from a node to itself is refused unless the node is an event or a chance node.
 *
 * @author Manuel Arias
 */
class OnlyAnEventOrAChanceNodeIsItsOwnParentTest {
    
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
    
    private static final Class<?> REFUSAL = ConstraintViolatedException.OnlySelfLoopsWithEventAndChanceNodesException.class;
    
    private Node onset;
    private Node sex;
    private Node therapy;
    
    @BeforeEach void aNetworkOfEvents() {
        probNet = new ProbNet(DESNetworkType.getUniqueInstance());
        Variable onsetVariable = new Variable("Onset", "no", "yes");
        onsetVariable.setVariableType(VariableType.EVENT);
        onset = probNet.addNode(onsetVariable, NodeType.EVENT);
        sex = node("Sex", NodeType.CHANCE);
        therapy = node("Therapy", NodeType.DECISION);
    }
    
    @Test void anEventAndAChanceNodeCanBeTheirOwnParents() {
        assertFalse(refused(onset, onset, true, REFUSAL));
        assertFalse(refused(sex, sex, true, REFUSAL));
    }
    
    @Test void aDecisionCannotBeItsOwnParent() {
        assertTrue(refused(therapy, therapy, true, REFUSAL));
    }
    
    @Test void aLinkBetweenTwoNodesIsNotRefusedForThis() {
        assertFalse(refused(therapy, sex, true, REFUSAL));
    }
    
    @Test void anUndirectedLinkIsNotRefusedForThis() {
        assertFalse(refused(therapy, therapy, false, REFUSAL));
        assertTrue(refused(therapy, therapy, false, ConstraintViolatedException.OnlyDirectedLinksAllowed.class));
    }
}

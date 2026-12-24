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
import org.openmarkov.core.action.core.NetworkAgentEdit;
import org.openmarkov.core.action.core.NodeAgentEdit;
import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.StringWithProperties;
import org.openmarkov.core.model.network.Variable;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Where agents are not admitted, no agent is added to the network or given to a node; taking agents away is
 * accepted. Where they are admitted, everything is accepted.
 *
 * @author Manuel Arias
 */
class AnAgentIsAddedOnlyWhereAgentsAreAdmittedTest {
    
    private ProbNet probNet;
    private Node decision;
    
    @BeforeEach void aNetworkWithoutAgents() {
        probNet = new ProbNet();
        probNet.removeConstraints(probNet.getConstraints());
        probNet.addConstraint(new OnlyOneAgent());
        probNet.setAgents(new ArrayList<>());
        decision = probNet.addNode(new Variable("D", "no", "yes"), NodeType.DECISION);
    }
    
    private List<ConstraintViolatedException> refusals(PNEdit edit) {
        ConstraintChecker checker = new ConstraintChecker(probNet);
        edit.checkConstraints(checker);
        return checker.getViolations();
    }
    
    private NetworkAgentEdit networkEdit(StateAction action, Object[][] agentsAfter) {
        return new NetworkAgentEdit(probNet, action, "Agent 1", agentsAfter);
    }
    
    @Test void addingAnAgentToTheNetworkIsRefused() {
        List<ConstraintViolatedException> refusals = refusals(networkEdit(StateAction.ADD, null));
        
        assertEquals(1, refusals.size());
        assertInstanceOf(ConstraintViolatedException.OnlyOneAgentAllowedInNetwork.class, refusals.getFirst());
    }
    
    @Test void renamingAnAgentIsRefused() {
        probNet.setAgents(new ArrayList<>(List.of(new StringWithProperties("Agent 1"))));
        
        List<ConstraintViolatedException> refusals = refusals(networkEdit(StateAction.RENAME, new Object[][]{{"Doctor"}}));
        
        assertEquals(1, refusals.size());
        assertInstanceOf(ConstraintViolatedException.OnlyOneAgentAllowedInNetwork.class, refusals.getFirst());
    }
    
    @Test void removingAnAgentIsAccepted() {
        probNet.setAgents(new ArrayList<>(List.of(new StringWithProperties("Agent 1"), new StringWithProperties("Agent 2"))));
        
        assertTrue(refusals(networkEdit(StateAction.REMOVE, null)).isEmpty());
    }
    
    @Test void givingAnAgentToANodeIsRefused() {
        List<ConstraintViolatedException> refusals = refusals(new NodeAgentEdit(decision, new StringWithProperties("Agent 1")));
        
        assertEquals(1, refusals.size());
        assertInstanceOf(ConstraintViolatedException.OnlyOneAgentAllowed.class, refusals.getFirst());
    }
    
    @Test void leavingANodeWithoutAgentIsAccepted() {
        decision.getVariable().setAgent(new StringWithProperties("Agent 1"));
        
        assertTrue(refusals(new NodeAgentEdit(decision, null)).isEmpty());
    }
    
    @Test void aNetworkThatAdmitsAgentsAcceptsThem() {
        probNet.removeConstraints(probNet.getConstraints());
        
        assertTrue(refusals(networkEdit(StateAction.ADD, null)).isEmpty());
        assertTrue(refusals(new NodeAgentEdit(decision, new StringWithProperties("Agent 1"))).isEmpty());
    }
}

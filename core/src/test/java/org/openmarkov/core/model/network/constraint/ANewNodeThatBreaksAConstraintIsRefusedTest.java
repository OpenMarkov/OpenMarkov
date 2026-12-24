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
import org.openmarkov.core.action.core.AddNodeEdit;
import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.StringWithProperties;
import org.openmarkov.core.model.network.Variable;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Each constraint about the nodes of a network refuses a new node that breaks it and accepts one that does not.
 *
 * @author Manuel Arias
 */
class ANewNodeThatBreaksAConstraintIsRefusedTest {
    
    private ProbNet probNet;
    
    @BeforeEach void aNetworkWithoutConstraints() {
        probNet = new ProbNet();
        probNet.removeConstraints(probNet.getConstraints());
    }
    
    private static Variable discrete(String name) {
        return new Variable(name, "no", "yes");
    }
    
    private static Variable temporal(String name) {
        Variable variable = discrete(name);
        variable.setTimeSlice(0);
        return variable;
    }
    
    private List<ConstraintViolatedException> refusals(Variable variable, NodeType nodeType) {
        ConstraintChecker checker = new ConstraintChecker(probNet);
        new AddNodeEdit(probNet, variable, nodeType, null).checkConstraints(checker);
        return checker.getViolations();
    }
    
    private void assertRefused(Class<?> refusal, Variable variable, NodeType nodeType) {
        List<ConstraintViolatedException> refusals = refusals(variable, nodeType);
        assertEquals(1, refusals.size());
        assertInstanceOf(refusal, refusals.getFirst());
    }
    
    private void assertAccepted(Variable variable, NodeType nodeType) {
        assertTrue(refusals(variable, nodeType).isEmpty());
    }
    
    @Test void aNetworkWithoutConstraintsAcceptsAnyNode() {
        probNet.addNode(discrete("A"), NodeType.CHANCE);
        
        assertAccepted(discrete("A"), NodeType.CHANCE);
        assertAccepted(temporal("B"), NodeType.EVENT);
    }
    
    @Test void aNameAlreadyInTheNetwork() {
        probNet.addConstraint(new DistinctVariableNames());
        probNet.addNode(discrete("A"), NodeType.CHANCE);
        
        assertRefused(ConstraintViolatedException.VariableNameIsAlreadyPresent.class, discrete("A"), NodeType.CHANCE);
        assertAccepted(discrete("B"), NodeType.CHANCE);
    }
    
    @Test void anEmptyName() {
        probNet.addConstraint(new NoEmptyName());
        
        assertRefused(ConstraintViolatedException.NameOfVariableCannotBeEmpty.class, discrete(""), NodeType.CHANCE);
        assertAccepted(discrete("A"), NodeType.CHANCE);
    }
    
    @Test void aTemporalVariableWhereOnlyAtemporalOnesAreAdmitted() {
        probNet.addConstraint(new OnlyAtemporalVariables());
        
        assertRefused(ConstraintViolatedException.OnlyAtemporalVariablesAllowed.class, temporal("A"), NodeType.CHANCE);
        assertAccepted(discrete("A"), NodeType.CHANCE);
    }
    
    @Test void anAtemporalVariableWhereOnlyTemporalOnesAreAdmitted() {
        probNet.addConstraint(new OnlyTemporalVariables());
        
        assertRefused(ConstraintViolatedException.OnlyTemporalVariablesAllowed.class, discrete("A"), NodeType.CHANCE);
        assertAccepted(temporal("A"), NodeType.CHANCE);
    }
    
    @Test void aDecisionWhereOnlyChanceNodesAreAdmitted() {
        probNet.addConstraint(new OnlyChanceNodes());
        
        assertRefused(ConstraintViolatedException.OnlyChanceNodesAllowed.class, discrete("A"), NodeType.DECISION);
        assertAccepted(discrete("A"), NodeType.CHANCE);
    }
    
    @Test void anEventWhereEventsAreNotAdmitted() {
        probNet.addConstraint(new NoEventNodes());
        
        assertRefused(ConstraintViolatedException.CannotHaveEventNodeException.class, discrete("A"), NodeType.EVENT);
        assertAccepted(discrete("A"), NodeType.CHANCE);
    }
    
    @Test void aDiscreteVariableWhereOnlyNumericOnesAreAdmitted() {
        probNet.addConstraint(new OnlyContinuousVariables());
        
        assertRefused(ConstraintViolatedException.OnlyContinuousVariablesAllowed.class, discrete("A"), NodeType.CHANCE);
        assertAccepted(new Variable("A"), NodeType.CHANCE);
    }
    
    @Test void aNumericVariableWhereOnlyDiscreteOnesAreAdmitted() {
        probNet.addConstraint(new OnlyDiscreteVariables());
        
        assertRefused(ConstraintViolatedException.OnlyDiscreteVariablesAllowed.class, new Variable("A"), NodeType.CHANCE);
        assertAccepted(new Variable("A"), NodeType.UTILITY);
        assertAccepted(discrete("A"), NodeType.DECISION);
    }
    
    @Test void aVariableWithAnAgentWhereThereIsOnlyOneAgent() {
        probNet.addConstraint(new OnlyOneAgent());
        Variable ofAnAgent = discrete("A");
        ofAnAgent.setAgent(new StringWithProperties("Agent 1"));
        
        assertRefused(ConstraintViolatedException.OnlyOneAgentAllowed.class, ofAnAgent, NodeType.DECISION);
        assertAccepted(discrete("A"), NodeType.DECISION);
    }
}

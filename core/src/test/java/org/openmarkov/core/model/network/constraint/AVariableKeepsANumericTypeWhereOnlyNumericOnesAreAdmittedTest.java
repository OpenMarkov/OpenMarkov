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
import org.openmarkov.core.action.core.VariableTypeEdit;
import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Where only numeric variables are admitted, a variable is not given a type that is not numeric.
 *
 * @author Manuel Arias
 */
class AVariableKeepsANumericTypeWhereOnlyNumericOnesAreAdmittedTest {
    
    private ProbNet probNet;
    private Node chance;
    
    @BeforeEach void aNetworkOfNumericVariables() {
        probNet = new ProbNet();
        probNet.removeConstraints(probNet.getConstraints());
        probNet.addConstraint(new OnlyContinuousVariables());
        chance = probNet.addNode(new Variable("A"), NodeType.CHANCE);
    }
    
    private List<ConstraintViolatedException> refusals(VariableType newType) {
        ConstraintChecker checker = new ConstraintChecker(probNet);
        new VariableTypeEdit(chance, newType, true).checkConstraints(checker);
        return checker.getViolations();
    }
    
    private void assertRefused(VariableType newType) {
        List<ConstraintViolatedException> refusals = refusals(newType);
        
        assertEquals(1, refusals.size());
        assertInstanceOf(ConstraintViolatedException.OnlyContinuousVariablesAllowed.class, refusals.getFirst());
    }
    
    @Test void theTypeOfFiniteStatesIsRefused() {
        assertRefused(VariableType.FINITE_STATES);
    }
    
    @Test void theDiscretizedTypeIsRefused() {
        assertRefused(VariableType.DISCRETIZED);
    }
    
    @Test void theNumericTypeIsAccepted() {
        assertTrue(refusals(VariableType.NUMERIC).isEmpty());
    }
    
    @Test void aNetworkWithoutTheConstraintAcceptsTheTypeOfFiniteStates() {
        probNet.removeConstraints(probNet.getConstraints());
        
        assertTrue(refusals(VariableType.FINITE_STATES).isEmpty());
    }
}

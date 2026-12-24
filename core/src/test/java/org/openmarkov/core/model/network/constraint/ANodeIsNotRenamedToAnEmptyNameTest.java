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
import org.openmarkov.core.action.core.NodeBaseNameEdit;
import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A node is not given an empty base name, whether its variable is temporal or not.
 *
 * @author Manuel Arias
 */
class ANodeIsNotRenamedToAnEmptyNameTest {
    
    private ProbNet probNet;
    private Node atemporal;
    private Node temporal;
    
    @BeforeEach void aNetworkThatAdmitsNoEmptyName() {
        probNet = new ProbNet();
        probNet.removeConstraints(probNet.getConstraints());
        probNet.addConstraint(new NoEmptyName());
        atemporal = probNet.addNode(new Variable("A", "no", "yes"), NodeType.CHANCE);
        Variable variable = new Variable("B", "no", "yes");
        variable.setTimeSlice(0);
        temporal = probNet.addNode(variable, NodeType.CHANCE);
    }
    
    private List<ConstraintViolatedException> refusals(Node node, String newName) {
        ConstraintChecker checker = new ConstraintChecker(probNet);
        new NodeBaseNameEdit(node, newName).checkConstraints(checker);
        return checker.getViolations();
    }
    
    private void assertRefused(Node node) {
        List<ConstraintViolatedException> refusals = refusals(node, "");
        assertEquals(1, refusals.size());
        assertInstanceOf(ConstraintViolatedException.NameOfVariableCannotBeEmpty.class, refusals.getFirst());
    }
    
    @Test void anEmptyNameIsRefused() {
        assertRefused(atemporal);
    }
    
    @Test void anEmptyBaseNameOfATemporalVariableIsRefused() {
        assertRefused(temporal);
    }
    
    @Test void anotherNameIsAccepted() {
        assertTrue(refusals(atemporal, "C").isEmpty());
        assertTrue(refusals(temporal, "C").isEmpty());
    }
    
    @Test void aNetworkWithoutTheConstraintAcceptsTheEmptyName() {
        probNet.removeConstraints(probNet.getConstraints());
        
        assertTrue(refusals(atemporal, "").isEmpty());
    }
}

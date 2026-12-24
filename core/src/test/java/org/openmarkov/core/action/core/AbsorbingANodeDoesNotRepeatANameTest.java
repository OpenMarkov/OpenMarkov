/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.action.core;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.action.base.linkEdits.AddLinkEdit;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.plugin.PotentialUtils;
import org.openmarkov.core.model.network.type.InfluenceDiagramType;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Absorbing X, the parent of the utility nodes U1 and U2, merges them into a node named «U1 + U2»; if the network
 * already has a variable with that name, the new node gets apostrophes after it.
 *
 * @author Manuel Arias
 */
class AbsorbingANodeDoesNotRepeatANameTest {
    
    private ProbNet probNet;
    private Variable x;
    
    @BeforeEach void aParentOfTwoUtilityNodes() throws Exception {
        probNet = new ProbNet(InfluenceDiagramType.getUniqueInstance());
        x = add(new Variable("X", "no", "yes"), NodeType.CHANCE);
        Variable u1 = add(new Variable("U1"), NodeType.UTILITY);
        Variable u2 = add(new Variable("U2"), NodeType.UTILITY);
        new AddLinkEdit(probNet, x, u1, true).executeEdit();
        new AddLinkEdit(probNet, x, u2, true).executeEdit();
    }
    
    private Variable add(Variable variable, NodeType nodeType) throws Exception {
        new AddNodeEdit(probNet, variable, nodeType, null).executeEdit();
        new SetPotentialEdit(probNet.getNode(variable), PotentialUtils.generateDefaultPotential(probNet.getNode(variable))).executeEdit();
        return variable;
    }
    
    @Test void theMergedNodeIsNamedAfterTheUtilityNodes() throws Exception {
        new AbsorbNodeEdit(probNet, x).executeEdit();
        
        assertEquals(List.of("U1 + U2"), probNet.getVariablesNames());
    }
    
    @Test void theMergedNodeGetsAnApostropheWhenItsNameIsTaken() throws Exception {
        add(new Variable("U1 + U2", "no", "yes"), NodeType.CHANCE);
        
        new AbsorbNodeEdit(probNet, x).executeEdit();
        
        assertEquals(List.of("U1 + U2", "U1 + U2'"), probNet.getVariablesNames().stream().sorted().toList());
        assertTrue(probNet.getConstraintViolations().isEmpty());
    }
    
    @Test void theMergedNodeGetsTwoApostrophesWhenThatNameIsTakenToo() throws Exception {
        add(new Variable("U1 + U2", "no", "yes"), NodeType.CHANCE);
        add(new Variable("U1 + U2'", "no", "yes"), NodeType.CHANCE);
        
        new AbsorbNodeEdit(probNet, x).executeEdit();
        
        assertTrue(probNet.containsVariable("U1 + U2''"));
        assertTrue(probNet.getConstraintViolations().isEmpty());
    }
}

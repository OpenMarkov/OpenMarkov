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
import org.openmarkov.core.action.core.LinkRestrictionPotentialValueEdit;
import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.model.graph.Link;
import org.openmarkov.core.model.network.LinkOperations;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Where link restrictions are not admitted, two states of the nodes of a link are not marked as incompatible;
 * marking them as compatible is accepted.
 *
 * @author Manuel Arias
 */
class ALinkIsNotGivenARestrictionWhereRestrictionsAreNotAdmittedTest {
    
    private ProbNet probNet;
    private Variable a;
    private Link<Node> link;
    
    @BeforeEach void aLinkInANetworkWithTheConstraint() {
        probNet = new ProbNet();
        probNet.removeConstraints(probNet.getConstraints());
        probNet.addConstraint(new NoLinkRestriction());
        a = new Variable("A", "a1", "a2");
        Node from = probNet.addNode(a, NodeType.CHANCE);
        Node to = probNet.addNode(new Variable("B", "b1", "b2"), NodeType.CHANCE);
        probNet.addLink(from, to, true);
        link = probNet.getLink(from, to, true);
        LinkOperations.initializesRestrictionsPotential(link);
    }
    
    private List<ConstraintViolatedException> refusals(PNEdit edit) {
        ConstraintChecker checker = new ConstraintChecker(probNet);
        edit.checkConstraints(checker);
        return checker.getViolations();
    }
    
    private void assertRefused(PNEdit edit) {
        List<ConstraintViolatedException> refusals = refusals(edit);
        
        assertEquals(1, refusals.size());
        assertInstanceOf(ConstraintViolatedException.NetworkCannotHaveLinkRestrictions.class, refusals.getFirst());
    }
    
    @Test void markingTwoStatesAsIncompatibleIsRefused() {
        assertRefused(new LinkRestrictionPotentialValueEdit(link, 0, 1, 1));
    }
    
    @Test void markingTwoStatesAsCompatibleIsAccepted() {
        assertTrue(refusals(new LinkRestrictionPotentialValueEdit(link, 1, 1, 1)).isEmpty());
    }
    
    @Test void aNetworkWithoutTheConstraintAcceptsARestriction() {
        probNet.removeConstraints(probNet.getConstraints());
        
        assertTrue(refusals(new LinkRestrictionPotentialValueEdit(link, 0, 1, 1)).isEmpty());
    }
}

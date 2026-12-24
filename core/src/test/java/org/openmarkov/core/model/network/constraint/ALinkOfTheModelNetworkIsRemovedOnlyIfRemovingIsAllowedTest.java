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
import org.openmarkov.core.action.base.linkEdits.RemoveLinkEdit;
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
 * A link that is a directed link of the model network is removed only if removing links is allowed.
 *
 * @author Manuel Arias
 */
class ALinkOfTheModelNetworkIsRemovedOnlyIfRemovingIsAllowedTest {
    
    private ProbNet modelNet;
    private ProbNet probNet;
    private Node a;
    private Node b;
    private Node c;
    
    private static Node node(ProbNet net, String name) {
        return net.addNode(new Variable(name, "no", "yes"), NodeType.CHANCE);
    }
    
    private List<ConstraintViolatedException> refusals(Node from, Node to) {
        ConstraintChecker checker = new ConstraintChecker(probNet);
        new RemoveLinkEdit(probNet, from.getVariable(), to.getVariable(), true).checkConstraints(checker);
        return checker.getViolations();
    }
    
    private void theModelIsImposed(boolean linkRemovalAllowed) {
        probNet.addConstraint(new ModelNetworkConstraint(modelNet, true, linkRemovalAllowed, true));
    }
    
    @BeforeEach void aModelNetworkWithALinkFromAToB() {
        modelNet = new ProbNet();
        modelNet.addLink(node(modelNet, "A"), node(modelNet, "B"), true);
        node(modelNet, "C");
        probNet = new ProbNet();
        probNet.removeConstraints(probNet.getConstraints());
        a = node(probNet, "A");
        b = node(probNet, "B");
        c = node(probNet, "C");
        probNet.addLink(a, b, true);
        probNet.addLink(a, c, true);
    }
    
    @Test void theLinkOfTheModelIsNotRemovedWhenRemovingIsNotAllowed() {
        theModelIsImposed(false);
        
        List<ConstraintViolatedException> refusals = refusals(a, b);
        assertEquals(1, refusals.size());
        assertInstanceOf(ConstraintViolatedException.ModelDoesNotAllowRemovingLink.class, refusals.getFirst());
    }
    
    @Test void aLinkThatIsNotOfTheModelIsRemoved() {
        theModelIsImposed(false);
        
        assertTrue(refusals(a, c).isEmpty());
    }
    
    @Test void theLinkOfTheModelIsRemovedWhenRemovingIsAllowed() {
        theModelIsImposed(true);
        
        assertTrue(refusals(a, b).isEmpty());
    }
}

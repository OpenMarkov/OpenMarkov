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

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A new link that is a directed link of the model network is refused unless adding links is allowed.
 *
 * @author Manuel Arias
 */
class ALinkOfTheModelNetworkIsAddedOnlyIfAddingIsAllowedTest {
    
    private static final Class<?> REFUSAL = ConstraintViolatedException.ModelDoesNotAllowAddingLink.class;
    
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
        new AddLinkEdit(probNet, from.getVariable(), to.getVariable(), true).checkConstraints(checker);
        return checker.getViolations();
    }
    
    private void theModelIsImposed(boolean linkAdditionAllowed) {
        probNet.addConstraint(new ModelNetworkConstraint(modelNet, linkAdditionAllowed, true, true));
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
    }
    
    @Test void theLinkOfTheModelIsRefusedWhenAddingIsNotAllowed() {
        theModelIsImposed(false);
        
        assertTrue(refusals(a, b).stream().anyMatch(REFUSAL::isInstance));
    }
    
    @Test void aLinkThatIsNotOfTheModelIsAccepted() {
        theModelIsImposed(false);
        
        assertTrue(refusals(b, a).isEmpty());
        assertTrue(refusals(a, c).isEmpty());
    }
    
    @Test void theLinkOfTheModelIsAcceptedWhenAddingIsAllowed() {
        theModelIsImposed(true);
        
        assertTrue(refusals(a, b).isEmpty());
    }
    
    @Test void aNetworkWithoutTheConstraintAcceptsTheLink() {
        assertTrue(refusals(a, b).isEmpty());
    }
}

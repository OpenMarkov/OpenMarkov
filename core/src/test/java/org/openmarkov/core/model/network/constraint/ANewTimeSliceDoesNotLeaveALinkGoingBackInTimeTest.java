/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.model.network.constraint;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.action.core.TimeSliceEdit;
import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.type.DynamicBayesianNetwork;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In a dynamic Bayesian network with the link X [0] → Y [1], a new time slice of X or of Y is refused when it
 * would leave that link going back in time, and only then.
 *
 * @author Manuel Arias
 */
class ANewTimeSliceDoesNotLeaveALinkGoingBackInTimeTest {
    
    private ProbNet probNet;
    private Node x;
    private Node y;
    
    @BeforeEach void aLinkFromSlice0ToSlice1() {
        probNet = new ProbNet(DynamicBayesianNetwork.getUniqueInstance());
        x = probNet.addNode(new Variable("X [0]", "no", "yes"), NodeType.CHANCE);
        y = probNet.addNode(new Variable("Y [1]", "no", "yes"), NodeType.CHANCE);
        probNet.addLink(x, y, true);
    }
    
    private void assertRefused(Node node, int timeSlice) {
        var refused = assertThrows(DoEditException.CannotDoEditException.class,
                                   () -> new TimeSliceEdit(node, timeSlice).executeEdit());
        assertInstanceOf(ConstraintViolatedException.CannotAddLinkToAPreviousTimeSlice.class,
                         refused.originException);
        assertTrue(probNet.getConstraintViolations().isEmpty());
    }
    
    private void assertAccepted(Node node, int timeSlice) throws DoEditException {
        new TimeSliceEdit(node, timeSlice).executeEdit();
        
        assertEquals(timeSlice, node.getVariable().getTimeSlice());
        assertTrue(probNet.getConstraintViolations().isEmpty());
    }
    
    @Test void theParentIsNotMovedAfterItsChild() {
        assertRefused(x, 2);
    }
    
    @Test void theChildIsNotMovedBeforeItsParent() throws DoEditException {
        assertAccepted(x, 1);
        
        assertRefused(y, 0);
    }
    
    @Test void theParentIsMovedToTheSliceOfItsChild() throws DoEditException {
        assertAccepted(x, 1);
    }
    
    @Test void theChildIsMovedToTheSliceOfItsParentOrLater() throws DoEditException {
        assertAccepted(y, 0);
        assertAccepted(y, 3);
    }
    
    @Test void aNodeWithoutLinksIsMovedToAnySlice() throws DoEditException {
        Node alone = probNet.addNode(new Variable("Z [5]", "no", "yes"), NodeType.CHANCE);
        
        assertAccepted(alone, 0);
    }
}

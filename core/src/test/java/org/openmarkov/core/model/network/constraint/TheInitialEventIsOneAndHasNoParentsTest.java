/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.model.network.constraint;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.action.base.ListPNEdit;
import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.action.base.linkEdits.AddLinkEdit;
import org.openmarkov.core.action.core.PurposeEdit;
import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.PurposeType;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.core.model.network.type.DESNetworkType;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In a network of events, the edits that would leave two initial events, or an initial event with parents, are
 * refused, and the network keeps meeting its constraints.
 *
 * @author Manuel Arias
 */
class TheInitialEventIsOneAndHasNoParentsTest {
    
    private static final String INITIAL = PurposeType.INITIAL_EVENT.getName();
    
    private ProbNet probNet;
    private Node onset;
    private Node checkup;
    private Node sex;
    
    @BeforeEach void aNetworkWhereOnsetIsAParentOfCheckup() {
        probNet = new ProbNet(DESNetworkType.getUniqueInstance());
        onset = event("Onset");
        checkup = event("Checkup");
        sex = probNet.addNode(new Variable("Sex", "male", "female"), NodeType.CHANCE);
        probNet.addLink(onset, checkup, true);
        assertTrue(probNet.getConstraintViolations().isEmpty());
    }
    
    private Node event(String name) {
        Variable variable = new Variable(name, "no", "yes");
        variable.setVariableType(VariableType.EVENT);
        return probNet.addNode(variable, NodeType.EVENT);
    }
    
    private AddLinkEdit link(Node from, Node to, boolean directed) {
        return new AddLinkEdit(probNet, from.getVariable(), to.getVariable(), directed);
    }
    
    @Test void anEventWithoutParentsCanBeTheInitialOne() throws DoEditException {
        new PurposeEdit(onset, INITIAL).executeEdit();
        
        assertEquals(INITIAL, onset.getPurpose());
        assertTrue(probNet.getConstraintViolations().isEmpty());
    }
    
    @Test void anEventWithParentsCannotBeTheInitialOne() {
        PurposeEdit edit = new PurposeEdit(checkup, INITIAL);
        
        assertFalse(edit.constraintsWillBeMet());
        assertThrows(DoEditException.CannotDoEditException.class, edit::executeEdit);
        assertEquals("", checkup.getPurpose());
        assertTrue(probNet.getConstraintViolations().isEmpty());
    }
    
    @Test void aSecondInitialEventIsRefused() throws DoEditException {
        Node relapse = event("Relapse");
        new PurposeEdit(onset, INITIAL).executeEdit();
        
        assertFalse(new PurposeEdit(relapse, INITIAL).constraintsWillBeMet());
    }
    
    @Test void theInitialEventCanBeGivenItsPurposeAgain() throws DoEditException {
        new PurposeEdit(onset, INITIAL).executeEdit();
        
        assertTrue(new PurposeEdit(onset, INITIAL).constraintsWillBeMet());
    }
    
    @Test void theInitialEventAdmitsNoParent() throws DoEditException {
        new PurposeEdit(onset, INITIAL).executeEdit();
        
        assertFalse(link(sex, onset, true).constraintsWillBeMet());
        assertFalse(link(onset, onset, true).constraintsWillBeMet());
        assertTrue(link(onset, sex, true).constraintsWillBeMet());
    }
    
    @Test void aNodeThatIsNotAnEventIsNotCounted() throws DoEditException {
        new PurposeEdit(onset, INITIAL).executeEdit();
        
        new PurposeEdit(sex, INITIAL).executeEdit();
        
        assertTrue(link(checkup, sex, true).constraintsWillBeMet());
        assertTrue(probNet.getConstraintViolations().isEmpty());
    }
    
    @Test void theRefusalReachesAnEditThatIsAStepOfAnother() {
        PNEdit edit = new ListPNEdit(probNet, List.of(new PurposeEdit(checkup, INITIAL)));
        
        assertFalse(edit.constraintsWillBeMet());
        assertThrows(DoEditException.CannotDoEditException.class, edit::executeEdit);
        assertEquals("", checkup.getPurpose());
    }
    
    @Test void aNetworkWithoutTheConstraintAcceptsTheSameEdits() {
        probNet.removeConstraint(probNet.getConstraintOfClass(OnlyOneOrphanInitialEvent.class));
        
        assertTrue(new PurposeEdit(checkup, INITIAL).constraintsWillBeMet());
    }
}

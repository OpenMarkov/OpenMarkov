/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.learning.core.algorithm;

import org.junit.jupiter.api.Test;
import org.openmarkov.core.action.core.PurposeEdit;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.PurposeType;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.core.model.network.type.DESNetworkType;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A learning algorithm does not allow an edit that a constraint of the network refuses.
 *
 * @author Manuel Arias
 */
class LearningAsksTheConstraintsAboutAnEditTest {
    
    @Test void anEditThatAConstraintRefusesIsNotAllowed() {
        ProbNet probNet = new ProbNet(DESNetworkType.getUniqueInstance());
        Node onset = event(probNet, "Onset");
        Node checkup = event(probNet, "Checkup");
        probNet.addLink(onset, checkup, true);
        String initial = PurposeType.INITIAL_EVENT.getName();
        
        assertTrue(LearningAlgorithm.isAllowed(new PurposeEdit(onset, initial)));
        assertFalse(LearningAlgorithm.isAllowed(new PurposeEdit(checkup, initial)));
    }
    
    private static Node event(ProbNet probNet, String name) {
        Variable variable = new Variable(name, "no", "yes");
        variable.setVariableType(VariableType.EVENT);
        return probNet.addNode(variable, NodeType.EVENT);
    }
}

/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.action.core;

import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.constraint.NetworkChange;
import java.util.List;
import java.util.Arrays;

/**
 * Edit that replaces the states of a node's variable. When the number of states changes, it also resets the
 * potentials of the node and of its children, the restrictions of the links of the node and the revealing
 * conditions of the links to its children.
 *
 * @author Miguel Palacios
 * @version 1.0
 */

@SuppressWarnings("serial") public class NodeReplaceStatesEdit extends PNEdit {
    
    
    private final State[] lastStates;
    
    private final State[] newStates;
    
    private final Node node;
    
    public NodeReplaceStatesEdit(Node node, State[] newStates) {
        super(node.getProbNet());
        this.node = node;
        this.newStates = newStates;
        this.lastStates = node.getVariable().getStates();
    }
    
    @Override protected List<NetworkChange> changes() {
        return List.of(new NetworkChange.StatesReplaced(node, Arrays.asList(newStates)));
    }

    @Override protected void doEdit() {
        this.node.getVariable().replaceStates(this.node, this.newStates);
    }
    
    public Node getNode() {
        return node;
    }
    
    /** Returns the states the variable will have. */
    public State[] getNewStates() {
        return newStates;
    }
}

/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.action.core;

import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.model.network.constraint.NetworkChange;
import java.util.List;

/**
 * Edit that changes the base name of a node's variable, the name without its time slice.
 *
 * @author Miguel Palacios
 * @version 1.0
 */
@SuppressWarnings("serial") public class NodeBaseNameEdit extends PNEdit {
    
    
    private final String previousName;
    
    private final String newName;
    
    private final Node node;
    
    public NodeBaseNameEdit(Node node, String newName) {
        super(node.getProbNet());
        this.node = node;
        this.previousName = this.node.getVariable().getBaseName();
        this.newName = newName;
    }
    
    @Override protected List<NetworkChange> changes() {
        return List.of(new NetworkChange.BaseNameChanged(node, newName));
    }

    @Override protected void doEdit() {
        node.getVariable().setBaseName(newName);
    }
    
    public Node getNode() {
        return node;
    }
    
    /** Returns the base name the variable will have. */
    public String getNewName() {
        return newName;
    }
}

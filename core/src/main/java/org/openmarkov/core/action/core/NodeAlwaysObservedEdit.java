/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.action.core;

import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.constraint.NetworkChange;
import java.util.List;

/**
 * Edit that changes the {@code alwaysObserved} property of a node.
 */

@SuppressWarnings("serial") public class NodeAlwaysObservedEdit extends PNEdit {
    
    private final boolean lastAlwaysObserved;
    private final boolean newAlwaysObserved;
    private final Node node;
    
    public NodeAlwaysObservedEdit(Node node, boolean newAlwaysObserved) {
        super(node.getProbNet());
        this.lastAlwaysObserved = node.isAlwaysObserved();
        this.newAlwaysObserved = newAlwaysObserved;
        this.node = node;
    }
    
    @Override protected List<NetworkChange> changes() {
        return List.of(new NetworkChange.AlwaysObservedChanged(node, newAlwaysObserved));
    }

    @Override protected void doEdit() {
        node.setAlwaysObserved(newAlwaysObserved);
    }
    
    public boolean getNewAlwaysObserved() {
        return newAlwaysObserved;
    }
    
    public boolean getLastAlwaysObserved() {
        return lastAlwaysObserved;
    }
    
    public Node getNode() {
        return node;
    }
}

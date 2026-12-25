/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.action.core;

import org.jetbrains.annotations.Nullable;
import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.model.network.*;

import java.util.Optional;
import org.openmarkov.core.model.network.constraint.NetworkChange;
import java.util.List;

/**
 * Edit that adds to the network a node for a variable, at a given position. The policy type of a new decision
 * node is set to optimal.
 *
 * @author mpalacios
 * @version 1
 */
public class AddNodeEdit extends PNEdit {
    
    // Atribbutes
    /**
     * The new Variable object that match the new node.
     */
    protected final Variable variable;
    
    /**
     * The node type of the new node.
     */
    protected final NodeType nodeType;
    
    /**
     * Graphic position of the new node
     */
    protected final Point2D.Double cursorPosition;
    
    /**
     * The new node
     */
    protected Node newNode;
    
    /**
     * @param cursorPosition the position (coordinates X,Y) of the node; {@code null} puts it at (0, 0)
     */
    public AddNodeEdit(ProbNet probNet, Variable variable, NodeType nodeType, @Nullable Point2D.Double cursorPosition) {
        super(probNet);
        this.cursorPosition = cursorPosition==null? new Point2D.Double(): cursorPosition.clone();
        this.probNet = probNet;
        this.nodeType = nodeType;
        this.variable = variable;
    }
    
    @Override protected List<NetworkChange> changes() {
        return List.of(new NetworkChange.NodeAdded(variable, nodeType));
    }

    @Override protected void doEdit() {
        probNet.addNodeConsistently(variable,nodeType,cursorPosition);
        newNode = probNet.getNode(variable);
    }
    
    /**
     * Returns the node added, or {@code null} before the edit has been done.
     */
    public Node getNode() {
        return newNode;
    }
    
    public Variable getVariable() {
        return variable;
    }
    
    public NodeType getNodeType() {
        return nodeType;
    }
    
    public Point2D.Double getCursorPosition() {
        return cursorPosition;
    }
}

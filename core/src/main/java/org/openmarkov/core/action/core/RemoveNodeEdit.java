/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.action.core;

import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.action.base.UsesVariable;

/**
 * Edit that removes a node, and every link that touches it, from a {@code ProbNet}. Undoing re-adds the node
 * but not its links, so the links must be removed first by edits of their own, as {@link CRemoveNodeEdit} does.
 */
@SuppressWarnings("serial") public class RemoveNodeEdit extends PNEdit implements UsesVariable {
    
    // Attributes
    protected final Variable variable;
    /**
     * Node associated to variable
     */
    private final Node node;
    
    // Constructor
    
    public RemoveNodeEdit(ProbNet probNet, Node node) {
        super(probNet);
        this.variable = node.getVariable();
        this.node = node;
    }
    
    /**
     * Creates a remove-node edit by looking up the node for the given variable. If the network has no node for
     * {@code variable}, doing the edit fails.
     */
    public RemoveNodeEdit(ProbNet probNet, Variable variable) {
        super(probNet);
        this.variable = variable;
        this.node = probNet.getNode(variable);
    }
    
    // Methods
    @Override protected void doEdit() throws DoEditException.NodeIsNull {
        if (node == null) {
            throw new DoEditException.NodeIsNull(probNet, this);
        }
        probNet.removeNode(node);
        
    }
    
    @Override public void undo() {
        super.undo();
        probNet.addNode(node);
    }
    
    public NodeType getNodeType() {
        return node.getNodeType();
    }
    
    @Override public Variable getVariable() {
        return variable;
    }
    
    public String toString() {
        if (variable == null) {
            return "RemoveNodeEdit: null";
        }
        return "RemoveNodeEdit: " + variable.getName();
    }
    
}

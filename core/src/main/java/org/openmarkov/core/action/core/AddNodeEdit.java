/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.action.core;

import org.jetbrains.annotations.Nullable;
import org.openmarkov.core.model.network.FileCharacters;
import org.openmarkov.core.action.base.ConstraintChecker;
import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.model.network.*;
import org.openmarkov.core.model.network.constraint.*;

import java.util.Optional;

/**
 * Edit that adds to the network a node for a variable, at a given position. The policy type of a new decision
 * node is set to optimal.
 *
 * @author mpalacios
 * @version 1 21/12/10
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
    
    @Override public void checkConstraintsWillBeMet(ConstraintChecker constraintChecker) {
        if (probNet.getConstraintOfClass(DistinctVariableNames.class) instanceof DistinctVariableNames constraint) {
            if (probNet.getVariablesNames().contains(this.variable.getName())) {
                constraintChecker.addException(new ConstraintViolatedException.VariableNameIsAlreadyPresent(constraint, this.variable.getName()));
            }
        }
        if (probNet.getConstraintOfClass(NoEmptyName.class) instanceof NoEmptyName constraint) {
            String name = this.variable.getName();
            if ((name == null) || (name.contentEquals(""))) {
                constraintChecker.addException(new ConstraintViolatedException.NameOfVariableCannotBeEmpty(constraint, variable));
            }
            if (FileCharacters.firstThatCannotBeKept(name) != null) {
                constraintChecker.addException(new ConstraintViolatedException.NameOfVariableHasACharacterAFileCannotKeep(
                        constraint, name, FileCharacters.firstThatCannotBeKept(name)));
            }
        }
        if (probNet.getConstraintOfClass(OnlyAtemporalVariables.class) instanceof OnlyAtemporalVariables constraint) {
            if (this.variable.isTemporal()) {
                constraintChecker.addException(new ConstraintViolatedException.OnlyAtemporalVariablesAllowed(constraint, this.variable));
            }
        }
        if (probNet.getConstraintOfClass(OnlyChanceNodes.class) instanceof OnlyChanceNodes constraint) {
            if (this.nodeType != NodeType.CHANCE) {
                constraintChecker.addException(new ConstraintViolatedException.OnlyChanceNodesAllowed(constraint, this.variable));
            }
        }
        if (probNet.getConstraintOfClass(NoEventNodes.class) instanceof NoEventNodes constraint) {
            if (this.nodeType == NodeType.EVENT) {
                constraintChecker.addException(new ConstraintViolatedException.CannotHaveEventNodeException(constraint, this.variable));
            }
        }
        if (probNet.getConstraintOfClass(OnlyContinuousVariables.class) instanceof OnlyContinuousVariables constraint) {
            if (this.variable.getVariableType() != VariableType.NUMERIC) {
                constraintChecker.addException(new ConstraintViolatedException.OnlyContinuousVariablesAllowed(constraint, this.variable));
            }
        }
        if (probNet.getConstraintOfClass(OnlyDiscreteVariables.class) instanceof OnlyDiscreteVariables constraint) {
            if (!OnlyDiscreteVariables.isDiscrete(this.nodeType, this.variable.getVariableType())) {
                constraintChecker.addException(new ConstraintViolatedException.OnlyDiscreteVariablesAllowed(constraint, this.variable));
            }
        }
        if (probNet.getConstraintOfClass(OnlyOneAgent.class) instanceof OnlyOneAgent constraint) {
            if (this.variable.getAgent() != null) {
                constraintChecker.addException(new ConstraintViolatedException.OnlyOneAgentAllowed(constraint, this.variable));
            }
        }
        if (probNet.getConstraintOfClass(OnlyTemporalVariables.class) instanceof OnlyTemporalVariables constraint) {
            if (!this.variable.isTemporal()) {
                constraintChecker.addException(new ConstraintViolatedException.OnlyTemporalVariablesAllowed(constraint, this.variable));
            }
        }
        
        
    }
    
    @Override protected void doEdit() {
        probNet.addNodeConsistently(variable,nodeType,cursorPosition);
        newNode = probNet.getNode(variable);
    }
    
    @Override public void undo() {
        super.undo();
        probNet.removeNode(newNode);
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
    
    @Override public void redo() {
        setTypicalRedo(false);
        super.redo();
        probNet.addNode(newNode);
    }
}

/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.action.core;

import org.openmarkov.core.action.base.ConstraintChecker;
import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.exception.NotSupportedOperationException;
import org.openmarkov.core.model.network.*;
import org.openmarkov.core.model.network.constraint.ValidState;
import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.action.base.StateAction;

import java.util.ArrayList;

/**
 * Edit that adds, removes, renames, or moves up or down a state of a node's variable. The other
 * {@link StateAction}s do nothing.
 *
 * @author Miguel Palacios
 * @version 1.0
 */
public class NodeStateEdit extends PNEdit {
    private static final long serialVersionUID = 4325259909756103849L;
    
    /**
     * The new state
     */
    private final State newState;
    /**
     * The last state before the edition
     */
    private State oldState = new State("");
    
    /**
     * The node that the stats belongs to
     */
    private final Node node;
    /**
     * The action to carry out
     */
    private final StateAction stateAction;
    
    /**
     * the index (in the table) associated to the state to edit
     */
    private final int indexState;
    
    private final String newName;
    
    /**
     * @param stateIndex  for ADD, the position of the new state; for the other actions, the position of the state to
     *                    edit counted from the last state, which is 0
     * @param newName     the name of the new state for ADD, or the new name of the state for RENAME
     */
    public NodeStateEdit(Node node, StateAction stateAction, int stateIndex, String newName) {
        super(node.getProbNet());
        this.node = node;
        this.newName = newName;
        this.indexState = stateIndex;

        Variable variable = node.getVariable();

        // When adding a new state the selected state is not used
        int selectedStateIndex = 0;
        if (stateAction != StateAction.ADD) {
            selectedStateIndex = variable.getNumStates() - (stateIndex + 1);
        }

        State selectedState = variable.getStates()[selectedStateIndex];
        this.newState = (stateAction != StateAction.RENAME) ? new State(newName) : selectedState;

        if (stateAction != StateAction.ADD) {
            this.oldState = selectedState;
        }

        this.stateAction = stateAction;
    }
    
    @Override public void checkConstraintsWillBeMet(ConstraintChecker constraintChecker) {
        if (probNet.getConstraintOfClass(ValidState.class) instanceof ValidState constraint) {
            constraint.checkState(constraintChecker, this.newName, this.node, this.stateAction,
                                  this.stateAction == StateAction.RENAME ? this.oldState : null);
        }
    }
    
    @Override protected void doEdit() throws DoEditException {
        try {
            node.getVariable().modifyState(node, stateAction, this.indexState, newName);
        } catch (NotSupportedOperationException refused) {
            // A potential whose meaning depends on the order of the states refuses before
            // anything is changed; the window shows the reason it gives.
            throw new DoEditException.CannotDoEditException(refused, this);
        }
    }
    
    /**
     * Returns the renamed state for RENAME; for the other actions, a state with the name given to the constructor,
     * which is not the object the edit puts in the variable.
     */
    public State getNewState() {
        return newState;
    }
    
    /**
     * Returns the state the action is applied to; for ADD, an empty state that is not in the variable.
     */
    public State getLastState() {
        return oldState;
    }
    
    public Node getNode() {
        return node;
    }
    
    public StateAction getStateAction() {
        return stateAction;
    }
    
    public int getIndexState() {
        return indexState;
    }
    
    public String getNewName() {
        return newName;
    }
}

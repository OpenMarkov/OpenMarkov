/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.action.base;

import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.exception.UnreachableException;
import org.openmarkov.core.localize.ClassLocalizable;
import org.openmarkov.core.model.network.ProbNet;

/**
 * Abstract class that defines the basic attribute (a {@code ProbNet})
 * and operations of editions.
 */
public abstract class PNEdit implements ClassLocalizable {
    //Start interface
    
    /**
     * Adds to {@code constraintChecker} a violation for each constraint of the network that doing this edit would
     * break. This default adds none.
     */
    public void checkConstraintsWillBeMet(ConstraintChecker constraintChecker) {
    }
    
    /**
     * Checks all constraints and throws if any are violated.
     *
     * @throws ConstraintViolatedException if at least one constraint would be violated
     */
    public final void tryConstraintsWillBeMet() throws ConstraintViolatedException {
        ConstraintChecker constraintChecker = new ConstraintChecker(probNet);
        this.checkConstraintsWillBeMet(constraintChecker);
        constraintChecker.buildAndThrow();
    }
    
    /**
     * Returns whether all constraints will be met after this edit.
     *
     * @return {@code true} if no constraints would be violated
     */
    public final boolean constraintsWillBeMet() {
        try {
            this.tryConstraintsWillBeMet();
            return true;
        } catch (ConstraintViolatedException ex) {
            return false;
        }
    }
    
    /**
     * Applies this edit to the network. {@link #executeEdit()} calls it once the constraints have been checked.
     *
     * @throws DoEditException if the edit cannot be done
     */
    protected abstract void doEdit() throws DoEditException;
    
    /**
     * Checks the constraints, does this edit and notifies the listeners. An edit executed while another one is being
     * done is a step of that one. Any other edit, in a network that keeps a history, is recorded in it with what it
     * has changed in the network. If the edit fails in a network that keeps a history, or it is a {@link MultiEdit},
     * the network is put back as it was.
     *
     * @throws DoEditException if the edit would violate a constraint (as a
     *                         {@link DoEditException.CannotDoEditException}) or fails during execution
     */
    public final void executeEdit() throws DoEditException {
        PNESupport pneSupport = getProbNet().getPNESupport();
        try {
            ConstraintChecker constraintChecker = new ConstraintChecker(probNet);
            this.checkConstraintsWillBeMet(constraintChecker);
            constraintChecker.buildAndThrow();
        } catch (ConstraintViolatedException ex) {
            for (PNEditListener listener : pneSupport.getListeners()) {
                listener.onEditViolatesConstraints(this, ex);
            }
            throw new DoEditException.CannotDoEditException(ex, this);
        }
        for (PNEditListener listener : pneSupport.getListeners()) {
            listener.beforeEditExecutes(this);
        }
        pneSupport.execute(this);
    }

    /**
     * Undoes what this edit changed outside the network, which the history does not keep. This default does
     * nothing.
     */
    protected void undoOutsideNetwork() {
    }

    /**
     * Does again what this edit changed outside the network. This default does nothing.
     */
    protected void redoOutsideNetwork() {
    }

    //End interface
    
    
    // Attributes
    /**
     * {@code ProbNet} over which the operations are defined.
     */
    protected ProbNet probNet;
    
    private boolean typicalRedo = true;

    // Constructor
    
    /**
     * @param probNet the probabilistic network this edit operates on
     */
    public PNEdit(ProbNet probNet) {
        this.probNet = probNet;
    }
    
    // Methods
    
    public final ProbNet getProbNet() {
        return probNet;
    }
    
    public final void setProbNet(ProbNet probNet) {
        this.probNet = probNet;
    }
    
    /**
     * With {@code false}, the next call to the default {@link #redo()} does not call {@link #doEdit()}; for
     * subclasses that redo the edit themselves.
     */
    protected final void setTypicalRedo(boolean redo) {
        typicalRedo = redo;
    }
    
    /**
     * Applies this edit again. This default calls {@link #doEdit()} (see {@link #setTypicalRedo(boolean)}) and
     * turns a {@link DoEditException} into an {@link UnreachableException}. The history does not call it.
     */
    public void redo() {
        if (typicalRedo) {
            try {
                doEdit();
            } catch (DoEditException e) {
                throw new UnreachableException(e);
            }
        } else {
            typicalRedo = true;
        }
    }
    
    /**
     * Reverts the changes this edit made to the network. This default does nothing. The history does not call it.
     */
    public void undo() {
    }
    
    private boolean belongsToACompoundEdit = false;
    
    public boolean belongsToACompoundEdit() {
        return this.belongsToACompoundEdit;
    }
    
    /** Marks this edit as belonging to a compound edit. */
    public final void markItBelongsToACompoundEdit() {
        this.belongsToACompoundEdit = true;
    }
    
    @Override public String toString() {
        return this.localize();
    }
}

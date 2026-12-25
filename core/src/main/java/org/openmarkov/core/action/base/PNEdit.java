/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.action.base;

import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.localize.ClassLocalizable;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.constraint.ConstraintChecker;
import org.openmarkov.core.model.network.constraint.NetworkChange;
import org.openmarkov.core.model.network.constraint.PNConstraint;

import java.util.List;

/**
 * Abstract class that defines the basic attribute (a {@code ProbNet})
 * and operations of editions.
 */
public abstract class PNEdit implements ClassLocalizable {
    //Start interface
    
    /**
     * Adds to {@code constraintChecker} the violations that this edit finds by itself. This default adds none.
     * Callers use {@link #checkConstraints(ConstraintChecker)}, which also asks the constraints of the network.
     */
    public void checkConstraintsWillBeMet(ConstraintChecker constraintChecker) {
    }
    
    /**
     * What this edit would change in the network, as it is now, that a constraint may refuse. This default declares
     * nothing.
     */
    protected List<NetworkChange> changes() {
        return List.of();
    }
    
    /**
     * Adds to {@code constraintChecker} the violations found in the whole network as this edit would leave it.
     * {@link #checkConstraints(ConstraintChecker)} calls it only when nothing else has refused the edit. This
     * default adds none.
     */
    protected void checkTheNetworkItWouldLeave(ConstraintChecker constraintChecker) {
    }
    
    /**
     * Adds to {@code constraintChecker} a violation for each constraint of the network that doing this edit would
     * break: those that the edit finds, those that each constraint finds in {@link PNConstraint#checkChange} for
     * each of the {@link #changes()} and, if there is none of them, those of
     * {@link #checkTheNetworkItWouldLeave(ConstraintChecker)}.
     */
    public final void checkConstraints(ConstraintChecker constraintChecker) {
        int violationsBefore = constraintChecker.getViolations().size();
        this.checkConstraintsWillBeMet(constraintChecker);
        List<NetworkChange> changes = this.changes();
        for (PNConstraint constraint : probNet.getConstraints()) {
            for (NetworkChange change : changes) {
                constraint.checkChange(probNet, change, constraintChecker);
            }
        }
        if (constraintChecker.getViolations().size() == violationsBefore) {
            this.checkTheNetworkItWouldLeave(constraintChecker);
        }
    }
    
    /**
     * Checks all constraints and throws if any are violated.
     *
     * @throws ConstraintViolatedException if at least one constraint would be violated
     */
    public final void tryConstraintsWillBeMet() throws ConstraintViolatedException {
        ConstraintChecker constraintChecker = new ConstraintChecker(probNet);
        this.checkConstraints(constraintChecker);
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
            this.checkConstraints(constraintChecker);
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

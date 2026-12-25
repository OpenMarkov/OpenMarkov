/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.action.base;

import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.exception.ThereIsNoPotentialInNodeException;
import org.openmarkov.core.exception.UnrecoverableException;
import org.openmarkov.core.model.network.ProbNet;

import java.util.ArrayList;
import java.util.stream.Stream;
import org.openmarkov.core.model.network.constraint.ConstraintChecker;

/**
 * A {@link MultiEdit} whose sub-edits a subclass decides and executes one at a time in
 * {@link #doMultiStepEdit(StepExecuter)}.
 */
@SuppressWarnings("serial") public abstract non-sealed class MultiStepEdit extends MultiEdit {
    
    private final ArrayList<PNEdit> edits;
    
    public MultiStepEdit(ProbNet probNet) {
        super(probNet);
        this.edits = new ArrayList<>();
    }
    
    @Override public Stream<PNEdit> getEdits() {
        return this.edits.stream();
    }
    
    /** Checks nothing: the steps do not exist yet, and each one is checked when it is executed. */
    @Override public void checkConstraintsWillBeMet(ConstraintChecker constraintChecker) {
    }
    
    @Override protected final void doEdit() throws DoEditException {
        StepExecuter stepExecuter = new StepExecuter();
        this.edits.clear();
        try {
            this.doMultiStepEdit(stepExecuter);
        } catch (ThereIsNoPotentialInNodeException e) {
            throw new UnrecoverableException(e);
        }
        this.edits.addAll(stepExecuter.executedEdits);
    }
    
    /**
     * Decides the steps of this edit and executes each one with {@code stepExecuter}. A
     * {@link ThereIsNoPotentialInNodeException} that this method throws is rethrown wrapped in an
     * {@link UnrecoverableException}.
     */
    protected abstract void doMultiStepEdit(StepExecuter stepExecuter) throws DoEditException, ThereIsNoPotentialInNodeException;
    
    /**
     * Executes the steps of a {@link MultiStepEdit} and keeps them.
     */
    public static class StepExecuter {
        
        private final ArrayList<PNEdit> executedEdits;
        
        private StepExecuter() {
            this.executedEdits = new ArrayList<>();
        }
        
        /**
         * Executes {@code edit} at once and, if it succeeds, keeps it as a step.
         */
        public void execute(PNEdit edit) throws DoEditException {
            edit.markItBelongsToACompoundEdit();
            edit.executeEdit();
            this.executedEdits.add(edit);
        }
        
        /**
         * Returns the steps executed so far, in the order in which they were executed.
         */
        public Stream<PNEdit> currentlyExecutedEdits() {
            return executedEdits.stream();
        }
        
    }
    
}

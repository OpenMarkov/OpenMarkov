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
    
    @Override public void checkConstraintsWillBeMet(ConstraintChecker constraintChecker) {
    }
    
    @Override protected final void doEdit() throws DoEditException {
        StepExecuter stepExecuter = new StepExecuter();
        try {
            this.edits.clear();
            this.doMultiStepEdit(stepExecuter);
            this.edits.addAll(stepExecuter.executedEdits);
        } catch (DoEditException | RuntimeException e) {
            // Also for an unexpected error (error 28 of the pending list)
            for (PNEdit editToUndo : stepExecuter.executedEdits.reversed()) {
                editToUndo.undo();
            }
            throw e;
        } catch (ThereIsNoPotentialInNodeException e) {
            for (PNEdit editToUndo : stepExecuter.executedEdits.reversed()) {
                editToUndo.undo();
            }
            throw new UnrecoverableException(e);
        }
    }
    
    /**
     * Decides the steps of this edit and executes each one with {@code stepExecuter}. If this method throws, the
     * steps already executed are undone in reverse order; a {@link ThereIsNoPotentialInNodeException} is then
     * rethrown wrapped in an {@link UnrecoverableException}.
     */
    protected abstract void doMultiStepEdit(StepExecuter stepExecuter) throws DoEditException, ThereIsNoPotentialInNodeException;
    
    /**
     * Executes the steps of a {@link MultiStepEdit} and keeps them, so that they are undone and redone with it.
     */
    public static class StepExecuter {
        
        private final ArrayList<PNEdit> executedEdits;
        
        private StepExecuter() {
            this.executedEdits = new ArrayList<>();
        }
        
        /**
         * Executes {@code edit} at once and, if it succeeds, keeps it as a step; it is not recorded on its own in
         * the undo history.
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

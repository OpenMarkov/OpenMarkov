/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.action.base;

import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.model.network.ProbNet;

import java.util.Iterator;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.openmarkov.core.model.network.constraint.ConstraintChecker;

/**
 * An edit made of several sub-edits, which are done in order.
 */
public abstract sealed class MultiEdit extends PNEdit permits CompoundPNEdit, ListPNEdit, MultiStepEdit {
    
    public MultiEdit(ProbNet probNet) {
        super(probNet);
    }
    
    /**
     * Returns the sub-edits, in the order in which they are done.
     */
    public abstract Stream<PNEdit> getEdits();
    
    /**
     * Executes the sub-edits in order.
     *
     * @throws DoEditException if a sub-edit cannot be done
     */
    @Override protected void doEdit() throws DoEditException {
        for (PNEdit edit : this.getEdits().toList()) {
            edit.executeEdit();
        }
    }
    
    @Override public void checkConstraintsWillBeMet(ConstraintChecker constraintChecker) {
        for (PNEdit pnEdit : this.getEdits().toList()) {
            pnEdit.checkConstraints(constraintChecker);
        }
    }
    
}

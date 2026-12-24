/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network.constraint;

import org.jetbrains.annotations.NotNull;
import org.openmarkov.core.action.base.ConstraintChecker;
import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.action.base.PNEditListener;
import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.localize.ClassLocalizable;
import org.openmarkov.core.model.network.GraphNetwork;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.developmentStaticAnalysis.mutability.Immutable;


/**
 * A condition that a network must fulfill. {@link #checkProbNet} checks a whole network. The change an edit would
 * make is checked by {@link #checkEdit} and by the edit itself, in
 * {@link org.openmarkov.core.action.base.PNEdit#checkConstraintsWillBeMet}. A constraint added to a network is
 * registered as a listener of its edits. Two constraints are equal when {@link #compareTo}
 * returns 0, which by default happens when they are of the same class.
 * <p>
 * A new constraint is added, with its default behavior and its constructor, to the list {@code CONSTRAINTS} of
 * {@link ConstraintManager}: the program does not search for constraints, it knows only those in that list. A test
 * fails if a constraint of the program is missing from it.
 */
public abstract class PNConstraint implements PNEditListener, ClassLocalizable, Comparable<PNConstraint>, Immutable {
    
    /**
     * Adds to {@code constraintChecker} a violation for each part of {@code probNet} that breaks this constraint.
     */
    public abstract void checkProbNet(GraphNetwork probNet, ConstraintChecker constraintChecker);
    
    /**
     * Adds to {@code constraintChecker} a violation if doing {@code edit} would break this constraint. This default
     * adds none.
     */
    public void checkEdit(PNEdit edit, ConstraintChecker constraintChecker) {
    }
    
    public final boolean isMetBy(ProbNet probNet) {
        ConstraintChecker constraintChecker = new ConstraintChecker(probNet);
        checkProbNet(probNet, constraintChecker);
        try {
            constraintChecker.buildAndThrow();
            return true;
        } catch (ConstraintViolatedException e) {
            return false;
        }
    }
    
    @Override public String toString() {
        return this.localize();
    }
    
    @Override public boolean equals(Object paramObject) {
        if (paramObject == null || this.getClass() != paramObject.getClass()) {
            return false;
        }
        return this.compareTo(this.getClass().cast(paramObject)) == 0;
    }
    
    @Override public int compareTo(@NotNull PNConstraint o) {
        return this.getClass().getName().compareTo(o.getClass().getName());
    }
    
    @Override public int hashCode() {
        return 17 + this.getClass().hashCode();
    }
    
}

/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network.constraint;

import org.jetbrains.annotations.NotNull;
import org.openmarkov.core.action.base.ConstraintChecker;
import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.model.network.GraphNetwork;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.constraint.annotation.Constraint;

/**
 * Limits how many parents a node may have. The bound comes from the caller, so this constraint is
 * created explicitly — {@code probNet.addConstraint(new MaxNumParents(k))} — and not by
 * {@link ConstraintManager}.
 */
@Constraint(name = "MaxNumParents", defaultBehavior = ConstraintBehavior.ADDED_BY_CALLER)
public class MaxNumParents extends PNConstraint {
    
    private final int maxNumParents;
    
    public MaxNumParents(int maxNumParents) {
        this.maxNumParents = maxNumParents;
    }
    
    public int getMaxNumParents() {
        return this.maxNumParents;
    }
    
    @Override public void checkProbNet(GraphNetwork probNet, ConstraintChecker constraintChecker) {
        for (Node child : probNet.getNodes()) {
            int numParents = probNet.getNumParents(child);
            if (numParents > maxNumParents) {
                constraintChecker.addException(new ConstraintViolatedException.NodeHasMoreParentsThanAllowed(this, child, numParents, maxNumParents));
            }
        }
    }
    
    /**
     * Orders by class and then by the maximum number of parents, so two of these constraints with different bounds
     * are not equal.
     */
    @Override public int compareTo(@NotNull PNConstraint o) {
        var difference = super.compareTo(o);
        if (difference != 0) {
            return difference;
        }
        MaxNumParents other = (MaxNumParents) o;
        return Integer.valueOf(this.maxNumParents).compareTo(other.maxNumParents);
    }
}

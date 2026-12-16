/*
 * Copyright (c) CISIAD, UNED, Spain,  2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network.potential.treeadd;

import org.openmarkov.core.localize.ClassLocalizable;

/**
 * Something wrong with the shape of a tree, found by {@link TreeADDPotential#problems()}. Most make the tree unusable;
 * those that {@link #onlyWarns()} leave it usable, though perhaps not as its author meant.
 *
 * @author Manuel Arias
 */
public sealed interface TreeProblem extends ClassLocalizable {

    /** @return whether the tree can still be used */
    default boolean onlyWarns() {
        return false;
    }

    /** A question for a variable that is not one of those the tree can ask for. */
    record AsksForAVariableItCannot(String where, String variableName) implements TreeProblem {
        @Override public String toString() {
            return localize();
        }
    }

    /** A branch with a limit that is not a number. */
    record LimitThatIsNotANumber(String branch) implements TreeProblem {
        @Override public String toString() {
            return localize();
        }
    }

    /** A branch whose interval holds no value, such as one written backwards. */
    record IntervalWithoutValues(String branch) implements TreeProblem {
        @Override public String toString() {
            return localize();
        }
    }

    /** Two branches of the same question whose intervals share values. */
    record IntervalsThatShareValues(String where, String variableName, String interval, String otherInterval)
            implements TreeProblem {
        @Override public String toString() {
            return localize();
        }
    }

    /** A state in two branches of the same question. */
    record StateInTwoBranches(String where, String variableName, String stateName) implements TreeProblem {
        @Override public String toString() {
            return localize();
        }
    }

    /** A label that two branches have. */
    record RepeatedLabel(String label) implements TreeProblem {
        @Override public String toString() {
            return localize();
        }
    }

    /** A branch that uses a label that no branch of the tree has. */
    record ReferenceWithoutLabel(String branch, String label) implements TreeProblem {
        @Override public String toString() {
            return localize();
        }
    }

    /** A branch that uses the label of a branch that leads back to it, so that following it never ends. */
    record ReferenceThatLeadsBack(String branch, String label) implements TreeProblem {
        @Override public String toString() {
            return localize();
        }
    }

    /** States of the variable of a question that no branch has. */
    record StatesWithoutABranch(String where, String variableName, String stateNames) implements TreeProblem {
        @Override public boolean onlyWarns() {
            return true;
        }

        @Override public String toString() {
            return localize();
        }
    }

    /** A branch of a variable with states that has none of them. */
    record BranchWithoutStates(String where, String variableName) implements TreeProblem {
        @Override public boolean onlyWarns() {
            return true;
        }

        @Override public String toString() {
            return localize();
        }
    }
}

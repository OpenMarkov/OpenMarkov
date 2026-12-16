/*
 * Copyright (c) CISIAD, UNED, Spain,  2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network.potential.treeadd;

import org.openmarkov.core.model.network.potential.Potential;

import java.util.Objects;

/**
 * What a branch of a tree ends in: a leaf, a subtree, or a reference to the branch of the same tree that has a label.
 *
 * @author Manuel Arias
 */
public sealed interface BranchEnd {

    /** A potential that is not a tree. */
    record Leaf(Potential potential) implements BranchEnd {
        public Leaf {
            Objects.requireNonNull(potential);
            if (potential instanceof TreeADDPotential) {
                throw new IllegalArgumentException(
                        "A branch ends in a subtree, which is a TreeADDQuestion, not in a tree");
            }
        }
    }

    /** A question of the tree. */
    record Subtree(TreeADDQuestion question) implements BranchEnd {
        public Subtree {
            Objects.requireNonNull(question);
        }
    }

    /**
     * The branch labeled {@code label}, kept without the blanks at its ends: {@code branch} once the tree has linked
     * it, null before.
     */
    record Reference(String label, TreeADDBranch branch) implements BranchEnd {
        public Reference {
            label = Objects.requireNonNull(label).strip();
        }

        @Override public String toString() {
            return "@" + label;
        }
    }
}

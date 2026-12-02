package org.openmarkov.learning.algorithm.nbderived.common;

import org.openmarkov.core.action.base.linkEdits.BaseLinkEdit;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * The link edits that a search algorithm has already considered in its current search cycle.
 * Two edits are the same when they are of the same class and join the same variables in the same way.
 */
public class EditHistorySupport {

    private final Set<BaseLinkEdit> history = new LinkedHashSet<>();

    /**
     * Clears all recorded edit history.
     */
    public void reset() {
        history.clear();
    }

    /**
     * Marks the given edit as already considered.
     *
     * @param edit the edit to mark
     */
    public void markEditAsConsidered(BaseLinkEdit edit) {
        history.add(edit);
    }

    /**
     * Checks whether the given edit has already been considered.
     *
     * @param edit the edit to check
     * @return true if this edit was previously marked as considered
     */
    public boolean isEditAlreadyConsidered(BaseLinkEdit edit) {
        return history.contains(edit);
    }
}

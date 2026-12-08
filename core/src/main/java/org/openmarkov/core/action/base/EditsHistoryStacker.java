/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.action.base;

import org.openmarkov.core.model.network.NetworkSnapshot;

import java.util.ArrayDeque;

/**
 * The main {@link EditsHistory} of a network and the sub-histories opened on top of it, one inside another. While
 * a sub-history is open, the edits are recorded in the most recent one.
 *
 * @author jrico
 */
public class EditsHistoryStacker {

    private final EditsHistory mainEditsHistory;

    private final ArrayDeque<EditsHistory> uncommitedHistories;

    public EditsHistoryStacker() {
        this.mainEditsHistory = new EditsHistory();
        this.uncommitedHistories = new ArrayDeque<>();
    }

    /**
     * Opens a new empty sub-history, which becomes the current one.
     *
     * @param stateNow the state the network has now
     */
    void openNewSubEditHistory(NetworkSnapshot stateNow) {
        this.uncommitedHistories.addLast(new EditsHistory(stateNow));
    }

    boolean isSubEditHistoryOpen() {
        return !this.uncommitedHistories.isEmpty();
    }

    /**
     * Takes the most recently opened sub-history off the stack and returns it. One must be open.
     */
    EditsHistory closeSubEditHistory() {
        return this.uncommitedHistories.removeLast();
    }

    /**
     * Returns the currently active {@link EditsHistory}: the topmost sub-history
     * if any are open, otherwise the main history.
     *
     * @return the current edit history
     */
    public EditsHistory getCurrentUndoManager() {
        if (!this.uncommitedHistories.isEmpty()) {
            return this.uncommitedHistories.getLast();
        }
        return this.mainEditsHistory;
    }

    public EditsHistory getMainEditsHistory() {
        return this.mainEditsHistory;
    }

}

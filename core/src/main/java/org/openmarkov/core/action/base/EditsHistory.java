/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.action.base;

import org.jetbrains.annotations.Nullable;
import org.openmarkov.core.model.network.NetworkSnapshot;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/**
 * The edits done on a network and the edits undone, each one with what it changed in the network, which is what
 * undoes it and redoes it.
 *
 * @author jrico
 */
public class EditsHistory {

    /**
     * An edit of a history: the edit, what it changed in the network, and the edit followed by the edits executed
     * inside it, in the order in which they started.
     */
    record Entry(PNEdit edit, NetworkSnapshot.Change change, List<PNEdit> edits) {

        /** Puts back the network as it was before the edit, and then what its edits changed outside the network. */
        void undo() {
            change.undo();
            edits.reversed().forEach(PNEdit::undoOutsideNetwork);
        }

        /** Puts back the network as it was after the edit, and then what its edits changed outside the network. */
        void redo() {
            change.redo();
            edits.forEach(PNEdit::redoOutsideNetwork);
        }

        Entry with(NetworkSnapshot.Change newChange) {
            return new Entry(edit, newChange, edits);
        }
    }

    private final ArrayDeque<Entry> doneEdits = new ArrayDeque<>();
    private final ArrayDeque<Entry> undoneEdits = new ArrayDeque<>();
    private final @Nullable NetworkSnapshot stateWhenOpened;
    /** What has changed in the network without an edit since the history was opened and before its first edit. */
    private @Nullable NetworkSnapshot.Change changeBeforeTheFirstEdit;

    /** Creates the main history of a network. */
    EditsHistory() {
        this.stateWhenOpened = null;
    }

    /** Creates a sub-history, opened when the network was in the given state. */
    EditsHistory(NetworkSnapshot stateWhenOpened) {
        this.stateWhenOpened = stateWhenOpened;
    }

    /** The state the network had when this sub-history was opened; {@code null} in a main history. */
    @Nullable NetworkSnapshot stateWhenOpened() {
        return this.stateWhenOpened;
    }

    /**
     * @return {@code true} if there are edits that can be undone
     */
    public boolean canUndo() {
        return !this.doneEdits.isEmpty();
    }

    /**
     * @return {@code true} if there are edits that can be redone
     */
    public boolean canRedo() {
        return !this.undoneEdits.isEmpty();
    }

    /**
     * Returns the next edit that would be undone, without actually undoing it.
     *
     * @return the next edit to undo, or {@code null} if the done stack is empty
     */
    public @Nullable PNEdit nextEditToUndo() {
        if (!canUndo()) {
            return null;
        }
        return this.doneEdits.getLast().edit();
    }

    /**
     * Returns the next edit that would be redone, without actually redoing it.
     *
     * @return the next edit to redo, or {@code null} if the undone stack is empty
     */
    public @Nullable PNEdit nextEditToRedo() {
        if (!canRedo()) {
            return null;
        }
        return this.undoneEdits.getFirst().edit();
    }

    /**
     * Undoes the most recent edit and moves it to the undone stack.
     *
     * @return the entry of the edit that was undone, or {@code null} if nothing to undo
     */
    @Nullable Entry undo() {
        if (!canUndo()) {
            return null;
        }
        Entry undone = this.doneEdits.removeLast();
        undone.undo();
        this.undoneEdits.addFirst(undone);
        return undone;
    }

    /**
     * Removes the most recent done edit from the history without undoing it: the network keeps its changes, but
     * the edit can no longer be undone or redone.
     *
     * @return the removed edit, or {@code null} if there is no done edit
     */
    public @Nullable PNEdit removeLastDone() {
        if (!canUndo()) {
            return null;
        }
        return this.doneEdits.removeLast().edit();
    }

    /**
     * Redoes the most recently undone edit and moves it back to the done stack.
     *
     * @return the entry of the edit that was redone, or {@code null} if nothing to redo
     */
    @Nullable Entry redo() {
        if (!canRedo()) {
            return null;
        }
        Entry redone = this.undoneEdits.removeFirst();
        redone.redo();
        this.doneEdits.addLast(redone);
        return redone;
    }

    /**
     * Clears all undone edits, making them no longer available for redo.
     */
    public void removeUndoneEdits() {
        this.undoneEdits.clear();
    }

    /**
     * Clears all done edits without undoing them, so they can no longer be undone.
     */
    public void removeDoneEdits() {
        this.doneEdits.clear();
    }

    /**
     * Records a new edit, clearing any undone edits (redo is no longer possible).
     */
    void add(Entry entry) {
        removeUndoneEdits();
        this.doneEdits.addLast(entry);
    }

    /**
     * Takes in a change made to the network without an edit: it becomes part of the last edit done, and the next
     * edit to redo starts from it. Undoing and redoing then keep leaving the network in a state it has had.
     */
    void join(NetworkSnapshot.Change unrecorded) {
        if (canUndo()) {
            Entry last = this.doneEdits.removeLast();
            this.doneEdits.addLast(last.with(last.change().then(unrecorded)));
        }
        if (canRedo()) {
            Entry next = this.undoneEdits.removeFirst();
            this.undoneEdits.addFirst(next.with(unrecorded.reversed().then(next.change())));
        }
        if (!canUndo() && !canRedo()) {
            this.changeBeforeTheFirstEdit = this.changeBeforeTheFirstEdit == null ? unrecorded
                    : this.changeBeforeTheFirstEdit.then(unrecorded);
        }
    }

    /** Adds what has been done in {@code later}, a history opened when this one was as it is now. */
    void append(EditsHistory later) {
        if (later.changeBeforeTheFirstEdit != null) {
            join(later.changeBeforeTheFirstEdit);
        }
        later.doneEdits.forEach(this::add);
    }

    /** The entries of the done edits, the most recent last. */
    List<Entry> doneEntries() {
        return new ArrayList<>(this.doneEdits);
    }

    /**
     * @return a copy of the done edits list (most recent done last)
     */
    public ArrayList<PNEdit> getDoneEdits() {
        ArrayList<PNEdit> edits = new ArrayList<>(this.doneEdits.size());
        this.doneEdits.forEach(entry -> edits.add(entry.edit()));
        return edits;
    }

    /**
     * @return a copy of the undone edits list (most recently undone first)
     */
    public ArrayList<PNEdit> getUndoneEdits() {
        ArrayList<PNEdit> edits = new ArrayList<>(this.undoneEdits.size());
        this.undoneEdits.forEach(entry -> edits.add(entry.edit()));
        return edits;
    }

}

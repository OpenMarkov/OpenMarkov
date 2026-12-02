/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.action.base;

import org.jetbrains.annotations.Nullable;
import org.openmarkov.core.model.network.ProbNet;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The edit support of a {@link ProbNet}: its undo and redo history, the listeners notified of its edits, and
 * whether it has been modified since it was last saved.
 *
 * @author Manuel Arias
 */
public class PNESupport implements PNEditListener /*extends UndoableEditSupport*/ {

    // Attributes
    /**
     * If {@code true}, executed edits are recorded in the {@link EditsHistory} so that they can be undone and
     * redone.
     */
    private boolean withUndo;
    
    /**
     * The main undo history and the stack of open sub-histories.
     */
    public final EditsHistoryStacker editsHistoryStacker;

    /*
    private boolean              significantEdits = true;

    private boolean              editsExecuted    = false;
    private int                  editCount;
    */

    
    // Constructor
    /**
     * Creates the edit support of {@code probNet}, with undo disabled.
     */
    public PNESupport(ProbNet probNet) {
        super();
        this.probNet = probNet;
        this.withUndo = false;
        this.editsHistoryStacker = new EditsHistoryStacker();
        this.listeners = Collections.synchronizedSet(new LinkedHashSet<>());
        this.listeners.add(this);
    }

    // Methods

    /**
     * Set of listeners notified on edit events (undo, redo, execute).
     */
    private final Set<PNEditListener> listeners;

    /**
     * Returns an unmodifiable view of the current listener set.
     * Use {@link #addListener(PNEditListener)} and
     * {@link #removeListener(PNEditListener)} to mutate it.
     *
     * @return unmodifiable view of registered {@link PNEditListener}s
     */
    public Set<PNEditListener> getListeners() {
        return Collections.unmodifiableSet(this.listeners);
    }

    /**
     * Replaces the entire listener set with the given collection. This support is
     * itself one of the listeners, and stops tracking whether the network is
     * modified unless {@code listeners} contains it.
     *
     * @param listeners new set of listeners; must not be {@code null}
     */
    public void setListeners(Collection<? extends PNEditListener> listeners) {
        this.listeners.clear();
        this.listeners.addAll(listeners);
    }
    
    /**
     * Redoes the most recently undone edit of the current history and notifies
     * listeners with that edit and with each of its sub-edits.
     *
     * @return the redone edit followed by its sub-edits, or an empty list if there was nothing to redo
     */
    public ArrayList<PNEdit> redo() {
        var redoneEdit = this.editsHistoryStacker.getCurrentUndoManager().redo();
        if (redoneEdit == null) {
            return new ArrayList<>();
        }
        ArrayList<PNEdit> redoneEdits = PNESupport.flattenEdit(redoneEdit);
        for (PNEdit subRedoneEdit : redoneEdits) {
            for (PNEditListener listener : this.listeners) {
                listener.afterRedoingEdit(subRedoneEdit);
            }
        }
        return redoneEdits;
    }
    
    static ArrayList<PNEdit> flattenEdit(@Nullable PNEdit redoneEdit) {
        if (redoneEdit == null) {
            return new ArrayList<>();
        }
        var editsToVisit = new ArrayDeque<PNEdit>();
        editsToVisit.addFirst(redoneEdit);
        var flattenedEdits = new ArrayList<PNEdit>();
        while (!editsToVisit.isEmpty()) {
            var edit = editsToVisit.removeFirst();
            flattenedEdits.add(edit);
            if (edit instanceof MultiEdit multiEdit) {
                multiEdit.getEdits().forEach(editsToVisit::addLast);
            }
        }
        return flattenedEdits;
    }
    
    /**
     * Undoes the most recent edit of the current history and notifies
     * listeners with that edit and with each of its sub-edits.
     *
     * @return the undone edit followed by its sub-edits, or an empty list if there was nothing to undo
     */
    public ArrayList<PNEdit> undo() {
        var undoneEdit = this.editsHistoryStacker.getCurrentUndoManager().undo();
        if (undoneEdit == null) {
            return new ArrayList<>();
        }
        ArrayList<PNEdit> undoneEdits = PNESupport.flattenEdit(undoneEdit);
        for (PNEdit subUndoneEdit : undoneEdits) {
            for (PNEditListener listener : this.listeners) {
                listener.afterUndoingEdit(subUndoneEdit);
            }
        }
        return undoneEdits;
    }
    
    /**
     * Removes all undone edits from the current history, making redo unavailable.
     */
    public void removeUndoneEdits() {
        this.editsHistoryStacker.getCurrentUndoManager().removeUndoneEdits();
    }
    
    /**
     * Removes all done edits from the current history without undoing them, making undo unavailable.
     */
    public void removeDoneEdits() {
        this.editsHistoryStacker.getCurrentUndoManager().removeDoneEdits();
    }
    
    /**
     * Returns the currently active {@link EditsHistory} (may be a sub-history).
     *
     * @return the current edit history
     */
    public EditsHistory getCurrentEditHistory() {
        return this.editsHistoryStacker.getCurrentUndoManager();
    }
    
    /**
     * @return {@code true} if there are edits that can be undone
     */
    public boolean getCanUndo() {
        return this.editsHistoryStacker.getCurrentUndoManager().canUndo();
    }
    
    /**
     * @return {@code true} if there are edits that can be redone
     */
    public boolean getCanRedo() {
        return this.editsHistoryStacker.getCurrentUndoManager().canRedo();
    }
    
    /**
     * Opens a new sub-history, where the following edits are recorded until
     * {@link #closeSubEditHistory} is called. Does nothing if undo is disabled.
     */
    public void openNewSubEditHistory() {
        if (this.withUndo) {
            this.editsHistoryStacker.openNewSubEditHistory();
        }
    }
    
    /**
     * Closes the most recently opened sub-history as
     * {@link EditsHistoryStacker#closeSubEditHistory(List)} does. Does nothing if undo is disabled.
     */
    public void closeSubEditHistory(CloseEditStackOptions... closeOperations) {
        if (this.withUndo) {
            this.editsHistoryStacker.closeSubEditHistory(List.of(closeOperations));
        }
    }
    
    /**
     * Cancels the current sub-edit history by undoing all its edits and discarding them.
     */
    public void cancelLastSubEditHistory() {
        this.closeSubEditHistory(CloseEditStackOptions.FORGET, CloseEditStackOptions.UNDO);
    }
    
    public boolean isWithUndo() {
        return this.withUndo;
    }
    
    public void setWithUndo(boolean withUndo) {
        this.withUndo = withUndo;
    }
    
    /*
     * public ProbNet getProbNet() { return (ProbNet)realSource; }
     */
    public String toString() {
        return "PNESupport. probNet: " + this.probNet + " Number of listeners: " + this.listeners.size() +
                ". withUndo: " + this.withUndo;
    }
    
    private final ProbNet probNet;
    
    /**
     * Registers a listener to be notified of edit events on this network.
     *
     * @param listener the listener to add; no-op if already registered
     */
    public void addListener(PNEditListener listener) {
        this.listeners.add(listener);
    }

    /**
     * Unregisters a previously added listener.
     *
     * @param listener the listener to remove; no-op if not registered
     */
    public void removeListener(PNEditListener listener) {
        this.listeners.remove(listener);
    }
    
    private @Nullable PNEdit lastDoneEditWhenSave;
    private boolean networkIsModified = false;
    
    /**
     * Returns whether the network has been edited since the state recorded by {@link #onSave()}. With undo
     * enabled, undoing or redoing back to that state makes it unmodified again.
     */
    public boolean networkIsModified() {
        return this.networkIsModified;
    }
    
    @Override public void afterEditExecutes(PNEdit edit) {
        onEditChanges(edit);
    }
    
    @Override public void afterUndoingEdit(PNEdit edit) {
        onEditChanges(edit);
    }
    
    @Override public void afterRedoingEdit(PNEdit edit) {
        onEditChanges(edit);
    }
    
    private void onEditChanges(PNEdit edit) {
        if (edit.belongsToACompoundEdit()) {
            return;
        }
        if (this.editsHistoryStacker.getCurrentUndoManager() != this.editsHistoryStacker.getMainEditsHistory()) {
            return;
        }
        this.networkIsModified = (!this.withUndo || this.editsHistoryStacker.getCurrentUndoManager()
                                                                            .nextEditToUndo() != lastDoneEditWhenSave);
    }
    
    /**
     * Records the latest done edit of the main history as the saved state. {@link #networkIsModified()} keeps
     * its value until the next edit, undo or redo.
     */
    public void onSave() {
        this.lastDoneEditWhenSave = this.editsHistoryStacker.getMainEditsHistory().nextEditToUndo();
    }
}

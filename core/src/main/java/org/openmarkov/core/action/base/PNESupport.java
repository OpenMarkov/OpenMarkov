/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.action.base;

import org.jetbrains.annotations.Nullable;
import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.model.network.NetworkSnapshot;
import org.openmarkov.core.model.network.ProbNet;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The edit support of a {@link ProbNet}: its undo and redo history, the listeners notified of its edits, and
 * whether it has been modified since it was last saved.
 * <p>
 * It does the edits of the network and is the only one that undoes them, redoes them or cancels a sub-history.
 * It does so with snapshots of the network ({@link NetworkSnapshot}), not with code of each edit.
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

    /**
     * The state of the network after the last edit, undo, redo or sub-history that this support knows of;
     * {@code null} until the first one.
     */
    private @Nullable NetworkSnapshot lastSnapshot;

    /** The edits being done now, the outermost first; {@code null} when none is being done. */
    private @Nullable ArrayList<PNEdit> editsBeingDone;

    /** Whether an edit being done has taken a snapshot, with which the network is put back if it fails. */
    private boolean snapshotIsHeld;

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
     * Does an edit that has passed the constraints of the network. See {@link PNEdit#executeEdit()}.
     */
    void execute(PNEdit edit) throws DoEditException {
        boolean outermost = this.editsBeingDone == null;
        ArrayList<PNEdit> edits = outermost ? new ArrayList<>() : this.editsBeingDone;
        this.editsBeingDone = edits;
        int position = edits.size();
        edits.add(edit);
        NetworkSnapshot before = null;
        if (!this.snapshotIsHeld && (this.withUndo || edit instanceof MultiEdit)) {
            before = this.withUndo ? stateNow() : NetworkSnapshot.of(this.probNet);
            this.snapshotIsHeld = true;
        }
        try {
            edit.doEdit();
        } catch (DoEditException | RuntimeException | Error failure) {
            List<PNEdit> notDone = edits.subList(position, edits.size());
            if (this.snapshotIsHeld) {
                notDone.subList(1, notDone.size()).reversed().forEach(PNEdit::undoOutsideNetwork);
            }
            notDone.clear();
            if (before != null) {
                before.restore();
                this.snapshotIsHeld = false;
            }
            if (outermost) {
                this.editsBeingDone = null;
            }
            if (failure instanceof DoEditException doEditException) {
                for (PNEditListener listener : this.listeners) {
                    listener.onEditFailed(edit, doEditException);
                }
            }
            throw failure;
        }
        if (before != null) {
            this.snapshotIsHeld = false;
        }
        if (!outermost) {
            return;
        }
        this.editsBeingDone = null;
        if (this.withUndo && before != null) {
            NetworkSnapshot after = before.takeAgain();
            getCurrentEditHistory().add(new EditsHistory.Entry(edit, after.changeSince(before), List.copyOf(edits)));
            this.lastSnapshot = after;
        }
        for (PNEdit done : edits) {
            for (PNEditListener listener : this.listeners) {
                listener.afterEditExecutes(done);
            }
        }
    }

    /**
     * Runs {@code change}, which changes the network without an edit, and leaves it out of the history: undoing or
     * redoing the edits done before keeps it.
     */
    public void changeOutsideTheHistory(Runnable change) {
        if (!this.withUndo) {
            change.run();
            return;
        }
        stateNow();
        change.run();
        this.lastSnapshot = this.lastSnapshot.takeAgain();
    }

    /**
     * Returns the state the network has now. If the network has changed without an edit since the last state
     * known, the current history takes that change in ({@link EditsHistory#join}).
     */
    private NetworkSnapshot stateNow() {
        if (this.lastSnapshot == null) {
            this.lastSnapshot = NetworkSnapshot.of(this.probNet);
            return this.lastSnapshot;
        }
        NetworkSnapshot now = this.lastSnapshot.takeAgain();
        NetworkSnapshot.Change unrecorded = now.changeSince(this.lastSnapshot);
        if (!unrecorded.isEmpty()) {
            getCurrentEditHistory().join(unrecorded);
            this.lastSnapshot = now;
        }
        return this.lastSnapshot;
    }

    /**
     * Redoes the most recently undone edit of the current history and then notifies the listeners with that edit
     * and with each edit executed inside it.
     *
     * @return the redone edit followed by the edits executed inside it, or an empty list if there was nothing to
     * redo
     */
    public ArrayList<PNEdit> redo() {
        if (!getCurrentEditHistory().canRedo()) {
            return new ArrayList<>();
        }
        stateNow();
        EditsHistory.Entry redone = getCurrentEditHistory().redo();
        this.lastSnapshot = this.lastSnapshot.takeAgain();
        for (PNEdit redoneEdit : redone.edits()) {
            for (PNEditListener listener : this.listeners) {
                listener.afterRedoingEdit(redoneEdit);
            }
        }
        return new ArrayList<>(redone.edits());
    }
    
    /**
     * Undoes the most recent edit of the current history and then notifies the listeners with that edit and with
     * each edit executed inside it.
     *
     * @return the undone edit followed by the edits executed inside it, or an empty list if there was nothing to
     * undo
     */
    public ArrayList<PNEdit> undo() {
        if (!getCurrentEditHistory().canUndo()) {
            return new ArrayList<>();
        }
        stateNow();
        EditsHistory.Entry undone = getCurrentEditHistory().undo();
        this.lastSnapshot = this.lastSnapshot.takeAgain();
        for (PNEdit undoneEdit : undone.edits()) {
            for (PNEditListener listener : this.listeners) {
                listener.afterUndoingEdit(undoneEdit);
            }
        }
        return new ArrayList<>(undone.edits());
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
     * Opens a new sub-history, where the following edits are recorded until {@link #closeSubEditHistory()},
     * {@link #closeSubEditHistoryWith(PNEdit)} or {@link #cancelLastSubEditHistory()} is called. Does nothing if
     * undo is disabled.
     */
    public void openNewSubEditHistory() {
        if (this.withUndo) {
            this.editsHistoryStacker.openNewSubEditHistory(stateNow());
        }
    }
    
    /**
     * Closes the most recently opened sub-history. Its edits become one {@link ListPNEdit} of the history below,
     * with everything that has changed in the network since the sub-history was opened, and the listeners are
     * notified of that edit. Does nothing if undo is disabled or no sub-history is open.
     */
    public void closeSubEditHistory() {
        if (!this.withUndo || !this.editsHistoryStacker.isSubEditHistoryOpen()) {
            return;
        }
        NetworkSnapshot now = stateNow();
        EditsHistory closed = this.editsHistoryStacker.closeSubEditHistory();
        NetworkSnapshot.Change change = now.changeSince(closed.stateWhenOpened());
        List<EditsHistory.Entry> entries = closed.doneEntries();
        if (entries.isEmpty()) {
            if (!change.isEmpty()) {
                getCurrentEditHistory().join(change);
            }
            return;
        }
        ListPNEdit list = new ListPNEdit(this.probNet, entries.stream().map(EditsHistory.Entry::edit).toList());
        getCurrentEditHistory().add(new EditsHistory.Entry(list, change, withTheEditsOf(list, entries)));
        for (PNEditListener listener : this.listeners) {
            listener.afterEditExecutes(list);
        }
    }

    /**
     * Closes the most recently opened sub-history and adds its edits, one by one, to the history below, where each of
     * them can be undone. Does nothing if undo is disabled or no sub-history is open.
     */
    public void closeSubEditHistoryKeepingItsEdits() {
        if (!this.withUndo || !this.editsHistoryStacker.isSubEditHistoryOpen()) {
            return;
        }
        stateNow();
        EditsHistory closed = this.editsHistoryStacker.closeSubEditHistory();
        getCurrentEditHistory().append(closed);
        if (closed.canUndo()) {
            onEditChanges(closed.nextEditToUndo());
        }
    }

    /**
     * Executes {@code edit} and closes the most recently opened sub-history. Everything that has changed in the
     * network since the sub-history was opened becomes one entry of the history below, with {@code edit} as its
     * edit, and the listeners are notified of that edit again. If {@code edit} fails, the sub-history stays open.
     * With undo disabled or no sub-history open, it only executes {@code edit}.
     */
    public void closeSubEditHistoryWith(PNEdit edit) throws DoEditException {
        edit.executeEdit();
        if (!this.withUndo || !this.editsHistoryStacker.isSubEditHistoryOpen()) {
            return;
        }
        NetworkSnapshot now = stateNow();
        EditsHistory closed = this.editsHistoryStacker.closeSubEditHistory();
        NetworkSnapshot.Change change = now.changeSince(closed.stateWhenOpened());
        List<PNEdit> edits = withTheEditsOf(edit, closed.doneEntries());
        edits.remove(edits.lastIndexOf(edit));
        getCurrentEditHistory().add(new EditsHistory.Entry(edit, change, edits));
        for (PNEditListener listener : this.listeners) {
            listener.afterEditExecutes(edit);
        }
    }

    /**
     * Cancels the most recently opened sub-history: puts the network back as it was when the sub-history was
     * opened, discards its edits and then notifies the listeners that they have been undone. Does nothing if undo
     * is disabled or no sub-history is open.
     */
    public void cancelLastSubEditHistory() {
        if (!this.withUndo || !this.editsHistoryStacker.isSubEditHistoryOpen()) {
            return;
        }
        NetworkSnapshot now = stateNow();
        EditsHistory closed = this.editsHistoryStacker.closeSubEditHistory();
        NetworkSnapshot.Change change = now.changeSince(closed.stateWhenOpened());
        List<EditsHistory.Entry> entries = closed.doneEntries();
        if (entries.isEmpty() && change.isEmpty()) {
            return;
        }
        ListPNEdit list = new ListPNEdit(this.probNet, entries.stream().map(EditsHistory.Entry::edit).toList());
        List<PNEdit> edits = withTheEditsOf(list, entries);
        new EditsHistory.Entry(list, change, edits).undo();
        this.lastSnapshot = this.lastSnapshot.takeAgain();
        for (PNEdit undoneEdit : edits) {
            for (PNEditListener listener : this.listeners) {
                listener.afterUndoingEdit(undoneEdit);
            }
        }
    }

    /** Returns {@code first} followed by the edits of the entries, in order. */
    private static List<PNEdit> withTheEditsOf(PNEdit first, List<EditsHistory.Entry> entries) {
        List<PNEdit> edits = new ArrayList<>();
        edits.add(first);
        entries.forEach(entry -> edits.addAll(entry.edits()));
        return edits;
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
     * Records the latest done edit of the main history as the saved state: the network is not modified until the
     * next edit, or an undo or redo that leaves that state.
     */
    public void onSave() {
        this.lastDoneEditWhenSave = this.editsHistoryStacker.getMainEditsHistory().nextEditToUndo();
        this.networkIsModified = false;
    }
}

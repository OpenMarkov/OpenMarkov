/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

/**
 * Edits of a probabilistic network, and the history that undoes and redoes them.
 *
 * <p>A {@link PNEdit} is a change to a {@link org.openmarkov.core.model.network.ProbNet}: it says what to do and
 * checks the constraints of the network. It has no code to undo itself. {@link PNEdit#executeEdit()} hands the
 * edit to the {@link PNESupport} of the network, which takes a
 * {@link org.openmarkov.core.model.network.NetworkSnapshot} of the network before the edit and another after it,
 * and records the difference between the two in the current {@link EditsHistory}. Undoing gives each object that
 * changed what it had before; redoing, what it had after; neither runs the edit again. If the edit fails halfway,
 * the snapshot taken before it is put back.
 *
 * <p>Three design patterns meet here: Command ({@link PNEdit}), Memento (the snapshot and the difference between
 * two snapshots, with the network as originator and {@link EditsHistory} as caretaker) and Composite
 * ({@link MultiEdit}).
 *
 * <p><img src="doc-files/undo-with-snapshots.png" alt="Class diagram of edits, history and snapshots"
 *         style="max-width:100%">
 *
 * <h2>Doing, undoing and redoing an edit</h2>
 *
 * <p><img src="doc-files/edit-lifecycle.png" alt="Sequence diagram of doing and undoing an edit"
 *         style="max-width:100%">
 *
 * <p>An edit executed while another one is being done is a step of it: it takes no snapshot, is not recorded,
 * and is undone and redone with the outer edit. A {@link MultiEdit} works this way, and so does any edit that
 * executes another one inside its {@code doEdit()}. The listeners are told of the outer edit and of each step
 * once the outer edit has finished.
 *
 * <p>A change made to the network without an edit is found the next time the support looks at the network, and
 * joined to the entry before it in the history, so that undoing and redoing always land on a state the network
 * has had.
 *
 * <h2>Dialogs with OK and Cancel</h2>
 *
 * <p>A dialog opens a sub-history with {@link PNESupport#openNewSubEditHistory()}. OK closes it with
 * {@link PNESupport#closeSubEditHistory()}, which leaves one entry in the history below with everything that
 * changed while the dialog was open; Cancel calls {@link PNESupport#cancelLastSubEditHistory()}, which puts the
 * network back as it was when the dialog opened, including what was written without an edit. A task that the user
 * can stop also opens a sub-history; if it is not stopped, it closes it with
 * {@link PNESupport#closeSubEditHistoryKeepingItsEdits()}, which leaves each of its edits in the history below.
 *
 * <p><img src="doc-files/sub-history.png" alt="Sequence diagram of a dialog that opens a sub-history"
 *         style="max-width:100%">
 *
 * <h2>Writing a new edit</h2>
 *
 * <ul>
 * <li>Write {@code doEdit()} only. It may change the network in any way and execute other edits with
 *     {@code executeEdit()}; it keeps nothing in order to undo.</li>
 * <li>If {@code doEdit()} cannot finish, it throws. The network is put back; the edit cleans up nothing.</li>
 * <li>What a constraint of the network may refuse is declared by the edit in {@link PNEdit#changes()} and checked
 *     in the constraint, in {@link org.openmarkov.core.model.network.constraint.PNConstraint#checkChange}, or it is
 *     checked in {@link PNEdit#checkConstraintsWillBeMet(ConstraintChecker)}. An edit whose changes must be seen
 *     together, in the network they leave, checks that network in
 *     {@link PNEdit#checkTheNetworkItWouldLeave(ConstraintChecker)}. {@code executeEdit()} runs all of it before
 *     {@code doEdit()}: an edit that fails after it has changed a network without history leaves it changed.</li>
 * <li>An edit that also changes something that is not in the network, such as the evidence or what a window
 *     shows, overrides {@link PNEdit#undoOutsideNetwork()} and {@link PNEdit#redoOutsideNetwork()} for that part
 *     only.</li>
 * <li>A network keeps a history after {@link PNESupport#setWithUndo(boolean) setWithUndo(true)}. Without it
 *     nothing can be undone and no snapshot is taken, except before a {@link MultiEdit}, which is put back if it
 *     fails.</li>
 * </ul>
 */
package org.openmarkov.core.action.base;

import org.openmarkov.core.model.network.constraint.ConstraintChecker;

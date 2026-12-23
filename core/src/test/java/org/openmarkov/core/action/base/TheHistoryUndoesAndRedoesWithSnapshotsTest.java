/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.action.base;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.action.core.AddNodeEdit;
import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The history of a network undoes, redoes and cancels by putting back the state the network had, whatever the edits
 * did: no edit of these tests has code to undo itself.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class TheHistoryUndoesAndRedoesWithSnapshotsTest {

    private ProbNet network;
    private PNESupport support;
    private Node a;

    @BeforeEach void aNetworkThatKeepsAHistory() {
        network = new ProbNet(BayesianNetworkType.getUniqueInstance());
        a = network.addNode(new Variable("A", "a0", "a1"), NodeType.CHANCE);
        support = network.getPNESupport();
        support.setWithUndo(true);
    }

    private AddNodeEdit adding(String name) {
        return new AddNodeEdit(network, new Variable(name, "no", "yes"), NodeType.CHANCE, null);
    }

    /** An edit that executes the edits it is given, one after another, and then fails if it is told to. */
    private final class EditThatExecutesOthers extends PNEdit {
        private final List<PNEdit> inside;
        private final boolean fails;

        EditThatExecutesOthers(boolean fails, PNEdit... inside) {
            super(network);
            this.inside = List.of(inside);
            this.fails = fails;
        }

        @Override protected void doEdit() throws DoEditException {
            for (PNEdit edit : inside) {
                edit.executeEdit();
            }
            a.setComment("written by the edit");
            if (fails) {
                throw new IllegalStateException("fails halfway");
            }
        }
    }

    /** What the listeners are told, and whether node B was in the network at that moment. */
    private final class Listener implements PNEditListener {
        final List<PNEdit> executed = new ArrayList<>();
        final List<PNEdit> undone = new ArrayList<>();
        final List<PNEdit> redone = new ArrayList<>();
        final List<Boolean> bWasThereWhenToldOfAnUndo = new ArrayList<>();

        @Override public void afterEditExecutes(PNEdit edit) {
            executed.add(edit);
        }

        @Override public void afterUndoingEdit(PNEdit edit) {
            undone.add(edit);
            bWasThereWhenToldOfAnUndo.add(network.getNode("B") != null);
        }

        @Override public void afterRedoingEdit(PNEdit edit) {
            redone.add(edit);
        }
    }

    @Test void redoingPutsBackTheSameNodeAndDoesNotExecuteTheEditAgain() throws DoEditException {
        adding("B").executeEdit();
        Node b = network.getNode("B");

        support.undo();
        assertNull(network.getNode("B"));

        support.redo();
        assertSame(b, network.getNode("B"));
    }

    @Test void anEditExecutedInsideAnotherIsAStepOfIt() throws DoEditException {
        Listener listener = new Listener();
        support.addListener(listener);
        PNEdit addB = adding("B");
        PNEdit addC = adding("C");
        PNEdit outer = new EditThatExecutesOthers(false, addB, addC);

        outer.executeEdit();

        assertEquals(List.of(outer), support.getCurrentEditHistory().getDoneEdits());
        assertEquals(List.of(outer, addB, addC), listener.executed);

        assertEquals(List.of(outer, addB, addC), support.undo());
        assertNull(network.getNode("B"));
        assertNull(network.getNode("C"));
        assertEquals("", a.getComment());
        assertEquals(List.of(outer, addB, addC), listener.undone);

        support.redo();
        assertNotNull(network.getNode("B"));
        assertNotNull(network.getNode("C"));
        assertEquals("written by the edit", a.getComment());
        assertEquals(List.of(outer, addB, addC), listener.redone);
    }

    @Test void anEditThatFailsHalfwayLeavesTheNetworkAsItWasAndIsNotRecorded() throws DoEditException {
        Listener listener = new Listener();
        support.addListener(listener);
        PNEdit failing = new EditThatExecutesOthers(true, adding("B"));

        assertThrows(IllegalStateException.class, failing::executeEdit);

        assertNull(network.getNode("B"));
        assertEquals("", a.getComment());
        assertFalse(support.getCanUndo());
        assertTrue(listener.executed.isEmpty());

        PNEdit addC = adding("C");
        addC.executeEdit();
        assertEquals(List.of(addC), support.getCurrentEditHistory().getDoneEdits());
    }

    @Test void cancellingASubHistoryPutsTheNetworkBackBeforeTellingTheListeners() throws DoEditException {
        Listener listener = new Listener();
        support.addListener(listener);
        support.openNewSubEditHistory();
        adding("B").executeEdit();
        a.setComment("written without an edit");

        support.cancelLastSubEditHistory();

        assertNull(network.getNode("B"));
        assertEquals("", a.getComment());
        assertFalse(support.getCanUndo());
        assertFalse(listener.bWasThereWhenToldOfAnUndo.isEmpty());
        assertFalse(listener.bWasThereWhenToldOfAnUndo.contains(true));
    }

    @Test void aSubHistoryClosesAsOneEntryWithEverythingThatChangedWhileItWasOpen() throws DoEditException {
        support.openNewSubEditHistory();
        adding("B").executeEdit();
        a.setComment("written without an edit");
        adding("C").executeEdit();
        support.closeSubEditHistory();

        assertEquals(1, support.getCurrentEditHistory().getDoneEdits().size());

        support.undo();
        assertNull(network.getNode("B"));
        assertNull(network.getNode("C"));
        assertEquals("", a.getComment());

        support.redo();
        assertNotNull(network.getNode("B"));
        assertNotNull(network.getNode("C"));
        assertEquals("written without an edit", a.getComment());
    }

    @Test void aSubHistoryClosedWithAnEditLeavesThatEditAsItsEntry() throws DoEditException {
        support.openNewSubEditHistory();
        adding("B").executeEdit();
        PNEdit addC = adding("C");
        support.closeSubEditHistoryWith(addC);

        assertEquals(List.of(addC), support.getCurrentEditHistory().getDoneEdits());

        support.undo();
        assertNull(network.getNode("B"));
        assertNull(network.getNode("C"));
    }

    @Test void aSubHistoryClosedWithAnEditLeavesTheNetworkModifiedUntilItIsUndone() throws DoEditException {
        Listener listener = new Listener();
        support.addListener(listener);
        support.openNewSubEditHistory();
        PNEdit addB = adding("B");

        support.closeSubEditHistoryWith(addB);

        assertTrue(support.networkIsModified());
        assertSame(addB, listener.executed.getLast());

        support.undo();
        assertFalse(support.networkIsModified());

        support.redo();
        assertTrue(support.networkIsModified());
    }

    @Test void aChangeMadeWithoutAnEditIsUndoneAndRedoneWithTheEditBeforeIt() throws DoEditException {
        adding("B").executeEdit();
        a.setComment("written without an edit");
        adding("C").executeEdit();

        support.undo();
        assertEquals("written without an edit", a.getComment());

        support.undo();
        assertNull(network.getNode("B"));
        assertEquals("", a.getComment());

        support.redo();
        assertNotNull(network.getNode("B"));
        assertEquals("written without an edit", a.getComment());
    }

    @Test void aChangeMadeWithoutAnEditAfterAnUndoDoesNotSpoilTheRedo() throws DoEditException {
        adding("B").executeEdit();
        support.undo();
        a.setComment("written without an edit");

        support.redo();
        assertNotNull(network.getNode("B"));
        assertEquals("", a.getComment());

        support.undo();
        assertNull(network.getNode("B"));
        assertEquals("written without an edit", a.getComment());
    }
}

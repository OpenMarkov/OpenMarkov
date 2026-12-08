package org.openmarkov.core.action.base;

import org.junit.jupiter.api.Test;
import org.openmarkov.core.model.network.NetworkSnapshot;
import org.openmarkov.core.model.network.ProbNet;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class EditsHistoryTest {
    
    @Test
    public void test() {
        ProbNet probNet = new ProbNet();
        probNet.setName("Test probnet");
        
        var editA = new NamedEdit(probNet, "A");
        var editB = new NamedEdit(probNet, "B");
        var editC = new NamedEdit(probNet, "C");
        var editD = new NamedEdit(probNet, "D");
        var editE = new NamedEdit(probNet, "E");
        
        
        var manager = new EditsHistory();
        //Done edits: {}
        //Undone edits: {}
        assertFalse(manager.canRedo());
        assertFalse(manager.canUndo());
        
        //Done edits: {A}
        //Undone edits: {}
        manager.add(entry(editA));
        assertTrue(manager.canUndo());
        assertFalse(manager.canRedo());
        
        //Done edits: {}
        //Undone edits: {A}
        assertEquals(editA, manager.undo().edit());
        assertFalse(manager.canUndo());
        assertTrue(manager.canRedo());
        
        
        //Done edits: {A, B}
        //Undone edits: {}
        manager.removeUndoneEdits();
        manager.add(entry(editA));
        manager.add(entry(editB));
        assertTrue(manager.canUndo());
        assertFalse(manager.canRedo());
        
        
        //Done edits: {A}
        //Undone edits: {B}
        assertEquals(editB, manager.undo().edit());
        assertTrue(manager.canUndo());
        assertTrue(manager.canRedo());
        
        
        //Done edits: {}
        //Undone edits: {A, B}
        assertEquals(editA, manager.undo().edit());
        assertFalse(manager.canUndo());
        assertTrue(manager.canRedo());
        
        
        //Done edits: {A}
        //Undone edits: {B}
        assertEquals(editA, manager.redo().edit());
        assertTrue(manager.canUndo());
        assertTrue(manager.canRedo());
        
        
        //Done edits: {A, B}
        //Undone edits: {}
        assertEquals(editB, manager.redo().edit());
        assertTrue(manager.canUndo());
        assertFalse(manager.canRedo());
        
        
        //Done edits: {A, B, C, D}
        //Undone edits: {}
        manager.add(entry(editC));
        manager.add(entry(editD));
        assertTrue(manager.canUndo());
        assertFalse(manager.canRedo());
        
        
        //Done edits: {A, B, C}
        //Undone edits: {D}
        assertEquals(editD, manager.undo().edit());
        
        //Done edits: {A, B}
        //Undone edits: {C, D}
        assertEquals(editC, manager.undo().edit());
        
        //Done edits: {A, B, E}
        //Undone edits: {}
        manager.add(entry(editE));
        
        //Done edits: {A, B}
        //Undone edits: {E}
        assertEquals(editE, manager.undo().edit());
        
        //Done edits: {A}
        //Undone edits: {B, E}
        assertEquals(editB, manager.undo().edit());
        
        //Done edits: {}
        //Undone edits: {A, B, E}
        assertEquals(editA, manager.undo().edit());
        
    }
    
    
    /** An entry for an edit that changes nothing in its network. */
    private static EditsHistory.Entry entry(PNEdit edit) {
        NetworkSnapshot state = NetworkSnapshot.of(edit.getProbNet());
        return new EditsHistory.Entry(edit, state.changeSince(state), List.of(edit));
    }
    
    static class NamedEdit extends PNEdit {
        @Override protected void doEdit() {
        }
        
        final String name;
        
        public NamedEdit(ProbNet probNet, String name) {
            super(probNet);
            this.name = name;
        }
        
        @Override public String toString() {
            return "Edit named " + name;
        }
    }
}
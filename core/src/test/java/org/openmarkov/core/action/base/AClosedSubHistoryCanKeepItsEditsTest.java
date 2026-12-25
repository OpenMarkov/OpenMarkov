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
import org.openmarkov.core.action.base.linkEdits.AddLinkEdit;
import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.testTags.TestSpeed;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A sub-history can leave its edits, one by one, in the history below.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class AClosedSubHistoryCanKeepItsEditsTest {

    private final Variable a = new Variable("A", "no", "yes");
    private final Variable b = new Variable("B", "no", "yes");
    private final Variable c = new Variable("C", "no", "yes");
    private final ProbNet net = new ProbNet();
    private final PNESupport edits = net.getPNESupport();

    @BeforeEach void createTheNetwork() {
        net.addNode(a, NodeType.CHANCE);
        net.addNode(b, NodeType.CHANCE);
        net.addNode(c, NodeType.CHANCE);
        edits.setWithUndo(true);
    }

    @Test void eachEditIsUndoneOnItsOwn() throws DoEditException {
        new AddLinkEdit(net, a, b, true).executeEdit();
        edits.openNewSubEditHistory();
        new AddLinkEdit(net, a, c, true).executeEdit();
        new AddLinkEdit(net, b, c, true).executeEdit();
        edits.closeSubEditHistoryKeepingItsEdits();

        assertEquals(3, net.getLinks().size());
        assertEquals(3, edits.getCurrentEditHistory().getDoneEdits().size());
        for (int left = 2; left >= 0; left--) {
            edits.undo();
            assertEquals(left, net.getLinks().size());
        }
        assertFalse(edits.getCanUndo());
    }

    @Test void theNetworkIsModifiedOnlyIfThereWasAnEdit() throws DoEditException {
        edits.openNewSubEditHistory();
        edits.closeSubEditHistoryKeepingItsEdits();
        assertFalse(edits.networkIsModified());

        edits.openNewSubEditHistory();
        new AddLinkEdit(net, a, b, true).executeEdit();
        edits.closeSubEditHistoryKeepingItsEdits();
        assertTrue(edits.networkIsModified());

        edits.undo();
        assertFalse(edits.networkIsModified());
    }

    @Test void aChangeWithoutAnEditGoesWithTheEditBeforeIt() throws DoEditException {
        new AddLinkEdit(net, a, b, true).executeEdit();
        edits.openNewSubEditHistory();
        net.setComment("written without an edit");
        new AddLinkEdit(net, a, c, true).executeEdit();
        edits.closeSubEditHistoryKeepingItsEdits();

        edits.undo();
        assertEquals("written without an edit", net.getComment());
        edits.undo();
        assertEquals("", net.getComment());
    }
}

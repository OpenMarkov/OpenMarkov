/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.io.probmodel;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.action.core.CRemoveNodeEdit;
import org.openmarkov.core.model.graph.Link;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.io.probmodel.reader.PGMXReader;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * «Checkup», of DES-illness.pgmx, has a parent, a child and a link to itself. Deleting it removes the node and its
 * three links; undoing gives them back, with the relations the node and its child had.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class DeletingAnEventLinkedToItselfTest {

    private static final Set<String> LINKS_OF_CHECKUP =
            Set.of("Onset->Checkup", "Checkup->Checkup", "Checkup->CheckupCost");

    private ProbNet network;
    private Node checkup;
    private List<Potential> relationOfCheckup;
    private List<Potential> relationOfCheckupCost;

    @BeforeEach void setUp() throws Exception {
        network = new PGMXReader().read(getClass().getClassLoader().getResource("DES-illness.pgmx")).probNet();
        network.getPNESupport().setWithUndo(true);
        checkup = network.getNode("Checkup");
        relationOfCheckup = checkup.getPotentials();
        relationOfCheckupCost = network.getNode("CheckupCost").getPotentials();
    }

    private Set<String> linksOfCheckup() {
        return network.getLinks(checkup).stream()
                      .map(DeletingAnEventLinkedToItselfTest::name)
                      .collect(Collectors.toSet());
    }

    private static String name(Link<Node> link) {
        return link.getFrom().getName() + "->" + link.getTo().getName();
    }

    @Test void theNodeAndItsThreeLinksAreRemoved() throws Exception {
        assertEquals(LINKS_OF_CHECKUP, linksOfCheckup());

        new CRemoveNodeEdit(network, checkup).executeEdit();

        assertNull(network.getNode("Checkup"));
        assertEquals(Set.of(), network.getLinks().stream()
                                      .filter(link -> link.getFrom() == checkup || link.getTo() == checkup)
                                      .map(DeletingAnEventLinkedToItselfTest::name)
                                      .collect(Collectors.toSet()));
    }

    @Test void undoingGivesBackTheNodeItsLinksAndTheRelations() throws Exception {
        new CRemoveNodeEdit(network, checkup).executeEdit();
        network.getPNESupport().undo();

        assertSame(checkup, network.getNode("Checkup"));
        assertEquals(LINKS_OF_CHECKUP, linksOfCheckup());
        assertEquals(relationOfCheckup, checkup.getPotentials());
        assertEquals(relationOfCheckupCost, network.getNode("CheckupCost").getPotentials());
    }

    @Test void redoingRemovesThemAgainAndUndoingGivesThemBack() throws Exception {
        new CRemoveNodeEdit(network, checkup).executeEdit();
        network.getPNESupport().undo();
        network.getPNESupport().redo();

        assertNull(network.getNode("Checkup"));

        network.getPNESupport().undo();

        assertEquals(LINKS_OF_CHECKUP, linksOfCheckup());
        assertEquals(relationOfCheckup, checkup.getPotentials());
    }
}

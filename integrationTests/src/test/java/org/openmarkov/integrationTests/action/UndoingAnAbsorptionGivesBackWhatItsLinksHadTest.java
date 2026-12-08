/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.integrationTests.action;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.action.core.AbsorbNodeEdit;
import org.openmarkov.core.model.graph.Link;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.io.probmodel.reader.PGMXReader;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In DAN-dating.pgmx the link Movie → mExp reveals mExp when Movie is «action» or «romantic». Absorbing mExp and
 * undoing gives back its links with their revelation conditions and restrictions, also after redoing.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class UndoingAnAbsorptionGivesBackWhatItsLinksHadTest {

    private ProbNet network;
    private Node mExp;
    private Set<String> linksBefore;

    @BeforeEach void setUp() throws Exception {
        network = new PGMXReader().read(getClass().getClassLoader().getResource("networks/dan/DAN-dating.pgmx")).probNet();
        network.getPNESupport().setWithUndo(true);
        mExp = network.getNode("mExp");
        linksBefore = linksOfMExp();
    }

    /** Each link of mExp with its revelation conditions and its restrictions. */
    private Set<String> linksOfMExp() {
        return network.getLinks(mExp).stream().map(UndoingAnAbsorptionGivesBackWhatItsLinksHadTest::describe)
                      .collect(Collectors.toSet());
    }

    private static String describe(Link<Node> link) {
        return link.getFrom().getName() + "->" + link.getTo().getName()
               + " revealed by " + link.getRevealingStates().stream().map(State::getName).toList()
               + " and " + link.getRevealingIntervals()
               + ", restrictions " + (link.getRestrictionsPotential() == null ? "none"
                                      : Arrays.toString(link.getRestrictionsPotential().getValues()));
    }

    @Test void theNetworkHasTheRevelationThisTestIsAbout() {
        assertTrue(linksBefore.contains("Movie->mExp revealed by [action, romantic] and [], restrictions none"),
                   "the links of mExp are " + linksBefore);
    }

    @Test void undoingGivesBackTheLinksWithWhatTheyHad() throws Exception {
        new AbsorbNodeEdit(network, mExp.getVariable()).executeEdit();
        network.getPNESupport().undo();

        assertEquals(linksBefore, linksOfMExp());
    }

    @Test void undoingAfterRedoingGivesThemBackToo() throws Exception {
        new AbsorbNodeEdit(network, mExp.getVariable()).executeEdit();
        network.getPNESupport().undo();
        network.getPNESupport().redo();
        network.getPNESupport().undo();

        assertEquals(linksBefore, linksOfMExp());
    }
}

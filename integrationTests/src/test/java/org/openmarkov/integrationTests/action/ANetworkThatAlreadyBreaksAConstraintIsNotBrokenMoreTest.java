/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.integrationTests.action;

import org.junit.jupiter.api.Test;
import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.action.base.linkEdits.InvertLinkEdit;
import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.model.graph.Link;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.constraint.MaxNumParents;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.plugin.PotentialUtils;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.model.network.type.InfluenceDiagramType;
import org.openmarkov.gui.action.ChangeNodeTypeEdit;
import org.openmarkov.gui.action.PasteEdit;
import org.openmarkov.gui.window.edition.SelectedContent;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In a network that already breaks a constraint, an edit that would break it once more is refused, and one that
 * breaks nothing is done.
 *
 * @author Manuel Arias
 */
class ANetworkThatAlreadyBreaksAConstraintIsNotBrokenMoreTest {

    @Test void invertingALinkDoesNotGiveASecondNodeTooManyParents() {
        ProbNet network = networkWithANodeOfThreeParentsAndAtMostTwo();
        List<String> before = violations(network);
        PNEdit edit = new InvertLinkEdit(network, network.getVariable("Y"), network.getVariable("C"), true);

        assertFalse(edit.constraintsWillBeMet());
        assertThrows(DoEditException.class, edit::executeEdit);
        assertEquals(before, violations(network));
    }

    @Test void invertingALinkThatBreaksNothingIsDone() throws DoEditException {
        ProbNet network = networkWithANodeOfThreeParentsAndAtMostTwo();
        PNEdit edit = new InvertLinkEdit(network, network.getVariable("P1"), network.getVariable("X"), true);

        assertTrue(edit.constraintsWillBeMet());
        edit.executeEdit();
        assertEquals(List.of(), violations(network));
    }

    @Test void pastingDoesNotAddASecondAlwaysObservedDescendantOfADecision() {
        ProbNet source = diagram(false);
        source.getNode("Z").setAlwaysObserved(true);
        Node decision = source.getNode("E");
        Node observed = source.getNode("Z");
        Link<Node> link = source.getLink(decision, observed, true);
        ProbNet network = diagram(true);
        List<String> before = violations(network);
        PNEdit edit = new PasteEdit(network, new SelectedContent(List.of(decision, observed), List.of(link)), null);

        assertThrows(DoEditException.class, edit::executeEdit);
        assertEquals(before, violations(network));
    }

    @Test void pastingWhatBreaksNothingIsDone() throws DoEditException {
        ProbNet source = diagram(false);
        ProbNet network = diagram(true);
        List<String> before = violations(network);
        int nodes = network.getNumNodes();

        new PasteEdit(network, new SelectedContent(List.of(source.getNode("W")), List.of()), null).executeEdit();

        assertEquals(nodes + 1, network.getNumNodes());
        assertEquals(before, violations(network));
    }

    @Test void changingTheTypeOfANodeDoesNotMakeASecondUtilityWithChildren() {
        ProbNet network = diagram(true);
        List<String> before = violations(network);
        PNEdit edit = new ChangeNodeTypeEdit(network.getNode("Z"), NodeType.UTILITY);

        assertThrows(DoEditException.class, edit::executeEdit);
        assertEquals(NodeType.CHANCE, network.getNode("Z").getNodeType());
        assertEquals(before, violations(network));
    }

    private static List<String> violations(ProbNet network) {
        return network.getConstraintViolations().stream().map(Object::toString).toList();
    }

    /** X has three parents and Y two, in a network that admits two; Y is the parent of C. */
    private static ProbNet networkWithANodeOfThreeParentsAndAtMostTwo() {
        ProbNet network = new ProbNet(BayesianNetworkType.getUniqueInstance());
        for (String name : List.of("P1", "P2", "P3", "X", "A", "B", "Y", "C")) {
            network.addNode(new Variable(name, 2), NodeType.CHANCE);
        }
        link(network, "P1", "X");
        link(network, "P2", "X");
        link(network, "P3", "X");
        link(network, "A", "Y");
        link(network, "B", "Y");
        link(network, "Y", "C");
        givePotentials(network);
        network.addConstraint(new MaxNumParents(2));
        return network;
    }

    /**
     * An influence diagram where the decision E is the parent of Z, and Z of K. When it is already broken, the
     * decision D has an always observed child and the utility U has a child, as a file may bring them.
     */
    private static ProbNet diagram(boolean alreadyBroken) {
        ProbNet network = new ProbNet(InfluenceDiagramType.getUniqueInstance());
        network.addNode(new Variable("D", 2), NodeType.DECISION);
        network.addNode(new Variable("X", 2), NodeType.CHANCE);
        network.addNode(new Variable("E", 2), NodeType.DECISION);
        network.addNode(new Variable("Z", 2), NodeType.CHANCE);
        network.addNode(new Variable("K", 2), NodeType.CHANCE);
        network.addNode(new Variable("U"), NodeType.UTILITY);
        network.addNode(new Variable("W", 2), NodeType.CHANCE);
        link(network, "E", "Z");
        link(network, "Z", "K");
        givePotentials(network);
        if (alreadyBroken) {
            link(network, "D", "X");
            network.getNode("X").setAlwaysObserved(true);
            link(network, "U", "W");
        }
        return network;
    }

    private static void link(ProbNet network, String from, String to) {
        network.addLink(network.getVariable(from), network.getVariable(to), true);
    }

    private static void givePotentials(ProbNet network) {
        for (Node node : network.getNodes()) {
            Potential potential = PotentialUtils.generateDefaultPotential(node);
            if (potential != null) {
                node.setPotential(potential);
            }
        }
    }
}

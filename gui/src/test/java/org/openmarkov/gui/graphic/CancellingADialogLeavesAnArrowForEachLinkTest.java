/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.graphic;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.action.base.PNESupport;
import org.openmarkov.core.action.base.linkEdits.AddLinkEdit;
import org.openmarkov.core.action.base.linkEdits.RemoveLinkEdit;
import org.openmarkov.core.model.graph.Link;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.type.BayesianNetworkType;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * A parent added or removed in the properties of a node, and then «Cancel»: the network drawn has one arrow for
 * each link of the network, the ones it had before the dialog.
 *
 * @author Manuel Arias
 */
class CancellingADialogLeavesAnArrowForEachLinkTest {

    private ProbNet net;
    private PNESupport support;
    private VisualNetwork drawn;
    private Variable a;
    private Variable b;
    private Variable c;

    @BeforeEach void setUp() {
        net = new ProbNet(BayesianNetworkType.getUniqueInstance());
        a = new Variable("A", 2);
        b = new Variable("B", 2);
        c = new Variable("C", 2);
        Node nodeA = net.addNode(a, NodeType.CHANCE);
        Node nodeB = net.addNode(b, NodeType.CHANCE);
        net.addNode(c, NodeType.CHANCE);
        net.addLink(nodeA, nodeB, true);
        support = net.getPNESupport();
        support.setWithUndo(true);
        drawn = new VisualNetwork(net, null);
    }

    private void assertAnArrowForEachLink() {
        List<Link<Node>> links = net.getLinks();
        List<VisualLink> arrows = drawn.getVisualLinks();
        assertEquals(links.size(), arrows.size());
        for (int i = 0; i < links.size(); i++) {
            assertSame(links.get(i), arrows.get(i).getLink());
        }
    }

    @Test void afterAddingAParent() throws Exception {
        support.openNewSubEditHistory();
        new AddLinkEdit(net, c, b, true).executeEdit();
        assertEquals(2, drawn.getVisualLinks().size());

        support.cancelLastSubEditHistory();

        assertEquals(1, net.getLinks().size());
        assertAnArrowForEachLink();
    }

    @Test void afterRemovingAParent() throws Exception {
        support.openNewSubEditHistory();
        new RemoveLinkEdit(net, a, b, true).executeEdit();
        assertEquals(0, drawn.getVisualLinks().size());

        support.cancelLastSubEditHistory();

        assertEquals(1, net.getLinks().size());
        assertAnArrowForEachLink();
    }
}

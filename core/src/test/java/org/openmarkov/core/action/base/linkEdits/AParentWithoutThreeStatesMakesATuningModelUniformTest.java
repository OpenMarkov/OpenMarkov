/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.action.base.linkEdits;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.UniformPotential;
import org.openmarkov.core.model.network.potential.canonical.TuningPotential;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * Drawing a link from a variable that does not have three states to a node whose relation is a tuning model gives the
 * node a uniform relation with the comment of the model; undoing gives back the model and removes the link.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class AParentWithoutThreeStatesMakesATuningModelUniformTest {

    private ProbNet net;
    private Variable i;
    private Variable e;
    private Variable a;
    private Node nodeI;
    private Node nodeA;
    private TuningPotential tuning;

    @BeforeEach void setUp() {
        net = new ProbNet(BayesianNetworkType.getUniqueInstance());
        i = new Variable("I", "down", "same", "up");
        e = new Variable("E", "down", "same", "up");
        a = new Variable("A", "no", "yes");
        nodeI = net.addNode(i, NodeType.CHANCE);
        net.addNode(e, NodeType.CHANCE);
        nodeA = net.addNode(a, NodeType.CHANCE);
        net.addLink(e, i, true);
        tuning = new TuningPotential(List.of(i, e));
        tuning.setComment("from the experts");
        nodeI.setPotential(tuning);
        net.getPNESupport().setWithUndo(true);
    }

    @Test void theLinkIsAddedAndTheRelationBecomesUniform() throws Exception {
        new AddLinkEdit(net, a, i, true).executeEdit();

        assertNotNull(net.getLink(nodeA, nodeI, true));
        var uniform = assertInstanceOf(UniformPotential.class, nodeI.getPotential());
        assertEquals(List.of(i, e, a), uniform.getVariables());
        assertEquals("from the experts", uniform.getComment());
    }

    @Test void undoingGivesBackTheTuningModelAndRemovesTheLink() throws Exception {
        new AddLinkEdit(net, a, i, true).executeEdit();
        net.getPNESupport().undo();

        assertNull(net.getLink(nodeA, nodeI, true));
        assertSame(tuning, nodeI.getPotential());
    }

    @Test void redoingAddsTheLinkAndTheUniformRelationAgain() throws Exception {
        new AddLinkEdit(net, a, i, true).executeEdit();
        net.getPNESupport().undo();
        net.getPNESupport().redo();

        assertNotNull(net.getLink(nodeA, nodeI, true));
        assertInstanceOf(UniformPotential.class, nodeI.getPotential());
    }

    @Test void aParentOfThreeStatesKeepsTheTuningModel() throws Exception {
        Variable f = new Variable("F", "down", "same", "up");
        net.addNode(f, NodeType.CHANCE);

        new AddLinkEdit(net, f, i, true).executeEdit();

        var model = assertInstanceOf(TuningPotential.class, nodeI.getPotential());
        assertEquals(List.of(i, e, f), model.getVariables());
    }
}

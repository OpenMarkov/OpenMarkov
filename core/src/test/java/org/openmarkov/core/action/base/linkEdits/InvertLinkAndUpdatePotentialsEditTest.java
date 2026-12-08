/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.action.base.linkEdits;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.model.graph.Link;
import org.openmarkov.core.model.network.LinkOperations;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.UniformPotential;
import org.openmarkov.core.model.network.potential.operation.DiscretePotentialOperations;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.model.network.type.DynamicBayesianNetwork;
import org.openmarkov.core.model.network.type.InfluenceDiagramType;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Regression tests for {@link InvertLinkAndUpdatePotentialsEdit}.
 *
 * <p>Issue #472: after do → undo → redo, the child node ended up with an empty
 * potential list because {@code redo()} mistakenly added {@code childNewPotential}
 * to {@code xNewPotentials} instead of {@code yNewPotentials}.
 *
 * <p>Second bug (shared-parents aliasing): when X and Y had shared parents (set B),
 * {@code doEdit()} aliased {@code newParents = parentParents} and then mutated it
 * before using it to compute the second set, so B-nodes were incorrectly placed in
 * {@code linksToUndo}. {@code undo()} then deleted those pre-existing links.
 *
 * @author Manuel Arias
 */
class InvertLinkAndUpdatePotentialsEditTest {

    // Net: X → Y
    // X: 2 states, Y: 2 states
    private ProbNet net;
    private Variable x, y;
    private Node nodeX, nodeY;

    @BeforeEach
    void setUp() {
        net = new ProbNet(BayesianNetworkType.getUniqueInstance());
        net.getPNESupport().setWithUndo(true);

        x = new Variable("X", new State[]{new State("x0"), new State("x1")});
        y = new Variable("Y", new State[]{new State("y0"), new State("y1")});

        nodeX = net.addNode(x, NodeType.CHANCE);
        nodeY = net.addNode(y, NodeType.CHANCE);
        net.addLink(nodeX, nodeY, true);

        // P(X): uniform
        TablePotential px = new TablePotential(List.of(x), PotentialRole.CONDITIONAL_PROBABILITY,
                new double[]{0.6, 0.4});
        nodeX.setPotentials(List.of(px));

        // P(Y | X): [y0|x0, y1|x0, y0|x1, y1|x1]
        TablePotential pyGivenX = new TablePotential(List.of(y, x), PotentialRole.CONDITIONAL_PROBABILITY,
                new double[]{0.9, 0.1, 0.3, 0.7});
        nodeY.setPotentials(List.of(pyGivenX));
    }

    @Test
    void afterDoEdit_bothNodesHaveOnePotential() throws DoEditException {
        InvertLinkAndUpdatePotentialsEdit edit =
                new InvertLinkAndUpdatePotentialsEdit(net, x, y);
        edit.getProbNet().getPNESupport().setWithUndo(true);
        edit.executeEdit();

        assertEquals(1, nodeX.getPotentials().size(), "X must have exactly one potential after inversion");
        assertEquals(1, nodeY.getPotentials().size(), "Y must have exactly one potential after inversion");
    }

    @Test
    void afterUndo_potentialsAreRestoredToOriginals() throws DoEditException {
        TablePotential origPx     = (TablePotential) nodeX.getPotentials().getFirst();
        TablePotential origPyGivenX = (TablePotential) nodeY.getPotentials().getFirst();

        InvertLinkAndUpdatePotentialsEdit edit =
                new InvertLinkAndUpdatePotentialsEdit(net, x, y);
        edit.getProbNet().getPNESupport().setWithUndo(true);
        edit.executeEdit();
        edit.getProbNet().getPNESupport().undo();

        assertSame(origPx,      nodeX.getPotentials().getFirst(), "X's potential must be the original after undo");
        assertSame(origPyGivenX, nodeY.getPotentials().getFirst(), "Y's potential must be the original after undo");
    }

    /**
     * Regression test for issue #472.
     * Before the fix, {@code redo()} added {@code childNewPotential} to
     * {@code xNewPotentials} instead of {@code yNewPotentials}, leaving Y with
     * an empty potential list after undo+redo.
     */
    @Test
    void afterUndoRedo_bothNodesHaveOnePotential() throws DoEditException {
        InvertLinkAndUpdatePotentialsEdit edit =
                new InvertLinkAndUpdatePotentialsEdit(net, x, y);
        edit.getProbNet().getPNESupport().setWithUndo(true);
        edit.executeEdit();
        edit.getProbNet().getPNESupport().undo();
        edit.getProbNet().getPNESupport().redo();

        assertEquals(1, nodeX.getPotentials().size(),
                "X must have exactly one potential after undo+redo");
        assertEquals(1, nodeY.getPotentials().size(),
                "Y must have exactly one potential after undo+redo (was 0 before fix)");
    }

    @Test
    void afterUndoRedo_parentPotentialIsRestoredOnParent() throws DoEditException {
        InvertLinkAndUpdatePotentialsEdit edit =
                new InvertLinkAndUpdatePotentialsEdit(net, x, y);
        edit.getProbNet().getPNESupport().setWithUndo(true);
        edit.executeEdit();
        TablePotential afterDo_X = (TablePotential) nodeX.getPotentials().getFirst();
        edit.getProbNet().getPNESupport().undo();
        edit.getProbNet().getPNESupport().redo();

        assertSame(afterDo_X, nodeX.getPotentials().getFirst(),
                "X's potential after redo must be the one computed by doEdit()");
    }

    @Test
    void afterUndoRedo_childPotentialIsRestoredOnChild() throws DoEditException {
        InvertLinkAndUpdatePotentialsEdit edit =
                new InvertLinkAndUpdatePotentialsEdit(net, x, y);
        edit.getProbNet().getPNESupport().setWithUndo(true);
        edit.executeEdit();
        TablePotential afterDo_Y = (TablePotential) nodeY.getPotentials().getFirst();
        edit.getProbNet().getPNESupport().undo();
        edit.getProbNet().getPNESupport().redo();

        assertSame(afterDo_Y, nodeY.getPotentials().getFirst(),
                "Y's potential after redo must be the one computed by doEdit()");
    }

    // ------------------------------------------------------------------
    // Shared-parents (B ≠ ∅) — regression for aliasing bug in doEdit()
    //
    // Net: A → X, A → Y, X → Y  (A is a shared parent of X and Y, set B = {A})
    // Inverting X → Y must not touch the pre-existing A→X and A→Y links.
    // Before the fix, A was incorrectly placed in linksToUndo, so undo()
    // deleted the A→X link that was there before the inversion.
    // ------------------------------------------------------------------

    @Test
    void withSharedParent_afterDoEdit_sharedParentLinkToXStillExists() throws DoEditException {
        // Net: A → X, A → Y, X → Y
        Variable a = new Variable("A", new State[]{new State("a0"), new State("a1")});
        Node nodeA = net.addNode(a, NodeType.CHANCE);
        net.addLink(nodeA, nodeX, true);
        net.addLink(nodeA, nodeY, true);

        // Assign minimal potentials
        nodeA.setPotentials(List.of(new TablePotential(List.of(a), PotentialRole.CONDITIONAL_PROBABILITY,
                new double[]{0.5, 0.5})));
        nodeX.setPotentials(List.of(new TablePotential(List.of(x, a), PotentialRole.CONDITIONAL_PROBABILITY,
                new double[]{0.8, 0.2, 0.4, 0.6})));
        nodeY.setPotentials(List.of(new TablePotential(List.of(y, x, a), PotentialRole.CONDITIONAL_PROBABILITY,
                new double[]{0.9, 0.1, 0.7, 0.3, 0.6, 0.4, 0.2, 0.8})));

        InvertLinkAndUpdatePotentialsEdit edit = new InvertLinkAndUpdatePotentialsEdit(net, x, y);
        edit.getProbNet().getPNESupport().setWithUndo(true);
        edit.executeEdit();

        assertTrue(nodeX.getParents().contains(nodeA),
                "A must still be a parent of X after inversion");
    }

    @Test
    void withSharedParent_afterUndo_sharedParentLinkToXRestored() throws DoEditException {
        // Net: A → X, A → Y, X → Y
        Variable a = new Variable("A", new State[]{new State("a0"), new State("a1")});
        Node nodeA = net.addNode(a, NodeType.CHANCE);
        net.addLink(nodeA, nodeX, true);
        net.addLink(nodeA, nodeY, true);

        nodeA.setPotentials(List.of(new TablePotential(List.of(a), PotentialRole.CONDITIONAL_PROBABILITY,
                new double[]{0.5, 0.5})));
        nodeX.setPotentials(List.of(new TablePotential(List.of(x, a), PotentialRole.CONDITIONAL_PROBABILITY,
                new double[]{0.8, 0.2, 0.4, 0.6})));
        nodeY.setPotentials(List.of(new TablePotential(List.of(y, x, a), PotentialRole.CONDITIONAL_PROBABILITY,
                new double[]{0.9, 0.1, 0.7, 0.3, 0.6, 0.4, 0.2, 0.8})));

        InvertLinkAndUpdatePotentialsEdit edit = new InvertLinkAndUpdatePotentialsEdit(net, x, y);
        edit.getProbNet().getPNESupport().setWithUndo(true);
        edit.executeEdit();
        edit.getProbNet().getPNESupport().undo();

        // Before the aliasing fix, undo() deleted the pre-existing A→X link
        assertTrue(nodeX.getParents().contains(nodeA),
                "A→X must still exist after undo (was deleted before the aliasing fix)");
        assertEquals(1, nodeX.getParents().size(),
                "X must have exactly one parent (A) after undo");
    }

    // ------------------------------------------------------------------
    // The network the edit leaves, and what undo and redo give back
    // (errors 605 to 609 of the pending list)
    // ------------------------------------------------------------------

    /** The links of the network, in the order the network gives them, as "from->to". */
    private static List<String> links(ProbNet network) {
        return network.getLinks().stream().map(link -> link.getFrom().getName() + "->" + link.getTo().getName()).toList();
    }

    /** Executes the edit, expecting it to be refused, and checks that the links and potentials did not change. */
    private static void refusedLeavingTheNetworkAsItWas(InvertLinkAndUpdatePotentialsEdit edit, Node... nodes) {
        ProbNet network = edit.getProbNet();
        List<String> linksBefore = links(network);
        List<List<Potential>> potentialsBefore = java.util.Arrays.stream(nodes).map(Node::getPotentials).toList();

        assertThrows(DoEditException.class, edit::executeEdit);

        assertEquals(linksBefore, links(network));
        assertEquals(potentialsBefore, java.util.Arrays.stream(nodes).map(Node::getPotentials).toList());
        assertFalse(network.getPNESupport().getCanUndo(), "a refused edit must not enter the history");
    }

    @Test
    void aLinkToAnEarlierTimeSliceIsRefused() {
        ProbNet dynamic = new ProbNet(DynamicBayesianNetwork.getUniqueInstance());
        dynamic.getPNESupport().setWithUndo(true);
        Variable x0 = new Variable("X", 2);
        x0.setTimeSlice(0);
        Variable y1 = new Variable("Y", 2);
        y1.setTimeSlice(1);
        Node nodeX0 = dynamic.addNode(x0, NodeType.CHANCE);
        Node nodeY1 = dynamic.addNode(y1, NodeType.CHANCE);
        dynamic.addLink(nodeX0, nodeY1, true);
        nodeX0.setPotential(new TablePotential(List.of(x0), PotentialRole.CONDITIONAL_PROBABILITY, new double[]{0.6, 0.4}));
        nodeY1.setPotential(new TablePotential(List.of(y1, x0), PotentialRole.CONDITIONAL_PROBABILITY,
                                               new double[]{0.9, 0.1, 0.3, 0.7}));

        InvertLinkAndUpdatePotentialsEdit edit = new InvertLinkAndUpdatePotentialsEdit(dynamic, x0, y1);

        assertThrows(org.openmarkov.core.exception.ConstraintViolatedException.class, edit::tryConstraintsWillBeMet);
        refusedLeavingTheNetworkAsItWas(edit, nodeX0, nodeY1);
    }

    /** D → C → Y and X → Y, with X always observed: inverting X → Y would give X the parent C, a child of D. */
    @Test
    void anAlwaysObservedVariableIsNotMadeADescendantOfADecision() {
        ProbNet diagram = new ProbNet(InfluenceDiagramType.getUniqueInstance());
        diagram.getPNESupport().setWithUndo(true);
        Variable d = new Variable("D", 2);
        Variable c = new Variable("C", 2);
        Node nodeD = diagram.addNode(d, NodeType.DECISION);
        Node nodeC = diagram.addNode(c, NodeType.CHANCE);
        Node observed = diagram.addNode(x, NodeType.CHANCE);
        Node child = diagram.addNode(y, NodeType.CHANCE);
        diagram.addLink(nodeD, nodeC, true);
        diagram.addLink(nodeC, child, true);
        diagram.addLink(observed, child, true);
        nodeD.setPotential(new UniformPotential(List.of(d), PotentialRole.POLICY));
        nodeC.setPotential(new TablePotential(List.of(c, d), PotentialRole.CONDITIONAL_PROBABILITY,
                                              new double[]{0.5, 0.5, 0.2, 0.8}));
        observed.setPotential(new TablePotential(List.of(x), PotentialRole.CONDITIONAL_PROBABILITY, new double[]{0.6, 0.4}));
        child.setPotential(new TablePotential(List.of(y, x, c), PotentialRole.CONDITIONAL_PROBABILITY,
                                              new double[]{0.9, 0.1, 0.3, 0.7, 0.5, 0.5, 0.4, 0.6}));
        observed.setAlwaysObserved(true);

        InvertLinkAndUpdatePotentialsEdit edit = new InvertLinkAndUpdatePotentialsEdit(diagram, x, y);

        assertThrows(org.openmarkov.core.exception.ConstraintViolatedException.class, edit::tryConstraintsWillBeMet);
        refusedLeavingTheNetworkAsItWas(edit, observed, child);
    }

    @Test
    void aPotentialThatCannotBeTurnedIntoATableLeavesTheNetworkAsItWas() {
        Variable numeric = new Variable("N", true, 0, 10, true, 0.1);
        Node nodeN = net.addNode(numeric, NodeType.CHANCE);
        net.addLink(nodeX, nodeN, true);
        nodeN.setPotential(new UniformPotential(List.of(numeric, x), PotentialRole.CONDITIONAL_PROBABILITY));

        refusedLeavingTheNetworkAsItWas(new InvertLinkAndUpdatePotentialsEdit(net, x, numeric), nodeX, nodeN, nodeY);
    }

    @Test
    void aLinkWithRestrictionsIsRefused() {
        LinkOperations.initializesRestrictionsPotential(net.getLink(nodeX, nodeY, true));

        refusedLeavingTheNetworkAsItWas(new InvertLinkAndUpdatePotentialsEdit(net, x, y), nodeX, nodeY);
        assertTrue(net.getLink(nodeX, nodeY, true).hasRestrictions());
    }

    @Test
    void aLinkWithRevealingStatesIsRefused() {
        net.getLink(nodeX, nodeY, true).addRevealingState(x.getStates()[0]);

        refusedLeavingTheNetworkAsItWas(new InvertLinkAndUpdatePotentialsEdit(net, x, y), nodeX, nodeY);
        assertEquals(List.of(x.getStates()[0]), net.getLink(nodeX, nodeY, true).getRevealingStates());
    }

    /** A → X, A → Y, B → Y, X → Y: the product of the potentials of X and Y is the same after the inversion. */
    @Test
    void theJointProbabilityOfTheTwoNodesDoesNotChange() throws Exception {
        Variable a = new Variable("A", 2);
        Variable b = new Variable("B", 3);
        Node nodeA = net.addNode(a, NodeType.CHANCE);
        Node nodeB = net.addNode(b, NodeType.CHANCE);
        net.addLink(nodeA, nodeX, true);
        net.addLink(nodeA, nodeY, true);
        net.addLink(nodeB, nodeY, true);
        nodeX.setPotential(new TablePotential(List.of(x, a), PotentialRole.CONDITIONAL_PROBABILITY,
                                              new double[]{0.8, 0.2, 0.4, 0.6}));
        nodeY.setPotential(new TablePotential(List.of(y, x, a, b), PotentialRole.CONDITIONAL_PROBABILITY,
                                              new double[]{0.9, 0.1, 0.7, 0.3, 0.6, 0.4, 0.2, 0.8, 0.5, 0.5, 0.35, 0.65,
                                                           0.15, 0.85, 0.45, 0.55, 0.25, 0.75, 0.05, 0.95, 0.55, 0.45,
                                                           0.3, 0.7}));
        List<Variable> order = List.of(x, y, a, b);
        TablePotential before = joint(order);

        new InvertLinkAndUpdatePotentialsEdit(net, x, y).executeEdit();

        assertArrayEquals(before.getValues(), joint(order).getValues(), 1e-12);
        assertEquals(List.of(nodeA, nodeB, nodeY), nodeX.getParents().stream().sorted(java.util.Comparator.comparing(Node::getName)).toList());
    }

    private TablePotential joint(List<Variable> order) throws Exception {
        return (TablePotential) DiscretePotentialOperations.multiply(
                List.of((TablePotential) nodeX.getPotentials().getFirst(), (TablePotential) nodeY.getPotentials().getFirst()))
                                                           .reorder(order);
    }

    /** X → Y and X → Z, so that the inverted link is not the last one of X. */
    private Node addZAsSecondChildOfX() {
        Variable z = new Variable("Z", 2);
        Node nodeZ = net.addNode(z, NodeType.CHANCE);
        net.addLink(nodeX, nodeZ, true);
        nodeZ.setPotential(new TablePotential(List.of(z, x), PotentialRole.CONDITIONAL_PROBABILITY,
                                              new double[]{0.5, 0.5, 0.1, 0.9}));
        return nodeZ;
    }

    @Test
    void undoAndRedoGiveBackTheLinksInTheirOrder() throws DoEditException {
        Node nodeZ = addZAsSecondChildOfX();
        List<String> linksBefore = links(net);
        List<Node> childrenOfXBefore = nodeX.getChildren();

        InvertLinkAndUpdatePotentialsEdit edit = new InvertLinkAndUpdatePotentialsEdit(net, x, y);
        edit.getProbNet().getPNESupport().setWithUndo(true);
        edit.executeEdit();
        List<String> linksAfter = links(net);
        net.getPNESupport().undo();

        assertEquals(linksBefore, links(net));
        assertEquals(childrenOfXBefore, nodeX.getChildren());
        assertEquals(List.of(nodeX), nodeZ.getParents());

        net.getPNESupport().redo();

        assertEquals(linksAfter, links(net));
    }

    /**
     * Removing a link of X and undoing that removal puts back another link object; undoing the inversion afterwards
     * must still leave every link known to both of its nodes.
     */
    @Test
    void undoAfterAnotherEditOnTheSameNodesKeepsEveryLinkInBothOfItsNodes() throws DoEditException {
        Node nodeZ = addZAsSecondChildOfX();
        List<String> linksBefore = links(net);

        new InvertLinkAndUpdatePotentialsEdit(net, x, y).executeEdit();
        new RemoveLinkEdit(net, x, nodeZ.getVariable(), true).executeEdit();
        net.getPNESupport().undo();
        net.getPNESupport().undo();

        assertEquals(linksBefore, links(net));
        for (Link<Node> link : net.getLinks()) {
            assertTrue(link.getFrom().getChildren().contains(link.getTo()), link + " is not among the children");
            assertTrue(link.getTo().getParents().contains(link.getFrom()), link + " is not among the parents");
            assertTrue(net.getLinks(link.getFrom()).contains(link), link + " is not among the links of its origin");
            assertTrue(net.getLinks(link.getTo()).contains(link), link + " is not among the links of its destination");
        }
    }
}

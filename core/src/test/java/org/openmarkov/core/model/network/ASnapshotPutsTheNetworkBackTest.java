/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.model.network;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.inference.InferenceOptions;
import org.openmarkov.core.model.graph.Link;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A snapshot of the network A → B → C, A → C puts it back with the same objects in the same order, what was
 * inside its relations included, and the difference between two snapshots undoes and redoes what happened
 * between them.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class ASnapshotPutsTheNetworkBackTest {

    private ProbNet network;
    private Node a;
    private Node b;
    private Node c;

    @BeforeEach void setUp() {
        network = new ProbNet(BayesianNetworkType.getUniqueInstance());
        a = network.addNode(new Variable("A", "a0", "a1"), NodeType.CHANCE);
        b = network.addNode(new Variable("B", "b0", "b1"), NodeType.CHANCE);
        c = network.addNode(new Variable("C", "c0", "c1"), NodeType.CHANCE);
        network.addLink(a, b, true);
        network.addLink(b, c, true);
        network.addLink(a, c, true);
    }

    private static <T> void assertSameObjects(List<T> expected, List<T> actual) {
        assertEquals(expected.size(), actual.size());
        for (int i = 0; i < expected.size(); i++) {
            assertSame(expected.get(i), actual.get(i), "element " + i);
        }
    }

    @Test void aRemovedNodeComesBackWithItsLinksInTheSamePlaces() {
        List<Node> nodes = new ArrayList<>(network.getNodes());
        List<Link<Node>> links = new ArrayList<>(network.getLinks());
        List<Node> parentsOfC = new ArrayList<>(network.getParents(c));
        List<Node> childrenOfA = new ArrayList<>(network.getChildren(a));
        NetworkSnapshot snapshot = NetworkSnapshot.of(network);

        network.removeNode(b);
        snapshot.restore();

        assertSameObjects(nodes, network.getNodes());
        assertSameObjects(links, network.getLinks());
        assertSameObjects(parentsOfC, network.getParents(c));
        assertSameObjects(childrenOfA, network.getChildren(a));
        assertSame(b, network.getNode("B"));
    }

    @Test void aRenamedStateAndAMovedNodeComeBack() {
        NetworkSnapshot snapshot = NetworkSnapshot.of(network);

        b.getVariable().getStates()[0].setName("renamed");
        b.setCoordinateX(321);
        b.setComment("a comment");
        snapshot.restore();

        assertEquals("b0", b.getVariable().getStates()[0].getName());
        assertEquals(100, b.getCoordinateX());
        assertEquals("", b.getComment());
    }

    @Test void theDifferenceBetweenTwoSnapshotsUndoesAndRedoes() {
        NetworkSnapshot before = NetworkSnapshot.of(network);
        b.setComment("a comment");
        network.removeLink(a, c, true);
        NetworkSnapshot.Change change = before.takeAgain().changeSince(before);

        change.undo();
        assertEquals("", b.getComment());
        assertSameObjects(List.of(b, a), network.getParents(c));

        change.redo();
        assertEquals("a comment", b.getComment());
        assertSameObjects(List.of(b), network.getParents(c));

        change.undo();
        assertEquals("", b.getComment());
        assertSameObjects(List.of(b, a), network.getParents(c));
    }

    @Test void twoChangesInARowJoinIntoOne() {
        NetworkSnapshot first = NetworkSnapshot.of(network);
        b.setComment("a comment");
        NetworkSnapshot second = first.takeAgain();
        b.setComment("another comment");
        network.removeNode(c);
        NetworkSnapshot third = second.takeAgain();
        NetworkSnapshot.Change both = second.changeSince(first).then(third.changeSince(second));

        both.undo();
        assertEquals("", b.getComment());
        assertSameObjects(List.of(a, b, c), network.getNodes());

        both.redo();
        assertEquals("another comment", b.getComment());
        assertSameObjects(List.of(a, b), network.getNodes());
    }

    @Test void whatHasNotChangedIsSharedBetweenSnapshots() {
        NetworkSnapshot before = NetworkSnapshot.of(network);
        NetworkSnapshot same = before.takeAgain();
        assertTrue(same.changeSince(before).isEmpty());
        assertEquals(before.numberOfRecords(), same.recordsSharedWith(before));

        b.setComment("a comment");
        NetworkSnapshot after = before.takeAgain();
        assertFalse(after.changeSince(before).isEmpty());
        assertEquals(before.numberOfRecords() - 1, after.recordsSharedWith(before));
    }

    @Test void aNumberWrittenInsideATableComesBackOnTheSameTable() {
        TablePotential table = new TablePotential(List.of(b.getVariable(), a.getVariable()),
                PotentialRole.CONDITIONAL_PROBABILITY, new double[] { 0.2, 0.8, 0.6, 0.4 });
        b.setPotential(table);
        NetworkSnapshot before = NetworkSnapshot.of(network);

        table.getValues()[0] = 0.3;
        table.getValues()[1] = 0.7;
        NetworkSnapshot after = before.takeAgain();
        assertEquals(before.numberOfRecords() - 1, after.recordsSharedWith(before));

        NetworkSnapshot.Change change = after.changeSince(before);
        change.undo();
        assertSame(table, b.getPotential());
        assertArrayEquals(new double[] { 0.2, 0.8, 0.6, 0.4 }, table.getValues());

        change.redo();
        assertArrayEquals(new double[] { 0.3, 0.7, 0.6, 0.4 }, table.getValues());
    }

    @Test void aSnapshotOfACopyLeavesTheOriginalNetworkAlone() {
        network.setInferenceOptions(new InferenceOptions(network, null));
        ProbNet copy = network.copy();
        NetworkSnapshot snapshotOfTheCopy = NetworkSnapshot.of(copy);

        b.setComment("changed in the original");
        snapshotOfTheCopy.restore();

        assertEquals("changed in the original", b.getComment());
    }
}

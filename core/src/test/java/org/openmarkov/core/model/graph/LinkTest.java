/*
 * Copyright (c) CISIAD, UNED, Spain,  2018. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.graph;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.openmarkov.core.model.network.LinkOperations;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@TestInstance(TestInstance.Lifecycle.PER_METHOD)
public class LinkTest {
    private State[] stateA, stateB;
    private Variable varA, varB;
    private Node nodeA, nodeB;
    private Link<Node> link;
    
    @BeforeEach public void setUp() {
        stateA = new State[]{new State("A1"), new State("A2"), new State("A3")};
        stateB = new State[]{new State("B1"), new State("B2")};
        varA = new Variable("A", stateA);
        varB = new Variable("B", stateB);
        ProbNet net = new ProbNet();
        nodeA = net.addNode(varA, NodeType.CHANCE);
        nodeB = net.addNode(varB, NodeType.CHANCE);
        link = new Link<>(nodeA, nodeB, true);
        LinkOperations.initializesRestrictionsPotential(link);
    }
    
    @Test public void testRestrictionsPotential() {
        Assertions.assertTrue(link.hasRestrictions());
        Assertions.assertFalse(link.hasTotalRestriction());
        
        for (int i = 0; i < stateA.length; i++) {
            for (int j = 0; j < stateB.length; j++) {
                Assertions.assertEquals(1, link.areCompatible(stateA[i], stateB[j]));
            }
        }
        
        LinkOperations.setCompatibilityValue(link, stateA[0], stateB[0], 0);
        Assertions.assertEquals(0, link.areCompatible(stateA[0], stateB[0]));
        Assertions.assertFalse(link.hasTotalRestriction());
        LinkOperations.setCompatibilityValue(link, stateA[0], stateB[0], 1);
        Assertions.assertEquals(1, link.areCompatible(stateA[0], stateB[1]));
        LinkOperations.setCompatibilityValue(link, stateA[0], stateB[0], 0);
        LinkOperations.setCompatibilityValue(link, stateA[0], stateB[1], 0);
        Assertions.assertTrue(link.hasTotalRestriction());
        
        Set<State> statesRestrictTotally = link.getStatesRestrictTotally();
        Set<State> expectedStates = new HashSet<>();
        expectedStates.add(stateA[0]);
        Assertions.assertEquals(statesRestrictTotally, expectedStates);
        LinkOperations.setCompatibilityValue(link, stateA[2], stateB[0], 0);
        statesRestrictTotally = link.getStatesRestrictTotally();
        Assertions.assertEquals(statesRestrictTotally, expectedStates);
        LinkOperations.setCompatibilityValue(link, stateA[1], stateB[0], 0);
        statesRestrictTotally = link.getStatesRestrictTotally();
        Assertions.assertEquals(statesRestrictTotally, expectedStates);
        LinkOperations.setCompatibilityValue(link, stateA[2], stateB[1], 0);
        statesRestrictTotally = link.getStatesRestrictTotally();
        expectedStates.add(stateA[2]);
        Assertions.assertEquals(statesRestrictTotally, expectedStates);
        
    }
    
    @Test public void aLinkBetweenEndsThatAreNotNodesWorksJustTheSame() {
        // P10: the operations that read the variable of a node live in LinkOperations, so nothing
        // left in Link casts its ends to Node. A link between plain strings is fully usable.
        Link<String> stringLink = new Link<>("A", "B", true);

        Assertions.assertEquals("A", stringLink.getFrom());
        Assertions.assertFalse(stringLink.hasRestrictions());
        Assertions.assertFalse(stringLink.hasTotalRestriction());
        Assertions.assertTrue(stringLink.getStatesRestrictTotally().isEmpty());
        Assertions.assertDoesNotThrow(stringLink::tryResetRestrictionsPotential);
        Assertions.assertEquals("A → B", stringLink.toString());
    }

    @Test public void containsRecognisesAnEndByEqualityNotByIdentity() {
        // A node equal to one of the ends must be recognised, as everywhere else in Graph: comparing
        // by identity made getLink(node1, node2, false) miss undirected links.
        Link<String> stringLink = new Link<>(copyOf("A"), copyOf("B"), false);

        Assertions.assertTrue(stringLink.contains(copyOf("A")));
        Assertions.assertTrue(stringLink.contains(copyOf("B")));
        Assertions.assertFalse(stringLink.contains(copyOf("C")));
    }

    /** A string equal to {@code text} but held in a different object. */
    private static String copyOf(String text) {
        return new StringBuilder(text).toString();
    }

    @Test public void aCompatibilityValueThatIsNotExactlyOneStillMeansCompatible() {
        // S7: restrictions can also be read from a file, so a value must not be compared with == 1.
        Arrays.fill(link.getRestrictionsPotential().getValues(), 1 - 1e-12);

        Assertions.assertEquals(1, link.areCompatible(stateA[0], stateB[0]));
        Assertions.assertFalse(link.hasTotalRestriction());
        Assertions.assertTrue(link.getStatesRestrictTotally().isEmpty());
    }

    @Test public void setRevealingStatesStoresADefensiveCopy() {
        // S4: mutating the caller's list after setting it must not leak into the link.
        List<State> states = new ArrayList<>();
        states.add(stateA[0]);
        link.setRevealingStates(states);
        states.add(stateA[1]); // mutate the caller's list afterwards
        Assertions.assertEquals(1, link.getRevealingStates().size());
    }

    @Test public void tryResetRestrictionsPotentialIsANoOpWhenThereIsNoRestriction() {
        // B4: a link with no restriction potential (the default) must not throw.
        Link<Node> linkWithoutRestrictions = new Link<>(nodeA, nodeB, true);
        Assertions.assertDoesNotThrow(linkWithoutRestrictions::tryResetRestrictionsPotential);
    }

    @Test public void testRevelationArc() {
        Assertions.assertFalse(LinkOperations.hasRevealingConditions(link));
        link.addRevealingState(stateA[0]);
        Assertions.assertEquals(1, link.getRevealingStates().size());
        Assertions.assertTrue(link.getRevealingStates().contains(stateA[0]));
        link.removeRevealingState(stateA[0]);
        Assertions.assertFalse(link.getRevealingStates().contains(stateA[0]));
        Assertions.assertEquals(0, link.getRevealingIntervals().size());
    }
    
}

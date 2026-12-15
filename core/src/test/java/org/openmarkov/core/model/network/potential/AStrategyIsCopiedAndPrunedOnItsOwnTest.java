/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.model.network.potential;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.type.InfluenceDiagramType;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * The strategy «OD = yes, then D = treat, then X: a → D = treat, b → D = wait», which a decision analysis network
 * gives with its order decision OD, is copied onto the variables of another network, and pruning OD leaves the rest.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
public class AStrategyIsCopiedAndPrunedOnItsOwnTest {

    private ProbNet net;
    private Variable od, d, x;
    private StrategyTree strategy;
    private StrategyTree afterOd;

    @BeforeEach void setUp() {
        net = new ProbNet(InfluenceDiagramType.getUniqueInstance());
        od = new Variable("OD", "yes", "no");
        d = new Variable("D", "treat", "wait");
        x = new Variable("X", "a", "b");
        net.addNode(od, NodeType.DECISION);
        net.addNode(d, NodeType.DECISION);
        net.addNode(x, NodeType.CHANCE);
        StrategyTree treat = new StrategyTree(d, d.getStates()[0]);
        StrategyTree wait = new StrategyTree(d, d.getStates()[1]);
        StrategyTree overX = new StrategyTree(x, List.of(x.getStates()), List.of(treat, wait));
        afterOd = new StrategyTree(d, List.of(d.getStates()[0]), overX);
        strategy = new StrategyTree(od, List.of(od.getStates()[0]), afterOd);
    }

    @Test void aDeepCopyIsOverTheVariablesOfTheOtherNetwork() {
        ProbNet other = net.deepCopy();

        StrategyTree copy = strategy.deepCopy(other);

        StrategyTree copiedOverX = copy.getBranches().getFirst().getNext().getBranches().getFirst().getNext();
        assertAll(() -> assertNotSame(od, other.getVariable("OD")),
                  () -> assertEquals(strategy.toString(), copy.toString()),
                  () -> assertSame(other.getVariable("OD"), copy.getRootVariable()),
                  () -> assertSame(other.getVariable("X"), copiedOverX.getRootVariable()),
                  () -> assertSame(other.getVariable("X").getStates()[1],
                                   copiedOverX.getBranches().get(1).getStates().getFirst()));
    }

    @Test void pruningTheOrderDecisionLeavesWhatFollowsIt() {
        strategy.pruneAndGraftNode("OD");

        assertAll(() -> assertSame(d, strategy.getRootVariable()),
                  () -> assertEquals(afterOd.toString(), strategy.toString()));
    }
}

/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.util;

import org.junit.jupiter.api.Test;
import org.openmarkov.core.model.decisiontree.DecisionTreeBranch;
import org.openmarkov.core.model.decisiontree.DecisionTreeNode;
import org.openmarkov.core.model.decisiontree.ProbAndUtilityAndStrategy;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In the Graphviz drawing of a decision tree, a node whose scenario cannot happen says so instead of its utility, and
 * each branch is a link that Graphviz reads.
 *
 * @author Manuel Arias
 */
class TreeNodeToDotTest {

    @Test
    void aScenarioThatCannotHappenSaysSoInsteadOfItsUtility() {
        assertEquals(" impossible scenario", new TreeNodeToDot().formatUtility(node(0.0)));
    }

    @Test
    void eachBranchIsALinkOfGraphviz() {
        Variable therapy = new Variable("Therapy", "no", "yes");
        DecisionTreeNode root = new DecisionTreeNode(new Node(null, therapy, NodeType.DECISION));
        for (State state : therapy.getStates()) {
            DecisionTreeBranch branch = new DecisionTreeBranch(state);
            branch.setChild(new DecisionTreeNode(new Node(null, new Variable("U"), NodeType.UTILITY)));
            root.addChild(branch);
        }

        List<String> links = new TreeNodeToDot().graphOf(root).lines().map(String::strip)
                                                .filter(line -> line.contains("label") && !line.contains("shape")).toList();

        assertEquals(List.of("0 -> 1 [label=<<b>no</b>>];", "0 -> 2 [label=<<b>yes</b>>];"), links);
    }

    @Test
    void theBranchesOfADecisionWithAnImposedPolicyShowTheirProbability() {
        Variable therapy = new Variable("Therapy", "no", "yes");
        Node imposed = new Node(null, therapy, NodeType.DECISION);
        imposed.addPotential(new TablePotential(List.of(therapy), PotentialRole.POLICY, new double[]{ 0, 1 }));
        DecisionTreeNode root = new DecisionTreeNode(imposed);
        DecisionTreeBranch branch = new DecisionTreeBranch(therapy.getStates()[1]);
        branch.setBranchProbability(1);
        branch.setChild(new DecisionTreeNode(new Node(null, new Variable("U"), NodeType.UTILITY)));
        root.addChild(branch);

        String graph = new TreeNodeToDot().graphOf(root);

        assertTrue(graph.contains("0 -> 1 [label=<<b>yes</b><br/>P=1>];"), graph);
    }

    @Test
    void theNamesAreWrittenAsTextInsideTheLabels() {
        Variable result = new Variable("R & D", "<5", ">=5");
        DecisionTreeNode root = new DecisionTreeNode(new Node(null, result, NodeType.DECISION));
        DecisionTreeBranch branch = new DecisionTreeBranch(result.getStates()[0]);
        branch.setChild(new DecisionTreeNode(new Node(null, new Variable("U"), NodeType.UTILITY)));
        root.addChild(branch);

        String graph = new TreeNodeToDot().graphOf(root);

        assertTrue(graph.contains("<b>R &amp; D</b>"), graph);
        assertTrue(graph.contains("0 -> 1 [label=<<b>&lt;5</b>>];"), graph);
    }

    private static DecisionTreeNode node(double probability) {
        DecisionTreeNode node = new DecisionTreeNode(new Node(null, new Variable("Therapy"), NodeType.DECISION));
        node.setEvaluation(new ProbAndUtilityAndStrategy(probability, 9.72));
        return node;
    }
}

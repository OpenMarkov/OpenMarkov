/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.inference.algorithm;

import org.openmarkov.core.model.decisiontree.EvaluationType;
import org.openmarkov.core.model.decisiontree.ProbAndUtilityAndStrategy;
import org.openmarkov.core.model.network.Criterion;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.LinkOperations;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.ExactDistrPotential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.type.DecisionAnalysisNetworkType;
import org.openmarkov.core.model.network.type.NetworkType;
import org.openmarkov.inference.algorithm.decompositionIntoSymmetricDANs.evaluation.DANDecompositionIntoSymmetricDANsEvaluation;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * A network that a test builds by hand, and the check of what it is worth.
 *
 * @author Manuel Arias
 */
abstract class HandMadeNetwork {

    static final double DELTA = 1e-9;
    static final int[] DEPTHS = { 0, 1, 5 };

    final ProbNet net;

    /** A decision analysis network. */
    HandMadeNetwork() {
        this(DecisionAnalysisNetworkType.getUniqueInstance());
    }

    HandMadeNetwork(NetworkType type) {
        net = new ProbNet(type);
    }

    void forbid(Variable parent, int parentState, Variable child, int childState) {
        LinkOperations.setCompatibilityValue(net.getLink(net.getNode(parent), net.getNode(child), true),
                                             parent.getStates()[parentState], child.getStates()[childState], 0);
    }

    /** Declares the states of the parent, given by their positions, in which it reveals the child. */
    void reveal(Variable parent, Variable child, int... states) {
        net.getLink(net.getNode(parent), net.getNode(child), true).setRevealingStates(
                Arrays.stream(states).mapToObj(state -> parent.getStates()[state]).toList());
    }

    /** Checks the optimal strategy and the tree of each depth. */
    void assertUtility(double expected) throws Exception {
        assertEquals(expected, new DANDecompositionIntoSymmetricDANsEvaluation(net).getUtility().getValues()[0], DELTA);
        for (int depth : DEPTHS) {
            assertEquals(expected, ((ProbAndUtilityAndStrategy) new DecisionTreeExpansion(EvaluationType.UNICRITERION)
                    .expandTree(net, new EvidenceCase(), depth).getEvaluation()).getUtility(), DELTA, "depth " + depth);
        }
    }

    void addObserved(Variable variable, List<Variable> parents, double... probabilities) {
        addChance(variable, parents, probabilities);
        net.getNode(variable).setAlwaysObserved(true);
    }

    void addChance(Variable variable, List<Variable> parents, double... probabilities) {
        net.addNode(variable, NodeType.CHANCE);
        net.getNode(variable).setPotential(new TablePotential(family(variable, parents),
                                                              PotentialRole.CONDITIONAL_PROBABILITY, probabilities));
    }

    void addUtility(String name, Criterion criterion, List<Variable> parents, double... values) {
        Variable utility = new Variable(name);
        utility.setDecisionCriterion(criterion);
        net.addNode(utility, NodeType.UTILITY);
        net.getNode(utility).setPotential(new ExactDistrPotential(family(utility, parents), PotentialRole.UNSPECIFIED,
                                                                  values));
    }

    /** Draws the links of the parents and returns the child followed by them. */
    List<Variable> family(Variable child, List<Variable> parents) {
        parents.forEach(parent -> net.addLink(parent, child, true));
        List<Variable> variables = new ArrayList<>(List.of(child));
        variables.addAll(parents);
        return variables;
    }
}

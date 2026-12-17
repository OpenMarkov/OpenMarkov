/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.learning.algorithm.em;

import org.junit.jupiter.api.Test;
import org.openmarkov.core.model.database.CaseDatabase;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.canonical.ICIPotential;
import org.openmarkov.core.model.network.potential.canonical.MaxPotential;
import org.openmarkov.learning.core.LearningManager;
import org.openmarkov.learning.core.util.ModelNetUse;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

/**
 * Learning with EM as the learning window does, through {@link LearningManager} and starting from a model network.
 *
 * @author Manuel Arias
 */
class EMLearnsFromAModelNetworkTest {

    private static final ModelNetUse START_FROM_IT = new ModelNetUse(true, true, true, false, false, false);

    private static ProbNet learn(CaseDatabase database, ProbNet model, double alpha) throws Exception {
        LearningManager manager = new LearningManager(database, EMAlgorithm.class, model, START_FROM_IT);
        manager.init(new EMAlgorithm(manager.getLearnedNet(), database, alpha));
        manager.learn();
        return manager.getLearnedNet();
    }

    private static void addNode(ProbNet probNet, Variable variable, List<Variable> parents, double... values) {
        probNet.addNode(variable, NodeType.CHANCE);
        parents.forEach(parent -> probNet.addLink(parent, variable, true));
        List<Variable> variables = new ArrayList<>(List.of(variable));
        variables.addAll(parents);
        probNet.getNode(variable).setPotential(
                new TablePotential(variables, PotentialRole.CONDITIONAL_PROBABILITY, values));
    }

    private static double[] table(ProbNet probNet, String variable) {
        return ((TablePotential) probNet.getNode(variable).getPotential()).getValues();
    }

    @Test void theModelNetworkKeepsItsTables() throws Exception {
        ProbNet model = new ProbNet();
        Variable a = new Variable("A", "no", "yes");
        addNode(model, a, List.of(), 0.5, 0.5);
        Variable b = new Variable("B", "no", "yes");
        addNode(model, b, List.of(a), 0.9, 0.1, 0.2, 0.8);
        CaseDatabase database = new CaseDatabase(
                List.of(new Variable("A", "no", "yes"), new Variable("B", "no", "yes")),
                new int[][] {{0, 0}, {0, 0}, {0, 1}, {1, 1}});

        ProbNet learned = learn(database, model, 0);

        assertArrayEquals(new double[] {0.75, 0.25}, table(learned, "A"), 1e-9);
        assertArrayEquals(new double[] {2.0 / 3, 1.0 / 3, 0, 1}, table(learned, "B"), 1e-9);
        assertArrayEquals(new double[] {0.5, 0.5}, table(model, "A"));
        assertArrayEquals(new double[] {0.9, 0.1, 0.2, 0.8}, table(model, "B"));
    }

    @Test void theModelNetworkKeepsTheParametersOfItsCanonicalModels() throws Exception {
        ProbNet model = new ProbNet();
        Variable a = new Variable("A", "no", "yes");
        addNode(model, a, List.of(), 0.5, 0.5);
        Variable y = new Variable("Y", "no", "yes");
        model.addNode(y, NodeType.CHANCE);
        model.addLink(a, y, true);
        MaxPotential max = new MaxPotential(List.of(y, a));
        max.setNoisyParameters(a, new double[] {1, 0, 0.5, 0.5});
        max.setLeakyParameters(new double[] {0.9, 0.1});
        model.getNode(y).setPotential(max);
        CaseDatabase database = new CaseDatabase(
                List.of(new Variable("A", "no", "yes"), new Variable("Y", "no", "yes")),
                new int[][] {{0, 0}, {0, 0}, {1, 0}, {1, 1}, {1, 1}, {1, 1}});

        learn(database, model, 0);

        assertArrayEquals(new double[] {1, 0, 0.5, 0.5},
                ((ICIPotential) model.getNode(y).getPotential()).getNoisyParameters(a));
    }

    /** The probability of A is its frequency among the cases where it is observed, whatever the order of its states. */
    @Test void aMissingValueIsNotCountedAsAState() throws Exception {
        ProbNet model = new ProbNet();
        addNode(model, new Variable("A", "yes", "no"), List.of(), 0.5, 0.5);
        CaseDatabase database = new CaseDatabase(List.of(new Variable("A", "?", "no", "yes")),
                new int[][] {{0}, {0}, {0}, {1}, {2}, {2}, {2}});

        ProbNet learned = learn(database, model, 0);

        assertArrayEquals(new double[] {0.75, 0.25}, table(learned, "A"), 1e-3);
    }
}

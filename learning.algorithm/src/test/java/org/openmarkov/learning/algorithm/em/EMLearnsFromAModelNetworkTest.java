/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.learning.algorithm.em;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openmarkov.core.model.database.CaseDatabase;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.modelUncertainty.BetaFunction;
import org.openmarkov.core.model.network.modelUncertainty.ComplementFunction;
import org.openmarkov.core.model.network.modelUncertainty.UncertainValue;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.UncertainTablePotential;
import org.openmarkov.core.model.network.potential.UniformPotential;
import org.openmarkov.core.model.network.potential.canonical.ICIPotential;
import org.openmarkov.core.model.network.potential.canonical.MaxPotential;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDBranch;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDPotential;
import org.openmarkov.learning.core.LearningManager;
import org.openmarkov.learning.core.util.ModelNetUse;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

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

    /** The cases are in the exact proportions of a noisy OR with leak 0.2 and links 0.5 (A) and 0.75 (B). */
    @ParameterizedTest @ValueSource(doubles = {0.5, 0.05})
    void theLeakOfACanonicalModelIsLearned(double initialLeak) throws Exception {
        ProbNet model = new ProbNet();
        Variable a = new Variable("A", "no", "yes");
        Variable b = new Variable("B", "no", "yes");
        Variable y = new Variable("Y", "no", "yes");
        addNode(model, a, List.of(), 0.5, 0.5);
        addNode(model, b, List.of(), 0.5, 0.5);
        model.addNode(y, NodeType.CHANCE);
        model.addLink(a, y, true);
        model.addLink(b, y, true);
        MaxPotential max = new MaxPotential(List.of(y, a, b));
        max.setNoisyParameters(a, new double[] {1, 0, 0.4, 0.6});
        max.setNoisyParameters(b, new double[] {1, 0, 0.4, 0.6});
        max.setLeakyParameters(new double[] {1 - initialLeak, initialLeak});
        model.getNode(y).setPotential(max);
        int[] casesWithoutYOfEachTen = {8, 4, 2, 1};
        int[][] cases = new int[40][];
        for (int i = 0; i < cases.length; i++) {
            int parents = i / 10;
            cases[i] = new int[] {parents & 1, parents >> 1, i % 10 < casesWithoutYOfEachTen[parents] ? 0 : 1};
        }

        ProbNet learned = learn(new CaseDatabase(List.of(new Variable("A", "no", "yes"),
                new Variable("B", "no", "yes"), new Variable("Y", "no", "yes")), cases), model, 0);

        ICIPotential potential = (ICIPotential) learned.getNode("Y").getPotential();
        assertArrayEquals(new double[] {0.8, 0.2}, potential.getLeakyParameters(), 0.005);
        assertArrayEquals(new double[] {1, 0, 0.5, 0.5},
                potential.getNoisyParameters(learned.getVariable("A")), 0.005);
        assertArrayEquals(new double[] {1, 0, 0.25, 0.75},
                potential.getNoisyParameters(learned.getVariable("B")), 0.005);
        assertArrayEquals(new double[] {1 - initialLeak, initialLeak}, max.getLeakyParameters());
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

    /**
     * The expected log-likelihood goes down at the second iteration from these tables, but EM goes on until it finds
     * that H, which is not in the database, makes each symptom either frequent or rare.
     */
    @Test void itGoesOnUntilTheHiddenVariableExplainsTheData() throws Exception {
        ProbNet model = new ProbNet();
        Variable h = new Variable("H", "h0", "h1");
        addNode(model, h, List.of(), 0.6, 0.4);
        List<Variable> symptoms = new ArrayList<>();
        double[][] start = {{0.3, 0.7, 0.2, 0.8}, {0.3, 0.7, 0.1, 0.9}, {0.3, 0.7, 0.7, 0.3}};
        for (int i = 0; i < start.length; i++) {
            addNode(model, new Variable("X" + i, "absent", "present"), List.of(h), start[i]);
            symptoms.add(new Variable("X" + i, "absent", "present"));
        }

        ProbNet learned = learn(new CaseDatabase(symptoms, casesOfTwoGroups()), model, 0);

        for (int i = 0; i < start.length; i++) {
            double[] values = table(learned, "X" + i);
            assertEquals(0.1, Math.min(values[1], values[3]), 0.01);
            assertEquals(0.9, Math.max(values[1], values[3]), 0.01);
        }
    }

    /** A network just drawn: H is not in the database and every relation is uniform. */
    private static ProbNet modelWithUniformRelations(int numSymptoms) {
        ProbNet model = new ProbNet();
        Variable h = new Variable("H", "h0", "h1");
        model.addNode(h, NodeType.CHANCE).setPotential(
                new UniformPotential(List.of(h), PotentialRole.CONDITIONAL_PROBABILITY));
        for (int i = 0; i < numSymptoms; i++) {
            Variable x = new Variable("X" + i, "absent", "present");
            model.addNode(x, NodeType.CHANCE);
            model.addLink(h, x, true);
            model.getNode(x).setPotential(
                    new UniformPotential(List.of(x, h), PotentialRole.CONDITIONAL_PROBABILITY));
        }
        return model;
    }

    @Test void aHiddenVariableIsLearnedFromUniformRelations() throws Exception {
        List<Variable> symptoms = List.of(new Variable("X0", "absent", "present"),
                new Variable("X1", "absent", "present"), new Variable("X2", "absent", "present"));
        CaseDatabase database = new CaseDatabase(symptoms, casesOfTwoGroups());

        ProbNet learned = learn(database, modelWithUniformRelations(3), 0);
        ProbNet learnedAgain = learn(database, modelWithUniformRelations(3), 0);

        for (int i = 0; i < 3; i++) {
            double[] values = table(learned, "X" + i);
            assertEquals(0.1, Math.min(values[1], values[3]), 0.01);
            assertEquals(0.9, Math.max(values[1], values[3]), 0.01);
            assertArrayEquals(values, table(learnedAgain, "X" + i), 1e-12);
        }
    }

    /** After drawing a link from H to a node that already has a table, its numbers are the same for each state of H. */
    @Test void aHiddenVariableAddedToANetworkWithTablesIsLearned() throws Exception {
        ProbNet model = new ProbNet();
        Variable h = new Variable("H", "h0", "h1");
        addNode(model, h, List.of(), 0.5, 0.5);
        List<Variable> symptoms = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            addNode(model, new Variable("X" + i, "absent", "present"), List.of(h), 0.58, 0.42, 0.58, 0.42);
            symptoms.add(new Variable("X" + i, "absent", "present"));
        }

        ProbNet learned = learn(new CaseDatabase(symptoms, casesOfTwoGroups()), model, 0);

        for (int i = 0; i < 3; i++) {
            double[] values = table(learned, "X" + i);
            assertEquals(0.1, Math.min(values[1], values[3]), 0.01);
            assertEquals(0.9, Math.max(values[1], values[3]), 0.01);
        }
    }

    /** One table is enough to tell the states of H apart: h1 is the group in which X2 is present. */
    @Test void theMeaningThatTheUserGivesToTheStatesOfAHiddenVariableIsKept() throws Exception {
        for (boolean presentWithH1 : new boolean[] {true, false}) {
            ProbNet model = modelWithUniformRelations(3);
            double[] x2 = presentWithH1 ? new double[] {0.6, 0.4, 0.4, 0.6} : new double[] {0.4, 0.6, 0.6, 0.4};
            model.getNode("X2").setPotential(new TablePotential(
                    List.of(model.getVariable("X2"), model.getVariable("H")), PotentialRole.CONDITIONAL_PROBABILITY, x2));
            List<Variable> symptoms = List.of(new Variable("X0", "absent", "present"),
                    new Variable("X1", "absent", "present"), new Variable("X2", "absent", "present"));

            ProbNet learned = learn(new CaseDatabase(symptoms, casesOfTwoGroups()), model, 0);

            for (int i = 0; i < 3; i++) {
                assertEquals(presentWithH1 ? 0.9 : 0.1, table(learned, "X" + i)[3], 0.01);
            }
        }
    }

    /** The tree of X asks for A, and only when A is present for B. No case has A present and B absent. */
    @Test void aRelationGivenAsATreeIsLearnedAsATable() throws Exception {
        ProbNet model = new ProbNet();
        Variable a = new Variable("A", "absent", "present");
        Variable b = new Variable("B", "absent", "present");
        Variable x = new Variable("X", "absent", "present");
        addNode(model, a, List.of(), 0.5, 0.5);
        addNode(model, b, List.of(), 0.5, 0.5);
        model.addNode(x, NodeType.CHANCE);
        model.addLink(b, x, true);
        model.addLink(a, x, true);
        PotentialRole role = PotentialRole.CONDITIONAL_PROBABILITY;
        model.getNode(x).setPotential(new TreeADDPotential(List.of(x, b, a), a, role, List.of(
                new TreeADDBranch(List.of(a.getStates()[0]), new TablePotential(List.of(x), role, new double[] {0.5, 0.5})),
                new TreeADDBranch(List.of(a.getStates()[1]),
                                  new TablePotential(List.of(x, b), role, new double[] {0.6, 0.4, 0.2, 0.8})))));
        CaseDatabase database = new CaseDatabase(List.of(new Variable("A", "absent", "present"),
                new Variable("B", "absent", "present"), new Variable("X", "absent", "present")),
                new int[][] {{0, 0, 0}, {0, 0, 0}, {0, 0, 0}, {0, 0, 1}, {0, 1, 1}, {1, 1, 0}, {1, 1, 1}});

        TablePotential learned = (TablePotential) learn(database, model, 0).getNode("X").getPotential();

        assertEquals(List.of("X", "B", "A"), learned.getVariables().stream().map(Variable::getName).toList());
        assertArrayEquals(new double[] {0.75, 0.25, 0, 1, 0.6, 0.4, 0.5, 0.5}, learned.getValues(), 1e-12);
    }

    @Test void theDistributionsOfTheOldNumbersAreNotKept() throws Exception {
        ProbNet model = new ProbNet();
        Variable a = new Variable("A", "absent", "present");
        UncertainTablePotential uncertainTable = new UncertainTablePotential(List.of(a),
                PotentialRole.CONDITIONAL_PROBABILITY, new double[] {0.9, 0.1});
        uncertainTable.setUncertainValues(new UncertainValue[] {
                new UncertainValue(new BetaFunction(90, 10)), new UncertainValue(new ComplementFunction(1))});
        model.addNode(a, NodeType.CHANCE).setPotential(uncertainTable);
        CaseDatabase database = new CaseDatabase(List.of(new Variable("A", "absent", "present")),
                new int[][] {{0}, {0}, {0}, {1}});

        TablePotential learned = (TablePotential) learn(database, model, 0).getNode("A").getPotential();

        assertArrayEquals(new double[] {0.75, 0.25}, learned.getValues(), 1e-12);
        assertNull(learned.getUncertainValues());
        assertNotNull(uncertainTable.getUncertainValues());
    }

    /** B is always absent: the columns of X0 in which it is present are not learned, so they stay uniform. */
    @Test void theColumnsWithoutCasesKeepTheNumbersOfTheModelNetwork() throws Exception {
        ProbNet model = modelWithUniformRelations(3);
        Variable b = new Variable("B", "absent", "present");
        addNode(model, b, List.of(), 0.5, 0.5);
        Variable x0 = model.getVariable("X0");
        model.addLink(b, x0, true);
        model.getNode(x0).setPotential(new UniformPotential(List.of(x0, model.getVariable("H"), b),
                PotentialRole.CONDITIONAL_PROBABILITY));
        List<Variable> columns = List.of(new Variable("X0", "absent", "present"),
                new Variable("X1", "absent", "present"), new Variable("X2", "absent", "present"),
                new Variable("B", "absent", "present"));
        int[][] cases = Arrays.stream(casesOfTwoGroups()).map(values -> Arrays.copyOf(values, 4)).toArray(int[][]::new);

        double[] values = table(learn(new CaseDatabase(columns, cases), model, 0), "X0");

        assertEquals(0.1, Math.min(values[1], values[3]), 0.01);
        assertArrayEquals(new double[] {0.5, 0.5, 0.5, 0.5}, Arrays.copyOfRange(values, 4, 8), 1e-12);
    }

    /** With a single child, H explains nothing that the frequency of the child does not. */
    @Test void aHiddenVariableOfWhichTheDataSayNothingStaysUniform() throws Exception {
        CaseDatabase database = new CaseDatabase(List.of(new Variable("X0", "absent", "present")),
                new int[][] {{0}, {0}, {0}, {1}});

        ProbNet learned = learn(database, modelWithUniformRelations(1), 0);

        assertArrayEquals(new double[] {0.5, 0.5}, table(learned, "H"), 1e-12);
        assertArrayEquals(new double[] {0.75, 0.25, 0.75, 0.25}, table(learned, "X0"), 1e-12);
    }

    /**
     * 1000 cases of three symptoms: 600 of a group in which each symptom has probability 0.1 and 400 of another in
     * which it has 0.9, in the exact proportions.
     */
    private static int[][] casesOfTwoGroups() {
        List<int[]> cases = new ArrayList<>();
        for (int configuration = 0; configuration < 8; configuration++) {
            int[] values = {configuration & 1, configuration >> 1 & 1, configuration >> 2};
            int present = Integer.bitCount(configuration);
            long repetitions = Math.round(600 * Math.pow(0.1, present) * Math.pow(0.9, 3 - present)
                                          + 400 * Math.pow(0.9, present) * Math.pow(0.1, 3 - present));
            for (long i = 0; i < repetitions; i++) {
                cases.add(values);
            }
        }
        return cases.toArray(new int[0][]);
    }
}

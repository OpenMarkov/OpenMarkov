/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 */

package org.openmarkov.learning.core;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.model.database.CaseDatabase;
import org.openmarkov.core.model.network.Variable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import org.openmarkov.core.action.base.linkEdits.AddLinkEdit;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.PartitionedInterval;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.learning.core.exception.StatesNotInModelNetException;
import org.openmarkov.learning.core.exception.UnobservedVariablesException;
import org.openmarkov.learning.core.util.ModelNetUse;

public class LearningManagerTest {

    private CaseDatabase caseDatabase;
    private LearningManager learningManager;

    @BeforeEach
    public void setUp() throws Exception {
        Variable vA = new Variable("A", "0", "1");
        Variable vB = new Variable("B", "0", "1");
        List<Variable> variables = new ArrayList<>();
        variables.add(vA);
        variables.add(vB);
        int[][] cases = { { 0, 0 } };
        caseDatabase = new CaseDatabase(variables, cases);

        // We use algorithmName "Dummy" but since modelNetUse is null, it won't resolve
        // the class yet.
        learningManager = new LearningManager(caseDatabase, DummyLearningAlgorithm.DESCRIPTION, null, null);
    }

    @Test
    public void testInitAndLearn() throws Exception {
        DummyLearningAlgorithm dummyAlgo = new DummyLearningAlgorithm(learningManager.getLearnedNet(), caseDatabase);

        learningManager.init(dummyAlgo);

        // init calls dummyAlgo.init(modelNetUse=null)
        assertTrue(dummyAlgo.initCalled, "Algorithm init should be called");

        learningManager.learn();
        assertTrue(dummyAlgo.runCalled, "Algorithm run should be called");
    }

    @Test
    public void testApplyEdit() throws Exception {
        DummyLearningAlgorithm dummyAlgo = new DummyLearningAlgorithm(learningManager.getLearnedNet(), caseDatabase);
        learningManager.init(dummyAlgo);

        ProbNet net = learningManager.getLearnedNet();
        AddLinkEdit edit = new AddLinkEdit(net, net.getVariables().get(0), net.getVariables().get(1), true);

        // Apply edit should execute it and call parametricLearning
        learningManager.applyEdit(edit);

        assertEquals(1, net.getLinks().size(), "Edit should be executed on the net");
        assertTrue(dummyAlgo.parametricLearningCalled, "Parametric learning should be called");
    }

    /**
     * Regression for B-Learn: when an algorithm that does not support unobserved variables
     * is given a model net with a variable absent from the database, the exception must
     * report only the missing variable (by name), not every model-net variable. The model
     * net and the database use distinct Variable instances, as happens when each is loaded
     * separately, so the previous identity-based removeAll reported all of them.
     */
    @Test
    public void testUnobservedVariablesReportsOnlyMissingByName() {
        Variable dbA = new Variable("A", "0", "1");
        Variable dbB = new Variable("B", "0", "1");
        List<Variable> dbVars = new ArrayList<>();
        dbVars.add(dbA);
        dbVars.add(dbB);
        CaseDatabase db = new CaseDatabase(dbVars, new int[][] { { 0, 0 } });

        ProbNet modelNet = new ProbNet();
        modelNet.addNode(new Variable("A", "0", "1"), NodeType.CHANCE);
        modelNet.addNode(new Variable("B", "0", "1"), NodeType.CHANCE);
        modelNet.addNode(new Variable("C", "0", "1"), NodeType.CHANCE);

        ModelNetUse use = new ModelNetUse(true, true, false, false, false, false);

        UnobservedVariablesException thrown = assertThrows(UnobservedVariablesException.class,
                () -> new LearningManager(db, DummyLearningAlgorithm.DESCRIPTION, modelNet, use));

        List<String> names = thrown.unobservedVariables.stream().map(Variable::getName).toList();
        assertEquals(List.of("C"), names);
    }

    /** The message names the missing variables, without their type or their states. */
    @Test
    public void testUnobservedVariablesMessageGivesOnlyTheNames() {
        CaseDatabase db = new CaseDatabase(List.of(new Variable("A", "0", "1")), new int[][] { { 0 } });
        ProbNet modelNet = new ProbNet();
        modelNet.addNode(new Variable("A", "0", "1"), NodeType.CHANCE);
        modelNet.addNode(new Variable("B", "0", "1"), NodeType.CHANCE);
        modelNet.addNode(new Variable("C", "0", "1"), NodeType.CHANCE);
        ModelNetUse use = new ModelNetUse(true, true, false, false, false, false);

        UnobservedVariablesException thrown = assertThrows(UnobservedVariablesException.class,
                () -> new LearningManager(db, DummyLearningAlgorithm.DESCRIPTION, modelNet, use));

        assertEquals("Algorithm Dummy does not support unobserved variables, which are: B, C",
                thrown.getExceptionMessage());
    }

    /** What is done to the learned network, here renaming a state, does not reach the model network. */
    @Test
    public void theLearnedNetworkSharesNothingWithTheModelNetwork() throws Exception {
        Variable modelA = new Variable("A", "0", "1");
        ProbNet modelNet = new ProbNet();
        modelNet.addNode(modelA, NodeType.CHANCE)
                .setPotential(new TablePotential(List.of(modelA), PotentialRole.CONDITIONAL_PROBABILITY));
        CaseDatabase db = new CaseDatabase(List.of(new Variable("A", "0", "1")), new int[][] { { 0 } });

        ProbNet learned = new LearningManager(db, DummyLearningAlgorithm.DESCRIPTION, modelNet,
                new ModelNetUse(true, true, true, false, false, false)).getLearnedNet();

        Variable learnedA = learned.getVariable("A");
        assertSame(learnedA, db.getVariable("A"));
        assertNotSame(modelNet.getNode("A").getPotential(), learned.getNode("A").getPotential());
        learnedA.renameState(learnedA.getStates()[0], "never");
        assertEquals("0", modelA.getStateName(0));
    }

    private static final ModelNetUse START_FROM_IT = new ModelNetUse(true, true, true, false, false, false);

    /** A model network A → B, with A discretized in two intervals. */
    private static ProbNet modelNetWithADiscretized() {
        Variable a = new Variable("A", new State[] {new State("low"), new State("high")},
                new PartitionedInterval(new double[] {0, 5, 10}, new boolean[] {false, true, true}), 0.1);
        Variable b = new Variable("B", "no", "yes");
        ProbNet modelNet = new ProbNet();
        modelNet.addNode(a, NodeType.CHANCE).setPotential(new TablePotential(List.of(a), PotentialRole.CONDITIONAL_PROBABILITY));
        modelNet.addNode(b, NodeType.CHANCE).setPotential(new TablePotential(List.of(b, a), PotentialRole.CONDITIONAL_PROBABILITY));
        modelNet.addLink(a, b, true);
        return modelNet;
    }

    private static List<String> statesOf(Variable variable) {
        return Arrays.stream(variable.getStates()).map(State::getName).toList();
    }

    /**
     * An algorithm that takes a missing value as one more state gets it in the network too, where A keeps its two
     * intervals; the cases follow the states of the network, also for a discretized variable.
     */
    @Test
    public void aMissingValueIsALastStateOfTheLearnedNetwork() throws Exception {
        CaseDatabase db = new CaseDatabase(
                List.of(new Variable("A", "?", "high", "low"), new Variable("B", "no", "yes")),
                new int[][] { { 0, 0 }, { 1, 1 }, { 2, 0 } });
        ProbNet modelNet = modelNetWithADiscretized();

        ProbNet learned = new LearningManager(db, DummyLearningAlgorithm.DESCRIPTION, modelNet, START_FROM_IT)
                .getLearnedNet();

        Variable a = learned.getVariable("A");
        assertEquals(List.of("low", "high", "?"), statesOf(a));
        assertArrayEquals(new double[] {0, 5, 10}, a.getPartitionedInterval().getLimits());
        assertSame(a, db.getVariable("A"));
        assertArrayEquals(new int[] {2, 1, 0}, db.getCases("A"));
        assertArrayEquals(new int[] {0, 1, 0}, db.getCases("B"));
        assertEquals(List.of("low", "high"), statesOf(modelNet.getVariable("A")));
    }

    /** A value that the model network does not know is refused, naming it, its variable and the known ones. */
    @Test
    public void aValueThatIsNotAStateOfTheModelNetworkIsRefused() {
        CaseDatabase db = new CaseDatabase(
                List.of(new Variable("A", "high", "low"), new Variable("B", "No", "Yes", "unused")),
                new int[][] { { 0, 0 }, { 1, 1 } });

        StatesNotInModelNetException refusal = assertThrows(StatesNotInModelNetException.class,
                () -> new LearningManager(db, DummyLearningAlgorithm.DESCRIPTION, modelNetWithADiscretized(), START_FROM_IT));

        assertEquals("Some values of the database are not states of the model network: "
                + "No, Yes of B (its states are no, yes). Give them the same names in both.", refusal.getExceptionMessage());
    }
}

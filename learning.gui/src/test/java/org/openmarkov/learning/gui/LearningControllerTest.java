package org.openmarkov.learning.gui;

import org.junit.jupiter.api.Test;
import org.openmarkov.core.inference.InferenceProgress;
import org.openmarkov.core.model.database.CaseDatabase;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.learning.algorithm.hillclimbing.HillClimbingAlgorithm;
import org.openmarkov.learning.core.LearningManager;
import org.openmarkov.learning.core.algorithm.ConfiguredLearningAlgorithm;
import org.openmarkov.learning.core.algorithm.LearningAlgorithmManager;
import org.openmarkov.learning.core.preprocess.Discretization;
import org.openmarkov.learning.core.util.ModelNetUse;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The learning window asks the model network how it discretizes each column of the case database, and gives each
 * network it learns its own variables.
 *
 * @author Manuel Arias
 */
class LearningControllerTest {

    @Test
    void aColumnThatTheModelNetworkDoesNotHaveIsNotDiscretizedInIt() {
        ProbNet modelNet = new ProbNet();
        modelNet.addNode(new Variable("A", "0", "1"), NodeType.CHANCE);

        assertThat(LearningController.isDiscretizedInModelNet(modelNet, new Variable("E", "0", "1"))).isFalse();
    }

    @Test
    void aColumnThatTheModelNetworkDiscretizesIsFound() {
        ProbNet modelNet = new ProbNet();
        modelNet.addNode(discretized("Age"), NodeType.CHANCE);
        modelNet.addNode(new Variable("A", "0", "1"), NodeType.CHANCE);

        assertThat(LearningController.isDiscretizedInModelNet(modelNet, new Variable("Age"))).isTrue();
        assertThat(LearningController.isDiscretizedInModelNet(modelNet, new Variable("A", "0", "1"))).isFalse();
    }

    /**
     * Two networks learned from the database that the window keeps share no variable nor state, without a model network,
     * with the positions of one and starting from one that lacks B, whose states A takes: renaming a state of one leaves
     * the other, the database and the model network as they were.
     */
    @Test
    void twoNetworksLearnedFromTheSameDatabaseShareNoVariable() throws Exception {
        CaseDatabase kept = new CaseDatabase(List.of(new Variable("A", "no", "yes"), new Variable("B", "no", "yes")),
                                             new int[][] {{0, 0}, {0, 0}, {1, 1}, {1, 1}, {0, 1}});
        Variable modelA = new Variable("A", "no", "yes");
        ProbNet modelNet = new ProbNet();
        modelNet.addNode(modelA, NodeType.CHANCE)
                .setPotential(new TablePotential(List.of(modelA), PotentialRole.CONDITIONAL_PROBABILITY));
        for (ModelNetUse use : Arrays.asList(null, new ModelNetUse(true, true, false, false, false, false),
                                             new ModelNetUse(true, true, true, true, true, true))) {
            ProbNet first = learn(kept, (use == null) ? null : modelNet, use);
            ProbNet second = learn(kept, (use == null) ? null : modelNet, use);

            for (Variable learned : first.getVariables()) {
                learned.renameState(learned.getStates()[0], "never");
            }
            for (Variable other : List.of(second.getVariable("A"), second.getVariable("B"), modelA,
                                          kept.getVariable("A"), kept.getVariable("B"))) {
                assertThat(other.getStates()).extracting(State::getName).containsExactly("no", "yes");
            }
        }
    }

    /** Learns with hill climbing as the learning window does, with the states of A taken from the model network. */
    private static ProbNet learn(CaseDatabase database, ProbNet modelNet, ModelNetUse use) throws Exception {
        CaseDatabase preprocessed = LearningController.preprocessDatabase(
                database, database.getVariables(), Map.of(),
                Map.of("A", Discretization.Option.MODEL_NET, "B", Discretization.Option.NONE), Map.of("A", 2, "B", 2),
                modelNet);
        var hillClimbing = ConfiguredLearningAlgorithm.withDefaults(
                LearningAlgorithmManager.info(HillClimbingAlgorithm.class));
        LearningManager manager = LearningController.initLearning(preprocessed, hillClimbing, modelNet, use, null,
                                                                  new InferenceProgress());
        manager.learn();
        return manager.getLearnedNet();
    }

    private static Variable discretized(String name) {
        Variable variable = new Variable(name, "low", "high");
        variable.setVariableType(org.openmarkov.core.model.network.VariableType.DISCRETIZED);
        return variable;
    }
}

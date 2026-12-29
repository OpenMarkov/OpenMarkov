package org.openmarkov.inference.algorithm.variableElimination;

import org.junit.jupiter.api.Test;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.inference.heuristic.minimalFillIn.MinimalFillIn;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

/**
 * MIDTemporalEvolution eliminates the variables of each cycle on the network that is left from the previous one, to
 * which it adds the next cycle. The heuristic of the first elimination went on listening to the network, and failed
 * when a variable that it did not know was removed.
 */
class ANetworkCanBeEliminatedTwiceTest {

    @Test void theHeuristicOfTheFirstEliminationDoesNotListenToTheSecond() {
        Variable x0 = new Variable("X0", "no", "yes");
        Variable x1 = new Variable("X1", "no", "yes");
        Variable x2 = new Variable("X2", "no", "yes");
        ProbNet network = new ProbNet();
        network.addNode(x0, NodeType.CHANCE);
        network.addPotential(new TablePotential(List.of(x0), PotentialRole.CONDITIONAL_PROBABILITY,
                                                new double[] {0.6, 0.4}));
        network.addPotential(new TablePotential(List.of(x1, x0), PotentialRole.CONDITIONAL_PROBABILITY,
                                                new double[] {1, 0, 0.5, 0.5}));
        ProbNet left = new VariableEliminationCore(network, new MinimalFillIn(network, List.of(List.of(x0))), true)
                .getMarkovDecisionNetwork();
        left.addPotential(new TablePotential(List.of(x2, x1), PotentialRole.CONDITIONAL_PROBABILITY,
                                             new double[] {1, 0, 0.5, 0.5}));

        TablePotential posterior = new VariableEliminationCore(left, new MinimalFillIn(left, List.of(List.of(x2))), true)
                .getProbability();

        assertArrayEquals(new double[] {0.8, 0.2}, posterior.getValues(), 1E-12);
    }
}

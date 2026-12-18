/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.bnEvaluation.dialog;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.bnEvaluation.exceptions.NetworkIsNotEvaluable;
import org.openmarkov.bnEvaluation.view.ErrorText;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.UniformPotential;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * The evaluation of a Bayesian network refuses a network with a node without probability table, and its warning names
 * those nodes.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class ANetworkWithANodeWithoutTableIsRefusedTest {

    /** A Bayesian network A → B whose nodes have a table only if they are named in {@code withTable}. */
    private static ProbNet network(String... withTable) {
        ProbNet net = new ProbNet();
        Variable a = new Variable("A", "no", "yes");
        Variable b = new Variable("B", "no", "yes");
        net.addNode(a, NodeType.CHANCE);
        net.addNode(b, NodeType.CHANCE);
        net.addLink(a, b, true);
        for (String name : withTable) {
            List<Variable> variables = name.equals("A") ? List.of(a) : List.of(b, a);
            net.getNode(name).setPotential(new UniformPotential(variables, PotentialRole.CONDITIONAL_PROBABILITY));
        }
        return net;
    }

    private static String warning(ProbNet net) {
        NetworkIsNotEvaluable refusal = assertThrows(NetworkIsNotEvaluable.NodesWithoutTable.class,
                                                     () -> BNEvaluationDialog.checkNetworkEvaluability(net));
        return ErrorText.of(refusal);
    }

    @Test void noNodeHasATable() {
        assertEquals("These nodes have no probability table: A, B", warning(network()));
    }

    @Test void oneNodeHasNoTable() {
        assertEquals("These nodes have no probability table: B", warning(network("A")));
    }

    @Test void everyNodeHasATable() {
        assertDoesNotThrow(() -> BNEvaluationDialog.checkNetworkEvaluability(network("A", "B")));
    }
}

/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.bnEvaluation;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.bnEvaluation.measures.MeasureType;
import org.openmarkov.bnEvaluation.measures.MeasureValue;
import org.openmarkov.bnEvaluation.measures.MeasuresSet;
import org.openmarkov.core.action.base.PNEditListener;
import org.openmarkov.core.action.base.linkEdits.AddLinkEdit;
import org.openmarkov.core.action.core.AddNodeEdit;
import org.openmarkov.core.action.core.CRemoveNodeEdit;
import org.openmarkov.core.model.database.CaseDatabase;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Evaluating a network with the score measures leaves it as it was: afterwards it can be edited as any other.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class TheEvaluatedNetworkCanBeEditedTest {

    @Test void theScoreMeasuresStopFollowingTheNetwork() throws Exception {
        Variable a = new Variable("A", "no", "yes");
        Variable b = new Variable("B", "no", "yes");
        ProbNet net = new ProbNet(BayesianNetworkType.getUniqueInstance());
        net.addNode(a, NodeType.CHANCE).setPotential(
                new TablePotential(List.of(a), PotentialRole.CONDITIONAL_PROBABILITY, new double[] {0.6, 0.4}));
        net.addNode(b, NodeType.CHANCE);
        net.addLink(a, b, true);
        net.getNode(b).setPotential(new TablePotential(List.of(b, a), PotentialRole.CONDITIONAL_PROBABILITY,
                                                       new double[] {0.9, 0.1, 0.2, 0.8}));
        CaseDatabase database = new CaseDatabase(List.of(a, b), new int[][] {{0, 0}, {0, 1}, {1, 1}, {1, 1}});
        MeasuresSet measures = new MeasuresSet("scores");
        for (MeasureType type : MeasureType.values()) {
            if (type.newMetric() != null) {
                measures.addMeasureValue(new MeasureValue(type));
            }
        }
        Set<PNEditListener> before = new HashSet<>(net.getPNESupport().getListeners());

        new NetEvaluator(net, database, measures).runEvaluator();

        assertEquals(before, new HashSet<>(net.getPNESupport().getListeners()));
        Variable n = new Variable("N", "no", "yes");
        new AddNodeEdit(net, n, NodeType.CHANCE, null).executeEdit();
        new AddLinkEdit(net, n, b, true).executeEdit();
        new CRemoveNodeEdit(net, net.getNode(b)).executeEdit();
        assertEquals(2, net.getNumNodes());
    }
}

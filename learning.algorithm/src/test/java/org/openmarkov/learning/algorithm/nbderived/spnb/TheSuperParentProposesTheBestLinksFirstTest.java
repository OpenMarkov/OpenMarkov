/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.learning.algorithm.nbderived.spnb;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.action.base.linkEdits.BaseLinkEdit;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.learning.core.util.LearningEditProposal;
import org.openmarkov.learning.metric.cmi.accuracy.Accuracy;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * With more orphans than the 50 proposals that the interactive learning shows, the superparent search proposes the
 * links from the best to the worst, with or without «Only positive edits».
 *
 * @author Manuel Arias
 */
class TheSuperParentProposesTheBestLinksFirstTest {

    private static final int NUM_FEATURES = 60;

    @ParameterizedTest(name = "only positive edits {0}")
    @ValueSource(booleans = {true, false})
    void theFiftyProposalsGoFromTheBestToTheWorst(boolean onlyPositiveEdits) {
        ProbNet net = new ProbNet();
        net.addNode(new Variable("C", 2), NodeType.CHANCE);
        for (int f = 0; f < NUM_FEATURES; f++) {
            net.addNode(new Variable(name(f), 2), NodeType.CHANCE);
        }
        SuperParentNBAlgorithm algorithm = new SuperParentNBAlgorithm(net, null, new FixedAccuracy(), 0.5, false);
        algorithm.setClassVariableName("C");
        algorithm.init(null);

        List<LearningEditProposal> proposals = new ArrayList<>();
        LearningEditProposal proposal = algorithm.getBestEdit(true, onlyPositiveEdits);
        while (proposals.size() < 50 && proposal != null) {
            proposals.add(proposal);
            proposal = algorithm.getNextEdit(true, onlyPositiveEdits);
        }

        assertThat(proposals).hasSize(50);
        assertThat(link(proposals.getFirst())).isEqualTo("F01->F00");
        assertThat(proposals.stream().map(TheSuperParentProposesTheBestLinksFirstTest::link).toList().subList(1, 50))
                .containsExactlyElementsOf(IntStream.iterate(NUM_FEATURES - 1, f -> f - 1).limit(49)
                                                    .mapToObj(f -> "F01->" + name(f)).toList());
    }

    private static String name(int feature) {
        return String.format("F%02d", feature);
    }

    private static String link(LearningEditProposal proposal) {
        BaseLinkEdit edit = (BaseLinkEdit) proposal.getEdit();
        return edit.getVariableFrom().getName() + "->" + edit.getVariableTo().getName();
    }

    /**
     * The naive Bayes scores 0.5 and F01 is the best superparent; from F01, the link to F00 scores 0.95 and the link to
     * any other feature Fn scores 0.6 + n / 1000.
     */
    private static class FixedAccuracy extends Accuracy {
        @Override
        public double getScore() {
            return 0.5;
        }

        @Override
        public double getScore(PNEdit edit) {
            String from = ((BaseLinkEdit) edit).getVariableFrom().getName();
            String to = ((BaseLinkEdit) edit).getVariableTo().getName();
            if (from.equals("C")) {
                return to.equals("F01") ? 0.9 : 0.55;
            }
            if (!from.equals("F01")) {
                return 0.1;
            }
            return to.equals("F00") ? 0.95 : 0.6 + Integer.parseInt(to.substring(1)) / 1000.0;
        }

        @Override
        public double score(TablePotential nodePotential) {
            return 0;
        }

        @Override
        protected void initCache() {
            // Nothing to prepare: there is no case database
        }
    }
}

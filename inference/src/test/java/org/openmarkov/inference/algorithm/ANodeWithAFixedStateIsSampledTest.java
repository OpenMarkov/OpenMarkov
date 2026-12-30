/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.inference.algorithm;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.PartitionedInterval;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.DeltaPotential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.inference.algorithm.likelihoodWeighting.LikelihoodWeighting;
import org.openmarkov.inference.algorithm.likelihoodWeighting.LogicSampling;
import org.openmarkov.inference.algorithm.likelihoodWeighting.StochasticPropagation;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * A node whose relation fixes its state, or a value inside one of its intervals, is sampled with it by the two
 * sampling algorithms, as with a table that gives it probability 1.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class ANodeWithAFixedStateIsSampledTest extends HandMadeNetwork {

    private static final double TOLERANCE = 0.02;

    private final Variable fixed = new Variable("Fixed", "no", "yes");
    private final Variable child = new Variable("Child", "low", "high");
    private final Variable level = new Variable("Level", new State[] { new State("below"), new State("above") },
            new PartitionedInterval(new double[] { 0, 1, 2 }, new boolean[] { false, false, true }), 0.01);

    ANodeWithAFixedStateIsSampledTest() {
        super(BayesianNetworkType.getUniqueInstance());
        addFixed(new DeltaPotential(List.of(fixed), PotentialRole.CONDITIONAL_PROBABILITY, fixed.getStates()[1]));
        addFixed(new DeltaPotential(List.of(level), PotentialRole.CONDITIONAL_PROBABILITY, 1.5));
        addChance(child, List.of(fixed), 0.1, 0.9, 0.6, 0.4);
    }

    @ParameterizedTest @ValueSource(classes = { LikelihoodWeighting.class, LogicSampling.class })
    void withoutFindings(Class<? extends StochasticPropagation> algorithm) throws Exception {
        Map<Variable, TablePotential> sampled = sample(algorithm);

        assertArrayEquals(new double[] { 0, 1 }, sampled.get(fixed).getValues(), DELTA);
        assertArrayEquals(new double[] { 0, 1 }, sampled.get(level).getValues(), DELTA);
        assertArrayEquals(new double[] { 0.6, 0.4 }, sampled.get(child).getValues(), TOLERANCE);
    }

    @ParameterizedTest @ValueSource(classes = { LikelihoodWeighting.class, LogicSampling.class })
    void withAFindingInItsChild(Class<? extends StochasticPropagation> algorithm) throws Exception {
        assertArrayEquals(new double[] { 0, 1 }, sample(algorithm, new Finding(child, 0)).get(fixed).getValues(),
                          DELTA);
    }

    @ParameterizedTest @ValueSource(classes = { LikelihoodWeighting.class, LogicSampling.class })
    void withWhatIsFixedAsAFinding(Class<? extends StochasticPropagation> algorithm) throws Exception {
        Map<Variable, TablePotential> sampled = sample(algorithm, new Finding(fixed, 1), new Finding(level, 1));

        assertArrayEquals(new double[] { 0.6, 0.4 }, sampled.get(child).getValues(), TOLERANCE);
    }

    @ParameterizedTest @ValueSource(classes = { LikelihoodWeighting.class, LogicSampling.class })
    void withAnotherStateAsAFinding(Class<? extends StochasticPropagation> algorithm) {
        assertThrows(IncompatibleEvidenceException.SamplesWeightIsZero.class,
                     () -> sample(algorithm, new Finding(fixed, 0)));
    }

    private void addFixed(DeltaPotential relation) {
        net.addNode(relation.getVariable(0), NodeType.CHANCE);
        net.getNode(relation.getVariable(0)).setPotential(relation);
    }

    private Map<Variable, TablePotential> sample(Class<? extends StochasticPropagation> algorithm, Finding... findings)
            throws Exception {
        EvidenceCase evidence = new EvidenceCase();
        for (Finding finding : findings) {
            evidence.addFinding(finding);
        }
        StochasticPropagation sampling = algorithm.getConstructor(ProbNet.class).newInstance(net);
        sampling.setPreResolutionEvidence(evidence);
        sampling.setSampleSize(20_000);
        sampling.setSeed(7L);
        return sampling.getPosteriorValues();
    }
}

/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.learning.algorithm.hillclimbing;

import org.openmarkov.core.model.database.CaseDatabase;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.learning.metric.annotation.MetricManager;
import org.openmarkov.learning.core.algorithm.LearningAlgorithm;
import org.openmarkov.learning.core.algorithm.LearningAlgorithmDescription;

/**
 * Describes {@link HillClimbingAlgorithm} for the registry of learning algorithms.
 *
 * @author Manuel Arias
 */
public class HillClimbingDescription implements LearningAlgorithmDescription<HillClimbingParameters> {

    @Override public Class<? extends LearningAlgorithm> algorithm() {
        return HillClimbingAlgorithm.class;
    }

    @Override public String name() {
        return "Hill climbing";
    }

    @Override public boolean discriminative() {
        return false;
    }

    @Override public boolean supportsUnobservedVariables() {
        return false;
    }

    @Override public HillClimbingParameters defaultParameters() {
        return HillClimbingParameters.DEFAULT;
    }

    @Override public LearningAlgorithm create(ProbNet probNet, CaseDatabase caseDatabase, HillClimbingParameters parameters) {
        return new HillClimbingAlgorithm(probNet, caseDatabase, parameters.alpha(),
                new MetricManager().createInstance(parameters.metric(), parameters.alpha()), parameters.maxNumParents());
    }
}

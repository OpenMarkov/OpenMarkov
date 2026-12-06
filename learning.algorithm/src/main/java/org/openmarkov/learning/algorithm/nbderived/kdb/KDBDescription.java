/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.learning.algorithm.nbderived.kdb;

import org.openmarkov.core.model.database.CaseDatabase;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.learning.metric.annotation.MetricManager;
import org.openmarkov.learning.core.algorithm.LearningAlgorithm;
import org.openmarkov.learning.core.algorithm.LearningAlgorithmDescription;

import java.util.List;

/**
 * Describes {@link KDBAlgorithm} for the registry of learning algorithms.
 *
 * @author Manuel Arias
 */
public class KDBDescription implements LearningAlgorithmDescription<KDBParameters> {

    @Override public Class<? extends LearningAlgorithm> algorithm() {
        return KDBAlgorithm.class;
    }

    @Override public String name() {
        return "K-Dependence Bayesian classifier";
    }

    @Override public boolean discriminative() {
        return true;
    }

    @Override public boolean supportsUnobservedVariables() {
        return false;
    }

    @Override public List<String> metrics() {
        return List.of("ConditionalMutualInformation", "MutualInformation");
    }

    @Override public KDBParameters defaultParameters() {
        return KDBParameters.DEFAULT;
    }

    @Override public LearningAlgorithm create(ProbNet probNet, CaseDatabase caseDatabase, KDBParameters parameters) {
        return new KDBAlgorithm(probNet, caseDatabase,
                new MetricManager().createInstance(metrics().get(0)), new MetricManager().createInstance(metrics().get(1)),
                parameters.alpha(), parameters.kDependence());
    }
}

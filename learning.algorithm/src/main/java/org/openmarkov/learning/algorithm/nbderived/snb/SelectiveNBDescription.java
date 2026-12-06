/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.learning.algorithm.nbderived.snb;

import org.openmarkov.core.model.database.CaseDatabase;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.learning.metric.annotation.MetricManager;
import org.openmarkov.learning.core.algorithm.LearningAlgorithm;
import org.openmarkov.learning.core.algorithm.LearningAlgorithmDescription;

import java.util.List;

/**
 * Describes {@link SelectiveNBAlgorithm} for the registry of learning algorithms.
 *
 * @author Manuel Arias
 */
public class SelectiveNBDescription implements LearningAlgorithmDescription<SelectiveNBParameters> {

    @Override public Class<? extends LearningAlgorithm> algorithm() {
        return SelectiveNBAlgorithm.class;
    }

    @Override public String name() {
        return "Selective naive Bayes";
    }

    @Override public boolean discriminative() {
        return true;
    }

    @Override public boolean supportsUnobservedVariables() {
        return false;
    }

    @Override public List<String> metrics() {
        return List.of("Accuracy");
    }

    @Override public SelectiveNBParameters defaultParameters() {
        return SelectiveNBParameters.DEFAULT;
    }

    @Override public LearningAlgorithm create(ProbNet probNet, CaseDatabase caseDatabase, SelectiveNBParameters parameters) {
        return new SelectiveNBAlgorithm(probNet, caseDatabase,
                new MetricManager().createInstance(metrics().get(0)), parameters.alpha(), parameters.forward());
    }
}

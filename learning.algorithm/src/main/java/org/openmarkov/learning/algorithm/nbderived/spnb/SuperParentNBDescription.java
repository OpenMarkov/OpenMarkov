/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.learning.algorithm.nbderived.spnb;

import org.openmarkov.core.model.database.CaseDatabase;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.learning.metric.annotation.MetricManager;
import org.openmarkov.learning.core.algorithm.LearningAlgorithm;
import org.openmarkov.learning.core.algorithm.LearningAlgorithmDescription;

import java.util.List;

/**
 * Describes {@link SuperParentNBAlgorithm} for the registry of learning algorithms.
 *
 * @author Manuel Arias
 */
public class SuperParentNBDescription implements LearningAlgorithmDescription<SuperParentNBParameters> {

    @Override public Class<? extends LearningAlgorithm> algorithm() {
        return SuperParentNBAlgorithm.class;
    }

    @Override public String name() {
        return "Superparent naive Bayes";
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

    @Override public SuperParentNBParameters defaultParameters() {
        return SuperParentNBParameters.DEFAULT;
    }

    @Override public LearningAlgorithm create(ProbNet probNet, CaseDatabase caseDatabase, SuperParentNBParameters parameters) {
        return new SuperParentNBAlgorithm(probNet, caseDatabase,
                new MetricManager().createInstance(metrics().get(0)), parameters.alpha(), parameters.sameSuperParent());
    }
}

/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.learning.algorithm.nbderived.treeaugmentednb;

import org.openmarkov.core.model.database.CaseDatabase;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.learning.core.algorithm.AlphaParameters;
import org.openmarkov.learning.metric.annotation.MetricManager;
import org.openmarkov.learning.core.algorithm.LearningAlgorithm;
import org.openmarkov.learning.core.algorithm.LearningAlgorithmDescription;

import java.util.List;

/**
 * Describes {@link TreeAugmentedNBAlgorithm} for the registry of learning algorithms.
 *
 * @author Manuel Arias
 */
public class TreeAugmentedNBDescription implements LearningAlgorithmDescription<AlphaParameters> {

    @Override public Class<? extends LearningAlgorithm> algorithm() {
        return TreeAugmentedNBAlgorithm.class;
    }

    @Override public String name() {
        return "Tree augmented naive Bayes";
    }

    @Override public boolean discriminative() {
        return true;
    }

    @Override public boolean supportsUnobservedVariables() {
        return false;
    }

    @Override public List<String> metrics() {
        return List.of("ConditionalMutualInformation");
    }

    @Override public AlphaParameters defaultParameters() {
        return AlphaParameters.DEFAULT;
    }

    @Override public LearningAlgorithm create(ProbNet probNet, CaseDatabase caseDatabase, AlphaParameters parameters) {
        return new TreeAugmentedNBAlgorithm(probNet, caseDatabase,
                new MetricManager().createInstance(metrics().get(0)), parameters.alpha());
    }
}

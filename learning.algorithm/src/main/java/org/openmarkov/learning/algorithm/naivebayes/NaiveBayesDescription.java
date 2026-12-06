/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.learning.algorithm.naivebayes;

import org.openmarkov.core.model.database.CaseDatabase;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.learning.core.algorithm.AlphaParameters;
import org.openmarkov.learning.core.algorithm.LearningAlgorithm;
import org.openmarkov.learning.core.algorithm.LearningAlgorithmDescription;

/**
 * Describes {@link NaiveBayesAlgorithm} for the registry of learning algorithms.
 *
 * @author Manuel Arias
 */
public class NaiveBayesDescription implements LearningAlgorithmDescription<AlphaParameters> {

    @Override public Class<? extends LearningAlgorithm> algorithm() {
        return NaiveBayesAlgorithm.class;
    }

    @Override public String name() {
        return "Naive Bayes";
    }

    @Override public boolean discriminative() {
        return true;
    }

    @Override public boolean supportsUnobservedVariables() {
        return false;
    }

    @Override public AlphaParameters defaultParameters() {
        return AlphaParameters.DEFAULT;
    }

    @Override public LearningAlgorithm create(ProbNet probNet, CaseDatabase caseDatabase, AlphaParameters parameters) {
        return new NaiveBayesAlgorithm(probNet, caseDatabase, parameters.alpha());
    }
}

/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.inference.algorithm.likelihoodWeighting;

import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.inference.InferenceAlgorithm;
import org.openmarkov.core.inference.InferenceAlgorithmFactory;
import org.openmarkov.core.model.network.ProbNet;

/**
 * Offers {@link LikelihoodWeighting} under the name "LikelihoodWeighting", the approximate algorithm given by default.
 *
 * @author Manuel Arias
 */
public class LikelihoodWeightingFactory implements InferenceAlgorithmFactory {

    @Override public String name() {
        return "LikelihoodWeighting";
    }

    @Override public InferenceAlgorithm create(ProbNet probNet)
            throws NotEvaluableNetworkException, ConstraintViolatedException {
        return new LikelihoodWeighting(probNet);
    }

    @Override public boolean isTheDefaultApproximate() {
        return true;
    }
}

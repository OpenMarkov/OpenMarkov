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
 * Offers {@link LogicSampling} under the name "LogicSampling".
 *
 * @author Manuel Arias
 */
public class LogicSamplingFactory implements InferenceAlgorithmFactory {

    @Override public String name() {
        return "LogicSampling";
    }

    @Override public InferenceAlgorithm create(ProbNet probNet)
            throws NotEvaluableNetworkException, ConstraintViolatedException {
        return new LogicSampling(probNet);
    }
}

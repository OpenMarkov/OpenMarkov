/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.inference.algorithm.huginPropagation;

import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.inference.InferenceAlgorithm;
import org.openmarkov.core.inference.InferenceAlgorithmFactory;
import org.openmarkov.core.model.network.ProbNet;

/**
 * Offers {@link HuginPropagation} under the name "HuginPropagation".
 *
 * @author Manuel Arias
 */
public class HuginPropagationFactory implements InferenceAlgorithmFactory {

    @Override public String name() {
        return "HuginPropagation";
    }

    @Override public InferenceAlgorithm create(ProbNet probNet)
            throws NotEvaluableNetworkException, ConstraintViolatedException {
        return new HuginPropagation(probNet);
    }
}

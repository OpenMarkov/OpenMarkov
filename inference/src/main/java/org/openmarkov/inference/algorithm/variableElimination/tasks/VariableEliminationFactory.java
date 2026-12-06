/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.inference.algorithm.variableElimination.tasks;

import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.inference.InferenceAlgorithm;
import org.openmarkov.core.inference.InferenceAlgorithmFactory;
import org.openmarkov.core.model.network.ProbNet;

/**
 * Offers {@link VEPropagation} under the name "VariableElimination", given by default wherever it applies because it
 * is exact.
 *
 * @author Manuel Arias
 */
public class VariableEliminationFactory implements InferenceAlgorithmFactory {

    @Override public String name() {
        return "VariableElimination";
    }

    @Override public InferenceAlgorithm create(ProbNet probNet)
            throws NotEvaluableNetworkException, ConstraintViolatedException {
        return new VEPropagation(probNet);
    }

    @Override public boolean isTheDefault() {
        return true;
    }
}

/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.learning.algorithm.em;

import org.openmarkov.learning.core.algorithm.LearningAlgorithm;
import org.openmarkov.learning.core.algorithm.LearningAlgorithmDescription;

/**
 * Describes {@link EMAlgorithm} for the registry of learning algorithms.
 *
 * @author Manuel Arias
 */
public class EMDescription implements LearningAlgorithmDescription {

    @Override public Class<? extends LearningAlgorithm> algorithm() {
        return EMAlgorithm.class;
    }

    @Override public String name() {
        return "Expectation maximization (EM)";
    }

    @Override public boolean discriminative() {
        return false;
    }

    @Override public boolean supportsUnobservedVariables() {
        return true;
    }

    @Override public boolean learnsStructure() {
        return false;
    }
}

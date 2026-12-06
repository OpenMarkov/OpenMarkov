/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.learning.algorithm.pc;

import org.openmarkov.learning.core.algorithm.LearningAlgorithm;
import org.openmarkov.learning.core.algorithm.LearningAlgorithmDescription;

/**
 * Describes {@link PCAlgorithm} for the registry of learning algorithms.
 *
 * @author Manuel Arias
 */
public class PCDescription implements LearningAlgorithmDescription {

    @Override public Class<? extends LearningAlgorithm> algorithm() {
        return PCAlgorithm.class;
    }

    @Override public String name() {
        return "PC";
    }

    @Override public boolean discriminative() {
        return false;
    }

    @Override public boolean supportsUnobservedVariables() {
        return false;
    }
}

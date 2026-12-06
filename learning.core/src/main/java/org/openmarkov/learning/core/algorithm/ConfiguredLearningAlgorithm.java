/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.learning.core.algorithm;

import org.openmarkov.core.model.database.CaseDatabase;
import org.openmarkov.core.model.network.ProbNet;

import java.util.Objects;

/**
 * A learning algorithm and the parameters chosen for it.
 *
 * @param <P> the type of the parameters of the algorithm
 * @author Manuel Arias
 */
public record ConfiguredLearningAlgorithm<P extends LearningParameters>(LearningAlgorithmDescription<P> description, P parameters) {

    public ConfiguredLearningAlgorithm {
        Objects.requireNonNull(description, "description");
        Objects.requireNonNull(parameters, "parameters");
    }

    /** The algorithm with its default parameters. */
    public static <P extends LearningParameters> ConfiguredLearningAlgorithm<P> withDefaults(LearningAlgorithmDescription<P> description) {
        return new ConfiguredLearningAlgorithm<>(description, description.defaultParameters());
    }

    /** The same algorithm with other parameters. */
    public ConfiguredLearningAlgorithm<P> with(P otherParameters) {
        return new ConfiguredLearningAlgorithm<>(this.description, otherParameters);
    }

    /** Creates the algorithm that learns {@code probNet} from {@code caseDatabase} with these parameters. */
    public LearningAlgorithm create(ProbNet probNet, CaseDatabase caseDatabase) {
        return this.description.create(probNet, caseDatabase, this.parameters);
    }
}

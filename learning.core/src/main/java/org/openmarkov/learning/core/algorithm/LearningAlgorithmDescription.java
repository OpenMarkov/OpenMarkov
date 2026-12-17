/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.learning.core.algorithm;

import org.openmarkov.core.model.database.CaseDatabase;
import org.openmarkov.core.model.network.ProbNet;

import java.util.List;

/**
 * Describes a learning algorithm for {@link LearningAlgorithmManager}: its class, its name, what it can do, its
 * parameters, of type {@code P}, and how to create it with them. It is created with its public constructor without
 * arguments.
 * <p>
 * A new algorithm is offered by a class implementing this interface, declared in two places of its module: in
 * {@code module-info.java}, with
 * {@code provides org.openmarkov.learning.core.algorithm.LearningAlgorithmDescription with ...}, read when the program
 * runs as modules (tests, the IDE); and in the file of that name under {@code src/main/resources/META-INF/services},
 * one class per line, read when it runs from the single jar {@code OpenMarkov.jar}. The program does not search for
 * algorithms, it knows only those declared. A test fails if one of the two places is missing.
 *
 * @author Manuel Arias
 */
public interface LearningAlgorithmDescription<P extends LearningParameters> {

    /** The class of the algorithm described. */
    Class<? extends LearningAlgorithm> algorithm();

    /** The name shown to the user, different from that of every other algorithm. */
    String name();

    /** Whether the algorithm learns a classifier around a class variable; such algorithms are listed apart. */
    boolean discriminative();

    /**
     * Whether the algorithm accepts a model network that has variables absent from the database, and takes the missing
     * values of the others as unknown instead of as one more state.
     */
    boolean supportsUnobservedVariables();

    /**
     * Whether the algorithm learns the links; one that does not only learns the tables of the network it starts from.
     */
    default boolean learnsStructure() {
        return true;
    }

    /**
     * Names of the metrics this algorithm uses, matching {@code @MetricType(name = ...)}, in the order of the
     * arguments of its constructor. Empty if it uses none.
     */
    default List<String> metrics() {
        return List.of();
    }

    /** The parameters used when nobody has chosen others. */
    P defaultParameters();

    /** Creates the algorithm that learns {@code probNet} from {@code caseDatabase} with {@code parameters}. */
    LearningAlgorithm create(ProbNet probNet, CaseDatabase caseDatabase, P parameters);
}

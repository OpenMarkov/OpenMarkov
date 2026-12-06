/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.inference;

import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.model.network.ProbNet;

/**
 * An inference algorithm as offered by {@link org.openmarkov.core.inference.annotation.InferenceManager}: its name, its
 * role as a default, and the way to build it for a network. It is created with its public constructor without
 * arguments.
 * <p>
 * A new algorithm is offered by a class implementing this interface, declared in two places of its module: in
 * {@code module-info.java}, with {@code provides org.openmarkov.core.inference.InferenceAlgorithmFactory with ...},
 * read when the program runs as modules (tests, the IDE); and in the file of that name under
 * {@code src/main/resources/META-INF/services}, one class per line, read when it runs from the single jar
 * {@code OpenMarkov.jar}. The program does not search for algorithms, it knows only those declared. A test fails if
 * one of the two places is missing.
 *
 * @author Manuel Arias
 */
public interface InferenceAlgorithmFactory {

    /** The name under which the algorithm is offered, different from that of every other algorithm. */
    String name();

    /**
     * Builds the algorithm for the network.
     *
     * @throws NotEvaluableNetworkException if the algorithm cannot evaluate networks of its type
     * @throws ConstraintViolatedException  if the network breaks a constraint of its own or of the algorithm
     */
    InferenceAlgorithm create(ProbNet probNet) throws NotEvaluableNetworkException, ConstraintViolatedException;

    /** Whether this is the algorithm given by default when it accepts the network; at most one algorithm is. */
    default boolean isTheDefault() {
        return false;
    }

    /** Whether this is the approximate algorithm given by default; at most one algorithm is. */
    default boolean isTheDefaultApproximate() {
        return false;
    }
}

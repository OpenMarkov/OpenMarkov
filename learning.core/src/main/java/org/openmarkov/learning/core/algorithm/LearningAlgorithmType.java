/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.learning.core.algorithm;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a subclass of {@link LearningAlgorithm} as a learning algorithm that {@link LearningAlgorithmManager} finds,
 * and describes what it can do.
 */
@Retention(RetentionPolicy.RUNTIME) @Target(ElementType.TYPE) public @interface LearningAlgorithmType {

    String name(); // The name will be stored in the annotation of the algorithm.

    /** Whether the algorithm learns a classifier around a class variable; such algorithms are listed apart. */
    boolean discriminative();

    /** Whether the algorithm accepts a model network that has variables absent from the database. */
    boolean supportsUnobservedVariables();

    /** Whether the algorithm learns the links; one that does not only learns the tables of the network it starts from. */
    boolean learnsStructure() default true;

    /**
     * Names of the metrics this algorithm uses, matching {@code @MetricType(name = ...)}.
     * Order follows the algorithm constructor signature (first metric = first constructor arg).
     * Empty (default) means the algorithm does not use scoring metrics.
     */
    String[] metrics() default {};

}

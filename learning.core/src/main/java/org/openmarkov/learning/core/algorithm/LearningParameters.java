/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.learning.core.algorithm;

/**
 * The parameters of a learning algorithm. Every algorithm has alpha, the number added to every count when the tables
 * are learned.
 *
 * @author Manuel Arias
 */
public interface LearningParameters {

    /** Alpha, between 0 and 1. */
    double alpha();
}

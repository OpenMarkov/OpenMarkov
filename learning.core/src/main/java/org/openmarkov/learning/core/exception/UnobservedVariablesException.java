/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.learning.core.exception;

import org.openmarkov.core.exception.OpenMarkovException;
import org.openmarkov.core.exception.IBundledOpenMarkovException;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.learning.core.algorithm.LearningAlgorithm;
import org.openmarkov.learning.core.algorithm.LearningAlgorithmDescription;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Thrown when a learning algorithm that does not support unobserved variables
 * encounters variables in the model network that are absent from the database.
 */
public class UnobservedVariablesException extends OpenMarkovException {

    /**
     * Constructs an UnobservedVariablesException.
     *
     * @param algorithm       the learning algorithm that cannot handle unobserved variables
     * @param latentVariables the list of variables present in the model net but absent from the database
     */
    public UnobservedVariablesException(LearningAlgorithmDescription<?> algorithm, List<Variable> latentVariables) {
        this.algorithmName = algorithm.name();
        this.algorithmClass = algorithm.algorithm();
        this.unobservedVariables = latentVariables;
        this.unobservedVariableNames = latentVariables.stream().map(Variable::getName).collect(Collectors.joining(", "));
    }
    
    public final Class<? extends LearningAlgorithm> algorithmClass;
    public final List<Variable> unobservedVariables;
    /** The names of the unobserved variables, separated by commas. */
    public final String unobservedVariableNames;
    /** The name of the algorithm. */
    public final String algorithmName;
    
    @Override public String toString() {
        return IBundledOpenMarkovException.toString(this);
    }
}


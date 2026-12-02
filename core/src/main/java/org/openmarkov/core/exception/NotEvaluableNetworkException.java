/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.exception;

import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.constraint.PNConstraint;
import org.openmarkov.core.model.network.type.NetworkType;

import java.util.List;
import java.util.stream.Collectors;

//TODO: Exceptions of this class are caught for just shown a message from the StringDatabase like
// 'Network is not evaluable', hindering the real reason behind the exception.
// This might be turned into a RuntimeException.
/**
 * A network that an inference algorithm cannot evaluate.
 */
public abstract sealed class NotEvaluableNetworkException extends OpenMarkovException {

    /** A network whose type is not one of those the algorithm can evaluate. */
    public static final class NotApplicableNetwork extends NotEvaluableNetworkException {
		public NotApplicableNetwork(ProbNet probNet, List<NetworkType> possibleNetworkTypes) {
            this.probNet = probNet;
            this.possibleNetworkTypes = possibleNetworkTypes;
        }
        
        public final ProbNet probNet;
        public final List<NetworkType> possibleNetworkTypes;
    }
	
	/** A network that does not satisfy the constraints the algorithm needs. */
	public static final class UnsatisfiedConstraints extends NotEvaluableNetworkException {
		public UnsatisfiedConstraints(ProbNet probNet, List<PNConstraint> unsatisfiedConstraints) {
            this.probNet = probNet;
            this.unsatisfiedConstraints = unsatisfiedConstraints;
        }
        
        public final ProbNet probNet;
        public final List<PNConstraint> unsatisfiedConstraints;
    }
	
	/**
	 * A network whose uncertainty cannot be sampled, because some columns of probabilities have distributions that
	 * cannot go together.
	 */
	public static final class DistributionsCannotGoTogether extends NotEvaluableNetworkException {
		public DistributionsCannotGoTogether(ProbNet probNet, List<String> wrongColumns) {
            this.networkName = probNet.getName();
            this.wrongColumns = String.join("\n", wrongColumns);
        }
        
        public final String networkName;
        public final String wrongColumns;
    }
	
	/** Some nodes are «Same as previous», but no earlier cycle has a relation for them to copy. */
	public static final class NothingToCopy extends NotEvaluableNetworkException {
		public NothingToCopy(List<Variable> variables) {
            this.nodes = variables.stream().map(variable -> "«" + variable.getName() + "»")
                                  .collect(Collectors.joining(", "));
        }
        
        public final String nodes;
    }
	
	/** The temporal evolution of a variable is asked for in a network that admits only atemporal variables. */
	public static final class VariableIsNotTemporal extends NotEvaluableNetworkException {
		public VariableIsNotTemporal(Variable variable) {
            this.variable = variable;
        }
        
        public final Variable variable;
    }
}

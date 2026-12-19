/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.model.network.potential;

import org.openmarkov.core.expression.ReferencedExpression;
import org.openmarkov.core.exception.InvalidArgumentException;
import org.jetbrains.annotations.Nullable;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.NotSupportedOperationException;
import org.openmarkov.core.expression.VariableExpression;
import org.openmarkov.core.inference.InferenceOptions;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.core.model.network.type.DESNetworkType;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * A GLM potential that applies the exponential link function: the conditioned
 * variable's value is {@code exp(linear_combination)}. Used for modeling rates,
 * counts, and other positive-valued quantities.
 */
public class ExponentialPotential extends GLMPotential {

    /** The sign of the value, which scaling by a negative number changes. */
    private double sign = 1;
    
    public ExponentialPotential(List<Variable> variables, PotentialRole role) {
        super(variables, role);
    }
    
    //	public ExponentialPotential(Variable utilityVariable, List<Variable> variables) {
    //		this(variables, PotentialRole.UTILITY);
    //		this.utilityVariable = utilityVariable;
    //	}
    
    public ExponentialPotential(List<Variable> variables, PotentialRole role, VariableExpression[] covariates,
                                double[] coefficients) {
        super(variables, role, covariates, coefficients);
    }
    
    public ExponentialPotential(ExponentialPotential potential) {
        super(potential);
        this.sign = potential.sign;
    }
    
    /**
     * Returns true if the network is not a discrete-event simulation network and either the
     * potential is a utility potential (role {@code UNSPECIFIED}) or its first variable is numeric.
     */
    public static boolean validate(Node node, List<Variable> variables, PotentialRole role) {
        if (node.getProbNet().getNetworkType() instanceof DESNetworkType) {
            return false;
        }
        return role == PotentialRole.UNSPECIFIED || (!variables.isEmpty() && variables.getFirst().getVariableType()
                == VariableType.NUMERIC
        );
    }
    
    /**
     * Projecting to a generic {@link Potential} is not supported; use the
     * {@code tableProject} methods instead.
     *
     * @throws NotSupportedOperationException always
     */
    @Override
    public Potential project(EvidenceCase evidenceCase) {
        throw new NotSupportedOperationException();
    }
    
    @Override protected TablePotential tableProject(EvidenceCase evidenceCase, InferenceOptions inferenceOptions,
                                                    double[] coefficients, VariableExpression[] covariates, List<Variable> evidencelessVariables,
                                                    Map<Variable, String> variableValues) throws NonProjectablePotentialException.CannotEvaluate, NonProjectablePotentialException.CannotResolveVariable {
        int constantIndex = getConstantIndex(covariates);
        
        List<Variable> projectedPotentialVariables = new ArrayList<>(evidencelessVariables);
        projectedPotentialVariables.addFirst(variables.getFirst());
        TablePotential projectedPotential = new TablePotential(projectedPotentialVariables, role);
        Variable conditionedVariable = getConditionedVariable();
        int numStates = conditionedVariable.getNumStates();
        int parentFirstIndex = (conditionedVariable == projectedPotentialVariables.getFirst()) ? 1 : 0;
        int[] offsets = projectedPotential.getOffsets();
        int[] dimensions = projectedPotential.getDimensions();
        for (int i = 0; i < projectedPotential.getValues().length; i += numStates) {
            // Set the values of variables without evidence
            for (int j = parentFirstIndex; j < projectedPotentialVariables.size(); ++j) {
                Variable variable = projectedPotentialVariables.get(j);
                int index = (i / offsets[j]) % dimensions[j];
                double value = index;
                try {
                    value = Double.parseDouble(variable.getStates()[index].getName());
                } catch (NumberFormatException e) {
                    // ignore
                }
                variableValues.put(variable, ReferencedExpression.toExpression(value));
            }
            double regression = coefficients[constantIndex];
            for (int j = 0; j < coefficients.length; ++j) {
                double covariateValue;
                if (j != constantIndex) {
                    covariateValue = Double.parseDouble(covariates[j].evaluateWith(variableValues));
                        regression += covariateValue * coefficients[j];
                }
            }
            projectedPotential.getValues()[i] = sign * Math.exp(regression);
        }
        return projectedPotential;
    }
    
    @Override
    protected TablePotential tableProject(EvidenceCase evidenceCase, InferenceOptions inferenceOptions, double[] coefficients, String[] covariates, List<Variable> evidencelessVariables, Map<String, String> variableValues) throws NonProjectablePotentialException {
        throw new NonProjectablePotentialException.PotentialCannotBeConvertedToATable(this);
    }
    
    @Override public Potential copy() {
        return new ExponentialPotential(this);
    }
    
    @Override public String toString() {
        return super.toString() + " = Exponential";
    }
    
    /** Multiplies the value of this potential by {@code scale}: its absolute value goes to Constant, its sign apart. */
    @Override public void scalePotential(double scale) {
        int constantIndex = getConstantIndex(covariates);
        if (constantIndex < 0) {
            throw new InvalidArgumentException("covariates",
                    "an exponential potential needs the covariate Constant to be scaled");
        }
        coefficients[constantIndex] += Math.log(Math.abs(scale));
        if (sampledCoefficients != null) {
            sampledCoefficients[constantIndex] += Math.log(Math.abs(scale));
        }
        if (scale < 0) {
            sign = -sign;
        }
    }
    
    @Override public Potential deepCopy(ProbNet copyNet) {
        return super.deepCopy(copyNet);
    }
    
    /** Expression-based potential; variable-name-based, not index-based; returns a copy. */
    @Override
    public Potential reorder(List<Variable> newOrderOfVariables) {
        return copy();
    }

    /** A parent has a reason when one of its states is not named with a number: its value is then its position. */
    @Override public @Nullable String whyStatesCannotBeReordered(Variable variable) {
        return whyTheStatesOfAParentCannotBeReordered(variable);
    }

    /** Returns a copy, unless {@link #whyStatesCannotBeReordered} gives a reason. */
    @Override
    public Potential reorder(Variable variable, State[] newOrder) {
        return copyIfTheStatesCanBeReordered(variable);
    }
    
}

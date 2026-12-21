/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.model.network.potential;

import org.openmarkov.core.expression.ReferencedExpression;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.NotSupportedOperationException;
import org.openmarkov.core.expression.VariableExpression;
import org.openmarkov.core.inference.InferenceOptions;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.core.model.network.potential.plugin.PotentialUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * This class implements a function potential consisting of a GLMPotential
 * with only one covariate with coefficient=1
 *
 * @author carmenyago
 * @version 1.0
 */
public class FunctionPotential extends GLMPotential implements DESSimulablePotential {
    
    /**
     * The default function
     */
    public static final VariableExpression DEFAULT_FUNCTION = new VariableExpression(Collections.emptyList(), "0");
    
    /**
     * The coefficient
     */
    protected static final double COEFFICIENT = 1;
    
    /**
     * Creates a Function potential with the function by default
     *
     * @param variables - list with the node variable and their parents
     * @param role      Potential role
     */
    public FunctionPotential(List<Variable> variables, PotentialRole role) {
        super(variables, role, new VariableExpression[]{DEFAULT_FUNCTION}, new double[]{COEFFICIENT});
    }
    
    /**
     * Creates a Function potential with the function given by {@code function}
     *
     * @param variables - list with the node variable and their parents
     * @param role      - the role of the potential
     * @param function  - A string representing the function
     */
    public FunctionPotential(List<Variable> variables, PotentialRole role, VariableExpression function) {
        super(variables, role, new VariableExpression[]{function}, new double[]{COEFFICIENT});
    }
    
    /**
     * Creates a Function potential equal to {@code potential}
     *
     * @param potential - potential copied
     */
    public FunctionPotential(FunctionPotential potential) {
        super(potential);
    }
    
    /**
     * Returns true if the first variable is numeric or the node is an event node.
     * UNCLEAR--&#62; Should the parents be numeric
     */
    
    public static boolean validate(Node node, List<Variable> variables, PotentialRole role) {
        return (
                !variables.isEmpty() && (variables.get(0).getVariableType() == VariableType.NUMERIC
                        || node.getNodeType() == NodeType.EVENT)
        );
    }
    
    @Override
    public double sampleConditionedVariable(double[] randomNumbers, EvidenceCase parents) throws NonProjectablePotentialException.CannotEvaluate, NonProjectablePotentialException.CannotResolveVariable {
        List<Variable> parentVariables = parents.getVariables();
        Map<Variable, String> variablesMap = new HashMap<>();
        for (Variable parentVariable : parentVariables) {
            variablesMap.put(parentVariable, ReferencedExpression.toExpression(parents.getFinding(parentVariable).getNumericalValue()));
        }
        return Double.parseDouble(this.covariates[0].evaluateWith(variablesMap));
    }
    
    /**
     * Gets the unprocessed function of FunctionPotential
     *
     * @return the function contained in the FunctionPotential
     */
    public VariableExpression getFunction() {
        return covariates[0];
    }
    
    
    public void setFunction(VariableExpression function) {
        setCovariates(new VariableExpression[]{function});
    }
    
    /**
     * Only throws an exception because this potential cannot be projected to a table
     *
     * @throws NonProjectablePotentialException.PotentialCannotBeConvertedToATable always
     */
    @Override
    public @NotNull TablePotential tableProject(EvidenceCase evidenceCase, InferenceOptions inferenceOptions, List<TablePotential> projectedPotentials) throws NonProjectablePotentialException.PotentialCannotBeConvertedToATable {
        throw new NonProjectablePotentialException.PotentialCannotBeConvertedToATable(this);
    }
    
    @Override
    public Potential project(EvidenceCase evidenceCase) {
        throw new NotSupportedOperationException();
    }
    
    /**
     * Only throws an exception because this potential cannot be projected to a table
     *
     * @throws NonProjectablePotentialException.PotentialCannotBeConvertedToATable always
     */
    @Override protected TablePotential tableProject(EvidenceCase evidenceCase, InferenceOptions inferenceOptions,
                                                    double[] coefficients, VariableExpression[] covariates, List<Variable> evidencelessVariables,
                                                    Map<Variable, String> variableValues) throws NonProjectablePotentialException.PotentialCannotBeConvertedToATable {
        throw new NonProjectablePotentialException.PotentialCannotBeConvertedToATable(this);
    }
    
    @Override
    protected TablePotential tableProject(EvidenceCase evidenceCase, InferenceOptions inferenceOptions, double[] coefficients, String[] covariates, List<Variable> evidencelessVariables, Map<String, String> variableValues) throws NonProjectablePotentialException {
        throw new NonProjectablePotentialException.PotentialCannotBeConvertedToATable(this);
    }
    
    @Override public Potential copy() {
        return new FunctionPotential(this);
    }
    
    /** A formula has no Constant: it is the whole expression. */
    @Override public VariableExpression[] getMandatoryCovariatesOfThisPotential() {
        return new VariableExpression[0];
    }

    @Override public void scalePotential(double scale) {
        String scaleString = ReferencedExpression.toExpression(scale);
        covariates[0] = new VariableExpression(this.variables, scaleString + "*(" + this.covariates[0].asStringExpression() + ")");
    }
    
    /**
     * Adds the variable to the new potential. The function does not change
     *
     * @param variable - the variable to be added
     *
     * @return a FunctionPotential with the new variable, or a copy of this one if it already has it
     */
    @Override public Potential addVariable(Variable variable) {
        FunctionPotential newPotential;
        if (!variables.contains(variable)) {
            List<Variable> newVariables = new ArrayList<>(variables);
            newVariables.add(variable);
            newPotential = new FunctionPotential(newVariables, this.role);
            newPotential.setCovariates(covariates);
            newPotential.setCoefficients(new double[]{1});
        } else {
            newPotential = new FunctionPotential(this);
        }
        return newPotential;
    }
    
    /**
     * Removes a variable from FunctionPotential. If the function does not use the variable,
     * the function does not change, otherwise the function is set to its default value
     *
     * @param variable - the variable to be removed
     *
     * @return a FunctionPotential without the variable
     */
    @Override public Potential removeVariable(Variable variable) {
        if (variables.contains(variable)) {
            List<Variable> newVariables = new ArrayList<>(variables);
            newVariables.remove(variable);
            FunctionPotential newPotential;
            if (covariates[0].references().contains(variable)) {
                newPotential = new FunctionPotential(newVariables, this.role);
            } else {
                // The function stays, on the variables that remain
                newPotential = new FunctionPotential(newVariables, this.role,
                        new VariableExpression(newVariables, covariates[0].asStringExpression()));
            }
            newPotential.copyAttributesFrom(this);
            return newPotential;
        }
        return new FunctionPotential(this);
    }
    
    @Override public Potential deepCopy(ProbNet copyNet) {
        return super.deepCopy(copyNet);
    }
    
    @Override public String toString() {
        return covariates[0].toString();
    }
    
    /**
     * Always returns false because there is no uncertainty
     */
    
    @Override public boolean isUncertain() {
        return false;
    }
    
    
    /** Expression-based potential; variable-name-based, not index-based; returns a copy. */
    @Override
    public Potential reorder(List<Variable> newOrderOfVariables) {
        return copy();
    }
    
    /** A parent that the formula names has a reason: the formula takes the position of its state as its value. */
    @Override public @Nullable String whyStatesCannotBeReordered(Variable variable) {
        if (variable.getVariableType() == VariableType.NUMERIC || !covariates[0].references().contains(variable)) {
            return null;
        }
        return "the states of " + variable.getName() + " cannot be put in another order while "
                + getConditionedVariable().getName() + " has a relation of type "
                + PotentialUtils.getPotentialName(getClass()) + " that names " + variable.getName()
                + ", because its formula takes the position of a state as its value, so its result depends on the order"
                + " of the states of " + variable.getName();
    }

    /** Returns a copy, unless {@link #whyStatesCannotBeReordered} gives a reason. */
    @Override
    public Potential reorder(Variable variable, State[] newOrder) {
        return copyIfTheStatesCanBeReordered(variable);
    }
    
}

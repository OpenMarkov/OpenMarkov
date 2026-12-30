/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network.potential;

import org.jetbrains.annotations.NotNull;
import org.openmarkov.core.developmentStaticAnalysis.ToCheck;
import org.openmarkov.core.exception.NotSupportedOperationException;
import org.openmarkov.core.inference.InferenceOptions;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.PartitionedInterval;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.core.model.network.type.DESNetworkType;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * A deterministic potential that assigns probability 1 to a single state (for finite-states
 * variables) or a single numeric value (for numeric/discretized variables). Represents a
 * Dirac delta distribution.
 *
 * @author Manuel Arias
 */
public class DeltaPotential extends Potential implements Projectable, Scalable, DESSimulablePotential {
    
    // state and stateIndex are used for finite states variables
    private State state = null;
    private int stateIndex = -1;
    // numericValue is used for numeric variables
    private double numericValue = Double.NaN;
    
    public DeltaPotential(List<Variable> variables, PotentialRole role, double numericValue) {
        this(variables, role);
        initNumeric(getConditionedVariable(), numericValue);
    }
    
    public DeltaPotential(List<Variable> variables, PotentialRole role, State state) {
        this(variables, role);
        initFiniteStates(getConditionedVariable(), state);
    }
    
    public DeltaPotential(List<Variable> variables, PotentialRole role) {
        super(variables, role);
        // set default values
        Variable conditionedVariable = getConditionedVariable();
        if (conditionedVariable.getVariableType() != VariableType.FINITE_STATES) {
            PartitionedInterval variableDomain = conditionedVariable.getPartitionedInterval();
            double numericValue = variableDomain.isLeftClosed() ?
                    variableDomain.getMin() :
                    variableDomain.getMin() + conditionedVariable.getPrecision();
            initNumeric(conditionedVariable, numericValue);
        } else {
            initFiniteStates(conditionedVariable, conditionedVariable.getStates()[0]);
        }
    }
    
    public DeltaPotential(DeltaPotential potential) {
        super(potential);
        state = potential.state;
        stateIndex = potential.stateIndex;
        numericValue = potential.numericValue;
    }

    /**
     * {@inheritDoc} The value does not depend on the parents, so it is kept with a new one, or without one, instead
     * of a uniform relation (error 99 of the pending list); a link from the node to itself is a parent too. Not for a
     * variable with finite states, whose fixed state with parents is a policy or a uniform relation.
     */
    @Override public Potential addVariable(Variable variable) {
        if (getConditionedVariable().getVariableType() == VariableType.FINITE_STATES
                || variables.subList(1, variables.size()).contains(variable)) {
            return super.addVariable(variable);
        }
        DeltaPotential newPotential = new DeltaPotential(this);
        newPotential.variables.add(variable);
        return newPotential;
    }

    @Override public boolean keepsItsValuesWithALinkToItself() {
        return true;
    }

    /** {@inheritDoc} See {@link #addVariable}. */
    @Override public Potential removeVariable(Variable variable) {
        int parent = variables.lastIndexOf(variable);
        if (parent < 1 || getConditionedVariable().getVariableType() == VariableType.FINITE_STATES) {
            return super.removeVariable(variable);
        }
        DeltaPotential newPotential = new DeltaPotential(this);
        newPotential.variables.remove(parent);
        return newPotential;
    }
    
    /**
     * Returns true in a discrete-event simulation network. In any other network, returns true if
     * there are no parents, if the role is policy, or if the role is conditional probability and
     * the variable of {@code node} is numeric.
     */
    @ToCheck(reasonKind = ToCheck.ReasonKind.PROBABLE_BUG,
            reasonDescription = "The boolean expression might be wrong, as there are no parentheses used.")
    public static boolean validate(Node node, List<Variable> variables, PotentialRole role) {
        if ((node.getProbNet().getNetworkType() instanceof DESNetworkType)) {
            return true;
        }
        return (variables.size() <= 1) //This means it has no parents
                || (role == PotentialRole.POLICY)
                || ((role == PotentialRole.CONDITIONAL_PROBABILITY)
                && (node.getVariable().getVariableType() == VariableType.NUMERIC));
    }
    
    private void initFiniteStates(Variable conditionedVariable, State state) {
        this.state = state;
        stateIndex = conditionedVariable.getStateIndex(state);
    }
    
    private void initNumeric(Variable conditionedVariable, double numericValue) {
        this.numericValue = numericValue;
        if (conditionedVariable.getVariableType() == VariableType.DISCRETIZED || conditionedVariable.getVariableType() == VariableType.EVENT) {
            int index = conditionedVariable.getStateIndex(numericValue);
            this.stateIndex = Math.max(this.stateIndex, index);
        }
    }
    
    /**
     * Projects this delta onto a table potential. When the variable has states or
     * is divided into intervals it returns a table assigning probability 1 to the
     * state, or to the interval of the value, and 0 to the rest (a constant 1 if
     * that variable is already in the evidence); otherwise it returns a constant
     * equal to the value.
     */
    @Override
    public @NotNull TablePotential tableProject(EvidenceCase evidenceCase, InferenceOptions inferenceOptions, List<TablePotential> projectedPotentials) {
        Variable conditionedVariable = getConditionedVariable();
        if (state == null && conditionedVariable.getVariableType() != VariableType.DISCRETIZED) {
            TablePotential projectedPotential = new TablePotential(new ArrayList<>(), PotentialRole.CONDITIONAL_PROBABILITY);
            projectedPotential.getValues()[0] = numericValue;
            return projectedPotential;
        }
        if (evidenceCase != null && evidenceCase.contains(conditionedVariable)) {
            TablePotential projectedPotential = new TablePotential(new ArrayList<>(), PotentialRole.CONDITIONAL_PROBABILITY);
            projectedPotential.getValues()[0] = 1;
            return projectedPotential;
        }
        TablePotential projectedPotential = new TablePotential(Collections.singletonList(conditionedVariable), PotentialRole.CONDITIONAL_PROBABILITY);
        int certainState = certainState();
        for (int i = 0; i < projectedPotential.getValues().length; ++i) {
            projectedPotential.getValues()[i] = (i == certainState) ? 1 : 0;
        }
        return projectedPotential;
    }

    /** Returns the state, or the interval of the value, that has probability 1. */
    private int certainState() {
        return state == null ? getConditionedVariable().getStateIndex(numericValue) : stateIndex;
    }

    /** Returns the state, or the interval of the value, that has probability 1. Not for a variable without states. */
    @Override public int sampleConditionedVariable(Random randomGenerator, Map<Variable, Integer> sampledParents) {
        if (state == null && getConditionedVariable().getVariableType() != VariableType.DISCRETIZED) {
            return super.sampleConditionedVariable(randomGenerator, sampledParents);
        }
        return certainState();
    }

    /** Returns 1 if {@code sampledStateIndexes} gives the variable the state that has probability 1, and 0 if not. */
    @Override public double getProbability(HashMap<Variable, Integer> sampledStateIndexes) {
        return sampledStateIndexes.get(getConditionedVariable()) == certainState() ? 1 : 0;
    }
    
    /** Not supported for this potential; always throws {@link NotSupportedOperationException}. */
    @Override
    public Potential project(EvidenceCase evidenceCase) {
        throw new NotSupportedOperationException();
    }
    
    @Override public Potential copy() {
        return new DeltaPotential(this);
    }
    
    public State getState() {
        return state;
    }
    
    public double getNumericValue() {
        return numericValue;
    }
    
    public int getStateIndex() {
        return stateIndex;
    }
    
    public void setValue(State state) {
        this.state = state;
        stateIndex = getConditionedVariable().getStateIndex(state);
    }
    
    public void setValue(double numericValue) {
        this.numericValue = numericValue;
    }
    
    @Override public String toString() {
        return variables.getFirst().getName() + " = " + (state != null ? state.getName() : numericValue);
    }
    
    @Override public Collection<Finding> getInducedFindings(EvidenceCase evidenceCase) {
        Finding inducedFinding;
        if (getConditionedVariable().getVariableType() == VariableType.FINITE_STATES) {
            inducedFinding = new Finding(getConditionedVariable(), state);
        } else {
            inducedFinding = new Finding(getConditionedVariable(), numericValue);
        }
        return List.of(inducedFinding);
    }
    
    @Override public void scalePotential(double scale) {
        this.numericValue *= scale;
    }
    
    /** Implements {@link Scalable#scale(double)}; delegates to {@link #scalePotential(double)}. */
    @Override public void scale(double factor) {
        scalePotential(factor);
    }
    
    @Override public Potential deepCopy(ProbNet copyNet) {
        DeltaPotential potential = (DeltaPotential) super.deepCopy(copyNet);
        
        potential.numericValue = this.numericValue;
        
        if (this.state != null) {
            potential.setValue(potential.getConditionedVariable().ownState(this.state));
        }
        potential.stateIndex = this.stateIndex;

        return potential;

    }

    /** Besides the variable, the fixed state becomes the one of the new conditioned variable with its name. */
    @Override public void replaceVariable(int position, Variable variable) {
        super.replaceVariable(position, variable);
        if (position == 0 && state != null) {
            state = variable.ownState(state);
        }
    }

    /** Besides the variables, the fixed state becomes the one of the shifted conditioned variable with its name. */
    @Override public void shift(ProbNet probNet, int timeDifference) {
        super.shift(probNet, timeDifference);
        if (state != null) {
            state = getConditionedVariable().ownState(state);
        }
    }
    
    /**
     * Returns a copy of this potential with the variables in the new order.
     * The conditioned variable (first in the list) is always
     * {@code variables.getFirst()} regardless of variable ordering, so the
     * delta state/value is preserved unchanged.
     */
    @Override
    public Potential reorder(List<Variable> newOrderOfVariables) {
        DeltaPotential copy = new DeltaPotential(newOrderOfVariables, role);
        copy.state = this.state;
        copy.stateIndex = this.stateIndex;
        copy.numericValue = this.numericValue;
        copy.properties.putAll(this.properties);
        return copy;
    }
    
    /**
     * Returns a copy of this potential reflecting the new state order of
     * {@code variable}. If {@code variable} is the conditioned variable (a
     * finite-states variable), the stored {@code stateIndex} is remapped to
     * point to the same {@link State} object in the new order. If
     * {@code variable} is a parent, the delta value is independent of parent
     * states, so a plain copy is returned.
     */
    @Override
    public Potential reorder(Variable variable, State[] newOrder) {
        Variable conditioned = getConditionedVariable();
        if (variable == conditioned && state != null) {
            // Find the new index of our state in the reordered array
            int newIndex = -1;
            for (int i = 0; i < newOrder.length; i++) {
                if (newOrder[i] == state) {
                    newIndex = i;
                    break;
                }
            }
            DeltaPotential copy = new DeltaPotential(this);
            copy.stateIndex = newIndex >= 0 ? newIndex : this.stateIndex;
            return copy;
        }
        return copy();
    }
    
    @Override
    public double sampleConditionedVariable(double[] randomNumbers, EvidenceCase parents) {
        return switch (getConditionedVariable().getVariableType()) {
            case FINITE_STATES -> this.stateIndex;
            case DISCRETIZED -> Double.NaN;
            case NUMERIC, EVENT -> this.numericValue;
        };
    }
    
}

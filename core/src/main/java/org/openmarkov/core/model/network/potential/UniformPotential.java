/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network.potential;

import org.jetbrains.annotations.NotNull;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.NotSupportedOperationException;
import org.openmarkov.core.inference.InferenceOptions;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.core.model.network.potential.plugin.PotentialType;
import org.openmarkov.core.model.network.type.DESNetworkType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * A potential that stands for a uniform table of its role (see {@link TablePotential#setUniform()});
 * for a utility or a link restriction it cannot be converted to a table.
 *
 * @author Manuel Arias
 * @version 1.0
 */
@PotentialType(names = "Uniform") public class UniformPotential extends Potential implements Projectable {

    // Attributes
    /**
     * 1 divided by the product of the numbers of states of the variables other than the first, when
     * all the variables are finite-states; otherwise 0.
     */
    private double discreteValue = 0.0;
    
    // Constructors
    public UniformPotential(List<Variable> variables, PotentialRole role) {
        super(variables, role);
        if (allVariablesAreDiscrete(variables)) {
            discreteValue = calculateDiscreteValue(variables);
        }
    }
    
    public UniformPotential(PotentialRole role, Variable... variables) {
        this(toList(variables), role);
    }
    
    public UniformPotential(UniformPotential potential) {
        super(potential);
        // Copied, not recalculated, so that a value set with setDiscreteValue is kept.
        discreteValue = potential.discreteValue;
    }
    
    // Methods
    /**
     * For a conditional probability, a joint probability or a policy, returns a new table with the
     * uniform values of its role (see {@link TablePotential#setUniform()}) over the variables not
     * observed in {@code evidenceCase}; if the first variable is observed, a constant equal to 1
     * divided by its number of states.
     *
     * @throws NonProjectablePotentialException for a utility or a link restriction, and when the first
     *                                          variable is numeric
     */
    @Override
    public @NotNull TablePotential tableProject(EvidenceCase evidenceCase, InferenceOptions inferenceOptions, List<TablePotential> projectedPotentials) throws NonProjectablePotentialException {
        switch (this.role) {
            case LINK_RESTRICTION, UNSPECIFIED -> {
                if (!variables.isEmpty() && variables.getFirst().getDecisionCriterion() != null) {
                    throw new NonProjectablePotentialException.UtilityIsNotDefined(variables.getFirst());
                }
                throw new NonProjectablePotentialException.PotentialCannotBeConvertedToATable(this);
            }
            case CONDITIONAL_PROBABILITY, JOINT_PROBABILITY, POLICY -> {
                Variable conditionedVariable = variables.getFirst();
                boolean isNumeric = conditionedVariable.getVariableType() == VariableType.NUMERIC;
                if (isNumeric) {
                    throw new NonProjectablePotentialException.NumericVariableNeedsAFinding(conditionedVariable);
                }
                if (evidenceCase != null && evidenceCase.contains(conditionedVariable)) {
                    // returns a constant
                    TablePotential projectedPotential = new TablePotential(new ArrayList<>(), role);
                    projectedPotential.getValues()[0] = 1.0 / conditionedVariable.getNumStates();
                    return projectedPotential;
                }
                return createUniformTablePotential(evidenceCase, variables);
            }
        }
        throw new NonProjectablePotentialException.PotentialCannotBeConvertedToATable(this);
    }
    
    /** Not supported for this potential; always throws {@link NotSupportedOperationException}. */
    @Override
    public Potential project(EvidenceCase evidenceCase) {
        throw new NotSupportedOperationException();
    }
    
    private TablePotential createUniformTablePotential(EvidenceCase evidenceCase, List<Variable> vars) {
        List<Variable> potentialVariables = new ArrayList<>(vars);
        // the conditioned variable does not make part of the evidence
        if (evidenceCase != null) {
            potentialVariables.removeAll(evidenceCase.getVariables());
        }
        return new TablePotential(potentialVariables, getPotentialRole());
    }
    
    /**
     * @return {@code true} if all the variables are FINITE_STATES.
     */
    private static boolean allVariablesAreDiscrete(List<Variable> variables) {
        for (Variable variable : variables) {
            if (variable.getVariableType() != VariableType.FINITE_STATES) {
                return false;
            }
        }
        return true;
    }
    
    /**
     * @return 1 / multiplication of the number of states of conditioning
     * variables.
     */
    private static double calculateDiscreteValue(List<Variable> variables) {
        int statesSpace = 1;
        for (int i = 1; i < variables.size(); i++) {
            statesSpace *= variables.get(i).getNumStates();
        }
        return 1 / (double) statesSpace;
    }
    
    public double getDiscreteValue() {
        return discreteValue;
    }
    
    public void setDiscreteValue(double discreteValue) {
        this.discreteValue = discreteValue;
    }
    
    @Override public Potential copy() {
        return new UniformPotential(this);
    }
    
    @Override public int sampleConditionedVariable(Random randomGenerator, Map<Variable, Integer> parentStateIndexes) {
        return randomGenerator.nextInt(variables.getFirst().getNumStates());
    }
    
    @Override public double getProbability(HashMap<Variable, Integer> sampledStateIndexes) {
        return 1.0 / variables.getFirst().getNumStates();
    }

    @Override public String toString() {
        return super.toString() + " = Uniform";
    }
    
    @Override public void scalePotential(double scale) {
    
    }
    
    /**
     * Returns {@code false} in a discrete-event simulation network and {@code true} otherwise.
     */
    public static boolean validate(Node node, List<Variable> variables, PotentialRole role) {
        //11/01/2023 FIXME Provisional; Potential for DESnets
        if ((node.getProbNet().getNetworkType() instanceof DESNetworkType)) return false;
        // TODO
        return true;
    }
    
    @Override public Potential deepCopy(ProbNet copyNet) {
        UniformPotential potential = (UniformPotential) super.deepCopy(copyNet);
        
        potential.setDiscreteValue(this.getDiscreteValue());
        return potential;
        
    }
    
    /** Uniform distribution is order-invariant; returns a copy. */
    @Override
    public Potential reorder(List<Variable> newOrderOfVariables) {
        return copy();
    }

    /** Uniform distribution is order-invariant; returns a copy. */
    @Override
    public Potential reorder(Variable variable, State[] newOrder) {
        return copy();
    }
}

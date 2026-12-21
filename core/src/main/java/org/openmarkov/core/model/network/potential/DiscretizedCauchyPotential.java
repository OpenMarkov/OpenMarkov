/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.model.network.potential;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.NotSupportedOperationException;
import org.openmarkov.core.inference.InferenceOptions;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.core.model.network.potential.plugin.PotentialUtils;
import org.openmarkov.core.model.network.type.DESNetworkType;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * A potential for a finite-states or discretized variable whose probabilities come from a Cauchy
 * distribution, with the median and the scale given by two potentials. For a discretized variable
 * each state takes the probability of its interval; for a finite-states variable, state {@code i}
 * takes the probability of the values between {@code i - 0.5} and {@code i + 0.5}. In both cases
 * the first and the last states reach to infinity.
 */
public class DiscretizedCauchyPotential extends Potential {
    
    private Potential median;
    private Potential scale;
    
    /**
     * Copies {@code potential}; its median and scale are copied only if it is a
     * {@code DiscretizedCauchyPotential}, otherwise they are left {@code null}.
     */
    public DiscretizedCauchyPotential(Potential potential) {
        super(potential);
        
        if (potential instanceof DiscretizedCauchyPotential) {
            median = ((DiscretizedCauchyPotential) potential).getMedian().copy();
            scale = ((DiscretizedCauchyPotential) potential).getScale().copy();
        }
    }
    
    //    public DiscretizedCauchyPotential(Variable utilityVariable,
    //                                      List<Variable> variables) {
    //        super(utilityVariable, variables);
    //        median = getDefaultMedianPotential();
    //        scale = getDefaultScalePotential();
    //    }
    
    public DiscretizedCauchyPotential(DiscretizedCauchyPotential potential) {
        super(potential);
        this.median = potential.getMedian().copy();
        this.scale = potential.getScale().copy();
        
    }
    
    public DiscretizedCauchyPotential(List<Variable> variables, PotentialRole role) {
        super(variables, role);
        
        median = getDefaultMedianPotential();
        scale = getDefaultScalePotential();
    }
    
    /**
     * Returns true if the network is not a discrete-event simulation network, the potential is not
     * a utility potential (role {@code UNSPECIFIED}) and the first variable is not numeric.
     */
    public static boolean validate(Node node, List<Variable> variables, PotentialRole role) {
        if (node.getProbNet().getNetworkType() instanceof DESNetworkType) {
            return false;
        }
        // not a utility potential, only discrete or discretized conditioned variables
        return role != PotentialRole.UNSPECIFIED && !variables.isEmpty()
                && variables.getFirst().getVariableType() != VariableType.NUMERIC;
    }
    
    public Potential getMedian() {
        return median;
    }
    
    public void setMedian(Potential median) {
        this.median = median;
    }
    
    public Potential getScale() {
        return scale;
    }
    
    public void setScale(Potential scale) {
        this.scale = scale;
    }
    
    /**
     * Projects this potential to a table by discretizing a Cauchy distribution: for each parent
     * configuration it builds a {@code CauchyDistribution} from the projected median and scale
     * potentials, whatever the order of their variables, and assigns each conditioned state the probability mass
     * between consecutive thresholds. With a finding on the conditioned variable, only that of its state remains.
     */
    @Override
    public @NotNull TablePotential tableProject(EvidenceCase evidenceCase, InferenceOptions inferenceOptions, List<TablePotential> projectedPotentials) throws NonProjectablePotentialException {
        List<Variable> unobservedParents = parents();
        if (evidenceCase != null) {
            unobservedParents.removeAll(evidenceCase.getVariables());
        }
        List<Variable> tableVariables = new ArrayList<>(unobservedParents);
        tableVariables.addFirst(getConditionedVariable());
        // The table of the conditioned variable, whether or not it has a finding, given the parents without one
        TablePotential table = new TablePotential(tableVariables, role);
        // Project median and scale potentials
        TablePotential projectedMedianPotential = median
                .tableProject(evidenceCase, inferenceOptions, projectedPotentials);
        TablePotential projectedScalePotential = scale
                .tableProject(evidenceCase, inferenceOptions, projectedPotentials);
        
        int numStates = getConditionedVariable().getNumStates();
        int numConfigurations = table.tableSize / numStates;
        // TODO define thresholds
        double[] thresholds = getThresholds();
        for (int configuration = 0; configuration < numConfigurations; configuration++) {
            int configurationIndex = configuration * numStates;
            int[] states = table.getConfiguration(configurationIndex);
            double median = projectedMedianPotential.getValue(tableVariables, states);
            double scale = projectedScalePotential.getValue(tableVariables, states);
            org.apache.commons.math3.distribution.CauchyDistribution dist = new org.apache.commons.math3.distribution.CauchyDistribution(
                    median, scale);
            double lastCdf = 0;
            for (int i = 0; i < numStates - 1; i++) {
                double cdf = dist.cumulativeProbability(thresholds[i]);
                table.getValues()[configurationIndex + i] = cdf - lastCdf;
                lastCdf = cdf;
            }
            // The remaining probability is assigned to the last state
            table.getValues()[configurationIndex + (numStates - 1)] = 1 - lastCdf;
        }
        return table.tableProject(evidenceCase, inferenceOptions, projectedPotentials);
    }
    
    /**
     * Not supported: this potential can only be projected to a table via {@link #tableProject}.
     *
     * @throws NotSupportedOperationException always
     */
    @Override
    public Potential project(EvidenceCase evidenceCase) {
        throw new NotSupportedOperationException();
    }
    
    private double[] getThresholds() {
        Variable conditionedVariable = getConditionedVariable();
        int numStates = conditionedVariable.getNumStates();
        double[] thresholds = new double[numStates];
        if (conditionedVariable.getVariableType() == VariableType.DISCRETIZED) {
            double[] limits = conditionedVariable.getPartitionedInterval().getLimits();
            // Ignore first limit, as it is considered minus infinity
            System.arraycopy(limits, 1, thresholds, 0, numStates);
        } else {
            // Default thresholds
            for (int i = 0; i < numStates; ++i)
                thresholds[i] = i + 0.5;
        }
        return thresholds;
    }
    
    @Override public Potential copy() {
        return new DiscretizedCauchyPotential(this);
    }

    /** @return the variables on which the median and the scale depend */
    private List<Variable> parents() {
        return new ArrayList<>(variables.subList(1, variables.size()));
    }
    
    private Potential getDefaultMedianPotential() {
        TablePotential medianPotential = new TablePotential(parents(), PotentialRole.CONDITIONAL_PROBABILITY);
        Arrays.fill(medianPotential.getValues(), 0);
        return medianPotential;
    }
    
    private Potential getDefaultScalePotential() {
        TablePotential scalePotential = new TablePotential(parents(), PotentialRole.CONDITIONAL_PROBABILITY);
        Arrays.fill(scalePotential.getValues(), 1);
        return scalePotential;
    }
    
    // This methods are not still used as they were not completely implemented in the GUI
/*
    @Override
    public Potential addVariable(Variable variable) {
        variables.add(variable);
        Variable medianVariable = median.getUtilityVariable();
        median = median.addVariable(variable);
        median.setUtilityVariable(medianVariable);
        Variable scaleVariable = scale.getUtilityVariable();
        scale = scale.addVariable(variable);
        scale.setUtilityVariable(scaleVariable);
        return this;
    }

    @Override
    public Potential removeVariable(Variable variable) {
        variables.remove(variable);
        Variable medianVariable = median.getUtilityVariable();
        median = median.removeVariable(variable);
        median.setUtilityVariable(medianVariable);
        Variable scaleVariable = scale.getUtilityVariable();
        scale = scale.removeVariable(variable);
        scale.setUtilityVariable(scaleVariable);
        return this;
    }
*/
    
    @Override public void scalePotential(double scale) {
        throw new NotSupportedOperationException();
    }
    
    @Override public Potential deepCopy(ProbNet copyNet) {
        DiscretizedCauchyPotential potential = (DiscretizedCauchyPotential) super.deepCopy(copyNet);
        potential.median = this.median.deepCopy(copyNet);
        potential.scale = this.scale.deepCopy(copyNet);
        
        return potential;
    }
    
    @Override public void replaceVariable(int position, Variable variable) {
        Variable oldVariable = variables.get(position);
        super.replaceVariable(position, variable);
        median.replaceVariable(oldVariable, variable);
        scale.replaceVariable(oldVariable, variable);
    }
    
    @Override public void replaceNumericVariable(Variable convertedParentVariable) {
        replaceNumericVariablePotentialVariableSet(convertedParentVariable, variables);
        replaceNumericVariablePotentialVariableSet(convertedParentVariable, median.variables);
        replaceNumericVariablePotentialVariableSet(convertedParentVariable, scale.variables);
    }
    
    private static void replaceNumericVariablePotentialVariableSet(Variable convertedParentVariable,
                                                                   List<Variable> potentialVariables) {
        int varIndex = -1;
        for (int i = 0; i < potentialVariables.size(); ++i) {
            if (potentialVariables.get(i).getName().equals(convertedParentVariable.getName())) {
                varIndex = i;
            }
        }
        if (varIndex != -1) {
            potentialVariables.set(varIndex, convertedParentVariable);
        }
    }
    
    /**
     * Returns a copy with the variables in the given order, reordering both the median and the
     * scale potentials accordingly.
     */
    @Override
    public Potential reorder(List<Variable> newOrderOfVariables) {
        DiscretizedCauchyPotential copy = new DiscretizedCauchyPotential(this);
        copy.variables = new ArrayList<>(newOrderOfVariables);
        Potential reorderedMedian = this.median.reorder(newOrderOfVariables);
        copy.median = (reorderedMedian != null) ? reorderedMedian : this.median.copy();
        Potential reorderedScale = this.scale.reorder(newOrderOfVariables);
        copy.scale = (reorderedScale != null) ? reorderedScale : this.scale.copy();
        return copy;
    }

    /**
     * The conditioned variable has a reason: each of its states takes the probability of an interval of numbers, in
     * the order of the states. A parent has the reason of the median or of the scale, when they have one.
     */
    @Override public @Nullable String whyStatesCannotBeReordered(Variable variable) {
        if (variables.indexOf(variable) == 0) {
            return "the states of " + variable.getName() + " cannot be put in another order while it has a relation of"
                    + " type " + PotentialUtils.getPotentialName(getClass()) + ", because that relation gives each"
                    + " state the probability of an interval of numbers, in the order of the states, so its meaning"
                    + " depends on the order of its states";
        }
        String why = this.median.whyStatesCannotBeReordered(variable);
        return (why != null) ? why : this.scale.whyStatesCannotBeReordered(variable);
    }

    /**
     * Returns a copy in which the median and the scale follow the new order of the states of the parent
     * {@code variable}; throws {@link NotSupportedOperationException} with the reason given by
     * {@link #whyStatesCannotBeReordered}.
     */
    @Override
    public Potential reorder(Variable variable, State[] newOrder) {
        String why = whyStatesCannotBeReordered(variable);
        if (why != null) {
            throw new NotSupportedOperationException(why);
        }
        DiscretizedCauchyPotential copy = new DiscretizedCauchyPotential(this);
        Potential reorderedMedian = this.median.reorder(variable, newOrder);
        copy.median = (reorderedMedian != null) ? reorderedMedian : this.median.copy();
        Potential reorderedScale = this.scale.reorder(variable, newOrder);
        copy.scale = (reorderedScale != null) ? reorderedScale : this.scale.copy();
        return copy;
    }
}
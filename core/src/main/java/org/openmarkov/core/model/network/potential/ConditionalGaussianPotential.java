/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.model.network.potential;

import cern.jet.random.Normal;
import cern.jet.random.engine.MersenneTwister;
import cern.jet.random.engine.RandomEngine;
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
 * A potential for a finite-states or discretized variable whose probabilities come from a normal
 * distribution, with the mean and the variance given by two potentials. For a discretized variable
 * each state takes the probability of its interval; for a finite-states variable, state {@code i}
 * takes the probability of the values between {@code i - 0.5} and {@code i + 0.5}. In both cases
 * the first and the last states reach to infinity.
 *
 * @author Manuel Arias
 */
public class ConditionalGaussianPotential extends Potential
        implements Projectable {
    
    private Potential mean;
    private Potential variance;
    
    /**
     * Copies {@code potential}; its mean and variance are copied only if it is a
     * {@code ConditionalGaussianPotential}, otherwise they are left {@code null}.
     */
    public ConditionalGaussianPotential(Potential potential) {
        super(potential);
        
        if (potential instanceof ConditionalGaussianPotential) {
            mean = ((ConditionalGaussianPotential) potential).mean.copy();
            variance = ((ConditionalGaussianPotential) potential).variance.copy();
        }
    }
    
    //	public ConditionalGaussianPotential(Variable utilityVariable,
    //			List<Variable> variables) {
    //		super(utilityVariable, variables);
    //		mean = getDefaultMeanPotential();
    //		variance = getDefaultVariancePotential();
    //	}
    
    public ConditionalGaussianPotential(ConditionalGaussianPotential potential) {
        super(potential);
        this.mean = potential.mean.copy();
        this.variance = potential.variance.copy();
    }
    
    public ConditionalGaussianPotential(List<Variable> variables, PotentialRole role) {
        super(variables, role);
        
        mean = getDefaultMeanPotential();
        variance = getDefaultVariancePotential();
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
    
    public Potential getMean() {
        return mean;
    }
    
    public void setMean(Potential mean) {
        this.mean = mean;
    }
    
    public Potential getVariance() {
        return variance;
    }
    
    public void setVariance(Potential variance) {
        this.variance = variance;
    }
    
    /**
     * Projects this potential to a table by discretizing a normal distribution: for each parent
     * configuration it builds a {@code Normal} distribution from the projected mean and variance
     * potentials and assigns each conditioned state the probability mass between consecutive
     * thresholds.
     */
    @Override
    public @NotNull TablePotential tableProject(EvidenceCase evidenceCase, InferenceOptions inferenceOptions, List<TablePotential> projectedPotentials) throws NonProjectablePotentialException {
        List<Variable> unobservedVariables = new ArrayList<>(variables);
        if (evidenceCase != null) {
            unobservedVariables.removeAll(evidenceCase.getVariables());
        }
        // Create projected potential
        TablePotential projectedPotential = new TablePotential(unobservedVariables, role);
        // If there is no unobserved variables, the resulting potential is constant
        if (unobservedVariables.isEmpty()) {// Projection = constant potential
            // For the time being no utility potentials are supported
            projectedPotential.getValues()[0] = 1.0;
        } else {
            // Project mean and variance potentials
            TablePotential projectedMeanPotential = mean.tableProject(evidenceCase, inferenceOptions, projectedPotentials);
            TablePotential projectedVariancePotential = variance.tableProject(evidenceCase, inferenceOptions, projectedPotentials);
            
            int numConfigurations = projectedMeanPotential.tableSize;
            int numStates = getConditionedVariable().getNumStates();
            // TODO define thresholds
            double[] thresholds = getThresholds();
            // Only the cumulative distribution function is used below, which is deterministic,
            // so a single engine shared by every configuration is enough.
            RandomEngine randomEngine = new MersenneTwister();
            for (int configuration = 0; configuration < numConfigurations; configuration++) {
                int configurationIndex = configuration * numStates;
                double mean = projectedMeanPotential.getValues()[configuration];
                double variance = projectedVariancePotential.getValues()[configuration];
                // Colt's second parameter is the standard deviation, not the variance.
                double standardDeviation = Math.sqrt(variance);
                Normal dist = new Normal(mean, standardDeviation, randomEngine);
                double lastCdf = 0;
                for (int i = 0; i < numStates - 1; i++) {
                    double cdf = dist.cdf(thresholds[i]);
                    projectedPotential.getValues()[configurationIndex + i] = cdf - lastCdf;
                    lastCdf = cdf;
                }
                // The remaining probability is assigned to the last state
                projectedPotential.getValues()[configurationIndex + (numStates - 1)] = 1 - lastCdf;
            }
        }
        return projectedPotential;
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
            for (int i = 0; i < numStates; ++i) {
                thresholds[i] = i + 0.5;
            }
        }
        return thresholds;
    }
    
    @Override public Potential copy() {
        return new ConditionalGaussianPotential(this);
    }

    private Potential getDefaultMeanPotential() {
        // TODO use next line for something or remove it
        // Variable meanVariable = new Variable("Mean");
        List<Variable> meanPotentialVariables = new ArrayList<>(variables);
        // Remove conditioned variable
        // meanPotentialVariables.remove(0);
        return new TablePotential(meanPotentialVariables, PotentialRole.CONDITIONAL_PROBABILITY);
        //return new TablePotential(meanVariable, meanPotentialVariables);
        
    }
    
    private Potential getDefaultVariancePotential() {
        // TODO use next line for something or remove it
        // Variable varianceVariable = new Variable("Variance");
        List<Variable> variancePotentialVariables = new ArrayList<>(variables);
        // Remove conditioned variable
        //variancePotentialVariables.remove(0);
        //TablePotential variancePotential = new TablePotential(varianceVariable, variancePotentialVariables);
        TablePotential variancePotential = new TablePotential(variancePotentialVariables,
                                                              PotentialRole.CONDITIONAL_PROBABILITY);
        // Set the variance to 1 for every configuration
        Arrays.fill(variancePotential.getValues(), 1);
        return variancePotential;
    }
    
    // This methods are not still used as they were not completely implemented in the GUI
    //	@Override
    //	public Potential addVariable(Variable variable) {
    //		variables.add(variable);
    //		//Variable meanVariable = mean.getUtilityVariable();
    //		Variable meanVariable = mean.getVariable(0);
    //		mean = mean.addVariable(variable);
    //		mean.setUtilityVariable(meanVariable);
    //		Variable varianceVariable = variance.getUtilityVariable();
    //		Variable varianceVariable = variance.getVariable(0);
    //		variance = variance.addVariable(variable);
    //		//variance.setUtilityVariable(varianceVariable);
    //		return this;
    //	}
    //
    //	@Override
    //	public Potential removeVariable(Variable variable) {
    //		variables.remove(variable);
    //		//Variable meanVariable = mean.getUtilityVariable();
    //		Variable meanVariable = mean.getVariable(0);
    //		mean = mean.removeVariable(variable);
    //		mean.setUtilityVariable(meanVariable);
    //		Variable varianceVariable = variance.getUtilityVariable();
    //		Variable varianceVariable = variance.getVariable(0);
    //		variance = variance.removeVariable(variable);
    //		//variance.setUtilityVariable(varianceVariable);
    //		return this;
    //	}
    
    @Override public void scalePotential(double scale) {
        throw new NotSupportedOperationException();
        
    }
    
    @Override public Potential deepCopy(ProbNet copyNet) {
        ConditionalGaussianPotential potential = (ConditionalGaussianPotential) super.deepCopy(copyNet);
        potential.mean = this.mean.deepCopy(copyNet);
        potential.variance = this.variance.deepCopy(copyNet);
        
        return potential;
    }
    
    @Override public void replaceVariable(int position, Variable variable) {
        Variable oldVariable = variables.get(position);
        super.replaceVariable(position, variable);
        mean.replaceVariable(oldVariable, variable);
        variance.replaceVariable(oldVariable, variable);
    }
    
    /**
     * Returns a copy with the variables in the given order, reordering both the mean and the
     * variance potentials accordingly.
     */
    @Override
    public Potential reorder(List<Variable> newOrderOfVariables) {
        ConditionalGaussianPotential copy = new ConditionalGaussianPotential(this);
        copy.variables = new ArrayList<>(newOrderOfVariables);
        Potential reorderedMean = this.mean.reorder(newOrderOfVariables);
        copy.mean = (reorderedMean != null) ? reorderedMean : this.mean.copy();
        Potential reorderedVariance = this.variance.reorder(newOrderOfVariables);
        copy.variance = (reorderedVariance != null) ? reorderedVariance : this.variance.copy();
        return copy;
    }

    /**
     * The conditioned variable has a reason: each of its states takes the probability of an interval of numbers, in
     * the order of the states. A parent has the reason of the mean or of the variance, when they have one.
     */
    @Override public @Nullable String whyStatesCannotBeReordered(Variable variable) {
        if (variables.indexOf(variable) == 0) {
            return "the states of " + variable.getName() + " cannot be put in another order while it has a relation of"
                    + " type " + PotentialUtils.getPotentialName(getClass()) + ", because that relation gives each"
                    + " state the probability of an interval of numbers, in the order of the states, so its meaning"
                    + " depends on the order of its states";
        }
        String why = this.mean.whyStatesCannotBeReordered(variable);
        return (why != null) ? why : this.variance.whyStatesCannotBeReordered(variable);
    }

    /**
     * Returns a copy in which the mean and the variance follow the new order of the states of the parent
     * {@code variable}; throws {@link NotSupportedOperationException} with the reason given by
     * {@link #whyStatesCannotBeReordered}.
     */
    @Override
    public Potential reorder(Variable variable, State[] newOrder) {
        String why = whyStatesCannotBeReordered(variable);
        if (why != null) {
            throw new NotSupportedOperationException(why);
        }
        ConditionalGaussianPotential copy = new ConditionalGaussianPotential(this);
        Potential reorderedMean = this.mean.reorder(variable, newOrder);
        copy.mean = (reorderedMean != null) ? reorderedMean : this.mean.copy();
        Potential reorderedVariance = this.variance.reorder(variable, newOrder);
        copy.variance = (reorderedVariance != null) ? reorderedVariance : this.variance.copy();
        return copy;
    }
    
}

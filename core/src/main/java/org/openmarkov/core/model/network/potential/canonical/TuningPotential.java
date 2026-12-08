/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network.potential.canonical;

import org.openmarkov.core.exception.InvalidArgumentException;
import org.openmarkov.core.exception.UnrecoverableException;
import org.openmarkov.core.exception.NotSupportedOperationException;
import org.openmarkov.core.model.network.*;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.UniformPotential;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Implements the tuning canonical model, first designed for its use in the
 * Optifox project. It is limited to variables with only 3 possible values. Each
 * auxiliary variable, the leak included, counts -1, 0 or +1 for its state 0, 1 or 2,
 * and the child takes state 0, 1 or 2 when the sum is negative, zero or positive.
 *
 * @author Iñigo
 * @author Manuel Arias
 */
public class TuningPotential extends ICIPotential {
    /**
     * The canonical model is limited to a child and parents with only three states
     */
    private static final int NUM_STATES = 3;
    
    /**
     * Constructor for TuningPotential; throws {@link UnrecoverableException} when a variable does not have three
     * states.
     *
     * @param variables the conditioned variable followed by its parents
     */
    public TuningPotential(List<Variable> variables) {
        super(ICIModelType.TUNING, checkedVariables(variables));
    }
    
    /**
     * Answers the variables, or refuses them if any has a number of states other than the one this
     * model is written for.
     */
    private static List<Variable> checkedVariables(List<Variable> variables) {
        for (Variable variable : variables) {
            if (variable.getNumStates() != NUM_STATES) {
                throw new UnrecoverableException(new InvalidArgumentException(variable, "variables",
                        "the tuning model needs variables of " + NUM_STATES + " states, and "
                                + variable.getName() + " has " + variable.getNumStates()));
            }
        }
        return variables;
    }
    
    public TuningPotential(TuningPotential tuningPotential) {
        super(tuningPotential);
    }
    
    public TuningPotential(Variable... variables) {
        this(toList(variables));
    }
    
    /**
     * Returns if an instance of a certain Potential type makes sense given the variables and the potential role:
     * as {@link ICIPotential#validate} decides, and with three states in every variable.
     */
    public static boolean validate(Node node, List<Variable> variables, PotentialRole role) {
        return ICIPotential.validate(node, variables, role)
                && variables.stream().allMatch(variable -> variable.getNumStates() == NUM_STATES);
    }
    
    /** Always throws {@link NotSupportedOperationException}. */
    @Override
    public Potential project(EvidenceCase evidenceCase) {
        throw new NotSupportedOperationException();
    }
    
    /**
     * @return the two lengths the parameters of a parent can have: 4, the numbers its table is built from, or the
     * size of the whole table
     */
    @Override public int[] noisyParametersSizes(Variable parent) {
        return new int[]{4, super.noisyParametersSizes(parent)[0]};
    }

    /**
     * Sets the parameters of a parent, either the whole table -the child's states by the parent's-
     * or the four numbers it is built from, in this order:
     * c<sub><i>i</i></sub><sup>++</sup>, c<sub><i>i</i></sub><sup>+-</sup>,
     * c<sub><i>i</i></sub><sup>-+</sup>, c<sub><i>i</i></sub><sup>--</sup>
     *
     * @param parameters the whole table, or those four numbers
     */
    // The 3x3 noisy table holds P(Z | X) column by column, one column per state
    // of the parent: x=- (values[0..2]), x=0 (values[3..5]) and x=+ (values[6..8]).
    @Override public void setNoisyParameters(Variable parent, double[] parameters) {
        double[] values;
        if (parameters.length == 4) {
            // Construct table given the parameters
            values = new double[9];
            values[0] = parameters[3]; // c--
            values[1] = 1 - parameters[2] - parameters[3]; // 1 - c-+ - c--
            values[2] = parameters[2]; // c-+
            values[3] = 0.0;
            values[4] = 1.0;
            values[5] = 0.0;
            values[6] = parameters[1]; // c+-
            values[7] = 1 - parameters[0] - parameters[1]; // 1 - c++ - c+-
            values[8] = parameters[0]; // c++
        } else if (parameters.length == 9) {
            values = parameters;
        } else {
            throw new UnrecoverableException(new InvalidArgumentException(
                    Arrays.stream(parameters).boxed().toList(),
                    "parameters",
                    "Parameters' size must be either 4 or 9"));
        }
        super.setNoisyParameters(parent, values);
    }
    
    /**
     * Creates a table potential to compute the outcome of the f(tuning)
     * function
     *
     * @return a TablePotential containing the probabilities of the tuning function
     */
    @Override public TablePotential getFFunctionPotential() {
        // Build the list of variables: child node first, z variables
        List<Variable> tuningFunctionVariables = new ArrayList<>(getAuxiliaryVariables());
        tuningFunctionVariables.add(0, variables.get(0));
        tuningFunctionVariables.add(getLeakyVariable());
        TablePotential tablePotential = new TablePotential(tuningFunctionVariables, role);
        int numParents = tuningFunctionVariables.size() - 1;
        // Set the values for the deterministic tuning function
        for (int i = 0; i < tablePotential.getValues().length; i += NUM_STATES) {
            int index = i / NUM_STATES;
            int netNumIncr = 0;
            for (int j = 0; j < numParents; ++j) {
                // netNumIncr = -1 if v-, netNumIncr = 0 if v0, netNumIncr = 1
                // if v+
                netNumIncr += (index % NUM_STATES) - 1;
                index /= NUM_STATES;
            }
            // tuning function
            tablePotential.getValues()[i] = (netNumIncr < 0) ? 1.0 : 0.0;
            tablePotential.getValues()[i + 1] = (netNumIncr == 0) ? 1.0 : 0.0;
            tablePotential.getValues()[i + 2] = (netNumIncr > 0) ? 1.0 : 0.0;
        }
        return tablePotential;
    }
    
    @Override public double[] getDefaultLeakyParameters(int numStates) {
        double[] leakyParameters = new double[numStates];
        leakyParameters[numStates / 2] = 1.0;
        return leakyParameters;
    }
    
    @Override public Potential copy() {
        return new TuningPotential(this);
    }
    
    /**
     * Returns the model with {@code newVariable} as a new parent, or a uniform potential with the comment, the criterion
     * and the properties of this one when {@code newVariable} does not have three states.
     */
    @Override public Potential addVariable(Variable newVariable) {
        List<Variable> newVariables = new ArrayList<>(variables);
        newVariables.add(newVariable);
        if (newVariable.getNumStates() != NUM_STATES) {
            Potential uniform = new UniformPotential(newVariables, role);
            uniform.copyAttributesFrom(this);
            return uniform;
        }
        TuningPotential newICIPotential = new TuningPotential(newVariables);
        
        for (int i = 1; i < variables.size(); i++) {
            double[] noisyParameters = this.getNoisyParameters(variables.get(i));
            newICIPotential.setNoisyParameters(variables.get(i), noisyParameters.clone());
        }
        Variable conditionedVariable = variables.get(0);
        double[] noisyParameters = ICIPotential.initializeNoisyParameters(conditionedVariable, newVariable);
        newICIPotential.setNoisyParameters(newVariable, noisyParameters);
        
        newICIPotential.setLeakyParameters(getLeakyParameters().clone());
        newICIPotential.copyAttributesFrom(this);
        return newICIPotential;
    }
    
    @Override public Potential removeVariable(Variable variable) {
        ArrayList<Variable> newVariables = new ArrayList<>();
        for (int i = 0; i < variables.size(); i++) {
            if (variable != variables.get(i)) {
                newVariables.add(variables.get(i));
            }
        }
        
        TuningPotential newICIPotential = new TuningPotential(newVariables);
        
        for (int i = 1; i < newVariables.size(); i++) {
            double[] noisyParameters = this.getNoisyParameters(newVariables.get(i));
            newICIPotential.setNoisyParameters(newVariables.get(i), noisyParameters.clone());
        }
        newICIPotential.setLeakyParameters(getLeakyParameters().clone());
        newICIPotential.copyAttributesFrom(this);
        if (newVariables.size() == 1) {
            UniformPotential uniform = new UniformPotential(newVariables, newICIPotential.role);
            uniform.copyAttributesFrom(this);
            return uniform;
        }
        return newICIPotential;
    }
    
    @Override protected int computeFFunction(int[] parentStates) {
        int netNumIncr = 0;
        for (int parentState : parentStates) {
            netNumIncr += parentState - 1;
        }
        int resultingState = 1;
        if (netNumIncr > 0) {
            resultingState = 2;
        } else if (netNumIncr < 0) {
            resultingState = 0;
        }
        return resultingState;
    }
    
    @Override public boolean isUncertain() {
        return false;
    }
    
    @Override public void scalePotential(double scale) {
        throw new NotSupportedOperationException();
    }
    
    @Override public Potential deepCopy(ProbNet copyNet) {
        return super.deepCopy(copyNet);
    }
    
    // reorder(List<Variable>) and reorder(Variable, State[]) are inherited from ICIPotential
}

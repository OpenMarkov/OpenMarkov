/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network.potential;

import org.jetbrains.annotations.NotNull;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.expression.VariableExpression;
import org.openmarkov.core.inference.InferenceOptions;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.core.model.network.modelUncertainty.UncertainValue;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * A table potential whose cells contain symbolic function expressions ({@link VariableExpression})
 * rather than plain numeric values. Each cell can hold a formula referencing numeric parent
 * variables, enabling conditional probability tables that depend on continuous parameters.
 * Extends {@link UncertainTablePotential} and is used as the internal storage for
 * {@link AugmentedProbTablePotential} and {@link UnivariateDistrPotential}.
 *
 * @author Manuel Arias
 */
public class AugmentedProbTable extends UncertainTablePotential {
    
    private VariableExpression[] functionValues;
    
    /*Note should be discrete variables*/
    /**
     * Creates a table whose cells all hold the constant {@code 1/n}, where {@code n} is the number of
     * states of the first variable; with no variables, the only cell is {@code null}.
     */
    @SuppressWarnings("ThrowInsideCatchBlockWhichIgnoresCaughtException")
    public AugmentedProbTable(List<Variable> stateVariables, PotentialRole role) {
        super(stateVariables, role);
        int numVariables = (stateVariables != null) ? stateVariables.size() : 0;
        if (numVariables != 0) {
            // Number of states of each variable
            dimensions = calculateDimensions(stateVariables);
            // TODO Remove the comment or use it.
/*			int cellsInRow = 1;
			for (int i = 1; i < dimensions.length; i++) {
				cellsInRow *= dimensions[i];
			}*/
            offsets = calculateOffsets(dimensions);
            tableSize = computeTableSize(stateVariables);
            try {
                functionValues = new VariableExpression[tableSize];
                // Get  public int getPosition(int[] coordinates)
                var defaultFunction = new VariableExpression(Collections.emptyList(), String.valueOf(1.0 / variables.getFirst()
                                                                                                                    .getNumStates()));
                Arrays.fill(functionValues, defaultFunction);
                /*
                int increment = variables.getFirst().getNumStates();
                for (int i = 0; i < tableSize; i++) {
                    functionValues[i] = COMPLEMENT_FUNCTION;
                }
                for (int i = 0; i < tableSize; i += increment) {
                    functionValues[i] = DEFAULT_FUNCTION;
                }
                */
                
            } catch (NegativeArraySizeException e) {
                throw new IllegalArgumentException("Negative table size: " + tableSize, e);
            }
        } else {// In this case the potential is a constant
            tableSize = 1;
            setFunctionValues(new VariableExpression[tableSize]);
            offsets = new int[0];
        }
    }
    
    public AugmentedProbTable(List<Variable> stateVariables, PotentialRole role, VariableExpression[] functionValues) {
        this(stateVariables, role);
        this.functionValues = functionValues;
    }
    
    /**
     * Creates a potential on {@code table}, which is kept, not copied, as in a projected potential.
     *
     * @param table           Cells of the table.
     * @param initialPosition First position in {@code table} (used in projected
     *                        potentials).
     * @param offsets         Offsets of the variables.
     * @param dimensions      Number of states of each variable.
     */
    private AugmentedProbTable(List<Variable> stateVariables, PotentialRole role, VariableExpression[] table, int initialPosition,
                           int[] offsets, int[] dimensions) {
        super(stateVariables, role);
        this.setFunctionValues(table);
        this.initialPosition = initialPosition;
        this.offsets = offsets;
        this.dimensions = dimensions;
        tableSize = computeTableSize(stateVariables);
    }
    
    public AugmentedProbTable(AugmentedProbTable potential) {
        super(potential);  // UncertainTablePotential(UncertainTablePotential)
        this.initialPosition = potential.getInitialPosition();
        this.offsets = potential.getOffsets();
        this.dimensions = potential.getDimensions();
        tableSize = potential.tableSize;
        //UNCLEAR Clones??
        setFunctionValues(potential.getFunctionValues().clone());
    }
    
    /**
     * Returns true if the variable of {@code node} is finite-states or discretized and some variable
     * of {@code variables} other than the first is numeric.
     */
    public static boolean validate(Node node, List<Variable> variables, PotentialRole role) {
        VariableType variableType = node.getVariable().getVariableType();
        if (!(variableType == VariableType.FINITE_STATES || variableType == VariableType.DISCRETIZED)) {
            return false;
        }
        return variables.stream()
                        .skip(1)
                        .anyMatch(variable -> variable.getVariableType() == VariableType.NUMERIC);
    }
    
    /*******
     * Assigns a function to the cell given by the state indices of a set of variables.
     * Variables that are not in this potential are ignored; those of the potential
     * that are missing from {@code variables} are taken in their first state.
     *
     * @param statesIndexes state index of each variable of {@code variables}
     * @param function value to be assigned
     */
    public void setValue(List<Variable> variables, int[] statesIndexes, VariableExpression function) {
        int position = 0;
        for (int i = 0; i < variables.size(); i++) {
            Variable variable = variables.get(i);
            int indexVariable = this.variables.indexOf(variable);
            if (indexVariable != -1) {
                position += offsets[indexVariable] * statesIndexes[i];
            }
        }
        getFunctionValues()[position] = function;
    }
    
    /**
     * Given a set of variables and a set of corresponding states indices, gets
     * the corresponding function in the table. Variables that are not in this
     * potential are ignored; those of the potential that are missing from
     * {@code stateVariables} are taken in their first state.
     *
     * @param statesIndices  state index of each variable of {@code stateVariables}
     */
    public VariableExpression getFunctionValue(List<Variable> stateVariables, int[] statesIndices) {
        int position = 0;
        for (int i = 0; i < stateVariables.size(); i++) {
            Variable variable = stateVariables.get(i);
            int indexVariable = this.variables.indexOf(variable);
            if (indexVariable != -1) {
                position += offsets[indexVariable] * statesIndices[i];
            }
        }
        return getFunctionValues()[position];
    }
    
    /**
     * @return : Table containing the values of the
     * potential.
     */
    public VariableExpression[] getFunctionValues() {
        return functionValues;
    }
    
    /** Writes the functions of the cells on {@code newVariable} wherever they were written on {@code oldVariable}. */
    public void replaceVariableInFunctions(Variable oldVariable, Variable newVariable) {
        replaceVariablesInFunctions(Map.of(oldVariable, newVariable));
    }

    /** Writes the functions of the cells on the values of {@code replacements} wherever they were written on its keys, all at once. */
    public void replaceVariablesInFunctions(Map<Variable, Variable> replacements) {
        VariableExpression[] replaced = new VariableExpression[functionValues.length];
        for (int i = 0; i < functionValues.length; i++) {
            replaced[i] = functionValues[i] == null ? null : functionValues[i].replacing(replacements);
        }
        functionValues = replaced;
    }
    
    public void setFunctionValues(VariableExpression[] functionValues) {
        this.functionValues = functionValues;
    }
    
    // Methods
    
    @Override public boolean equals(Object arg0) {
        boolean isEqual = super.equals(arg0) && arg0 instanceof TablePotential;
        if (isEqual) {
            double[] otherValues = ((TablePotential) arg0).getValues();
            double[] myValues = getValues();
            if (myValues.length == otherValues.length) {
                for (int i = 0; i < myValues.length; i++) {
                    isEqual &= myValues[i] == otherValues[i];
                }
            } else {
                isEqual = false;
            }
        }
        return isEqual;
    }
    
    /** Always throws: the cells hold expressions, not numbers. */
    @Override
    public @NotNull TablePotential tableProject(EvidenceCase evidenceCase, InferenceOptions inferenceOptions, List<TablePotential> alreadyProjectedPotentials) throws NonProjectablePotentialException.PotentialCannotBeConvertedToATable {
        throw new NonProjectablePotentialException.PotentialCannotBeConvertedToATable(this);
    }
    
    @Override public AugmentedProbTable copy() {
        return new AugmentedProbTable(this);
    }
    
    @Override public boolean isUncertain() {
        return false;
    }
    
    /** Does nothing. */
    @Override public void scalePotential(double scale) {
    }
    
    
    /**
     * Returns a copy with the variables in the given order: the expression, the number and the uncertainty of each
     * cell go with its configuration.
     */
    @Override
    public AugmentedProbTable reorder(List<Variable> newOrderOfVariables) {
        AugmentedProbTable newPotential = new AugmentedProbTable(newOrderOfVariables, getPotentialRole());
        int[] accOffsets = getAccumulatedOffsets(newOrderOfVariables);
        int[] potentialPositions = new int[getNumVariables()];
        int[] potentialDimensions = getDimensions();
        VariableExpression[] valuesOrigPotential = getFunctionValues();
        VariableExpression[] valuesNewPotential = newPotential.getFunctionValues();
        double[] numbers = getValues();
        double[] newNumbers = newPotential.getValues();
        UncertainValue[] uncertainty = uncertainValues;
        UncertainValue[] newUncertainty = (uncertainty == null) ? null : new UncertainValue[uncertainty.length];
        newPotential.uncertainValues = newUncertainty;
        
        int copyTablePosition = 0;
        int numVariables = newOrderOfVariables.size();
        int incrementedVariable, i;
        for (i = 0; i < valuesOrigPotential.length - 1; i++) {
            valuesNewPotential[copyTablePosition] = valuesOrigPotential[i];
            newNumbers[copyTablePosition] = numbers[i];
            if (newUncertainty != null) {
                newUncertainty[copyTablePosition] = uncertainty[i];
            }
            
            for (incrementedVariable = 0; incrementedVariable < numVariables; incrementedVariable++) {
                potentialPositions[incrementedVariable]++;
                if (potentialPositions[incrementedVariable] == potentialDimensions[incrementedVariable]) {
                    potentialPositions[incrementedVariable] = 0;
                } else {
                    break;
                }
            }
            copyTablePosition += accOffsets[incrementedVariable];
        }
        valuesNewPotential[copyTablePosition] = valuesOrigPotential[i];
        newNumbers[copyTablePosition] = numbers[i];
        if (newUncertainty != null) {
            newUncertainty[copyTablePosition] = uncertainty[i];
        }
        newPotential.properties.putAll(properties);
        return newPotential;
    }

    /**
     * Returns a copy with the states of {@code variable} in the new order: the expression, the number and the
     * uncertainty of each cell go with its state.
     */
    @Override
    public AugmentedProbTable reorder(Variable variable, State[] newOrder) {
        AugmentedProbTable copyPotential = new AugmentedProbTable(this);
        int variableIndex = variables.indexOf(variable);
        if (variableIndex < 0) {
            return copyPotential;
        }
        VariableExpression[] orig = functionValues;
        VariableExpression[] copy = copyPotential.getFunctionValues();
        double[] numbers = getValues();
        double[] copyOfNumbers = copyPotential.getValues();
        UncertainValue[] copyOfUncertainty = copyPotential.uncertainValues;
        UncertainValue[] uncertainty = (copyOfUncertainty == null) ? null : copyOfUncertainty.clone();
        int offset = offsets[variableIndex];
        State[] oldOrder = variable.getStates();
        int[] displacements = new int[newOrder.length];
        for (int i = 0; i < newOrder.length; ++i) {
            for (int j = 0; j < oldOrder.length; j++) {
                if (oldOrder[i] == newOrder[j]) {
                    displacements[i] = j - i;
                    break;
                }
            }
        }
        for (int i = 0; i < orig.length; i++) {
            int indexOfState = (i / offset) % variable.getNumStates();
            int newIndex = i + (displacements[indexOfState] * offset);
            copy[newIndex] = orig[i];
            copyOfNumbers[newIndex] = numbers[i];
            if (uncertainty != null) {
                copyOfUncertainty[newIndex] = uncertainty[i];
            }
        }
        return copyPotential;
    }


}

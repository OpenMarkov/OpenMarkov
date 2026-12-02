/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.action;

import org.openmarkov.core.expression.ReferencedExpression;
import org.jetbrains.annotations.Nullable;
import org.openmarkov.core.action.core.PotentialChangeEdit;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.UnreachableException;
import org.openmarkov.core.expression.VariableExpression;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.Util;
import org.openmarkov.core.model.network.modelUncertainty.ProbDensFunction;
import org.openmarkov.core.model.network.modelUncertainty.ProbDensFunctionManager;
import org.openmarkov.core.model.network.potential.AugmentedProbTable;
import org.openmarkov.core.model.network.potential.AugmentedProbTablePotential;
import org.openmarkov.core.model.network.potential.UnivariateDistrPotential;
import org.openmarkov.gui.component.PotentialsTablePanelOperations;

import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

import static org.openmarkov.core.expression.VariableExpression.Common.COMPLEMENT;

/**
 * Edit that replaces the potential of a node, an {@link AugmentedProbTablePotential} or a
 * {@link UnivariateDistrPotential}, with a changed copy: one expression of its table changed, or, for a
 * {@code UnivariateDistrPotential}, another distribution.
 *
 * @author carmenyago
 * @version 1.1 22/05/2017 Changed into AugmentedPotentialValueEdit: now is the edit for all the AugmentedPotentials
 */
@SuppressWarnings("serial") public class AugmentedPotentialValueEdit extends PotentialChangeEdit {
    /**
     * The column of the edited cell in the table
     */
    private int col;
    /**
     * The row of the edited cell in the table
     */
    private int row;
    
    /**
     * The position of the edited expression in the table, or -1 when the edit changes the distribution
     */
    private int indexSelected;
    
    
    /**
     * The changed copy, when the potential is an AugmentedProbTablePotential
     */
    private AugmentedProbTablePotential newAugmentedProbTablePotential;
    /**
     * The potential before the edit, when it is an AugmentedProbTablePotential
     */
    private AugmentedProbTablePotential oldAugmentedProbTablePotential;
    
    /**
     * The changed copy, when the potential is a UnivariateDistrPotential
     */
    private UnivariateDistrPotential newUnivariateDistrPotential;
    /**
     * The potential before the edit, when it is a UnivariateDistrPotential
     */
    private UnivariateDistrPotential oldUnivariateDistrPotential;
    
    /**
     * Pseudo-util class with common operations used  in potential tables
     */
    private PotentialsTablePanelOperations tablePotentialsPanelOperations;
    
    /**
     * The table of expressions of the changed copy
     */
    private AugmentedProbTable newAugmentedProbTable;
    private VariableExpression[] newAugmentedValues;
    
    private final Node node;
    
    // Constructor
    
    /**
     * Creates an edit that writes {@code newValue} in the cell at {@code row} and {@code col} of the table of the
     * potential of the node, which must be an {@link AugmentedProbTablePotential} or a
     * {@link UnivariateDistrPotential}. In an {@code AugmentedProbTablePotential} a constant outside [0, 1] is moved
     * to the nearest end, and the other cells of the column change: when the new expression is not a constant, they
     * all become {@code Complement}; when it is, those that are not constants become {@code Complement} and the
     * constants are changed, one after another, to make the constants of the column sum to 1.
     *
     * @param node     the node to be edited
     * @param newValue the new value
     * @param col      the column in the edited table
     * @param row      the row in the edited table
     * @param priorityList the positions of the column in the order they were edited; among the constants, plain
     *                     numbers change before constant functions and, between two of the same kind, the one that
     *                     is not in this list, or is earlier in it, changes first
     */
    public AugmentedPotentialValueEdit(Node node, VariableExpression newValue, int row, int col, List<Integer> priorityList) {
        super(node, null, null);
        boolean isAugmentedProbTablePotential = false;
        
        this.node = node;
        oldPotential = node.getPotential();
        if (oldPotential instanceof AugmentedProbTablePotential oldAugmentedPotential) {
            oldAugmentedProbTablePotential = oldAugmentedPotential;
            newAugmentedProbTablePotential = new AugmentedProbTablePotential(oldAugmentedProbTablePotential);
            newPotential = newAugmentedProbTablePotential;
            newAugmentedProbTable = newAugmentedProbTablePotential.getAugmentedProbTable();
            newAugmentedValues = newAugmentedProbTable.getFunctionValues();
            isAugmentedProbTablePotential = true;
        } else {
            oldUnivariateDistrPotential = (UnivariateDistrPotential) oldPotential;
            newUnivariateDistrPotential = new UnivariateDistrPotential(oldUnivariateDistrPotential);
            newPotential = newUnivariateDistrPotential;
            newAugmentedProbTable = newUnivariateDistrPotential.getAugmentedProbTable();
            newAugmentedValues = newAugmentedProbTable.getFunctionValues();
        }
        this.row = row;
        this.col = col;
        this.tablePotentialsPanelOperations = new PotentialsTablePanelOperations();
        this.setIndexSelected(PotentialsTablePanelOperations.calculateLastEditableRow(newAugmentedProbTable) - row);
        
        this.indexSelected = PotentialsTablePanelOperations.getPotentialIndex(row, col, newAugmentedProbTable);
        //Adapts the other cells of the column to the new value
        if (isAugmentedProbTablePotential) {
            int firstEditableRow = PotentialsTablePanelOperations.calculateFirstEditableRow(newAugmentedProbTable);
            int lastEditableRow = PotentialsTablePanelOperations.calculateLastEditableRow(newAugmentedProbTable);
            
            newAugmentedValues[indexSelected] = newValue;
            
            @Nullable Double newConstantValue = null;
            try {
                newConstantValue = Double.valueOf(newAugmentedValues[indexSelected].evaluateWith(Collections.emptyMap()));
                if (newConstantValue > 1 || newConstantValue < 0) {
                    newConstantValue = Math.clamp(newConstantValue, 0.0, 1.0);
                    newAugmentedValues[indexSelected] = new VariableExpression(Collections.emptyList(), ReferencedExpression.toExpression(newConstantValue));
                    newValue = newAugmentedValues[indexSelected];
                }
            } catch (NonProjectablePotentialException.CannotEvaluate |
                     NonProjectablePotentialException.CannotResolveVariable e) {
                newConstantValue = null;
            }
            
            int tableRowOffset = newAugmentedProbTable.getNumVariables() - 1;
            var unmodifiableIndex = row - tableRowOffset;
            
            var valuesOfColumn = IntStream.rangeClosed(firstEditableRow, lastEditableRow)
                                          .mapToObj(r -> newAugmentedValues[PotentialsTablePanelOperations.getPotentialIndex(r, col, newAugmentedProbTable)])
                                          .toArray(VariableExpression[]::new);
            
            var modifiableIndexes = IntStream.range(0, valuesOfColumn.length)
                                             .filter(i -> i != unmodifiableIndex)
                                             .boxed()
                                             .toList();
            
            if (newConstantValue == null) {
                //Turns every other values to Complement.
                for (int index : modifiableIndexes) {
                    valuesOfColumn[index] = COMPLEMENT;
                }
            } else {
                
                var numericModifiableIndexes = modifiableIndexes
                        .stream()
                        .filter(index -> valuesOfColumn[index].isEvaluable(Collections.emptyMap()))
                        .sorted(Comparator.reverseOrder())
                        // Orders values so cells with numbers are first, while cells with constant functions such as
                        // "abs(0.2)" go last.
                        .sorted((index1, index2) -> {
                            Double value1 = null;
                            Double value2 = null;
                            try {
                                value1 = Double.valueOf(valuesOfColumn[index1].asStringExpression().trim());
                            } catch (NumberFormatException _) {
                                value1 = null;
                            }
                            try {
                                value2 = Double.valueOf(valuesOfColumn[index2].asStringExpression().trim());
                            } catch (NumberFormatException _) {
                                value2 = null;
                            }
                            if ((value1 == null && value2 == null) || (value1 != null && value2 != null)) {
                                int tableIndex1 = PotentialsTablePanelOperations.getPotentialIndex(index1 + tableRowOffset, col, newAugmentedProbTable);
                                int tableIndex2 = PotentialsTablePanelOperations.getPotentialIndex(index2 + tableRowOffset, col, newAugmentedProbTable);
                                Integer priority1 = priorityList.indexOf(tableIndex1);
                                Integer priority2 = priorityList.indexOf(tableIndex2);
                                int res = priority1.compareTo(priority2);
                                return res;
                            }
                            if (value1 != null) {
                                return -1;
                            }
                            return 1;
                        })
                        .toList();
                
                //Turns non-constant values (functions) to Complement.
                for (int index : modifiableIndexes) {
                    if (!numericModifiableIndexes.contains(index)) {
                        valuesOfColumn[index] = COMPLEMENT;
                    }
                }
                
                for (int index : numericModifiableIndexes) {
                    var accumulatedProbability = numericModifiableIndexes.stream()
                                                                         .mapToDouble(numericModifiableIndex -> {
                                                                             try {
                                                                                 return Double.valueOf(valuesOfColumn[numericModifiableIndex].evaluateWith(Collections.emptyMap()));
                                                                             } catch (
                                                                                     NonProjectablePotentialException.CannotEvaluate |
                                                                                     NonProjectablePotentialException.CannotResolveVariable e) {
                                                                                 throw new UnreachableException(e);
                                                                             }
                                                                         })
                                                                         .sum();
                    accumulatedProbability += newConstantValue;
                    var roundedAccumulatedProbability = Util.roundAndReduce(accumulatedProbability, PotentialsTablePanelOperations.DEFAULT_EPSILON, PotentialsTablePanelOperations.DEFAULT_MAX_DECIMALS);
                    if (roundedAccumulatedProbability == 1.0) {
                        break;
                    }
                    Double modifyingValue = null;
                    try {
                        modifyingValue = Double.valueOf(valuesOfColumn[index].evaluateWith(Collections.emptyMap()));
                    } catch (NonProjectablePotentialException.CannotEvaluate |
                             NonProjectablePotentialException.CannotResolveVariable e) {
                        throw new UnreachableException(e);
                    }
                    var newModifyingValue = Math.clamp(modifyingValue + (1 - accumulatedProbability), 0, 1);
                    
                    newModifyingValue = Util.roundAndReduce(newModifyingValue, PotentialsTablePanelOperations.DEFAULT_EPSILON, PotentialsTablePanelOperations.DEFAULT_MAX_DECIMALS);
                    
                    valuesOfColumn[index] = new VariableExpression(Collections.emptyList(), ReferencedExpression.toExpression(newModifyingValue));
                }
            }
            for (int valueIndex = 0; valueIndex < valuesOfColumn.length; valueIndex++) {
                int tableIndex = PotentialsTablePanelOperations.getPotentialIndex(valueIndex + tableRowOffset, col, newAugmentedProbTable);
                newAugmentedValues[tableIndex] = valuesOfColumn[valueIndex];
            }
        }
        if (isAugmentedProbTablePotential) {
            newAugmentedValues[indexSelected] = newValue;
        } else {
            newUnivariateDistrPotential.setParameter(indexSelected, newValue);
        }
    }
    
    /**
     * Creates an edit that gives the {@link UnivariateDistrPotential} of the node the distribution
     * {@code distributionName}: a copy of the potential when it already has that distribution, a new potential with
     * that distribution otherwise.
     *
     * @param node             - the node to be edited; its first potential must be a {@code UnivariateDistrPotential}
     * @param distributionName - the name of the distribution to be created. Represents the attribute name in ProbDensFunctionType which represents the distribution class
     *
     * @see UnivariateDistrPotential
     */
    public AugmentedPotentialValueEdit(Node node, String distributionName) {
        super(node, null, null);
        
        this.node = node;
        //The old univariateDistrPotential
        oldPotential = node.getPotentials().get(0);
        oldUnivariateDistrPotential = (UnivariateDistrPotential) oldPotential;
        if (distributionName.equals(oldUnivariateDistrPotential.getProbDensFunctionName())) {
            newUnivariateDistrPotential = new UnivariateDistrPotential(oldUnivariateDistrPotential);
        } else {
            Class<? extends ProbDensFunction> newDistributionClass = ProbDensFunctionManager.getUniqueInstance()
                                                                                            .getProbDensFunctionClass(distributionName);
            newUnivariateDistrPotential = new UnivariateDistrPotential(oldPotential.getVariables(),
                                                                       newDistributionClass, oldPotential.getPotentialRole());
        }
        newPotential = newUnivariateDistrPotential;
        this.indexSelected = -1;
    }
    
    /**
     * Returns the row of the table that shows the expression at {@code position} in the table of the changed copy.
     *
     * @param position position of the value in the array of values
     *
     * @return the row in the table
     */
    public int getRowPosition(int position) {
        int lastRow = PotentialsTablePanelOperations.calculateLastEditableRow(newAugmentedProbTable);
        return lastRow - position % newAugmentedProbTable.getDimensions()[0];
    }
    
    /**
     * Returns the row of the edited cell.
     */
    public int getRowPosition() {
        return row;
    }
    
    /**
     * Gets the column where the value is edited
     *
     * @return the column edited
     */
    public int getColumnPosition() {
        return col;
    }
    
    /**
     * Returns the position of the edited expression in the table, or -1 when the edit changes the distribution.
     */
    public int getIndexSelected() {
        return indexSelected;
    }
    
    public void setIndexSelected(int indexSelected) {
        this.indexSelected = indexSelected;
    }
    
}

package org.openmarkov.core.model.network.potential.operation;

import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.expression.VariableExpression;
import org.openmarkov.core.model.network.Variable;

import java.util.Arrays;
import java.util.Map;

import static org.openmarkov.core.expression.VariableExpression.Common.COMPLEMENT;

/**
 * Helper that turns a column of the table of an {@code AugmentedProbTablePotential}, whose cells hold
 * expressions over the numeric parents or the complement mark, into probabilities.
 */
public class AugmentedProbTableInference {
    
    /**
     * A step of the resolution of a column. The steps are declared in the order in which they must be applied.
     */
    public enum Operation {
        /**
         * Replaces each expression other than the complement by its value, as a {@code Float}.
         */
        RESOLVE_EXPRESSIONS,
        /**
         * Replaces each complement cell by an equal share of what the {@code Float} cells leave up to 1.
         */
        RESOLVE_COMPLEMENT;
        
        /**
         * Applies this step to {@code processingValues}, changing the array in place. The expressions are
         * evaluated with the values of the variables in {@code findingsMap}.
         */
        public void solveColumn(Object[] processingValues, Map<Variable, String> findingsMap) throws NonProjectablePotentialException.CannotEvaluate, NonProjectablePotentialException.CannotResolveVariable {
            switch (this) {
                case RESOLVE_EXPRESSIONS -> {
                    for (int rowIndex = 0; rowIndex < processingValues.length; rowIndex++) {
                        if (processingValues[rowIndex] instanceof VariableExpression variableExpression
                                && !variableExpression.asStringExpression()
                                                      .equals(COMPLEMENT.asStringExpression())) {
                            processingValues[rowIndex] = Float.valueOf(variableExpression.evaluateWith(findingsMap));
                        }
                    }
                }
                case RESOLVE_COMPLEMENT -> {
                    float accumulated = 0.0f;
                    int numOfComplements = 0;
                    for (int rowIndex = 0; rowIndex < processingValues.length; rowIndex++) {
                        if (processingValues[rowIndex] instanceof VariableExpression variableExpression
                                && variableExpression.asStringExpression()
                                                     .equals(COMPLEMENT.asStringExpression())) {
                            numOfComplements++;
                        } else if(processingValues[rowIndex] instanceof Float value){
                            accumulated += value;
                        }
                    }
                    if(numOfComplements==0){
                        return;
                    }
                    float valueForEachComplemented = (1-accumulated) / numOfComplements;
                    for (int rowIndex = 0; rowIndex < processingValues.length; rowIndex++) {
                        if (processingValues[rowIndex] instanceof VariableExpression variableExpression
                                && variableExpression.asStringExpression()
                                                     .equals(COMPLEMENT.asStringExpression())) {
                            processingValues[rowIndex] = valueForEachComplemented;
                        }
                    }
                }
            }
        }
    }
    
    /**
     * Returns the probabilities of a column after applying {@code operations}, in order, to a copy of
     * {@code originalValues}. Every cell must hold a {@code Float} by then, or a {@code ClassCastException}
     * is thrown.
     */
    public static float[] resolveColumn(Object[] originalValues, Map<Variable, String> findingsMap, Operation[] operations) throws NonProjectablePotentialException.CannotEvaluate, NonProjectablePotentialException.CannotResolveVariable {
        Object[] newValues = Arrays.stream(originalValues).toArray();
        for (Operation operation : operations) {
            operation.solveColumn(newValues, findingsMap);
        }
        float[] finalValues = new float[newValues.length];
        for (int i = 0; i < finalValues.length; i++) {
            finalValues[i] = (float) newValues[i];
        }
        return finalValues;
        
    }
    
}

/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network.potential.operation;

import org.openmarkov.core.exception.CannotNormalizePotentialException;
import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.PotentialOperationException;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.AbstractIndexedPotential;
import org.openmarkov.core.model.network.potential.FunctionPotential;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;

import java.util.Collection;
import java.util.List;

/**
 * Common operations over discrete potentials ({@code TablePotential}s) and discrete variables
 * ({@code Variable}s). {@link PotentialOperations} calls them after checking that its arguments are
 * discrete; other callers must make sure of it themselves.
 *
 * @author Manuel Arias
 */
public final class DiscretePotentialOperations {
    
    /**
     * Round error allowed when comparing two numbers, as a fraction of what is compared.
     */
    public static final double maxRoundErrorAllowed = 1.0E-8;
    
    /**
     * Largest absolute value still taken for zero. A fraction cannot serve here: no fraction of
     * zero tells one number from another.
     */
    public static final double maxDeviationFromZero = 1.0E-15;
    
    /**
     * Returns the product of {@code tablePotentials}, sorting them first by table size. A list of one
     * is answered with that very potential, not with a copy; an empty list, with a constant probability
     * potential of value 1. The product takes the role given by {@link #getRole(Collection)} and the
     * criterion of the first potential that has one.
     */
    public static TablePotential multiply(List<TablePotential> tablePotentials) {
        return TablePotentialArithmetic.multiply(tablePotentials);
    }
    
    /**
     * Returns the product of {@code potentials}, as {@link #multiply(List)} does.
     */
    public static TablePotential multiply(TablePotential... potentials) {
        return TablePotentialArithmetic.multiply(potentials);
    }
    
    /**
     * Returns the product of {@code tablePotentials}, as {@link #multiply(List)} does.
     *
     * @param reorder whether to sort the potentials by table size before multiplying them, which
     *                changes the order of the variables of the product
     */
    public static TablePotential multiply(List<TablePotential> tablePotentials, boolean reorder) {
        return TablePotentialArithmetic.multiply(tablePotentials, reorder);
    }
    
    /**
     * Returns the sum of {@code tablePotentials}. A list of one is answered with that very potential,
     * not with a copy; a {@code null} or empty list, with a constant potential of value 0 and role
     * {@code CONDITIONAL_PROBABILITY}.
     */
    public static TablePotential sum(List<TablePotential> tablePotentials) {
        return TablePotentialArithmetic.sum(tablePotentials);
    }
    
    /**
     * Returns the sum of {@code tablePotentials}, as {@link #sum(List)} does.
     */
    public static TablePotential sum(TablePotential... tablePotentials) {
        return TablePotentialArithmetic.sum(tablePotentials);
    }

    /**
     * Groups {@code utilityPotentials} by criterion and returns the sum of each group, in the order in
     * which the criteria first appear.
     */
    public static List<TablePotential> sumByCriterion(List<TablePotential> utilityPotentials) {
        return TablePotentialArithmetic.sumByCriterion(utilityPotentials);
    }

    /**
     * Returns the role of the product of {@code potentials}: {@code UNSPECIFIED} if any of them is
     * additive, otherwise {@code JOINT_PROBABILITY} if any of them is a joint probability, and
     * {@code CONDITIONAL_PROBABILITY} otherwise.
     */
    public static PotentialRole getRole(Collection<? extends Potential> potentials) {
        return TablePotentialArithmetic.getRole(potentials);
    }
    
    /**
     * Multiplies {@code tablePotentials} and sums out {@code variablesToEliminate}. The result has the
     * variables of {@code variablesToKeep}, in that order.
     *
     * @param tablePotentials      potentials to multiply
     * @param variablesToKeep      The set of variables that will appear in the
     *                             resulting potential
     * @param variablesToEliminate The set of variables summed out
     *
     * @return A {@code TablePotential} result of multiply and marginalize.
     * Condition: variablesToKeep and variablesToEliminate are a partition
     * of the union of the variables of the potentials
     */
    public static TablePotential multiplyAndMarginalize(Collection<TablePotential> tablePotentials,
                                                        List<Variable> variablesToKeep, List<Variable> variablesToEliminate) {
        return TablePotentialElimination.multiplyAndMarginalize(tablePotentials, variablesToKeep, variablesToEliminate);
    }
    
    /**
     * Multiplies a probability potential and a utility potential, then sums out
     * {@code variableToEliminate}. The variable may appear at any position of the operands. When
     * {@code probPotential} is a constant 1 and {@code utilityPotential} does not have the variable,
     * {@code utilityPotential} itself is returned.
     *
     * @param probPotential       probability potential
     * @param utilityPotential    utility potential
     * @param variableToEliminate variable to eliminate
     * @return A {@code TablePotential} result of multiply and marginalize.
     */
    public static TablePotential multiplyAndMarginalize(TablePotential probPotential, TablePotential utilityPotential,
                                                        Variable variableToEliminate) {
        return TablePotentialElimination.multiplyAndMarginalize(probPotential, utilityPotential, variableToEliminate);
    }
    
    /**
     * Multiplies {@code potentials} and sums out every variable that is not in
     * {@code variablesOfInterest}. Variables of interest that no potential has are ignored.
     */
    public static TablePotential multiplyAndMarginalize(List<TablePotential> potentials,
                                                        List<Variable> variablesOfInterest) {
        return TablePotentialElimination.multiplyAndMarginalize(potentials, variablesOfInterest);
    }
    
    /**
     * Multiplies {@code potentials} and sums out {@code variableToEliminate}.
     */
    public static TablePotential multiplyAndMarginalize(List<TablePotential> potentials, Variable variableToEliminate) {
        return TablePotentialElimination.multiplyAndMarginalize(potentials, variableToEliminate);
    }
    
    /**
     * Sums {@code variableToEliminate} out of {@code potential}.
     */
    public static TablePotential marginalize(TablePotential potential, Variable variableToEliminate) {
        return TablePotentialElimination.marginalize(potential, variableToEliminate);
    }
    
    /**
     * Sums out of {@code potential} every variable that is not in {@code variablesOfInterest}.
     */
    public static TablePotential marginalize(TablePotential potential, List<Variable> variablesOfInterest) {
        return TablePotentialElimination.marginalize(potential, variablesOfInterest);
    }
    
    /**
     * Sums {@code variablesToEliminate} out of {@code potential}; the result has the variables of
     * {@code variablesToKeep}, in that order. The two lists together must hold every variable of
     * {@code potential}.
     */
    public static Potential marginalize(TablePotential potential, List<Variable> variablesToKeep,
                                        List<Variable> variablesToEliminate) {
        return TablePotentialElimination.marginalize(potential, variablesToKeep, variablesToEliminate);
    }
    
    /**
     * Returns the product of the values of the potentials that have a single value.
     *
     * @see AuxiliaryOperations#getNonConstantPotentials(Collection)
     */
    public static double getConstantFactor(List<TablePotential> potentials) {
        return AuxiliaryOperations.getConstantFactor(potentials);
    }
    
    /**
     * Compute the accumulated offsets of a {@code Potential}s array with the order
     * imposed by {@code potentialResult}
     */
    public static int[][] getAccumulatedOffsets(List<TablePotential> potentials, TablePotential potentialResult) {
        return AuxiliaryOperations.getAccumulatedOffsets(potentials, potentialResult);
    }
    
    /**
     * Compute the accumulated offsets of a {@code Potential}s array with the order
     * imposed by {@code variables}
     */
    public static int[][] getAccumulatedOffsets(List<TablePotential> potentials, List<Variable> variables) {
        return AuxiliaryOperations.getAccumulatedOffsets(potentials, variables);
    }
    
    /**
     * Multiplies {@code potentials} and sums out {@code variablesToEliminate}.
     */
    public static Potential multiplyAndEliminate(List<TablePotential> potentials, List<Variable> variablesToEliminate) {
        return TablePotentialElimination.multiplyAndEliminate(potentials, variablesToEliminate);
    }
    
    /**
     * Returns a normalized copy of {@code potential}, which is left unchanged. A conditional probability is
     * normalized over its first variable for each configuration of the others, and a joint probability over the
     * whole table; the copy of a potential with any other role has the same values.
     *
     * @throws CannotNormalizePotentialException if all the values are zero or, in a conditional
     *                                           probability, all those of some configuration of the
     *                                           other variables
     */
    public static TablePotential normalize(TablePotential potential) throws CannotNormalizePotentialException {
        return TablePotentialTransform.normalize(potential);
    }

    /**
     * Returns {@code potential} written on {@code variable} when the potential has no variables and the variable has
     * only one state, which is how a product leaves it; otherwise, {@code potential} itself.
     */
    public static TablePotential restoreSingleStateVariable(TablePotential potential, Variable variable) {
        return TablePotentialTransform.restoreSingleStateVariable(potential, variable);
    }
    
    /**
     * Divides two {@code TablePotential}s using the accumulated offsets algorithm. Where the
     * denominator is zero, the quotient is zero.
     *
     * @return The quotient: A {@code TablePotential} whose variables are those of the numerator
     * followed by those of the denominator that the numerator does not have, with role
     * {@code CONDITIONAL_PROBABILITY}
     */
    public static TablePotential divide(Potential numerator, Potential denominator) {
        return TablePotentialArithmetic.divide(numerator, denominator);
    }

    /**
     * Divides {@code numerator} by {@code denominator} as {@link #divide(Potential, Potential)} does, but
     * throws a {@code NotSupportedOperationException} when either of them is {@code null} or is not a
     * {@code TablePotential}.
     */
    public static Potential dividePotentials(Potential numerator, Potential denominator) {
        return TablePotentialArithmetic.dividePotentials(numerator, denominator);
    }
    
    /**
     * Multiplies {@code tablePotentials} and maximizes out {@code fSVariableToMaximize}.
     *
     * @return Two potentials: 1) a {@code TablePotential} resulting of multiplication
     * and maximization of {@code fSVariableToMaximize}, over {@code fSVariablesToKeep}, and 2) a
     * {@code GTablePotential} of {@code Choice} (same variables as
     * preceding) with the states of {@code fSVariableToMaximize} that reach the maximum, within
     * {@link #maxRoundErrorAllowed}, in each configuration.
     */
    public static Object[] multiplyAndMaximize(List<? extends Potential> tablePotentials,
                                               List<Variable> fSVariablesToKeep, Variable fSVariableToMaximize) {
        return TablePotentialMaximization.multiplyAndMaximize(tablePotentials, fSVariablesToKeep, fSVariableToMaximize);
    }
    
    /**
     * @return {@code true} if some potential in the list has a decision criterion, which marks it as
     * a utility potential
     */
    public static boolean isThereAUtilityPotential(List<TablePotential> arrayListPotentials) {
        return TablePotentialMaximization.isThereAUtilityPotential(arrayListPotentials);
    }
    
    /**
     * Multiplies {@code tablePotentials} and maximizes out {@code variableToMaximize}.
     *
     * @return Two potentials: 1) a {@code Potential} resulting of multiplication
     * and maximization of {@code variableToMaximize} and 2) a
     * {@code TablePotential} with the mass probability 1.0 uniformly
     * distributed among the maximizing states of {@code variableToMaximize}
     * in each configuration; this is typically a policy of a decision.
     */
    public static TablePotential[] multiplyAndMaximizeUniformly(List<TablePotential> tablePotentials,
                                                                List<Variable> variablesToKeep, Variable variableToMaximize) {
        return TablePotentialMaximization.multiplyAndMaximizeUniformly(tablePotentials, variablesToKeep, variableToMaximize);
    }

    /**
     * Multiplies {@code potentialsVariable} and maximizes out {@code variableToMaximize}, keeping all
     * the other variables; returns the same pair as {@link #multiplyAndMaximize(List, List, Variable)}.
     */
    public static Object[] multiplyAndMaximize(List<? extends Potential> potentialsVariable,
                                               Variable variableToMaximize) {
        return TablePotentialMaximization.multiplyAndMaximize(potentialsVariable, variableToMaximize);
    }

    /**
     * Multiplies {@code potentialsVariable} and maximizes out {@code variableToMaximize}, keeping all
     * the other variables; returns the same pair as
     * {@link #multiplyAndMaximizeUniformly(List, List, Variable)}.
     */
    public static TablePotential[] multiplyAndMaximizeUniformly(List<TablePotential> potentialsVariable,
                                                                Variable variableToMaximize) {
        return TablePotentialMaximization.multiplyAndMaximizeUniformly(potentialsVariable, variableToMaximize);
    }

    /**
     * Maximizes {@code variableToMaximize} out of {@code potential}, which must be a
     * {@code TablePotential}; returns the same pair as {@link #multiplyAndMaximize(List, List, Variable)}.
     */
    public static Object[] maximize(Potential potential, Variable variableToMaximize) {
        return TablePotentialMaximization.maximize(potential, variableToMaximize);
    }

    /**
     * Returns the maximum, value by value, of {@code potentials}, which must have the same variables;
     * the result takes the order of variables, the role and the criterion of the first one.
     * Returns {@code null} for a {@code null} or empty collection.
     */
    public static TablePotential maximize(Collection<TablePotential> potentials) {
        return TablePotentialMaximization.maximize(potentials);
    }
    
    static int findNextConfigurationAndIndexIncreasedVariable(int[] dimension, int[] coordinate,
                                                              int increasedVariable) {
        return AuxiliaryOperations.findNextConfigurationAndIndexIncreasedVariable(dimension, coordinate, increasedVariable);
    }
    
    /**
     * @return {@code true} if some value of {@code outputUtilityPotential} is not zero, as
     * {@link #isZero(double)} judges it
     */
    static boolean thereAreRelevantUtilities(TablePotential outputUtilityPotential) {
        boolean thereAreRelevantUtilities = false;
        for (int i = 0; i < outputUtilityPotential.getValues().length; i++) {
            if (!isZero(outputUtilityPotential.getValues()[i])) {
                thereAreRelevantUtilities = true;
                break;
            }
        }
        return thereAreRelevantUtilities;
    }
    
    /**
     * Removes {@code variable} from {@code inputPotential} by fixing it to its first state. It is
     * meant for a probability potential that in fact does not depend on the variable, typically a
     * decision.
     */
    public static TablePotential projectOutVariable(Variable variable, TablePotential inputPotential) throws IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther, NonProjectablePotentialException {
        return TablePotentialTransform.projectOutVariable(variable, inputPotential);
    }
    
    /**
     * Compares two numbers, each one as good a reference as the other.
     *
     * @return {@code true} when a and b differ by no more than {@code maxRoundErrorAllowed} times
     * the larger of their absolute values.
     */
    public static boolean almostEqual(double a, double b) {
        return Math.abs(b - a) <= maxRoundErrorAllowed * Math.max(Math.abs(a), Math.abs(b));
    }
    
    /**
     * @return {@code true} when the value is zero or differs from it by no more than
     * {@code maxDeviationFromZero}.
     */
    public static boolean isZero(double value) {
        return Math.abs(value) <= maxDeviationFromZero;
    }
    
    /**
     * Returns a constant potential of value 0 with role {@code UNSPECIFIED} and the first decision
     * criterion of {@code dan}, or no criterion when {@code dan} is {@code null}.
     */
    public static TablePotential createZeroUtilityPotential(ProbNet dan) {
        return TablePotentialFactory.createZeroUtilityPotential(dan);
    }

    public static TablePotential createUnityProbabilityPotential() {
        return TablePotentialFactory.createUnityProbabilityPotential();
    }

    public static TablePotential createOneValuePotential(PotentialRole role, double value) {
        return TablePotentialFactory.createOneValuePotential(role, value);
    }
    
    public static double sum(double[] values) {
        return TablePotentialArithmetic.sum(values);
    }
    
    /**
     * @param potentials List of {@code TablePotential}s, probability and utility ones mixed
     *
     * @return A potential that results from multiplying the product of probability
     * potentials and the sum of utility potentials
     */
    public static TablePotential matrixPotential(List<Potential> potentials) {
        return TablePotentialTransform.matrixPotential(potentials);
    }
    
    /**
     * @param inputPotentialsList     List of table potentials
     * @param decisionsTotallyOrdered List of decision totally ordered
     *
     * @return an order list of the potentials in 'inputPotentialsList', where the
     * potentials are ordered according to the total order in
     * 'decisionsTotallyOrdered'
     */
    public static List<TablePotential> orderPotentialsByTotalOrder(List<TablePotential> inputPotentialsList,
                                                                   List<Variable> decisionsTotallyOrdered) {
        return TablePotentialMerge.orderPotentialsByTotalOrder(inputPotentialsList, decisionsTotallyOrdered);
    }
    
    /**
     * Merges {@code potentials}, the i-th of them for the i-th state of {@code decision}, into a single
     * potential with the role of the first one. The result is a {@code GTablePotential} if some input
     * is one, a {@code StrategicTablePotential} if some input carries strategy trees, an
     * {@code UncertainTablePotential} if some input has uncertain values, and a {@code TablePotential}
     * otherwise.
     *
     * @param decision   Decision variable
     * @param potentials List of potentials, one for each state of {@code decision}
     *
     * @return A potential with decision as the first variable and the union of
     * the variables of the potentials.
     * @throws PotentialOperationException.DifferentSizesInPotentialsAndStates if the number of
     * potentials differs from the number of states of {@code decision}
     */
    public static AbstractIndexedPotential merge(Variable decision, List<? extends AbstractIndexedPotential> potentials)
            throws PotentialOperationException.DifferentSizesInPotentialsAndStates {
        return TablePotentialMerge.merge(decision, potentials);
    }
    
    public static TablePotential createZeroProbabilityPotential() {
        return TablePotentialFactory.createZeroProbabilityPotential();
    }
    
    /**
     * Wherever all the values of the first variable of {@code xNewPotential} are zero for a
     * configuration of the other variables, as {@link #isZero(double)} judges it, gives probability 1
     * to its first state and 0 to the others. Changes the potential in place and returns it.
     */
    public static TablePotential imposeOtherDistributionWhenDistributionIsZero(TablePotential xNewPotential) {
        return TablePotentialTransform.imposeOtherDistributionWhenDistributionIsZero(xNewPotential);
    }
    
    /**
     * Returns a potential over the union of the variables of {@code potentials} whose value, in each
     * configuration, is the formula of {@code utilityPotential} evaluated with each variable of
     * {@code utilityVariables} replaced by the value of the potential at the same position in
     * {@code potentials}.
     */
    public static TablePotential evaluateFunctionPotential(FunctionPotential utilityPotential,
                                                           List<TablePotential> potentials, List<Variable> utilityVariables)
            throws NonProjectablePotentialException.CannotEvaluate, NonProjectablePotentialException.CannotResolveVariable {
        return TablePotentialArithmetic.evaluateFunctionPotential(utilityPotential, potentials, utilityVariables);
    }
}

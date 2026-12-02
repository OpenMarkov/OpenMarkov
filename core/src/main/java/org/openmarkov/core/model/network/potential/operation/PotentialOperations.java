/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network.potential.operation;

import org.jetbrains.annotations.NotNull;
import org.openmarkov.core.exception.InvalidArgumentException;
import org.openmarkov.core.exception.NotSupportedOperationException;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.core.model.network.potential.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

/**
 * Basic operations on potentials, such as multiplication, marginalization and maximization, that check
 * their arguments (that the potentials are {@code TablePotential}s, that the variables are discrete)
 * before calling {@link DiscretePotentialOperations}; also builds some default potentials.
 *
 * @author manuel
 * @author fjdiez
 * @version 1.0
 * @see TablePotential
 * @since OpenMarkov 1.0
 */
public class PotentialOperations {
    
    //	public static long lines; // Only for test
    
    // Constructor
    
    /**
     * Don't let anyone instantiate this class.
     */
    private PotentialOperations() {
    }
    
    /**
     * Sums out of {@code potential} every variable that is not in {@code variablesOfInterest}.
     *
     * @throws NotSupportedOperationException if {@code potential} is not a {@code TablePotential} or
     *                                        has a variable that is neither finite-states nor discretized
     */
    public static Potential marginalize(Potential potential, List<Variable> variablesOfInterest)
            {
        
        // Obtain parameters to invoke multiplyAndMarginalize
        // Variables of the potential
        List<Variable> variables = potential.getVariables();
        
        // parameters correct type verification before calling right method
        if (!(potential instanceof TablePotential)) {
            throw new NotSupportedOperationException("can only manage potentials of type TablePotential");
        }
        if (!hasFiniteStates(variables)) {
            throw new NotSupportedOperationException("can only manage variables of type FSVariable");
        }
        
        List<Variable> variablesToKeep = new ArrayList<>();
        List<Variable> variablesToEliminate = new ArrayList<>();
        
        for (Variable variable : variables) {
            if (variablesOfInterest.contains(variable)) {
                variablesToKeep.add(variable);
            } else {
                variablesToEliminate.add(variable);
            }
        }
        
        List<TablePotential> potentials = new ArrayList<>();
        potentials.add((TablePotential) potential);
        
        return DiscretePotentialOperations.multiplyAndMarginalize(potentials, variablesToKeep, variablesToEliminate);
    }
    
    /**
     * Sums {@code variablesToEliminate} out of {@code potential}; the result has the variables of
     * {@code variablesToKeep}, in that order. The two lists together must hold every variable of
     * {@code potential}.
     *
     * @throws NotSupportedOperationException if {@code potential} is not a {@code TablePotential} or
     *                                        some variable of the lists is neither finite-states nor
     *                                        discretized
     */
    public static Potential marginalize(Potential potential, List<Variable> variablesToKeep,
                                        List<Variable> variablesToEliminate) {
        
        // params correct type verification before calling right method
        if (!(potential instanceof TablePotential)) {
            throw new NotSupportedOperationException("can only manage potentials of type TablePotential");
        }
        if (!hasFiniteStates(variablesToKeep) || !hasFiniteStates(variablesToEliminate)) {
            throw new NotSupportedOperationException("can only manage variables of type FSVariable");
        }
        
        List<TablePotential> potentials = new ArrayList<>();
        potentials.add((TablePotential) potential);
        
        return DiscretePotentialOperations.multiplyAndMarginalize(potentials, variablesToKeep, variablesToEliminate);
    }
    
    /**
     * Multiplies {@code potentials} and sums out {@code variablesToEliminate}.
     *
     * @throws NotSupportedOperationException if some variable to eliminate is neither finite-states nor
     *                                        discretized
     */
    public static Potential multiplyAndEliminate(List<TablePotential> potentials, List<Variable> variablesToEliminate)
            {
        if (!hasFiniteStates(variablesToEliminate)) {
            throw new NotSupportedOperationException("can only manage variables of type FSVariable");
        }
        
        // Obtain parameters to invoke multiplyAndMarginalize
        // Union of the variables of the potential list
        List<Variable> variablesToKeep = AuxiliaryOperations.getUnionVariables(potentials);
        variablesToKeep.removeAll(variablesToEliminate);
        
        return DiscretePotentialOperations.multiplyAndMarginalize(potentials, variablesToKeep, variablesToEliminate);
    }
    
    /**
     * Multiplies {@code potentials} and sums out {@code variableToEliminate}.
     *
     * @throws NotSupportedOperationException if the variable is neither finite-states nor discretized
     */
    public static Potential multiplyAndEliminate(List<TablePotential> potentials, Variable variableToEliminate)
            {
        return multiplyAndEliminate(potentials, Arrays.asList(variableToEliminate));
    }
    
    /**
     * Returns the product of {@code potentials}; a list of one is answered with that very potential.
     *
     * @throws NotSupportedOperationException if the class of some potential is not exactly
     *                                        {@code TablePotential}
     */
    @SuppressWarnings("unchecked") public static Potential multiply(List<? extends Potential> potentials)
            {
        // correct type verification of parameters before calling method.
        if (!AuxiliaryOperations.checkObjectsCollectionType(potentials, TablePotential.class)) {
            throw new NotSupportedOperationException("can only manage variables of type TablePotential");
        }
        return DiscretePotentialOperations.multiply((List<TablePotential>) potentials);
    }
    
    /**
     * Multiplies {@code potentials} and sums out every variable that is not in
     * {@code variablesOfInterest}. Variables of interest that no potential has are ignored.
     *
     * @throws NotSupportedOperationException if the class of some potential is not exactly
     *                                        {@code TablePotential}, or some of their variables is
     *                                        neither finite-states nor discretized
     */
    public static Potential multiplyAndMarginalize(List<TablePotential> potentials, List<Variable> variablesOfInterest)
            {
        // Obtain parameters to invoke multiplyAndMarginalize
        // Union of the variables of the potential list
        List<Variable> unionVariables = AuxiliaryOperations.getUnionVariables(potentials);
        
        // params correct type verification before calling right method
        if (!AuxiliaryOperations.checkObjectsCollectionType(potentials, TablePotential.class)) {
            throw new NotSupportedOperationException("can only manage variables of type TablePotential");
        }
        if (!hasFiniteStates(unionVariables)) {
            throw new NotSupportedOperationException("can only manage variables of type FSVariable");
        }
        
        // Classify unionVariables in two possibles arrays
        List<Variable> variablesToKeep = new ArrayList<>();
        List<Variable> variablesToEliminate = new ArrayList<>();
        for (Variable variable : unionVariables) {
            if (variablesOfInterest.contains(variable)) {
                variablesToKeep.add(variable);
            } else {
                variablesToEliminate.add(variable);
            }
        }
        
        return DiscretePotentialOperations.multiplyAndMarginalize(potentials, variablesToKeep, variablesToEliminate);
    }
    
    /**
     * Multiplies several potentials and maximizes the result removing the variable that does not
     * belong to {@code variablesOfInterest}. Exactly one variable must be left out: with none
     * there is nothing to maximize, and maximizing several in one call is not supported.
     *
     * @param potentials          potentials array to multiply
     * @param variablesOfInterest Set of variables that must be kept (although
     *                            this set may contain some variables that are not in any potential)
     * @return the pair described in
     * {@link DiscretePotentialOperations#multiplyAndMaximize(List, List, Variable)}: the maximized
     * {@code TablePotential} and a {@code GTablePotential} of the optimal choices
     * @throws InvalidArgumentException       if no variable is left out
     * @throws NotSupportedOperationException if more than one variable is left out, if the class of
     *                                        some potential is not exactly {@code TablePotential}, or
     *                                        if some of their variables is not finite-states
     */
    public static Object[] multiplyAndMaximize(List<Potential> potentials, List<Variable> variablesOfInterest)
            {
        
        // Obtain parameters to invoke multiplyAndMarginalize
        // Union of the variables of the potential list
        List<Variable> unionVariables = AuxiliaryOperations.getUnionVariables(potentials);
        
        // params correct type verification before calling right method
        if (!AuxiliaryOperations.checkObjectsCollectionType(potentials, TablePotential.class)) {
            throw new NotSupportedOperationException("can only manage variables of type TablePotential");
        }
        
        if (!AuxiliaryOperations.checkVariablesCollectionType(unionVariables, VariableType.FINITE_STATES)) {
            throw new NotSupportedOperationException("can only manage variables of type FSVariable");
        }
        
        // Classify unionVariables in two possibles arrays
        List<Variable> variablesToKeep = new ArrayList<>();
        List<Variable> variablesToEliminate = new ArrayList<>();
        for (Variable variable : unionVariables) {
            if (variablesOfInterest.contains(variable)) {
                variablesToKeep.add(variable);
            } else {
                variablesToEliminate.add(variable);
            }
        }

        // This method maximizes exactly one variable: the only one not kept. Both degenerate
        // calls are refused with an explanation.
        if (variablesToEliminate.isEmpty()) {
            throw new InvalidArgumentException("variablesOfInterest",
                    "every variable of the potentials is kept, so there is no variable left to maximize");
        }
        if (variablesToEliminate.size() > 1) {
            throw new NotSupportedOperationException("this method maximizes exactly one variable, and "
                    + variablesToEliminate.size() + " were left to eliminate: " + variablesToEliminate);
        }

        return DiscretePotentialOperations
                .multiplyAndMaximize(potentials, variablesToKeep, variablesToEliminate.get(0));
    }
    
    /**
     * Multiplies {@code potentials} and sums out {@code variablesToEliminate}. Condition:
     * {@code variablesToKeep} and {@code variablesToEliminate} are a partition of the union of the
     * variables of the potentials.
     *
     * @param potentials           array to multiply
     * @param variablesToKeep      The set of variables that will appear in the
     *                             resulting potential
     * @param variablesToEliminate The set of variables summed out
     * @throws NotSupportedOperationException if the class of some potential is not exactly
     *                                        {@code TablePotential}, or some variable of the lists is
     *                                        neither finite-states nor discretized
     */
    public static Potential multiplyAndMarginalize(List<TablePotential> potentials, List<Variable> variablesToKeep,
                                                   List<Variable> variablesToEliminate) {
        // For test purposes only:
        /* Pruebas.numPotentialOperations++; */
        
        // params correct type verification before calling right method
        if (!AuxiliaryOperations.checkObjectsCollectionType(potentials, TablePotential.class)) {
            throw new NotSupportedOperationException("can only manage variables of type TablePotential");
        }
        if (!hasFiniteStates(variablesToKeep) || !hasFiniteStates(variablesToEliminate)) {
            throw new NotSupportedOperationException("can only manage variables of type FSVariable");
        }
        
        return DiscretePotentialOperations.multiplyAndMarginalize(potentials, variablesToKeep, variablesToEliminate);
    }
    
    /**
     * Gets a uniform {@code Potential} object for the variable specified, over the variable and those
     * of its parents, with role {@code POLICY} for a decision and {@code CONDITIONAL_PROBABILITY}
     * otherwise.
     *
     * @param probNet     the {@code probNet} object that contains the variable
     * @param auxNodeType the nodeType of the node that match the variable.
     * @return a new UniformPotential.
     */
    public static Potential getUniformPotential(ProbNet probNet, Variable variable, NodeType auxNodeType) {
        
        List<Variable> variables = new ArrayList<>();
        variables.add(variable);
        for (Node node : probNet.getParents(probNet.getNode(variable))) {
            variables.add(node.getVariable());
        }
        PotentialRole role = PotentialRole.CONDITIONAL_PROBABILITY;
        if (auxNodeType == NodeType.DECISION) {
            role = PotentialRole.POLICY;
        }
        return new UniformPotential(variables, role);
    }
    
    /**
     * The potential of a utility node whose parents are all numeric, once its variables are
     * {@code variables}. A sum, a product or a formula keeps what it is; any other potential becomes a sum.
     */
    public static Potential superValuePotential(Potential oldPotential, List<Variable> variables) {
        if (oldPotential instanceof SumPotential || oldPotential instanceof ProductPotential
                || oldPotential instanceof FunctionPotential) {
            Potential potential = oldPotential.copy();
            potential.setVariables(new ArrayList<>(variables));
            return potential;
        }
        return new SumPotential(variables, oldPotential.getPotentialRole());
    }
    
    /**
     * Returns a new list with {@code variable} followed by the variables of its parents in {@code probNet}.
     */
    public static @NotNull ArrayList<Variable> variableAndParents(ProbNet probNet, Variable variable) {
        return new ArrayList<>(Stream.concat(Stream.of(variable),
                                             probNet.getParents(probNet.getNode(variable))
                                                    .stream()
                                                    .map(Node::getVariable)).toList());
    }
    
    private static boolean hasFiniteStates(List<Variable> variables) {
        boolean result = true;
        int i = 0;
        while (result && i < variables.size()) {
            result = variables.get(i).getVariableType() == VariableType.DISCRETIZED
                    || variables.get(i).getVariableType() == VariableType.FINITE_STATES;
            ++i;
        }
        return result;
    }
    
}

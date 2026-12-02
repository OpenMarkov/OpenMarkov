/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network.potential.operation;

import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.TablePotential;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Auxiliary methods for {@code DiscretePotentialOperations} and
 * {@code PotentialOperations} classes
 *
 * @author Manuel Arias
 */
public class AuxiliaryOperations {

	// Constructor

	/**
	 * Don't let anyone instantiate this class.
	 */
	private AuxiliaryOperations() {
	}

	// Methods

	/**
	 * Returns, in the same order, the potentials whose table has more than one value.
	 */
	public static List<TablePotential> getNonConstantPotentials(Collection<TablePotential> potentials) {
		List<TablePotential> properPotentials = new ArrayList<>();
		for (TablePotential potential : potentials) {
			if (potential.getValues().length > 1) {
				properPotentials.add(potential);
			}
		}
		return properPotentials;
	}

	/**
	 * @param collection  A generic {@code Collection}
	 * @param classObject Class object (i.e. {@code TablePotential.class})
	 * @return {@code true} if the class of every object in {@code collection} is exactly
	 * {@code classObject}; an object of a subclass makes it {@code false}.
	 */
	public static boolean checkObjectsCollectionType(Collection<?> collection, Class<?> classObject) {
		for (Object object : collection) {
			if (object.getClass() != classObject) {
				return false;
			}
		}
		return true;
	}

	/**
	 * @return {@code true} if all the variables in the parameter
	 * {@code collection} belongs to {@code variableType}.
	 */
	public static boolean checkVariablesCollectionType(Collection<Variable> collection, VariableType variableType) {
		for (Variable variable : collection) {
			if (variable.getVariableType() != variableType) {
				return false;
			}
		}
		return true;
	}

	/**
	 * Returns the variables of {@code potentials} without repetitions, in the order in which they first appear.
	 */
	public static List<Variable> getUnionVariables(Collection<? extends Potential> potentials) {

		Set<Variable> variables = new LinkedHashSet<>();

		for (Potential potential : potentials) {
			variables.addAll(potential.getVariables());
		}
		return new ArrayList<>(variables);
	}

	/**
	 * @return an {@code ArrayList} of {@code Variable}s with the
	 * variables in {@code allVariables} whose names are contained in
	 * {@code variablesNames}, in the same order they are stored in
	 * {@code variablesNames}
	 */
	public static List<Variable> getVariables(List<Variable> allVariables, String[] variablesNames) {
		List<Variable> variables = new ArrayList<>();
		for (String name : variablesNames) {
			for (Variable variable : allVariables) {
				if (name.contentEquals(variable.getName())) {
					variables.add(variable);
				}
			}
		}
		return variables;
	}

	/**
	 * Advances a multi-dimensional coordinate array to the next configuration
	 * and returns the index of the variable that was incremented (i.e., the
	 * least-significant dimension that did not overflow).
	 *
	 * @param dimension         sizes of each dimension
	 * @param coordinate        current coordinate (mutated in place)
	 * @param increasedVariable last incremented variable index (returned unchanged on overflow)
	 * @return index of the dimension that was incremented
	 */
	public static int findNextConfigurationAndIndexIncreasedVariable(int[] dimension, int[] coordinate,
	                                                                  int increasedVariable) {
		boolean isCoordinateJLessThanDimensionJ = false;
		for (int j = 0; j < dimension.length && !isCoordinateJLessThanDimensionJ; j++) {
			coordinate[j]++;
			if (coordinate[j] < dimension[j]) {
				increasedVariable = j;
				isCoordinateJLessThanDimensionJ = true;
			} else {
				coordinate[j] = 0;
			}
		}
		return increasedVariable;
	}

	/**
	 * @param potentials list of {@code TablePotential}s
	 * @return the product of all constant potentials (those with a single value)
	 */
	public static double getConstantFactor(List<TablePotential> potentials) {
		double constantFactor = 1.0;
		for (TablePotential potential : potentials) {
			if (potential.getValues().length == 1) {
				constantFactor *= potential.getValues()[0];
			}
		}
		return constantFactor;
	}

	/**
	 * Computes accumulated offsets of each potential in {@code potentials}
	 * using the variable order of {@code potentialResult}.
	 *
	 * @param potentials      list of potentials
	 * @param potentialResult reference potential that defines variable order
	 * @return array of accumulated-offset arrays, one per potential
	 */
	public static int[][] getAccumulatedOffsets(List<TablePotential> potentials, TablePotential potentialResult) {
		int numPotentials = potentials.size();
		int[][] accumulatedOffsets = new int[numPotentials][];
		for (int i = 0; i < numPotentials; i++) {
			accumulatedOffsets[i] = potentialResult.getAccumulatedOffsets(potentials.get(i).getVariables());
		}
		return accumulatedOffsets;
	}

	/**
	 * Computes accumulated offsets of each potential in {@code potentials}
	 * using the given variable order.
	 *
	 * @param potentials list of potentials
	 * @param variables  reference variable order
	 * @return array of accumulated-offset arrays, one per potential
	 */
	public static int[][] getAccumulatedOffsets(List<? extends Potential> potentials, List<Variable> variables) {
		int numPotentials = potentials.size();
		int[][] accumulatedOffsets = new int[numPotentials][];
		for (int i = 0; i < numPotentials; i++) {
			accumulatedOffsets[i] = TablePotential.getAccumulatedOffsets(variables, potentials.get(i).getVariables());
		}
		return accumulatedOffsets;
	}
}

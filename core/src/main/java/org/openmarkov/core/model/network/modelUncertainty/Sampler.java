/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network.modelUncertainty;

import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.core.model.network.potential.ExactDistrPotential;
import org.openmarkov.core.model.network.potential.Potential;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Base for samplers that give values to the cells of a potential from its
 * {@link UncertainValue}s, one column (one configuration of the parents) at a
 * time. In each column, the values of independent distributions are taken one
 * by one, those of a {@link DirichletFamily} together, and those of a
 * {@link ComplementFamily} share the probability that the independent values
 * leave. Subclasses give the random generator and the way a family is sampled.
 */
public abstract class Sampler {

	protected SamplerUncertainValues samplerUncertainValues;

	/** Writes each {@code x[i]} into position {@code indexes[i]} of {@code refValue}. */
	protected static void placeInArray(double[] refValue, int[] indexes, double[] x) {
		for (int i = 0; i < indexes.length; i++) {
			refValue[indexes[i]] = x[i];
		}
	}

	/**
	 * Returns the positions in {@code uncertainValues} of the values whose function is an instance of
	 * {@code functionClass}; {@code null} entries are skipped.
	 */
	public static int[] getIndexesUncertainValuesOfClass(List<UncertainValue> uncertainValues,
			Class<? extends ProbDensFunction> functionClass) {
		List<Class<? extends ProbDensFunction>> classes = new ArrayList<>();
		classes.add(functionClass);
		return getIndexesUncertainValuesOfClasses(uncertainValues, classes);
	}

	/** Returns the function classes sampled as families rather than one by one: complements and Dirichlets. */
	protected static List<Class<? extends ProbDensFunction>> initializeTypeFunctions() {
        List<Class<? extends ProbDensFunction>> functionTypes = new ArrayList<>();
		functionTypes.add(ComplementFunction.class);
		functionTypes.add(DirichletFunction.class);
		return functionTypes;
	}

	/**
	 * @param uncertainValues List of uncertain values
	 * @param types           Probability density function types
	 * @return indexes of the non-null uncertain values NOT of classes
	 */
	protected static int[] getIndexesUncertainValuesNotOfClasses(List<UncertainValue> uncertainValues,
			List<Class<? extends ProbDensFunction>> types) {
		List<Integer> indexes = new ArrayList<>();
		for (int i = 0; i < uncertainValues.size(); i++) {
			UncertainValue uncertainValue = uncertainValues.get(i);
			// A null entry means that cell of the table carries no uncertainty, which is a normal
			// state of an uncertainty table - UncertainTablePotential.copy() checks for it too. A
			// parameter with no uncertainty is of none of the types being looked for, so skip it.
			if (uncertainValue == null) {
				continue;
			}
			ProbDensFunction probDensFunction = uncertainValue.getProbDensFunction();
			boolean isInTypes = false;
			for (int j = 0; (j < types.size()) && !isInTypes; j++) {
				isInTypes = types.get(j).isAssignableFrom(probDensFunction.getClass());
			}
			if (!isInTypes) {
				indexes.add(i);
			}
		}
		int numIndexesOfTypes = indexes.size();
		int[] intIndexes = new int[numIndexesOfTypes];
		for (int i = 0; i < numIndexesOfTypes; i++) {
			intIndexes[i] = indexes.get(i);
		}
		return intIndexes;
	}

	protected static void copyInArray(double[] sampledValues, int configurationBasePosition,
			double[] sampledConfigurationValues) {
		for (int stateIndex = 0; stateIndex < sampledConfigurationValues.length; stateIndex++) {
			sampledValues[configurationBasePosition + stateIndex] = sampledConfigurationValues[stateIndex];
		}

	}

	/**
	 * Returns the number of cells of a column of {@code originalSubpotential}: the number of states of its first
	 * variable, or 1 when it has no variables, is or is inside an {@link ExactDistrPotential}, or its first variable is
	 * numeric.
	 */
	public static int numElementsInColumn(Potential originalSubpotential, boolean isInsideOfExactDistrPotential) {
		int numStates;

		List<Variable> variables = originalSubpotential.getVariables();
        if (variables.isEmpty() || originalSubpotential instanceof ExactDistrPotential || isInsideOfExactDistrPotential) {
			numStates = 1;
		}
		else {
			Variable firstVariable = variables.get(0);
            if (firstVariable.getVariableType() == VariableType.NUMERIC) {
				numStates = 1;
			}
			else {
				numStates = firstVariable.getNumStates();
			}
		}
		return numStates;
	}
	
	public static int numElementsInColumn(Potential originalSubpotential) {
		return numElementsInColumn(originalSubpotential, false);
	}

	/**
	 * @param uncertainValues Uncertain values
	 * @param types           Probability density function types
	 * @return indexes of uncertain values of classes
	 */
	private static int[] getIndexesUncertainValuesOfClasses(List<UncertainValue> uncertainValues,
			List<Class<? extends ProbDensFunction>> types) {
		List<Integer> indexes = new ArrayList<>();
		for (int i = 0; i < uncertainValues.size(); i++) {
			UncertainValue uncertainValue = uncertainValues.get(i);
			// Same as in getIndexesUncertainValuesNotOfClasses: a null entry is a cell with no
			// uncertainty, which is not a parameter to sample and so belongs in neither list.
			if (uncertainValue == null) {
				continue;
			}
			ProbDensFunction probDensFunction = uncertainValue.getProbDensFunction();
			boolean isInTypes = false;
			for (int j = 0; (j < types.size()) && !isInTypes; j++) {
				isInTypes = types.get(j).isAssignableFrom(probDensFunction.getClass());
			}
			if (isInTypes) {
				indexes.add(i);
			}
		}
		int numIndexesOfTypes = indexes.size();
		int[] intIndexes = new int[numIndexesOfTypes];
		for (int i = 0; i < numIndexesOfTypes; i++) {
			intIndexes[i] = indexes.get(i);
		}
		return intIndexes;
	}

	/**
	 * Returns a sample of a column of {@code numStates} cells with the given uncertain values; those whose function is
	 * not of one of {@code functionTypes} are treated as independent. It replaces {@link #samplerUncertainValues}.
	 */
	protected double[] generateSample(List<UncertainValue> uncertainValues, int numStates,
			List<Class<? extends ProbDensFunction>> functionTypes) {
		createSamplerUncertainValues(uncertainValues, functionTypes);
		return generateSample(samplerUncertainValues.otherFamily, samplerUncertainValues.dirFamily,
				samplerUncertainValues.complementFamily, samplerUncertainValues.indexesOther,
				samplerUncertainValues.indexesDirichlet, samplerUncertainValues.indexesComplement, numStates);

	}

	/**
	 * Returns a sample of a column of {@code numStates} cells. The values of {@code otherFamily} and {@code dirFamily}
	 * come from {@link #getSample}; those of {@code complementFamily} share the probability that the values of
	 * {@code otherFamily} leave (1 minus their sum). Each value goes to the cell given by the matching array of
	 * indexes; the other cells are 0.
	 */
	protected double[] generateSample(FamilyDistribution otherFamily, DirichletFamily dirFamily,
			ComplementFamily complementFamily, int[] indexesOther, int[] indexesDirichlet, int[] indexesComplement,
			int numStates) {
		Random randomGenerator = getRandomGenerator();
        double[] sampledConfigurationValues = new double[numStates];
		// processes the uncertain values that can be sampled individually
        double[] sampleOther = getSample(otherFamily, randomGenerator);
		placeInArray(sampledConfigurationValues, indexesOther, sampleOther);
		// processes Dirichlet
        double[] sampleDir = getSample(dirFamily, randomGenerator);
		placeInArray(sampledConfigurationValues, indexesDirichlet, sampleDir);
		// Process complements
        double massForComp = 1.0 - (Tools.sum(sampleOther));
		complementFamily.setProbMass(massForComp);
		double[] sampleComp = complementFamily.getSample();
		placeInArray(sampledConfigurationValues, indexesComplement, sampleComp);
		return sampledConfigurationValues;
	}

	/** Returns one value for each member of {@code family}. */
	protected abstract double[] getSample(FamilyDistribution family, Random randomGenerator);

	protected abstract Random getRandomGenerator();

	public void createSamplerUncertainValues(List<UncertainValue> columnUncertainValues,
			List<Class<? extends ProbDensFunction>> functionTypes) {
		samplerUncertainValues = new SamplerUncertainValues(columnUncertainValues, functionTypes);

	}

}

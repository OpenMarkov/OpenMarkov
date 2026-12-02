/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network.modelUncertainty;

import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.UncertainTablePotential;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * TablePotentialSampler generates samples of table potentials
 *
 * @author manolo
 */
public class TablePotentialSampler extends Sampler {

	private final Random randomGenerator;

	/** @param randomGenerator the generator every column is drawn from */
	public TablePotentialSampler(Random randomGenerator) {
		this.randomGenerator = randomGenerator;
	}

	/** Returns whether the cell at {@code basePosition} of {@code uTable} has an uncertain value. */
	public static boolean hasUncertainValuesUtility(UncertainValue[] uTable, int basePosition) {
		return uTable[basePosition] != null;
	}

	/**
	 * Returns a potential with the variables and the role of {@code inputTablePotential} in which each column whose
	 * first cell has an uncertain value has been sampled and every other column copied; returns
	 * {@code inputTablePotential} itself when it has no uncertain values.
	 *
	 * @param inputTablePotential           potential to sample
	 * @param isInsideOfExactDistrPotential whether the potential is the table of an {@code ExactDistrPotential}, in
	 *                                      which case each cell is a column of its own
	 * @return the sampled potential, which shares the array of uncertain values of {@code inputTablePotential}
	 */
	public TablePotential sample(TablePotential inputTablePotential, boolean isInsideOfExactDistrPotential) {
        UncertainTablePotential sampledTablePotential;
		int inputTableSize;
		List<Class<? extends ProbDensFunction>> functionTypes = initializeTypeFunctions();
        List<UncertainValue> uncertainValues;
		double[] sampledConfigurationValues;
		int numStates;
		UncertainValue[] uTable = inputTablePotential.getUncertainValues();
		double[] originalValues = inputTablePotential.getValues();
        if (inputTablePotential.getUncertainValues() != null) {
			List<Variable> inputPotentialVariables = inputTablePotential.getVariables();
			List<Variable> sampledPotentialVariables = new ArrayList<>(inputPotentialVariables);
			sampledTablePotential = new UncertainTablePotential(sampledPotentialVariables,
					inputTablePotential.getPotentialRole());
			double[] sampledValues = sampledTablePotential.getValues();
			sampledTablePotential.setUncertainValues(inputTablePotential.getUncertainValues());
			numStates = numElementsInColumn(inputTablePotential, isInsideOfExactDistrPotential);
            // Number of configurations of the conditioning variables
			inputTableSize = inputTablePotential.getTableSize();
			int numConfigurations = inputTableSize / numStates;
			boolean hasUncertainty;
			// iterates over the configurations
			for (int configurationIndex = 0; configurationIndex < numConfigurations; configurationIndex++) {
				int configurationBasePosition = numStates * configurationIndex;
				uncertainValues = inputTablePotential.getUncertainColumn(configurationBasePosition, numStates);
				hasUncertainty = uncertainValues.get(0) != null;
				if (hasUncertainty) {
					sampledConfigurationValues = generateSample(uncertainValues, numStates, functionTypes);
					// copies the sampled column into 'sampledValues'
					copyInArray(sampledValues, configurationBasePosition, sampledConfigurationValues);
				} else {
					// takes the values from the original potential and places
					// them in 'sampledValues'
					for (int stateIndex = 0; stateIndex < numStates; stateIndex++) {
						sampledValues[configurationBasePosition + stateIndex] = originalValues[configurationBasePosition
								+ stateIndex];
					}
				}
			}
		} else {// There is no uncertainty for the input potential
			return inputTablePotential;
		}
		return sampledTablePotential;
	}


	@Override
	protected Random getRandomGenerator() {
		return randomGenerator;
	}

	@Override
	protected double[] getSample(FamilyDistribution family, Random randomGenerator) {
		return family.getSample(randomGenerator);
	}

}

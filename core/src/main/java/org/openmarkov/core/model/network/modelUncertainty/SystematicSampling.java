/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network.modelUncertainty;

import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.ExactDistrPotential;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.UncertainTablePotential;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDBranch;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDPotential;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDQuestion;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.function.Function;

/**
 * Sampler for deterministic sensitivity analysis. It builds copies of a
 * {@link ProbNet} in which one or two uncertain parameters take equally spaced
 * values between a minimum and a maximum given by the caller, while the other
 * values of their columns take their means. It also collects the uncertain
 * parameters of a network, including those nested in
 * {@link TreeADDPotential} branches.
 *
 * @author Manuel Arias
 */
public class SystematicSampling extends Sampler {

	ProbNet network;

	/**
	 * Returns one {@link UncertainParameter} for each uncertain value of the potentials of {@code net}, including those
	 * in the branches of a {@link TreeADDPotential}.
	 */
	public static List<UncertainParameter> getUncertainParameters(ProbNet net) {
		List<Potential> potentials = net.getPotentials();
		List<UncertainParameter> uncertainParams = new ArrayList<>();
		for (Potential potential : potentials) {
			Set<UncertainParameter> auxUncertainParameters = getUncertainParameters(potential);
			if (auxUncertainParameters != null) {
				uncertainParams.addAll(auxUncertainParameters);
			}
		}
		return uncertainParams;
	}

	/**
	 * @return A set of UncertainParameters built from the uncertain values appearing in "potential"
	 */
	private static Set<UncertainParameter> getUncertainParameters(Potential potential) {
		// In the order of the cells and the branches, the same in every run
		Set<UncertainParameter> uncertainParams = new LinkedHashSet<>();

		Map<UncertainValue, SubPotentialAndPositionInTablePotential> uncertainValues = getUncertainValues(potential);

		for (UncertainValue auxUncertainValue : uncertainValues.keySet()) {
			SubPotentialAndPositionInTablePotential subPotentialAndPosition = uncertainValues.get(auxUncertainValue);
			uncertainParams
					.add(new UncertainParameter(potential, auxUncertainValue, subPotentialAndPosition.getSubPotential(),
							subPotentialAndPosition.getPosition()));
		}
		return uncertainParams;
	}

	/**
	 * @return A hash table with the uncertain values appearing in potential, and for each one the subpotential where it
	 * appears and its position there
	 */
	private static Map<UncertainValue, SubPotentialAndPositionInTablePotential> getUncertainValues(Potential potential) {
		Map<UncertainValue, SubPotentialAndPositionInTablePotential> uncertainValuesHash = new LinkedHashMap<>();

		boolean isExactDistrPotential = potential instanceof ExactDistrPotential;
		if (potential instanceof TablePotential || isExactDistrPotential) {
			TablePotential tablePotential = (TablePotential)(!isExactDistrPotential? potential:((ExactDistrPotential)potential).getTablePotential());
			UncertainValue[] uncertainValuesPotential = tablePotential.getUncertainValues();
			if (uncertainValuesPotential != null) {
				int i = 0;
				for (UncertainValue auxUncertain : uncertainValuesPotential) {
					if (auxUncertain != null) {
						addIfNonExisting(uncertainValuesHash, auxUncertain,
								new SubPotentialAndPositionInTablePotential(potential, i));
					}
					i = i + 1;
				}
			}
		} else if (potential instanceof TreeADDPotential tree) {
			addTheUncertainValuesOf(tree.getRoot(), uncertainValuesHash);
		}
		return uncertainValuesHash;
	}

	/**
	 * Adds to {@code uncertainValuesHash}, as {@link #addIfNonExisting} does, the uncertain values of the potentials at
	 * the end of the branches of {@code question}, at any depth and in the order of the branches.
	 */
	private static void addTheUncertainValuesOf(TreeADDQuestion question,
			Map<UncertainValue, SubPotentialAndPositionInTablePotential> uncertainValuesHash) {
		for (TreeADDBranch branch : question.getBranches()) {
			if (branch == null) {
				continue;
			}
			if (branch.getSubtree() != null) {
				addTheUncertainValuesOf(branch.getSubtree(), uncertainValuesHash);
			} else if (branch.getLeaf() != null) {
				getUncertainValues(branch.getLeaf()).forEach(
						(uncertainValue, place) -> addIfNonExisting(uncertainValuesHash, uncertainValue, place));
			}
		}
	}

	/**
	 * Adds the pair ({@code auxUncertain}, {@code subPotentialAndPosition}) to {@code uncertainValuesHash} if
	 * {@code auxUncertain} is not already one of its keys.
	 */
	private static void addIfNonExisting(Map<UncertainValue, SubPotentialAndPositionInTablePotential> uncertainValuesHash,
			UncertainValue auxUncertain, SubPotentialAndPositionInTablePotential subPotentialAndPosition) {
		if (!uncertainValuesHash.containsKey(auxUncertain)) {
			uncertainValuesHash.put(auxUncertain, subPotentialAndPosition);
		}
	}

	/**
	 * Returns a new potential with the variables of {@code potential} followed by {@code newVariable}, which repeats
	 * the values and the uncertain values of {@code potential} for each state of {@code newVariable}.
	 */
	private static TablePotential addVariableReplicatingValuesAndUncertainValues(TablePotential potential,
			Variable newVariable) {
		// creates the new potential
		List<Variable> newVariables = new ArrayList<>(potential.getVariables());
		newVariables.add(newVariable);
		// assigns the values of the new potential
		int newVariableNumStates = newVariable.getNumStates();
		double[] values = potential.getValues();
		UncertainValue[] uncertainValues = potential.getUncertainValues();
		boolean hasUncertainty = (uncertainValues != null) && (uncertainValues.length > 0);
		UncertainTablePotential uncertainNew = null;
		TablePotential newPotential;
		if (hasUncertainty) {
			uncertainNew = new UncertainTablePotential(newVariables, potential.getPotentialRole());
			uncertainNew.uncertainValues = new UncertainValue[uncertainNew.getTableSize()];
			newPotential = uncertainNew;
		} else {
			newPotential = new TablePotential(newVariables, potential.getPotentialRole());
		}

		for (int i = 0; i < newVariableNumStates; i++) {
			int offset = i * values.length;
			for (int j = 0; j < values.length; j++) {
				int newPos = j + offset;
				newPotential.getValues()[newPos] = values[j];
				if (hasUncertainty) {
					uncertainNew.uncertainValues[newPos] = uncertainValues[j];
				}
			}
		}
		return newPotential;
	}
	
	private static TablePotential getPotentialTable(Potential pot) {
		boolean isExactDistrPotential = pot instanceof ExactDistrPotential;
		return (!isExactDistrPotential)?(TablePotential)pot:((ExactDistrPotential)pot).getTablePotential();
	}

	/**
	 * Returns a copy of {@code originalNet} in which each relation that holds some of {@code parameters} is replaced,
	 * once, by a copy with the iteration variable of each of them, as
	 * {@link #sampleNetwork(ProbNet, UncertainParameter, double, double, int, String)} says for one.
	 */
	private static ProbNet sampleNetwork(ProbNet originalNet, List<ParameterAnalysisInformation> parameters,
			int numIntervals) {
		ProbNet net = originalNet.copy();
		Map<ParameterAnalysisInformation, Variable> iterationVariables = new LinkedHashMap<>();
		for (ParameterAnalysisInformation parameter : parameters) {
			if (parameter.uncertainParameter != null) {
				iterationVariables.put(parameter, new Variable(parameter.iterationVariableName, numIntervals + 1));
			}
		}
		List<ParameterAnalysisInformation> sampled = new ArrayList<>(iterationVariables.keySet());
		for (List<ParameterAnalysisInformation> sameRelation : groupedBy(sampled, parameter -> parameter.uncertainParameter.potential)) {
			Potential originalPotential = sameRelation.getFirst().uncertainParameter.potential;
			boolean isOriginalPotentialATreeADD = originalPotential instanceof TreeADDPotential;
			Potential newPotential = originalPotential.copy();
			if (isOriginalPotentialATreeADD) {
				for (ParameterAnalysisInformation parameter : sameRelation) {
					newPotential = newPotential.addVariable(iterationVariables.get(parameter));
				}
			}
			for (List<ParameterAnalysisInformation> sameSubPotential :
					groupedBy(sameRelation, parameter -> parameter.uncertainParameter.subPotential)) {
				Potential originalSubPotential = sameSubPotential.getFirst().uncertainParameter.subPotential;
				Potential newSubPotential = isOriginalPotentialATreeADD ? originalSubPotential.copy() : newPotential;
				sampleSubPotential(originalSubPotential, newSubPotential, sameSubPotential,
						sameSubPotential.stream().map(iterationVariables::get).toList(), numIntervals);
				if (isOriginalPotentialATreeADD) {
					replace((TreeADDPotential) originalPotential, (TreeADDPotential) newPotential, originalSubPotential,
							newSubPotential);
				}
			}
			net.removePotential(originalPotential);
			net.addPotential(newPotential);
		}
		return net;
	}

	/**
	 * Gives {@code newSubPotential} the table of {@code originalSubPotential} followed by {@code iterationVariables},
	 * one for each of {@code parameters}: for each configuration of them, the column of each parameter takes its means,
	 * with the cell of each of its parameters at the point of its iteration variable and the other cells readjusted.
	 */
	private static void sampleSubPotential(Potential originalSubPotential, Potential newSubPotential,
			List<ParameterAnalysisInformation> parameters, List<Variable> iterationVariables, int numIntervals) {
		int numPoints = numIntervals + 1;
		boolean isSubPotentialExactDistrPotential = originalSubPotential instanceof ExactDistrPotential;
		TablePotential originalSubPotentialTable = getPotentialTable(originalSubPotential);
		int originalValuesLength = originalSubPotentialTable.getTableSize();
		TablePotential newTablePotential = originalSubPotentialTable;
		for (Variable iterationVariable : iterationVariables) {
			newTablePotential = addVariableReplicatingValuesAndUncertainValues(newTablePotential, iterationVariable);
		}
		List<Variable> newSubPotentialVariables = new ArrayList<>();
		if (isSubPotentialExactDistrPotential) {
			newSubPotentialVariables.add(originalSubPotential.getVariable(0));
		}
		newSubPotentialVariables.addAll(newTablePotential.getVariables());
		newSubPotential.setVariables(newSubPotentialVariables);
		double[] newSubpotentialTableValues = newTablePotential.getValues();
		int numStates = numElementsInColumn(originalSubPotential);
		int numConfigurations = newSubpotentialTableValues.length / originalValuesLength;
		Map<ParameterAnalysisInformation, Integer> positions = new LinkedHashMap<>();
		for (ParameterAnalysisInformation parameter : parameters) {
			positions.put(parameter, getPosition(originalSubPotentialTable, parameter.uncertainParameter.uncertainValue));
		}
		for (List<ParameterAnalysisInformation> sameColumn : groupedBy(parameters, parameter -> positions.get(parameter)
				- calculatePositionUncertainInColumn(originalSubPotentialTable, positions.get(parameter),
				isSubPotentialExactDistrPotential))) {
			int position = positions.get(sameColumn.getFirst());
			int configurationBasePositionInitColumn = position - calculatePositionUncertainInColumn(
					originalSubPotentialTable, position, isSubPotentialExactDistrPotential);
			List<UncertainValue> columnUncertainValues =
					originalSubPotentialTable.getUncertainColumn(configurationBasePositionInitColumn, numStates);
			Sampler sampler = new SystematicSampling();
			double[] sampledConfigurationValues = sampler.generateSample(columnUncertainValues, numStates,
					initializeTypeFunctions());
			for (int configuration = 0; configuration < numConfigurations; configuration++) {
				double[] auxSampledConfigurationValues = sampledConfigurationValues.clone();
				Map<Integer, Double> valuesToAssign = new LinkedHashMap<>();
				for (ParameterAnalysisInformation parameter : sameColumn) {
					int point = configuration;
					for (int k = 0; k < parameters.indexOf(parameter); k++) {
						point /= numPoints;
					}
					point %= numPoints;
					valuesToAssign.put(calculatePositionUncertainInColumn(originalSubPotentialTable,
							positions.get(parameter), isSubPotentialExactDistrPotential),
							parameter.min + point * (parameter.max - parameter.min) / numIntervals);
				}
				replaceValuesAndRedistributeComplements(auxSampledConfigurationValues, sampler, valuesToAssign);
				copyInArray(newSubpotentialTableValues,
						configurationBasePositionInitColumn + configuration * originalValuesLength,
						auxSampledConfigurationValues);
			}
		}
		TablePotential auxTablePotential = getPotentialTable(newSubPotential);
		auxTablePotential.setValues(newSubpotentialTableValues);
		auxTablePotential.setUncertainValues(new UncertainValue[newSubpotentialTableValues.length]);
	}

	/** Splits {@code parameters} into groups with the same key, the same object, in the order of their first one. */
	private static List<List<ParameterAnalysisInformation>> groupedBy(List<ParameterAnalysisInformation> parameters,
			Function<ParameterAnalysisInformation, Object> key) {
		List<List<ParameterAnalysisInformation>> groups = new ArrayList<>();
		for (ParameterAnalysisInformation parameter : parameters) {
			Object itsKey = key.apply(parameter);
			groups.stream().filter(group -> sameKey(key.apply(group.getFirst()), itsKey)).findFirst()
				  .ifPresentOrElse(group -> group.add(parameter), () -> groups.add(new ArrayList<>(List.of(parameter))));
		}
		return groups;
	}

	private static boolean sameKey(Object one, Object other) {
		return one instanceof Integer ? one.equals(other) : one == other;
	}

	private static ProbNet networkSample(ProbNet originalNet, List<ParameterAnalysisInformation> parameters, int numIntervals, int interval) {
		
		ProbNet net = originalNet.copy();

		UncertainParameter uncertainParameter;
		List<Class<? extends ProbDensFunction>> functionTypes = initializeTypeFunctions();

		for (ParameterAnalysisInformation parameter : parameters) {
			uncertainParameter = parameter.uncertainParameter;
			if (uncertainParameter != null) {
				Potential originalPotential = uncertainParameter.potential;
				Potential newPotential = originalPotential.copy();
				Potential originalSubPotential = uncertainParameter.subPotential;
                boolean isSubPotentialExactDistrPotential = originalSubPotential instanceof ExactDistrPotential;
                TablePotential originalSubPotentialTable = getPotentialTable(originalSubPotential);
                boolean isOriginalPotentialATreeADD = originalPotential instanceof TreeADDPotential;
                Potential newSubPotential = isOriginalPotentialATreeADD ? originalSubPotential.copy() : newPotential;
				int position = getPosition(originalSubPotentialTable, uncertainParameter.uncertainValue);
				int posUncertainInColumn = calculatePositionUncertainInColumn(originalSubPotentialTable, position, isSubPotentialExactDistrPotential);
				
				List<Variable> newTablePotentialVariables = originalSubPotentialTable.getVariables();
				List<Variable> newSubPotentialVariables = new ArrayList<>();
				if (isSubPotentialExactDistrPotential) {
					newSubPotentialVariables.add(originalSubPotential.getVariable(0));
				}
				newSubPotentialVariables.addAll(newTablePotentialVariables);
				newSubPotential.setVariables(newSubPotentialVariables);
				TablePotential newSubPotentialTable = getPotentialTable(newSubPotential);
				if (newSubPotentialTable != newSubPotential) {
					newSubPotentialTable.setVariables(newTablePotentialVariables);
				}
				double min = parameter.min;
				double pointsDistance = (parameter.max - min) / numIntervals;
				int numStates = numElementsInColumn(originalSubPotential);
				int configurationBasePositionInitColumn = position - posUncertainInColumn;
				List<UncertainValue> columnUncertainValues =
						originalSubPotentialTable.getUncertainColumn(configurationBasePositionInitColumn, numStates);
				Sampler sampler = new SystematicSampling();
				double[] sampledConfigurationValues = sampler.generateSample(columnUncertainValues, numStates, functionTypes);
				double[] auxSampledConfigurationValues = new double[numStates];
				double auxValueToAssign = min+(pointsDistance*interval);
				double[] newSubpotentialTableValues = newSubPotentialTable.getValues();
								
				System.arraycopy(sampledConfigurationValues, 0, auxSampledConfigurationValues, 0, numStates);
				replaceValueAndRedistributeComplements(auxSampledConfigurationValues, sampler, posUncertainInColumn,
							auxValueToAssign);					
				copyInArray(newSubpotentialTableValues, configurationBasePositionInitColumn,
                            auxSampledConfigurationValues);
                
                TablePotential auxTablePotential = getPotentialTable(newSubPotential);
				auxTablePotential.setValues(newSubpotentialTableValues);
				auxTablePotential.setUncertainValues(new UncertainValue[newSubpotentialTableValues.length]);
				
				if (isOriginalPotentialATreeADD) {
					replace((TreeADDPotential)originalPotential, (TreeADDPotential) newPotential, originalSubPotential, newSubPotential);
				}
				net.removePotential(originalPotential);
				net.addPotential(newPotential);
			}
		}
		return net;
	}
	

	/**
	 * Puts {@code newValue} in the position {@code posToReplace} of the column and adjusts the rest so that the column
	 * keeps its sum: the other Dirichlet in proportion, if it is a Dirichlet; the complements, otherwise.
	 */
	private static void replaceValueAndRedistributeComplements(double[] samples, Sampler sampler, int posToReplace,
			double newValue) {
		replaceValuesAndRedistributeComplements(samples, sampler, Map.of(posToReplace, newValue));
	}

	/**
	 * Puts each value of {@code newValues} in its position of the column and adjusts the rest so that the column keeps
	 * its sum: the other Dirichlet in proportion, if one of the positions is a Dirichlet; the complements, otherwise.
	 */
	private static void replaceValuesAndRedistributeComplements(double[] samples, Sampler sampler,
			Map<Integer, Double> newValues) {
		double oldValue = 0;
		double newValue = 0;
		for (Map.Entry<Integer, Double> entry : newValues.entrySet()) {
			oldValue += samples[entry.getKey()];
			newValue += entry.getValue();
			samples[entry.getKey()] = entry.getValue();
		}
		int[] dirichlets = sampler.samplerUncertainValues.indexesDirichlet;
		if (Arrays.stream(dirichlets).anyMatch(newValues::containsKey)) {
			double others = Arrays.stream(dirichlets).filter(index -> !newValues.containsKey(index))
								  .mapToDouble(index -> samples[index]).sum();
			for (int index : dirichlets) {
				if (!newValues.containsKey(index)) {
					samples[index] *= (others + oldValue - newValue) / others;
				}
			}
			return;
		}
		ComplementFamily complemFamily = sampler.samplerUncertainValues.complementFamily;
		ComplementFamily auxComplementFamily = new ComplementFamily(complemFamily.family);
		auxComplementFamily.setProbMass(complemFamily.getProbMass() + oldValue - newValue);
		double[] newComplementSamples = auxComplementFamily.getSample();
		placeInArray(samples, sampler.samplerUncertainValues.indexesComplement, newComplementSamples);
	}

	private static int calculatePositionUncertainInColumn(TablePotential potential, int position, boolean isOriginalPotentialAnExactDistrPotential) {
		int posInCol;
		//if (potential.getVariable(0).getVariableType().equals(VariableType.NUMERIC)) {
		if (isOriginalPotentialAnExactDistrPotential) {
			posInCol = 0;
		} else {//Probability potential
            Variable variable = potential.getVariable(0);
            posInCol = position % variable.getNumStates();
		}
		return posInCol;
	}

	/**
	 * Returns a copy of {@code originalNet} in which the potential of {@code uncertainParameter} has a new variable,
	 * named {@code iterationVariableName}, with {@code numIntervals + 1} states. For each state, the cell of the
	 * parameter takes one of {@code numIntervals + 1} equally spaced points from {@code min} to {@code max}, and the
	 * other values of its column take their means, with the other values of a Dirichlet, or else the complements,
	 * readjusted to keep the sum of the column. In the copy, the table that holds the parameter has no uncertain
	 * values.
	 *
	 * @param numIntervals number of intervals between {@code min} and {@code max}
	 */
	public static ProbNet sampleNetwork(ProbNet originalNet, UncertainParameter uncertainParameter, double min,
			double max, int numIntervals, String iterationVariableName) {
		List<ParameterAnalysisInformation> parameters = Collections
				.singletonList(new ParameterAnalysisInformation(uncertainParameter, min, max, iterationVariableName));
		return SystematicSampling.sampleNetwork(originalNet, parameters, numIntervals);
	}

	/**
	 * Returns, for two parameters at once, what
	 * {@link #sampleNetwork(ProbNet, UncertainParameter, double, double, int, String)} returns for one; each parameter
	 * has its own range and its own new variable.
	 */
	public static ProbNet sampleNetwork(ProbNet originalNet, UncertainParameter uncertainParameter1, double min1,
			double max1, UncertainParameter uncertainParameter2, double min2, double max2, int numIntervals,
			String iterationVariableName1, String iterationVariableName2) {
		List<ParameterAnalysisInformation> parameters = Arrays
				.asList(new ParameterAnalysisInformation(uncertainParameter1, min1, max1, iterationVariableName1),
						new ParameterAnalysisInformation(uncertainParameter2, min2, max2, iterationVariableName2));
		return SystematicSampling.sampleNetwork(originalNet, parameters, numIntervals);
	}	
	
	/**
	 * Returns a copy of {@code originalNet} in which the cell of {@code uncertainParameter} takes the value
	 * {@code min + interval * (max - min) / numIntervals} and the other values of its column take their means, with
	 * the other values of a Dirichlet, or else the complements, readjusted to keep the sum of the column. In the copy,
	 * the table that holds the parameter has no uncertain values. {@code iterationVariableName} is not used.
	 */
	
	public static ProbNet networkSample(ProbNet originalNet, UncertainParameter uncertainParameter, double min,
			double max, int numIntervals, String iterationVariableName, int interval) {
		List<ParameterAnalysisInformation> parameters = Collections
				.singletonList(new ParameterAnalysisInformation(uncertainParameter, min, max, iterationVariableName));
		return SystematicSampling.networkSample(originalNet, parameters, numIntervals, interval);
	}

	private static void replace(TreeADDPotential originalPotential, TreeADDPotential newPotential, Potential subPotToReplace, Potential newSubPot) {
		replace(originalPotential.getRoot(), newPotential.getRoot(), subPotToReplace, newSubPot);
	}

	private static void replace(TreeADDQuestion original, TreeADDQuestion copy, Potential subPotToReplace, Potential newSubPot) {
		List<TreeADDBranch> branches = original.getBranches();
		if (branches != null)
			for (int i=0;i<branches.size();i++) {
				TreeADDBranch treeADDBranch = branches.get(i);
				if (treeADDBranch != null) {
					replace(treeADDBranch, copy.getBranches().get(i), subPotToReplace, newSubPot);
				}
			}
	}

	private static void replace(TreeADDBranch treeADDBranchOrig, TreeADDBranch treeADDBranchNew, Potential subPotToReplace, Potential newSubPot) {
		if (treeADDBranchOrig.isReference()) {
			return; // it follows its labeled branch
		}
		if (treeADDBranchOrig.getLeaf() == subPotToReplace) {
			treeADDBranchNew.setLeaf(newSubPot);
		} else if (treeADDBranchOrig.getSubtree() != null) {
			replace(treeADDBranchOrig.getSubtree(), treeADDBranchNew.getSubtree(), subPotToReplace, newSubPot);
		}
	}

	/**
	 * Returns the first uncertain parameter of {@code net} whose value is named {@code parameterName}, or {@code null}
	 * if there is none.
	 */
	public static UncertainParameter getUncertainParameter(ProbNet net, String parameterName) {
		List<UncertainParameter> uncertainParameters = SystematicSampling.getUncertainParameters(net);
		return getUncertainParameter(uncertainParameters, parameterName);
	}

	/**
	 * @return The position in the uncertain values table of "potential" where "uncertainValue" is placed, or -1 if it
	 * is not there
	 */
	private static int getPosition(TablePotential potential, UncertainValue uncertainValue) {
		int pos = -1;
		boolean found = false;
		UncertainValue[] uncertainValues = potential.getUncertainValues();
		for (int i = 0; i < uncertainValues.length && !found; i++) {
			found = uncertainValues[i] == uncertainValue;
			if (found) {
				pos = i;
			}
		}
		return pos;
	}

	/*public static TablePotential getExpectedUtilitySystematicSampling(ProbNet net, String parameterName, double min, double max,
			 int numIntervals, String iterationVariableName){
		ProbNet newNet = sampleNetwork(net,parameterName,min,max,numIntervals,iterationVariableName);
		Variable iterVariable = null;
		try {
			iterVariable = newNet.getVariable(iterationVariableName);
		} catch (NodeNotFoundException e) {
			e.printStackTrace();
		}
		VariableElimination algorithm = null;
		try {
			algorithm = new VariableElimination(newNet);
		} catch (NotEvaluableNetworkException e) {
			e.printStackTrace();
		}
		algorithm.setConditioningVariables(Arrays.asList(iterVariable));
		TablePotential globalUtility = null;
		try {
			globalUtility = algorithm.getGlobalUtility();
		} catch (IncompatibleEvidenceException e) {
			e.printStackTrace();
		} catch (UnexpectedInferenceException e) {
			e.printStackTrace();
		}
		return globalUtility;
		
	}*/

	/**
	 * @return the first of {@code uncertainParameters} whose value is named {@code parameterName}, or {@code null} if
	 * there is none
	 */
	private static UncertainParameter getUncertainParameter(List<UncertainParameter> uncertainParameters,
			String parameterName) {
		UncertainParameter paramFound = null;
		boolean found = false;
		for (int i = 0; i < uncertainParameters.size() && !found; i++) {
			UncertainParameter auxUncertain = uncertainParameters.get(i);
			String auxName = auxUncertain.uncertainValue.getName();
			if (auxName != null && auxName.equals(parameterName)) {
				found = true;
				paramFound = auxUncertain;
			}
		}
		return paramFound;
	}

	/** Returns the mean of each member of {@code family} instead of a random sample. */
	@Override protected double[] getSample(FamilyDistribution family, Random randomGenerator) {
		return family.getMean();
	}

	/** Returns {@code null}: this sampler draws nothing at random. */
	@Override protected Random getRandomGenerator() {
		return null;
	}

	private static class SubPotentialAndPositionInTablePotential {

		private final Potential subPotential;
		private final int position;

		public SubPotentialAndPositionInTablePotential(Potential subPotential, int position) {
			this.subPotential = subPotential;
			this.position = position;
		}

		public Potential getSubPotential() {
			return subPotential;
		}

		public int getPosition() {
			return position;
		}

	}

	private static class ParameterAnalysisInformation {
		final UncertainParameter uncertainParameter;
		final double min;
		final double max;
		final String iterationVariableName;

		public ParameterAnalysisInformation(UncertainParameter uncertainParameter, double min, double max,
				String iterationVariableName) {
			this.uncertainParameter = uncertainParameter;
			this.min = min;
			this.max = max;
			this.iterationVariableName = iterationVariableName;
		}

	}
}
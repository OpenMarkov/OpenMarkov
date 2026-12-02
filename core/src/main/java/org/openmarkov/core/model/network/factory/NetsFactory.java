/*
 * Copyright (c) CISIAD, UNED, Spain,  2018. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network.factory;

import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.ExactDistrPotential;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.SumPotential;
import org.openmarkov.core.model.network.potential.TablePotential;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Base class of the factories that build some of the networks used in the tests, with the names,
 * states and helper methods they share. Networks are built with Java statements, without parsing
 * any file.
 *
 * @author manolo
 */
public class NetsFactory {

	public static final String diseaseName = "Disease";
	public static final String testResultName = "Result of test";
    public static final String[] diseaseStates = {"present", "absent"};
    
    public static final String[] testResultStates = {"positive", "negative"};
    
    public static final String[] yesNoStates = {"yes", "no"};

	private static List<Variable> createVariableList(Variable... variables) {
		List<Variable> list = new ArrayList<>();
        Collections.addAll(list, variables);
		return list;

	}

	/**
	 * Returns the probabilities of the two states of a disease, present and absent, in that order:
	 * {@code prevalence} and its complement.
	 */
	protected static double[] valuesAPrioriDisease(double prevalence) {
        
        double[] values = new double[2];
		values[0] = prevalence;
		values[1] = 1.0 - prevalence;

		return values;
	}

	/**
	 * Returns the conditional probability table of a test result with states positive and negative
	 * given a disease with states present and absent, the result being the first variable of the table.
	 */
	protected static double[] valuesCPTResultTest(double sensitivity, double specificity) {

		double[] values = { sensitivity, 1.0 - sensitivity, 1.0 - specificity, specificity };
		//double [] values = {specificity, 1.0-specificity, 1.0-sensitivity, sensitivity};

		return values;
	}

	/**
	 * Returns the conditional probability table of a test result Y with three states (positive,
	 * negative, no result) given a disease X (present, absent) and the decision T of doing the test
	 * (yes, no), with the variables in the order Y, X, T. When the test is not done, the result is
	 * always the third state.
	 */
	protected static double[] valuesCPTResultTestDecisionTestYXT(double sensitivity, double specificity) {

		double[] values = { sensitivity, 1.0 - sensitivity, 0.0, 1.0 - specificity, specificity, 0.0, 0.0, 0.0, 1.0,
				0.0, 0.0, 1.0 };

		return values;
	}

	protected static void addPotentials(ProbNet net, Potential... potentials) {
		for (int i = 0; i < potentials.length; i++) {
			net.addPotential(potentials[i]);
		}
	}

	/**
	 * Adds to the network a node of type {@code nodeType} for each variable.
	 */
	protected static void addVariables(ProbNet net, NodeType nodeType, Variable... variables) {
		for (int i = 0; i < variables.length; i++) {
			net.addNode(variables[i], nodeType);
		}
	}

	protected static TablePotential createTablePotential(PotentialRole role, double[] values, Variable... variables) {

		return new TablePotential(createVariableList(variables), role, values);
	}

	protected static ExactDistrPotential createExactDistrPotential(PotentialRole role, double[] values,
			Variable... variables) {

		return new ExactDistrPotential(createVariableList(variables), role, values);
	}

	/**
	 * Creates the potential of a super-value node: the sum of the utilities of its parents.
	 *
	 * @param varSV the variable of the super-value node, which goes first
	 * @param parents the variables whose utilities are added up
	 * @return A SumPotential over the super-value variable and its parents
	 */
	protected static SumPotential createSumPotential(Variable varSV, Variable... parents) {
		List<Variable> variables = new ArrayList<>();
		variables.add(varSV);
		variables.addAll(createVariableList(parents));
		return new SumPotential(variables, PotentialRole.CONDITIONAL_PROBABILITY);
	}

	/**
	 * Sets, in each variable, the additional property named {@code relevance} to {@code value}.
	 */
	protected static void setAdditionalProperties(String relevance, String value, Variable... variables) {
		for (Variable variable : variables) {
			variable.setAdditionalProperty(relevance, value);
		}

	}

	protected static TablePotential createPotentialDisease(double prevalence, PotentialRole roleProbability,
			Variable variableX) {
		double[] tableX = valuesAPrioriDisease(prevalence);
		TablePotential potentialX = createTablePotential(roleProbability, tableX, variableX);
		return potentialX;
	}

	/**
	 * Names that some factory methods give to the networks they build.
	 */
	public enum NamesNetworks {
		//IDs
		ONE_CHANCE_ID, ONE_DECISION_ID, NO_KNOWLEDGE_ID, PERFECT_KNOWLEDGE_ID, DIAGNOSIS_ID, DECIDE_TEST_ID, DECIDE_TEST_SYMPTOM_ID,

		//DANs
		ONE_CHANCE_DAN, BLIND_TREATMENT_DAN, PERFECT_INFORMATION_TREATMENT_DAN, DECIDE_TEST_DAN, TWO_TEST_DAN, DIABETES_DAN, DATING_DAN, REACTOR_DAN, WOOER_DAN, PERFECT_INFORMATION_TREATMENT_RESTRICTED_DAN, MEDIASTINET_DAN, BRANCH_ACCEPT_DATING_SIMPLIFIED_DAN, DATING_TV_BAD_DAN, DATING_ACCEPT_NO_DAN, USED_CAR_BUYER_DAN, N_TESTS

	}

}

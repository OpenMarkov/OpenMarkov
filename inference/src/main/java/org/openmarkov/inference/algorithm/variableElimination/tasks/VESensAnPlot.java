/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.inference.algorithm.variableElimination.tasks;

import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.inference.InferenceProgress;
import org.openmarkov.core.inference.tasks.SensitivityAnalysis;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.modelUncertainty.AxisVariation;
import org.openmarkov.core.model.network.modelUncertainty.SystematicSampling;
import org.openmarkov.core.model.network.modelUncertainty.UncertainParameter;
import org.openmarkov.core.model.network.potential.DistributionsOfAColumn;
import org.openmarkov.core.model.network.potential.TablePotential;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/**
 * Sensitivity analysis of one uncertain parameter by variable elimination: the global expected utility of the
 * network for each of a set of values of the parameter, computed when the object is built.
 *
 * @author jperez-martin
 */
public class VESensAnPlot implements SensitivityAnalysis {

	private final HashMap<UncertainParameter, TablePotential> uncertainParametersPotentials;
	private final ProbNet probNet;

	/**
	 * Makes the analysis without keeping any decision out of the elimination.
	 *
	 * @param probNet The network used in the inference
	 * @throws NotEvaluableNetworkException.NotApplicableNetwork if variable elimination cannot evaluate networks of
	 *                                                          its type
	 */
	public VESensAnPlot(ProbNet probNet, EvidenceCase preResolutionEvidence, UncertainParameter uncertainParameter,
			AxisVariation axisVariation, int numberOfIntervals)
			throws NonProjectablePotentialException, IncompatibleEvidenceException, NotEvaluableNetworkException.NotApplicableNetwork, ConstraintViolatedException {
		this(probNet, preResolutionEvidence, uncertainParameter, axisVariation, numberOfIntervals, null);
	}

	/** Makes the analysis when nobody follows its progress. */
	public VESensAnPlot(ProbNet probNet, EvidenceCase preResolutionEvidence, UncertainParameter uncertainParameter,
			AxisVariation axisVariation, int numberOfIntervals, Variable decisionVariable)
			throws NonProjectablePotentialException, IncompatibleEvidenceException, NotEvaluableNetworkException.NotApplicableNetwork, ConstraintViolatedException {
		this(probNet, preResolutionEvidence, uncertainParameter, axisVariation, numberOfIntervals, decisionVariable,
				new InferenceProgress());
	}

	/**
	 * Makes the analysis: the parameter takes the {@code numberOfIntervals + 1} equally spaced values between the
	 * ends its axis variation gives, and a {@link VEEvaluation} of the sampled network gives the utility for each
	 * of them.
	 *
	 * @param decisionVariable a decision kept out of the elimination, so that the utility is also given for each of
	 *                         its options; {@code null} for none
	 * @param progress         where the part of the analysis that is done is written, and where a request to stop it is
	 *                         read
	 */
	public VESensAnPlot(ProbNet probNet, EvidenceCase preResolutionEvidence, UncertainParameter uncertainParameter,
			AxisVariation axisVariation, int numberOfIntervals, Variable decisionVariable, InferenceProgress progress)
			throws NonProjectablePotentialException, IncompatibleEvidenceException, NotEvaluableNetworkException.NotApplicableNetwork, ConstraintViolatedException {
		DistributionsOfAColumn.mustGoTogetherIn(probNet);
		this.probNet = probNet.copy();
		uncertainParametersPotentials = new HashMap<>();

		String iterationVariableName = "***Iteration***";
        double hMin = axisVariation.getMinValue(uncertainParameter);
		double hMax = axisVariation.getMaxValue(uncertainParameter);
		ProbNet sampledProbNet = SystematicSampling
				.sampleNetwork(this.probNet, uncertainParameter, hMin, hMax, numberOfIntervals, iterationVariableName);

		List<Variable> variablesConditioning = new ArrayList<>();
        Variable conditionedVariable = sampledProbNet.getVariable(iterationVariableName);
        variablesConditioning.add(conditionedVariable);
        
        if (decisionVariable != null) {
			variablesConditioning.add(decisionVariable);
		}
        
        VEEvaluation veEvaluation = new VEEvaluation(sampledProbNet);
		veEvaluation.setProgress(progress);
		veEvaluation.setPreResolutionEvidence(preResolutionEvidence);
		veEvaluation.setConditioningVariables(variablesConditioning);

		// Collect the conditional potential
        
        TablePotential globalUtility = veEvaluation.getUtility();
        
        if (globalUtility != null) {
            globalUtility = UtilityTables.over(variablesConditioning, globalUtility);
        }
        
        uncertainParametersPotentials.put(uncertainParameter, globalUtility);

	}

	@Override public HashMap<UncertainParameter, TablePotential> getUncertainParametersPotentials() {
		return uncertainParametersPotentials;
	}

	/** Does nothing: the evidence is given to the constructor. */
	@Override public void setPreResolutionEvidence(EvidenceCase preresolutionEvidence) {

	}

	/** Does nothing: this task chooses its own conditioning variables. */
	@Override public void setConditioningVariables(List<Variable> conditioningVariables) {

	}
}

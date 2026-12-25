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
 * Sensitivity analysis of two uncertain parameters at once by variable elimination: the global expected utility of
 * the network for each pair of values of the parameters, computed when the object is built.
 *
 * @author jperez-martin
 */
public class VESensAnMap implements SensitivityAnalysis {
	private final HashMap<UncertainParameter, TablePotential> uncertainParametersPotentials;
	private final ProbNet probNet;

	/** Makes the analysis without keeping any decision out of the elimination. */
	public VESensAnMap(ProbNet probNet, EvidenceCase preResolutionEvidence, UncertainParameter hUncertainParameter,
			AxisVariation hAxisVariation, UncertainParameter vUncertainParameter, AxisVariation vAxisVariation,
					   int numberOfIntervals) throws IncompatibleEvidenceException, NotEvaluableNetworkException.NotApplicableNetwork, NonProjectablePotentialException, ConstraintViolatedException {
		this(probNet, preResolutionEvidence, hUncertainParameter, hAxisVariation, vUncertainParameter, vAxisVariation,
				numberOfIntervals, null);
	}

	/** Makes the analysis when nobody follows its progress. */
	public VESensAnMap(ProbNet probNet, EvidenceCase preResolutionEvidence, UncertainParameter hUncertainParameter,
			AxisVariation hAxisVariation, UncertainParameter vUncertainParameter, AxisVariation vAxisVariation,
			int numberOfIntervals, Variable decisionVariable)
			throws IncompatibleEvidenceException, NotEvaluableNetworkException.NotApplicableNetwork, NonProjectablePotentialException, ConstraintViolatedException {
		this(probNet, preResolutionEvidence, hUncertainParameter, hAxisVariation, vUncertainParameter, vAxisVariation,
				numberOfIntervals, decisionVariable, new InferenceProgress());
	}

	/**
	 * Makes the analysis: each parameter takes the {@code numberOfIntervals + 1} equally spaced values between the
	 * ends its axis variation gives, and a {@link VEEvaluation} of the sampled network gives the utility for each
	 * pair of values. The result is kept under {@code hUncertainParameter}.
	 *
	 * @param hUncertainParameter the parameter of the horizontal axis
	 * @param vUncertainParameter the parameter of the vertical axis
	 * @param decisionVariable    a decision kept out of the elimination, so that the utility is also given for each
	 *                            of its options; {@code null} for none
	 * @param progress            where the part of the analysis that is done is written, and where a request to stop it is
	 *                            read
	 */
	public VESensAnMap(ProbNet probNet, EvidenceCase preResolutionEvidence, UncertainParameter hUncertainParameter,
			AxisVariation hAxisVariation, UncertainParameter vUncertainParameter, AxisVariation vAxisVariation,
			int numberOfIntervals, Variable decisionVariable, InferenceProgress progress)
			throws IncompatibleEvidenceException, NotEvaluableNetworkException.NotApplicableNetwork, NonProjectablePotentialException, ConstraintViolatedException {

		DistributionsOfAColumn.mustGoTogetherIn(probNet);
		this.probNet = probNet.copy();
		uncertainParametersPotentials = new HashMap<>();

		String iterationFirstVariableName = "***Iteration***";
		String iterationSecondVariableName = "***Iteration2***";
        double hMin = hAxisVariation.getMinValue(hUncertainParameter);
		double hMax = hAxisVariation.getMaxValue(hUncertainParameter);
		double vMin = vAxisVariation.getMinValue(vUncertainParameter);
		double vMax = vAxisVariation.getMaxValue(vUncertainParameter);

		ProbNet sampledProbNet = SystematicSampling
				.sampleNetwork(this.probNet, hUncertainParameter, hMin, hMax, vUncertainParameter, vMin, vMax,
						numberOfIntervals, iterationFirstVariableName, iterationSecondVariableName);

		List<Variable> variablesConditioning = new ArrayList<>();
        variablesConditioning.add(sampledProbNet.getVariable(iterationFirstVariableName));
        variablesConditioning.add(sampledProbNet.getVariable(iterationSecondVariableName));
        
        if (decisionVariable != null) {
			variablesConditioning.add(decisionVariable);
		}
        
        VEEvaluation veEvaluation = new VEEvaluation(sampledProbNet);
		veEvaluation.setProgress(progress);
		veEvaluation.setPreResolutionEvidence(preResolutionEvidence);
		veEvaluation.setConditioningVariables(variablesConditioning);

		// Collect the conditional potential
		TablePotential globalUtility = null;
            globalUtility = veEvaluation.getUtility();
            if (globalUtility != null) {
				globalUtility = UtilityTables.over(variablesConditioning, globalUtility);
			}
        uncertainParametersPotentials.put(hUncertainParameter, globalUtility);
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

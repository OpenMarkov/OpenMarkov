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
import org.openmarkov.core.model.network.modelUncertainty.DomainInterval;
import org.openmarkov.core.model.network.modelUncertainty.SystematicSampling;
import org.openmarkov.core.model.network.modelUncertainty.UncertainParameter;
import org.openmarkov.core.model.network.potential.DistributionsOfAColumn;
import org.openmarkov.core.model.network.potential.TablePotential;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/**
 * Sensitivity analysis of several uncertain parameters, one at a time, by variable elimination, for the tornado
 * and spider diagrams: the global expected utility of the network for each of a set of values of each parameter,
 * computed when the object is built.
 *
 * @author jperez-martin
 */
public class VESensAnTornadoSpider implements SensitivityAnalysis {

	/**
     * Potentials of each {@code UncertainParameter } conditioned on a dummy
	 * variable
	 */
	private final HashMap<UncertainParameter, TablePotential> uncertainParametersPotentials;
	private final ProbNet probNet;
	private final HashMap<UncertainParameter, DomainInterval> sampledInterval;

	

	/** Makes the analysis without keeping any decision out of the elimination. */
	public VESensAnTornadoSpider(ProbNet network, EvidenceCase preResolutionEvidence,
			List<UncertainParameter> uncertainParameters, AxisVariation axisVariation, int numberOfIntervals)
			throws NonProjectablePotentialException, IncompatibleEvidenceException, NotEvaluableNetworkException.NotApplicableNetwork, ConstraintViolatedException {
		this(network, preResolutionEvidence, uncertainParameters, axisVariation, numberOfIntervals, null);
	}

	/** Makes the analysis when nobody follows its progress. */
	public VESensAnTornadoSpider(ProbNet network, EvidenceCase preResolutionEvidence,
			List<UncertainParameter> uncertainParameters, AxisVariation axisVariation, int numberOfIntervals,
			Variable decisionVariable)
			throws NonProjectablePotentialException, IncompatibleEvidenceException, NotEvaluableNetworkException.NotApplicableNetwork, ConstraintViolatedException {
		this(network, preResolutionEvidence, uncertainParameters, axisVariation, numberOfIntervals, decisionVariable,
				new InferenceProgress());
	}

	/**
	 * Makes the analysis: each parameter, one at a time, takes the {@code numberOfIntervals + 1} equally spaced
	 * values between the ends its axis variation gives, and a {@link VEEvaluation} of the sampled network gives the
	 * utility for each of them.
	 *
	 * @param decisionVariable a decision kept out of the elimination, so that the utility is also given for each of
	 *                         its options; {@code null} for none
	 * @param progress         where the part of the analysis that is done is written, and where a request to stop it is
	 *                         read
	 */
	public VESensAnTornadoSpider(ProbNet network, EvidenceCase preResolutionEvidence,
			List<UncertainParameter> uncertainParameters, AxisVariation axisVariation, int numberOfIntervals,
								 Variable decisionVariable, InferenceProgress progress) throws NonProjectablePotentialException, IncompatibleEvidenceException, NotEvaluableNetworkException.NotApplicableNetwork, ConstraintViolatedException {
		DistributionsOfAColumn.mustGoTogetherIn(network);
		this.probNet = network.copy();
		uncertainParametersPotentials = new HashMap<>();
		
		sampledInterval = new HashMap<>();

		String iterationVariableName = "***Iteration***";
		progress.start(InferenceProgress.Stage.PARAMETERS);
		int parametersDone = 0;
		for (UncertainParameter uncertainParameter : uncertainParameters) {
            double hMin = axisVariation.getMinValue(uncertainParameter);
			double hMax = axisVariation.getMaxValue(uncertainParameter);
			sampledInterval.put(uncertainParameter, new DomainInterval(hMin,hMax));
			 
			ProbNet sampledProbNet = SystematicSampling.sampleNetwork(this.probNet, uncertainParameter, hMin, hMax,
					numberOfIntervals, iterationVariableName);

			List<Variable> conditioningVariables = new ArrayList<>();
            Variable conditionedVariable = sampledProbNet.getVariable(iterationVariableName);
            conditioningVariables.add(conditionedVariable);
            
            if (decisionVariable != null) {
				conditioningVariables.add(decisionVariable);
			}
            
            VEEvaluation veEvaluation = new VEEvaluation(sampledProbNet);
			veEvaluation.setProgress(progress.part((double) parametersDone / uncertainParameters.size(),
					(parametersDone + 1.0) / uncertainParameters.size()));
			veEvaluation.setPreResolutionEvidence(preResolutionEvidence);
			veEvaluation.setConditioningVariables(conditioningVariables);

			// Collect the conditional potential
            
            TablePotential globalUtility = veEvaluation.getUtility();
            
            if (globalUtility != null) {
                globalUtility = UtilityTables.over(conditioningVariables, globalUtility);
            }
            
            uncertainParametersPotentials.put(uncertainParameter, globalUtility);
			progress.advanceTo((double) ++parametersDone / uncertainParameters.size());
		}
	}

	@Override public HashMap<UncertainParameter, TablePotential> getUncertainParametersPotentials() {
		return uncertainParametersPotentials;
	}


	/** Does nothing: the evidence is given to the constructor. */
	@Override
	public void setPreResolutionEvidence(EvidenceCase preresolutionEvidence) {

	}

	/** Does nothing: this task chooses its own conditioning variables. */
	@Override
	public void setConditioningVariables(List<Variable> conditioningVariables) {

	}
	
	public HashMap<UncertainParameter, DomainInterval> getSampledInterval() {
		return sampledInterval;
	}
}

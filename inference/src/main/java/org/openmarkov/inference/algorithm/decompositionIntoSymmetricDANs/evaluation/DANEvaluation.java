/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.inference.algorithm.decompositionIntoSymmetricDANs.evaluation;

import java.util.List;

import org.jetbrains.annotations.Nullable;
import org.openmarkov.core.inference.tasks.Evaluation;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.StrategyCarrier;
import org.openmarkov.core.model.network.potential.StrategyTree;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.inference.algorithm.decompositionIntoSymmetricDANs.core.DANInference;

/**
 * Evaluation whose results are those of the {@link DANInference} that each subclass creates in its constructor. The
 * evidence is given to the constructor: the setters of {@link Evaluation} are not supported.
 */
public abstract class DANEvaluation implements Evaluation {
	
	DANInference inferenceProcess;
	
		
	/** Returns whether some value of {@code pot} is not in [0, 1]; false if {@code pot} is {@code null}. */
	public static boolean hasIncorrectProbability(TablePotential pot) {
		boolean isCorrect = true;
		if (pot != null) {
			double[] values = pot.getValues();
			for (int i = 0; i < values.length && isCorrect; i++) {
				double value = values[i];
				isCorrect = value >= 0.0 && value <= 1.0;
			}
		}
		return !isCorrect;
	}

	/** Returns whether some value of {@code pot} is exactly {@code v}; false if {@code pot} is {@code null}. */
	public static boolean containsValue(TablePotential pot, double v) {
		boolean containsValue = false;
		if (pot != null) {
			double[] values = pot.getValues();
			for (int i = 0; i < values.length && !containsValue; i++) {
				containsValue = values[i] == v;
			}
		}
		return containsValue;
	}


	@Override public TablePotential getProbability() {
		return inferenceProcess.getProbability();
	}

	@Override public TablePotential getUtility() {
		return (TablePotential) inferenceProcess.getUtility();
	}
	
	/** Not supported: always throws {@code UnsupportedOperationException}. */
	@Override
	public void setPreResolutionEvidence(EvidenceCase preresolutionEvidence) {
		throw new UnsupportedOperationException(
				"setPreResolutionEvidence not implemented for " + getClass().getSimpleName());
	}

	/** Not supported: always throws {@code UnsupportedOperationException}. */
	@Override
	public void setConditioningVariables(List<Variable> conditioningVariables) {
		throw new UnsupportedOperationException(
				"setConditioningVariables not implemented for " + getClass().getSimpleName());
	}

	/**
	 * Returns the optimal strategy that the utility carries, or null if it carries none, as when what is known
	 * beforehand leaves nothing to decide.
	 */
	@Override
	public @Nullable StrategyTree getOptimalStrategyTree() {
		StrategyTree[] strategyTrees = getUtility() instanceof StrategyCarrier carrier ? carrier.getStrategyTrees() : null;
		return strategyTrees == null || strategyTrees.length == 0 ? null : strategyTrees[0];
	}


	
}

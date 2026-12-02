/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.inference;

import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;

import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * Options of an inference: the multicriteria, temporal and Monte Carlo options, and whether variable elimination
 * keeps the factorization of MAX and MIN models.
 */
public class InferenceOptions {

	// Attributes

	public Variable simulationIndexVariable;

	public final double discountRate = 1.0;

	public ProbNet probNet;

	private MulticriteriaOptions multiCriteriaOptions;

	private TemporalOptions temporalOptions;

	private MonteCarloOptions monteCarloOptions;

	private boolean iciAwareVE;

	/** Below four parents the expanded table of a MAX/MIN model is not bigger than its factors. */
	public static final int DEFAULT_ICI_MIN_PARENTS_TO_FACTORIZE = 4;

	private int iciMinParentsToFactorize = DEFAULT_ICI_MIN_PARENTS_TO_FACTORIZE;

	// Constructor

	/** The three sub-options start from their default values, as in {@link #InferenceOptions()}. */
	public InferenceOptions(ProbNet probNet, Variable simulationIndexVariable) {
		this();
		this.probNet = probNet;
		this.simulationIndexVariable = simulationIndexVariable;
	}

	public InferenceOptions() {
		this.multiCriteriaOptions = new MulticriteriaOptions();
		this.temporalOptions = new TemporalOptions();
		this.monteCarloOptions = new MonteCarloOptions();
	}

	/** The copy carries the network and the simulation index variable too. */
	public InferenceOptions(InferenceOptions inferenceOptions) {
		this.probNet = inferenceOptions.probNet;
		this.simulationIndexVariable = inferenceOptions.simulationIndexVariable;
		this.multiCriteriaOptions = new MulticriteriaOptions(inferenceOptions.getMultiCriteriaOptions());
		this.temporalOptions = new TemporalOptions(inferenceOptions.getTemporalOptions());
		this.setMonteCarloOptions(new MonteCarloOptions(inferenceOptions.getMonteCarloOptions()));
		this.iciAwareVE = inferenceOptions.iciAwareVE;
		this.iciMinParentsToFactorize = inferenceOptions.iciMinParentsToFactorize;
	}

	public MulticriteriaOptions getMultiCriteriaOptions() {
		return multiCriteriaOptions;
	}

	public void setMultiCriteriaOptions(MulticriteriaOptions multiCriteriaOptions) {
		this.multiCriteriaOptions = multiCriteriaOptions;
	}

	public TemporalOptions getTemporalOptions() {
		return temporalOptions;
	}

	// Methods

	public void setTemporalOptions(TemporalOptions temporalOptions) {
		this.temporalOptions = temporalOptions;
	}

	/**
	 * Returns the simulation index variable, with its states, and the discount rate.
	 */
	public String toString() {
		String out = "";
		if (simulationIndexVariable != null) {
			out += "Simulation indices: " + simulationIndexVariable.getName();
			if (simulationIndexVariable.getVariableType() != VariableType.NUMERIC) {
				out += "(" + Arrays.stream(simulationIndexVariable.getStates())
								   .map(State::getName)
								   .collect(Collectors.joining(", ")) + ")\n";
			} else {
				out += "Continuous variable!\n";
			}
		} else {
			out += "No simulation indices.\n";
		}
		out += "Discount rate = " + discountRate;
		return out;
	}
	
	public MonteCarloOptions getMonteCarloOptions() {
		return monteCarloOptions;
	}

	public void setMonteCarloOptions(MonteCarloOptions monteCarloOptions) {
		this.monteCarloOptions = monteCarloOptions;
	}

	/**
	 * Whether variable elimination keeps the factorization of MAX and MIN models instead of expanding
	 * each one to its conditional probability table; it applies only in networks without utility
	 * nodes. Off by default.
	 */
	public boolean isIciAwareVE() {
		return iciAwareVE;
	}

	public void setIciAwareVE(boolean iciAwareVE) {
		this.iciAwareVE = iciAwareVE;
	}

	/** An ICI model with fewer parents than this projects as its table even when {@link #isIciAwareVE()}. */
	public int getIciMinParentsToFactorize() {
		return iciMinParentsToFactorize;
	}

	public void setIciMinParentsToFactorize(int iciMinParentsToFactorize) {
		this.iciMinParentsToFactorize = iciMinParentsToFactorize;
	}

}

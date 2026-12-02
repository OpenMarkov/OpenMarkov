/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.sensitivityanalysis.model;

import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.modelUncertainty.AxisVariation;
import org.openmarkov.core.model.network.modelUncertainty.UncertainParameter;

import java.util.ArrayList;
import java.util.List;
import java.util.Observable;

/**
 * Options the user chooses for a sensitivity analysis: its type, the uncertain parameters of each axis and their
 * variation, the scope, the scenario, the number of simulations and others. The observers are notified only when the
 * type, the parameters of either axis or the number of iterations change, with the new value as argument.
 *
 * @author jperez-martin
 */
public class SensitivityAnalysisModel extends Observable {

	/**
	 * Type of analysis
	 */
	private AnalysisType analysisType;

	/**
	 * Selected X axis parameters
	 */
	private List<UncertainParameter> selectedUncertainParametersXAxis;

	/**
	 * Selected Y axis parameters
	 */
	private List<UncertainParameter> selectedUncertainParametersYAxis;

	/**
	 * Variation for X axis
	 */
	private AxisVariation horizontalAxisVariation;

	/**
	 * Variation for Y axis
	 */
	private AxisVariation verticalAxisVariation;

	/**
	 * Configuration of the analysis type
	 */
	private SensitivityAnalysisConfiguration configuration;

	/**
	 * Selected scope type
	 */
	private ScopeType scopeType;

	/**
	 * Selected decision variable
	 */
	private Variable decisionVariable;

	/**
	 * Selected scenario
	 */
	private List<Finding> selectedScenario;

	/**
	 * The choice of the user for a probability above one: {@code true} to throw an error, {@code false} to ignore it
	 */
	private boolean throwErrorMessageIfProbAboveOne;

	/**
	 * Selected number of iterations/simulations
	 */
	private int numberOfIterationsSimulations;

	/**
	 * Select if the analysis must use more than one thread
	 */
	private boolean multithreading;

	/**
	 * Seed of the random draws of the simulations; null when the user gives none
	 */
	private Long seed;

	/**
	 * Creates the options of a tornado and spider analysis with global scope, no uncertain parameters selected and more
	 * than one thread allowed. The configuration is {@code null} until it is set.
	 */
	public SensitivityAnalysisModel() {
		analysisType = AnalysisType.TORNADO_SPIDER;
		selectedUncertainParametersXAxis = new ArrayList<>();
		selectedUncertainParametersYAxis = new ArrayList<>();
		horizontalAxisVariation = new AxisVariation();
		verticalAxisVariation = new AxisVariation();
		scopeType = ScopeType.GLOBAL;
		selectedScenario = new ArrayList<>();
		throwErrorMessageIfProbAboveOne = false;
		multithreading = true;
	}

	public AnalysisType getAnalysisType() {
		return analysisType;
	}

	/**
	 * Set the analysis type and notify to observers
	 */
	public void setAnalysisType(AnalysisType analysisType) {
		this.analysisType = analysisType;
		this.setChanged();
		this.notifyObservers(analysisType);
	}

	public List<UncertainParameter> getSelectedUncertainParametersXAxis() {
		return selectedUncertainParametersXAxis;
	}

	/**
	 * Set the selected uncertain parameters of X axis and notify to observers
	 */
	public void setSelectedUncertainParametersXAxis(List<UncertainParameter> selectedUncertainParametersXAxis) {
		this.selectedUncertainParametersXAxis = selectedUncertainParametersXAxis;
		this.setChanged();
		this.notifyObservers(selectedUncertainParametersXAxis);
	}

	public List<UncertainParameter> getSelectedUncertainParametersYAxis() {
		return selectedUncertainParametersYAxis;
	}

	/**
	 * Set the selected uncertainty parameters of Y axis and notify to observers
	 */
	public void setSelectedUncertainParametersYAxis(List<UncertainParameter> selectedUncertainParametersYAxis) {
		this.selectedUncertainParametersYAxis = selectedUncertainParametersYAxis;
		this.setChanged();
		this.notifyObservers(selectedUncertainParametersYAxis);
	}

	public AxisVariation getHorizontalAxisVariation() {
		return horizontalAxisVariation;
	}

	public void setHorizontalAxisVariation(AxisVariation horizontalAxisVariation) {
		this.horizontalAxisVariation = horizontalAxisVariation;
	}

	public AxisVariation getVerticalAxisVariation() {
		return verticalAxisVariation;
	}

	public void setVerticalAxisVariation(AxisVariation verticalAxisVariation) {
		this.verticalAxisVariation = verticalAxisVariation;
	}

	public SensitivityAnalysisConfiguration getConfiguration() {
		return configuration;
	}

	public void setConfiguration(SensitivityAnalysisConfiguration configuration) {
		this.configuration = configuration;
	}

	public ScopeType getScopeType() {
		return scopeType;
	}

	public void setScopeType(ScopeType scopeType) {
		this.scopeType = scopeType;
	}

	public Variable getDecisionVariable() {
		return decisionVariable;
	}

	public void setDecisionVariable(Variable decisionVariable) {
		this.decisionVariable = decisionVariable;
	}

	public List<Finding> getSelectedScenario() {
		return selectedScenario;
	}

	public void setSelectedScenario(List<Finding> selectedScenario) {
		this.selectedScenario = selectedScenario;
	}

	public boolean isThrowErrorMessageIfProbAboveOne() {
		return throwErrorMessageIfProbAboveOne;
	}

	public void setThrowErrorMessageIfProbAboveOne(boolean throwErrorMessageIfProbAboveOne) {
		this.throwErrorMessageIfProbAboveOne = throwErrorMessageIfProbAboveOne;
	}

	public int getNumberOfIterationsSimulations() {
		return numberOfIterationsSimulations;
	}

	/**
	 * Set the number of iterations/simulations and notify to observers
	 */
	public void setNumberOfIterationsSimulations(int numberOfIterationsSimulations) {
		this.numberOfIterationsSimulations = numberOfIterationsSimulations;
		this.setChanged();
		this.notifyObservers(numberOfIterationsSimulations);
	}

	public Long getSeed() {
		return seed;
	}

	public void setSeed(Long seed) {
		this.seed = seed;
	}

	public boolean isMultithreading() {
		return multithreading;
	}

	public void setMultithreading(boolean multithreading) {
		this.multithreading = multithreading;
	}
}

/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network.modelUncertainty;

import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;

/**
 * Locator for an {@link UncertainValue} in the context of a network: pairs
 * the value with the {@link Potential} that owns it, the (possibly nested)
 * sub-potential where it lives and the configuration index of the cell. It is
 * the unit of work consumed by sensitivity-analysis tasks.
 */
public class UncertainParameter {

	final UncertainValue uncertainValue;
	final Potential potential;
	//TablePotential subPotential;
	/** The potential that holds the value: a {@code TablePotential} or an {@code ExactDistrPotential}. */
    final Potential subPotential;
	final int configuration;
	public UncertainParameter(Potential potential, UncertainValue uncertainValue, Potential subPotential,
			int configuration) {
		this.uncertainValue = uncertainValue;
		this.potential = potential;
		this.subPotential = subPotential;
		this.configuration = configuration;
	}

	/**
	 * Returns the value of the parameter in the network: the mean of its distribution or, for a Dirichlet component,
	 * its alpha divided by the sum of the alphas of its column.
	 */
	public double getBaseLineValue() {
		if (getProbDensFunction() instanceof DirichletFunction dirichlet) {
			return dirichlet.getAlpha() / sumOfTheDirichletsOfTheColumn();
		}
		return getProbDensFunction().getMean();
	}

	private ProbDensFunction getProbDensFunction() {
		return uncertainValue.getProbDensFunction();
	}

	/**
	 * Returns the lower end of the central interval that holds probability {@code p} of the distribution of the
	 * parameter; for a Dirichlet component, of the beta distribution of its share of the column.
	 */
	public double min(double p) {
		return getInterval(p).min();
	}

	/**
	 * Returns the upper end of the central interval that holds probability {@code p} of the distribution of the
	 * parameter; for a Dirichlet component, of the beta distribution of its share of the column.
	 */
	public double max(double p) {
		return getInterval(p).max();
	}

	private DomainInterval getInterval(double p) {
		if (getProbDensFunction() instanceof DirichletFunction dirichlet) {
			return new BetaFunction(dirichlet.getAlpha(), sumOfTheDirichletsOfTheColumn() - dirichlet.getAlpha())
					.getInterval(p);
		}
		return getProbDensFunction().getInterval(p);
	}

	/** @return the sum of the parameters of the Dirichlet distributions in the column of this parameter */
	private double sumOfTheDirichletsOfTheColumn() {
		TablePotential table = (TablePotential) subPotential;
		int numStates = table.getVariable(0).getNumStates();
		double sum = 0;
		for (UncertainValue value : table.getUncertainColumn(configuration - configuration % numStates, numStates)) {
			if (value.getProbDensFunction() instanceof DirichletFunction dirichlet) {
				sum += dirichlet.getAlpha();
			}
		}
		return sum;
	}

	/**
	 * @return True if the parameter is of kind probability, and False if it is of kind utility.
	 */
	public boolean isProbabilityParameter() {
		return this.potential.getPotentialRole() != PotentialRole.UNSPECIFIED;
	}

	/**
	 * @return True if the parameter is of kind utility, and False if it is of kind probability.
	 */
	public boolean isUtilityParameter() {
		return !isProbabilityParameter();
	}

	public String getName() {
		return uncertainValue.getName();
	}

	public boolean hasName() {
		return uncertainValue.hasName();
	}

	/** Returns whether an analysis can vary this parameter by its name; see {@link UncertainValue#isNamedParameter()}. */
	public boolean isNamedParameter() {
		return uncertainValue.isNamedParameter();
	}

	/** The name an analysis shows, when it is not the name of the value. */
	private String label;

	/**
	 * @return the name to show: that of the value or, when another parameter of the network has the same one, the
	 * one the analysis gave this parameter to tell them apart
	 */
	public String getLabel() {
		return label == null ? getName() : label;
	}

	public void setLabel(String label) {
		this.label = label;
	}

	/** @return the potential that owns this parameter */
	public Potential getPotential() {
		return potential;
	}

}

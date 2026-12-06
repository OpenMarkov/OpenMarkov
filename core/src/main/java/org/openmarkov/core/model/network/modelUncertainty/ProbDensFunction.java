/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network.modelUncertainty;

import org.openmarkov.core.developmentStaticAnalysis.requirements.ImplementationRequirements;
import org.openmarkov.core.developmentStaticAnalysis.requirements.RequiredConstructor;
import org.openmarkov.core.exception.InvalidArgumentException;

import java.util.Random;

/**
 * Base class of the probability density functions that describe the uncertainty of a value of a potential or the
 * distribution of a numeric variable. Every subclass must have a no-argument constructor (enforced by
 * {@link ImplementationRequirements}).
 * <p>
 * The program does not search for functions, it knows only those in two lists, and a test fails if an annotated class
 * is missing from its list: a function annotated with {@link ProbDensFunctionType} is added to
 * {@link ProbDensFunctionManager#PROB_DENS_FUNCTION_CLASSES}, and one annotated with
 * {@link org.openmarkov.core.model.network.modelUncertainty.ParametrizedFunction.ParametrizedFunctionType} to
 * {@link org.openmarkov.core.model.network.modelUncertainty.ParametrizedFunction.ParametrizedFunctionManager#PARAMETRIZED_FUNCTION_CLASSES}.
 */
@ImplementationRequirements(requiresOneOfTheseConstructors = @RequiredConstructor({}))
public abstract class ProbDensFunction {
	public abstract double[] getParameters();

	public abstract void setParameters(double[] args);

	//For Univariate
	/**
	 * Checks that {@code parameters} are valid values for the parameters of this function, without changing it.
	 *
	 * @throws IllegalArgumentException if they are not valid; this default implementation always throws it
	 */
	public void verifyParameters(double[] parameters) {
		throw new InvalidArgumentException(parameters, "parameters", "verifyParameters is not implemented in " + this.getClass().getName());
	}
    
    /**
     * Checks that the current parameters of this function are valid.
     *
     * @param isChanceVariable whether the value is a probability, which some functions then require to lie between 0
     *                         and 1
     * @throws IllegalArgumentException if the parameters are not valid
     */
    public abstract void verifyParametersDomain(boolean isChanceVariable);

	public abstract double getMean();

	public final double getStandardDeviation() {
		return Math.sqrt(getVariance());
	}

	public abstract double getVariance();

	public abstract double getMaximum();

	public abstract double getMinimum();

	public abstract double getSample(Random randomGenerator);

	@Override public String toString() {
        String out = "";
		ProbDensFunctionType probDensAnnotation = getClass().getAnnotation(ProbDensFunctionType.class);
		if (probDensAnnotation != null) {
            out += probDensAnnotation.name() + " :";
		}
		for (double parameter : getParameters()) {
            out += parameter + " ";
		}
        return out;
	}

	/**
	 * Density at {@code x}: how likely this distribution makes the value {@code x}. A finding on a numeric node whose
	 * relation is this distribution weighs each configuration of its parents with it.
	 *
	 * @return the density, or {@code NaN} if this function cannot give one
	 */
	public double getDensity(double x) {
		return Double.NaN;
	}

	/**
	 * Returns the central interval that holds probability {@code p} of the distribution: from its quantile
	 * {@code (1 - p) / 2} to its quantile {@code (1 + p) / 2}.
	 */
	public abstract DomainInterval getInterval(double p);

	public abstract ProbDensFunction copy();
}

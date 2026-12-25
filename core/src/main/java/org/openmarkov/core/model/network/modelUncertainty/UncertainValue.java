/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network.modelUncertainty;

import java.util.Random;

/**
 * An {@code UncertainValue} is a value of a table of potentials which is
 * used for sensitivity analysis.
 *
 * @author Manuel Luque
 * @author Elena Almaraz
 * @author Javier Diez
 * @version 1.0
 */
public final class UncertainValue {
	// Attributes
	/**
	 * Probability density function.
	 */
    private ProbDensFunction probDensFunction;
	/**
	 * Name of the parameter.
	 */
    private String name;

	/** Creates an unnamed value with no uncertainty: an {@link ExactFunction} at {@code value}. */
	public UncertainValue(double value) {
		name = null;
		probDensFunction = new ExactFunction(value);
	}

	public UncertainValue(ProbDensFunction probDensFunction, String name) {
		this.name = name;
		this.probDensFunction = probDensFunction;
	}

	public UncertainValue(ProbDensFunction probDensFunction) {
		this(probDensFunction, null);
	}

	public UncertainValue(UncertainValue uncertainValue) {
		super();
		if (uncertainValue.name != null) {
            this.name = uncertainValue.name;
		}

		if (uncertainValue.probDensFunction != null) {
			this.probDensFunction = uncertainValue.probDensFunction.copy();
		}
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public ProbDensFunction getProbDensFunction() {
		return probDensFunction;
	}
    
    public void verifyParametersDomain(boolean isChanceVariable) {
        probDensFunction.verifyParametersDomain(isChanceVariable);
	}

	public double getSample(Random randomGenerator) {
		return probDensFunction.getSample(randomGenerator);
	}

	@Override public String toString() {
        String out = "";
		if (hasName()) {
            out += name + ": ";
		}
        out += probDensFunction.toString();
        return out;
	}

	public boolean hasName() {
        return name != null && !name.isEmpty();
	}

	/**
	 * Returns whether this value is a parameter that an analysis can vary by its name: it has a name and is not a
	 * complement, which takes the probability that the others leave.
	 */
	public boolean isNamedParameter() {
		return hasName() && !(probDensFunction instanceof ComplementFunction);
	}

	public UncertainValue copy() {
		return new UncertainValue(this);
	}

}

/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.inference;

import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * A choice is a value assignment to a decision variable. It is possible that
 * one variable can have more than one assignment in case of draw.
 */
public class Choice {

	// Attributes
	private final Variable variable;

	/**
	 * Value(s) assignment; if there is no draws only the first one.
     * <p>
	 * invariant value[i] != value[j] when i != j and i &lt; numValues
	 * and j &lt; numValues
	 * ({@code int[]}).
	 */
	private int[] values;

	/**
	 * Number of assignments to {@code Variable}.
	 */
	private int numValues;

	// Constructors

	/**
	 * @param values   indices of the chosen states of the variable: most times only one; in case of
	 *                 draws more than one. The array is copied.
	 */
	public Choice(Variable variable, int[] values) {
		this.variable = variable;
		this.setValues(values);
	}

	/**
	 * @param value    index of the chosen state. Only one value (no draws)
	 */
	public Choice(Variable variable, int value) {
		values = new int[1];
		values[0] = value;
		this.variable = variable;
		numValues = 1;
	}

	// Methods

	/**
	 * @return A copy of the indices of the chosen states.
	 */
	public int[] getValues() {
		int[] copy = new int[numValues];
		System.arraycopy(values, 0, copy, 0, numValues);
		return copy;
	}

	/**
	 * @param values {@code int[]}. Copied: this choice does not keep the array it receives.
	 */
	public void setValues(int[] values) {
		this.values = new int[values.length];
		System.arraycopy(values, 0, this.values, 0, values.length);
		numValues = values.length;
	}

	public List<State> getStates() {
		List<State> states = new ArrayList<>(numValues);
		State[] variableStates = variable.getStates();
		for (int i = 0; i < numValues; i++) {
			states.add(variableStates[values[i]]);
		}
		return states;
	}

	/**
	 * Adds the state with the given index to the chosen ones. Used in case of draw.
	 */
	public void addValue(int value) {
		int[] newValues = new int[numValues + 1];
		System.arraycopy(values, 0, newValues, 0, numValues);
		newValues[numValues++] = value;
		values = newValues;
	}

	/**
	 * Makes the state with the given index the only chosen one.
	 */
	public void setValue(int value) {
		numValues = 1;
		values = new int[numValues];
		values[0] = value;
	}

	public int getNumValues() {
		return numValues;
	}

	public Variable getVariable() {
		return variable;
	}

	/**
	 * @return A copy of this choice, with its own array of values and the same variable.
	 */
	public Choice copy() {
		int[] copyValues = new int[numValues];
        System.arraycopy(values, 0, copyValues, 0, numValues);
		return new Choice(variable, copyValues);
	}

	public String toString() {
		if (numValues == 1) {
			return variable.getName() + "=" + variable.getStateName(values[0]);
		}
		return variable.getName() + "={" + IntStream.range(0, numValues)
													.mapToObj(i -> variable.getStateName(values[i]))
													.collect(Collectors.joining(",")) + "}";
	}

	/**
	 * Checks whether the object is a choice with the same information as this one. Mainly for test purposes.
	 *
	 * @return {@code true} if the object received is a {@code Choice} of a variable with the same name
	 * and the same options, in the same order; {@code false} otherwise
	 */
	public boolean sameInformation(Object object) {
		if (!(object instanceof Choice choice)) {
			return false;
		}
		if (choice.variable.getName().equals(this.variable.getName())) {
			if (choice.getNumValues() != numValues) {
				return false;
			}
			int[] otherValues = choice.values;
			for (int i = 0; i < numValues; i++) {
				if (values[i] != otherValues[i]) {
					return false;
				}
			}
		} else {
			return false;
		}
		return true;
	}

}

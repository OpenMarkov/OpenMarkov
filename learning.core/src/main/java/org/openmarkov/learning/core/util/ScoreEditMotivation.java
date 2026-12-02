/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.learning.core.util;

import org.jetbrains.annotations.NotNull;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * The motivation of an edit given by a number: the score the edit brings.
 */
public class ScoreEditMotivation extends LearningEditMotivation {

	private final double score;
    
    private static final int DEFAULT_NUM_DECIMALS = 6;
	private final int numDecimals;

	// Constructor
	/**
	 * @param score the score of this motivation.
	 */
	public ScoreEditMotivation(double score) {
		this.score = score;
		this.numDecimals = DEFAULT_NUM_DECIMALS;
	}

	/**
	 * Constructs a ScoreEditMotivation with the given score and number of decimal places for display.
	 *
	 * @param score      the score of this motivation
	 * @param numDecimals the number of decimal places for string representation
	 */
	public ScoreEditMotivation(double score, int numDecimals) {
		this.score = score;
		this.numDecimals = numDecimals;
	}

	/**
	 * Compares the scores of the two motivations; a motivation that is not a score counts as equal to this one.
	 *
	 * @param edit the LearningEditMotivation to compare with.
	 * @return a negative integer, zero, or a positive integer as this object
	 *         is less than, equal to, or greater than the specified object.
	 */
	@Override public int compareTo(@NotNull LearningEditMotivation edit) {
		if (edit instanceof ScoreEditMotivation scoreEditMotivation) {
			return Double.compare(this.score, scoreEditMotivation.score);
		}
		return 0;
    }

	/**
	 * Returns the score with {@code numDecimals} decimal places (6 by default), rounded down.
	 */
	@Override public String toString() {
		return new BigDecimal(score).setScale(numDecimals, RoundingMode.FLOOR).toString();
	}

	public double getScore() {
		return score;
	}

	@Override
	public boolean equals(Object obj) {
		if (this == obj) return true;
		if (obj == null || getClass() != obj.getClass()) return false;
		ScoreEditMotivation other = (ScoreEditMotivation) obj;
		return Double.compare(this.score, other.score) == 0;
	}

	@Override
	public int hashCode() {
		return Objects.hash(score);
	}
}

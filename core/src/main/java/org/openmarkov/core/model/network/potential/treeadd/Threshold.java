/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network.potential.treeadd;

import org.openmarkov.core.localize.ClassLocalizable;

/**
 * A threshold is defined by a numeric limit and a boolean that indicates if the
 * limit belongs to the interval on the left or to the interval on the right.
 * There are two possibilities )[, ](
 * <p>
 * It is used by TreeADDBranch when its topVariable is a numeric variable
 *
 * @author myebra
 */
public class Threshold implements Cloneable, ClassLocalizable {

	private final double limit;
	private boolean belongsToLeft; // if true --&gt; ](; if false --&gt; )[;

	public Threshold(double limit, boolean belongsToLeft) {
		this.limit = limit;
		this.belongsToLeft = belongsToLeft;
	}

	public Threshold(Threshold threshold) {
		this.limit = threshold.limit;
		this.belongsToLeft = threshold.belongsToLeft;
	}

	public double getLimit() {
		return this.limit;
	}

	public boolean belongsToLeft() {
		return belongsToLeft;
	}

	public void setBelongsToLeft(boolean belongsToLeft) {
		this.belongsToLeft = belongsToLeft;
	}

	/**
	 * Checks whether {@code value} lies on the right side of this threshold: above the limit, or equal to it when
	 * the limit belongs to the right side.
	 **/
	public boolean isBelow(double value) {
		return value > this.limit || (value == this.limit && !belongsToLeft);
	}

	/**
	 * Checks whether {@code value} lies on the left side of this threshold: below the limit, or equal to it when
	 * the limit belongs to the left side.
	 **/
	public boolean isAbove(double value) {
		return value < this.limit || (value == this.limit && belongsToLeft);
	}

	/** @return whether no value lies above {@code lower} and below {@code upper}, the bounds of an interval */
	public static boolean leaveNoValueBetween(Threshold lower, Threshold upper) {
		return lower.limit > upper.limit || lower.limit == upper.limit && (lower.belongsToLeft || !upper.belongsToLeft);
	}

	/**
	 * Compares the limit and the side it belongs to, which is everything a threshold is.
	 */
	@Override public boolean equals(Object object) {
		return object instanceof Threshold threshold
				&& limit == threshold.getLimit()
				&& belongsToLeft == threshold.belongsToLeft();
	}

	/**
	 * Consistent with {@link #equals}. Note that {@code belongsToLeft} is not final and
	 * {@link #setBelongsToLeft} can change it, so this hash can move: a hash-based collection must
	 * not hold a threshold that is still being edited.
	 */
	@Override public int hashCode() {
		return 31 * Double.hashCode(limit) + (belongsToLeft ? 1 : 0);
	}
    
    @Override protected Threshold clone() {
        return new Threshold(this);
    }
    
    @Override public String toString() {
        return this.localize();
    }
}

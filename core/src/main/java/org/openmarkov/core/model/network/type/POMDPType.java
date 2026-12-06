/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network.type;

import org.openmarkov.core.model.network.constraint.ConstraintBehavior;
import org.openmarkov.core.model.network.constraint.OnlyAtemporalVariables;
import org.openmarkov.core.model.network.constraint.OnlyTemporalVariables;

/**
 * Network type of partially observable Markov decision processes (POMDPs), whose variables are all temporal.
 */
public sealed class POMDPType extends NetworkType permits DECPOMDPType {
    private static final POMDPType INSTANCE = new POMDPType();

	// Constructor
	private POMDPType() {
		this("POMDP", "POMDP");
	}

	/** Creates a type of POMDP with its own names, for the subtypes. */
	protected POMDPType(String name, String visualName) {
		super(name, visualName);
		overrideConstraintBehavior(OnlyAtemporalVariables.class, ConstraintBehavior.NO);
		overrideConstraintBehavior(OnlyTemporalVariables.class, ConstraintBehavior.YES);
	}

	// Methods
	public static POMDPType getUniqueInstance() {
        return INSTANCE;
	}
	
}


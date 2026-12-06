/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network.type;

import org.openmarkov.core.model.network.constraint.ConstraintBehavior;
import org.openmarkov.core.model.network.constraint.OnlyOneAgent;

/**
 * Network type of decentralized partially observable Markov decision processes (DEC-POMDPs): a POMDP that may have
 * more than one agent.
 */
public final class DECPOMDPType extends POMDPType {
    private static final DECPOMDPType INSTANCE = new DECPOMDPType();

	// Constructor
	private DECPOMDPType() {
		super("DEC_POMDP", "DEC POMDP");

		overrideConstraintBehavior(OnlyOneAgent.class, ConstraintBehavior.NO);
	}

	// Methods
	public static DECPOMDPType getUniqueInstance() {
        return INSTANCE;
	}
	
}


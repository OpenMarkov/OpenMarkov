/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network.type;

import org.openmarkov.core.model.network.constraint.ConstraintBehavior;
import org.openmarkov.core.model.network.constraint.NoLinkRestriction;
import org.openmarkov.core.model.network.constraint.NoMixedParents;
import org.openmarkov.core.model.network.constraint.NoRevelationArc;
import org.openmarkov.core.model.network.type.plugin.NetworkTypeInfo;

/**
 * Network type of decision analysis networks (DANs), which may have revelation links and link restrictions, and in
 * which the parents of a utility node are either all utility nodes or none of them.
 */
@NetworkTypeInfo(name = "DAN", visualName = "Decision Analysis Network")
public final class DecisionAnalysisNetworkType extends NetworkType {
    private static final DecisionAnalysisNetworkType INSTANCE = new DecisionAnalysisNetworkType();

	// Constructor
	private DecisionAnalysisNetworkType() {
		super();
		overrideConstraintBehavior(NoRevelationArc.class, ConstraintBehavior.NO);
		overrideConstraintBehavior(NoLinkRestriction.class, ConstraintBehavior.NO);
		overrideConstraintBehavior(NoMixedParents.class, ConstraintBehavior.YES);
	}

	// Methods
	public static DecisionAnalysisNetworkType getUniqueInstance() {
        return INSTANCE;
	}
	
}

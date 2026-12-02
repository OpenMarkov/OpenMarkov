/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network.type;

import org.openmarkov.core.model.network.constraint.ConstraintBehavior;
import org.openmarkov.core.model.network.constraint.NoMixedParents;
import org.openmarkov.core.model.network.type.plugin.NetworkTypeInfo;

/**
 * Network type of influence diagrams, in which the parents of a utility node are either all utility nodes or none of
 * them.
 */
@NetworkTypeInfo(name = "InfluenceDiagram", visualName = "Influence Diagram")
public final class InfluenceDiagramType extends NetworkType {
    private static final InfluenceDiagramType INSTANCE = new InfluenceDiagramType();

	// Constructor
	private InfluenceDiagramType() {
		super();
		overrideConstraintBehavior(NoMixedParents.class, ConstraintBehavior.YES);
	}

	// Methods
	public static InfluenceDiagramType getUniqueInstance() {
        return INSTANCE;
	}
	
}

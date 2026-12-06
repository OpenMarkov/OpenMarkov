/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network.type;

import org.openmarkov.core.localize.ClassLocalizable;
import org.openmarkov.core.model.network.constraint.ConstraintBehavior;
import org.openmarkov.core.model.network.constraint.ConstraintManager;
import org.openmarkov.core.model.network.constraint.PNConstraint;

import java.util.HashMap;

/**
 * Kind of a network, such as a Bayesian network or an influence diagram: it decides which constraints apply to the
 * network. Each kind has a single instance, which the static {@code getUniqueInstance} method of its class returns.
 * <p>
 * A new kind is annotated with {@link org.openmarkov.core.model.network.type.plugin.NetworkTypeInfo}, permitted by
 * this class and added to the list {@link
 * org.openmarkov.core.model.network.type.plugin.NetworkTypeUtils#NETWORK_TYPE_CLASSES}: the program does not search
 * for network types, it knows only those in that list. A test fails if an annotated class is missing from it.
 */
public abstract sealed class NetworkType implements ClassLocalizable permits BayesianNetworkType, DESNetworkType, DecisionAnalysisNetworkType, DynamicBayesianNetwork, DynamicLimidType, InfluenceDiagramType, LIMIDType, MDPType, MIDType, MarkovDANType, MarkovNetworkType, POMDPType, TuningNetworkType {
	/** The constraints whose behavior this type overrides; the others keep their default behavior. */
	protected final HashMap<Class<? extends PNConstraint>, ConstraintBehavior> constraints;

	public NetworkType() {
		constraints = new HashMap<>();
	}

	/**
	 * Checks whether {@code constraint} applies to networks of this type: its behavior in this type, or its default
	 * behavior when this type does not override it, is not {@code NO}.
	 */
	public boolean isApplicableConstraint(PNConstraint constraint) {
		ConstraintBehavior behavior = (constraints.get(constraint.getClass()) != null) ?
				constraints.get(constraint.getClass()) :
				ConstraintManager.getUniqueInstance().
						getDefaultBehavior(constraint.getClass());
		return (behavior != ConstraintBehavior.NO);
	}

	protected void overrideConstraintBehavior(Class<? extends PNConstraint> constraintClass,
			ConstraintBehavior behavior) {
		constraints.put(constraintClass, behavior);
	}

	public HashMap<Class<? extends PNConstraint>, ConstraintBehavior> getOverwrittenConstraints() {
		return constraints;
	}
	
	@Override public String toString() {
		return this.localize();
	}
    
    /** Returns a short name of this type, such as {@code "bn"} for Bayesian networks. */
    public final String codeName() {
        return switch (this) {
            case BayesianNetworkType _ -> "bn";
            case DecisionAnalysisNetworkType _ -> "dan";
            case InfluenceDiagramType _ -> "id";
            case LIMIDType _ -> "limids";
            case MIDType _ -> "mid";
            case DECPOMDPType _ -> "decpomdp";
            case POMDPType _ -> "pomdp";
            case DESNetworkType _ -> "des";
            case DynamicBayesianNetwork _ -> "dbn";
            case DynamicLimidType _ -> "dlimit";
            case MDPType _ -> "mdp";
            case MarkovDANType _ -> "mdan";
            case MarkovNetworkType _ -> "markov";
            case TuningNetworkType _ -> "tuning";
        };
    }
	
}

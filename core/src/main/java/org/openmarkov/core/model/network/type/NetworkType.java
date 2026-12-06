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
import java.util.List;

/**
 * Kind of a network, such as a Bayesian network or an influence diagram: it decides which constraints apply to the
 * network. Each kind has a single instance, which the static {@code getUniqueInstance} method of its class returns.
 * <p>
 * A new kind is permitted by this class and its instance is added to the list {@link
 * org.openmarkov.core.model.network.type.plugin.NetworkTypeUtils#NETWORK_TYPES}: the program does not search for
 * network types, it knows only those in that list. A test fails if a kind is missing from it.
 */
public abstract sealed class NetworkType implements ClassLocalizable permits BayesianNetworkType, DESNetworkType, DecisionAnalysisNetworkType, DynamicBayesianNetwork, DynamicLimidType, InfluenceDiagramType, LIMIDType, MDPType, MIDType, MarkovDANType, MarkovNetworkType, POMDPType, TuningNetworkType {
	/** The constraints whose behavior this type overrides; the others keep their default behavior. */
	protected final HashMap<Class<? extends PNConstraint>, ConstraintBehavior> constraints;

	private final String name;
	private final String visualName;
	private final List<String> alternativeNames;

	/**
	 * @param name             the name of the type in network files
	 * @param visualName       the name shown to the user
	 * @param alternativeNames other names that network files may give to the type
	 */
	protected NetworkType(String name, String visualName, String... alternativeNames) {
		this.constraints = new HashMap<>();
		this.name = name;
		this.visualName = visualName;
		this.alternativeNames = List.of(alternativeNames);
	}

	/** The name of the type in network files. */
	public String getName() {
		return this.name;
	}

	/** The name of the type shown to the user. */
	public String getVisualName() {
		return this.visualName;
	}

	/** Other names that network files may give to the type. */
	public List<String> getAlternativeNames() {
		return this.alternativeNames;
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

/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.inference;

import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.GTablePotential;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.operation.DiscretePotentialOperations;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A strategy: a policy for each decision.
 */
public class Strategy {

	final Map<Variable, Policy> strategy;

	/**
	 * Builds a strategy with a policy for each decision of {@code stratUtil}, obtained by maximizing its utility table.
	 */
	public Strategy(StrategyUtilities stratUtil) {
		this();
		Set<Variable> decisions = stratUtil.getUtilities().keySet();

		for (Variable dec : decisions) {
			setPolicy(dec, new Policy(dec, stratUtil.getUtilities(dec)));
		}

	}

	public Strategy() {
		strategy = new HashMap<>();
	}

	public List<Variable> getDomainOfPolicy(Variable varDecision) {
		return getPolicy(varDecision).getDomain();
	}

	public Policy getPolicy(Variable varDecision) {
		return strategy.get(varDecision);
	}

	private void setPolicy(Variable dec, Policy policy) {
		strategy.put(dec, policy);

	}
    
    /**
     * The policy of a decision: for each configuration of the other variables of its utility table, the options that
     * maximize the utility.
     */
    public static class Policy {

		GTablePotential potential;

		@SuppressWarnings("unchecked") public Policy(Variable dec, TablePotential utilities) {
			this();
			potential = (GTablePotential) DiscretePotentialOperations.maximize(utilities, dec)[1];
		}

		public Policy() {
		}

		public GTablePotential getPotential() {

			return potential;
		}

		public List<Variable> getDomain() {
			return potential.getVariables();
		}

	}

}

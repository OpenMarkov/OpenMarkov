/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.inference;

import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.TablePotential;

import java.util.HashMap;
import java.util.Map;

/**
 * The utility table of each decision, from which a {@link Strategy} is built.
 */
public class StrategyUtilities {

	Map<Variable, TablePotential> utilities;

	public StrategyUtilities() {
		super();
		utilities = new HashMap<>();
	}

	public Map<Variable, TablePotential> getUtilities() {
		return utilities;
	}

	public void setUtilities(Map<Variable, TablePotential> utilities) {
		this.utilities = utilities;
	}

	/**
	 * Returns the utility table of the decision, or null if it has none.
	 */
	public TablePotential getUtilities(Variable decision) {
		return utilities.get(decision);
	}

	public void assignUtilityTable(Variable decision, TablePotential globalUtilityTable) {
		utilities.put(decision, globalUtilityTable);

	}

}

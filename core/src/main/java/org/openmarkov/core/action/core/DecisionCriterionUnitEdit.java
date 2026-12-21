/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.action.core;

import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.model.network.Criterion;
import org.openmarkov.core.model.network.ProbNet;

/**
 * Edit that changes the unit of a decision criterion of the network.
 *
 * @author Jorge
 */
public class DecisionCriterionUnitEdit extends PNEdit {

	private static final long serialVersionUID = 1L;
    
    private final String oldUnit;
    private final String newUnit;
    private final Criterion criterion;

	/**
	 * @param criterion one of the decision criteria of the network
	 */
	public DecisionCriterionUnitEdit(ProbNet probnet, Criterion criterion, String newUnit) {
		super(probnet);
        this.criterion = criterion;
        this.newUnit = newUnit;
		this.oldUnit = criterion.getCriterionUnit();
	}
	
	@Override protected void doEdit() {
		this.criterion.setCriterionUnit(newUnit);
	}
    
}


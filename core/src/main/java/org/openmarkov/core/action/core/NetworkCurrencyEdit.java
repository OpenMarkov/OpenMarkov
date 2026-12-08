/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.action.core;

import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.model.network.Criterion;
import org.openmarkov.core.model.network.NetworkCurrency;
import org.openmarkov.core.model.network.ProbNet;

/**
 * Edit that sets the currency of a network: its code in the network property {@link NetworkCurrency#PROPERTY_NAME} and its
 * symbol as the unit of every criterion whose role is the cost.
 *
 * @author Manuel Arias
 */
public class NetworkCurrencyEdit extends PNEdit {

    private final String code;
    private final String symbol;

    public NetworkCurrencyEdit(ProbNet probNet, NetworkCurrency currency) {
        super(probNet);
        this.code = currency.code();
        this.symbol = currency.symbol();
    }

    @Override protected void doEdit() {
        probNet.putAdditionalProperty(NetworkCurrency.PROPERTY_NAME, code);
        for (Criterion criterion : probNet.getDecisionCriteria()) {
            if (criterion.getCECriterion() == Criterion.CECriterion.Cost) {
                criterion.setCriterionUnit(symbol);
            }
        }
    }
}

/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network.potential;

import org.openmarkov.core.model.network.Variable;

/**
 * Capability interface for potentials that carry intervention strategy trees.
 *
 * <p>Strategy trees ({@link StrategyTree}) encode, for each configuration of a utility
 * potential, the optimal intervention policy produced during influence-diagram resolution.
 * They are attached to potentials only during the resolution phase and are absent from
 * all ordinary (non-strategic) potentials.</p>
 *
 * <p>Only {@link StrategicTablePotential} currently implements this interface.</p>
 *
 * @author Manuel Arias
 * @see UncertaintyCarrier
 */
public interface StrategyCarrier {

    /**
     * Returns the strategy-tree array, one entry per table position.
     *
     * @return the strategy trees, or {@code null} if none have been recorded
     */
    StrategyTree[] getStrategyTrees();

    /**
     * Returns {@code true} if this potential carries strategy trees that encode intervention
     * policies.
     */
    boolean hasInterventions();

    /**
     * Returns {@code true} if this potential contains an intervention policy for the
     * specified decision variable.
     *
     * @param decisionVariable the decision variable to check
     * @return {@code true} if an intervention policy for {@code decisionVariable} is present
     */
    boolean hasInterventionForDecision(Variable decisionVariable);
}

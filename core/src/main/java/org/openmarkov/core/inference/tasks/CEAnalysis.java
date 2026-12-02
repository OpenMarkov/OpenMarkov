/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.inference.tasks;

import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.model.network.CEP;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.GTablePotential;
import org.openmarkov.core.model.network.potential.TablePotential;

/**
 * Task that performs a cost-effectiveness analysis of a network: its utility is a table of cost-effectiveness
 * partitions ({@link CEP}).
 *
 * @author jperez-martin
 */
public interface CEAnalysis extends Task {

	GTablePotential getUtility()
            throws NonProjectablePotentialException, IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther;

	TablePotential getProbability()
            throws NonProjectablePotentialException, IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther;

	/** Sets the decision that is not eliminated, so that the results are given for each of its options. */
	void setDecisionVariable(Variable decisionVariable);
    
    /** Returns the cost-effectiveness partition in the first cell of {@link #getUtility()}. */
    CEP getCEP() throws NonProjectablePotentialException, IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther;
}

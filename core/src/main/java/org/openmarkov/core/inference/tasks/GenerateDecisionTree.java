package org.openmarkov.core.inference.tasks;

import org.openmarkov.core.model.decisiontree.DecisionTreeNode;
import org.openmarkov.core.exception.*;

/**
 * Task that builds the decision tree of a network.
 */
public interface GenerateDecisionTree extends Task {
	
    DecisionTreeNode getDecisionTree() throws NotEvaluableNetworkException, IncompatibleEvidenceException, NonProjectablePotentialException, PotentialOperationException.DifferentSizesInPotentialsAndStates;

}

package org.openmarkov.inference.algorithm.decompositionIntoSymmetricDANs.evaluation;

import org.openmarkov.core.exception.*;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.inference.algorithm.decompositionIntoSymmetricDANs.core.IDDecisionTreeInference;

/**
 * Evaluation of an influence diagram by its expansion as a decision tree ({@link IDDecisionTreeInference}). The
 * parameters of the constructors mean the same as in {@link DANDecisionTreeEvaluation}.
 */
public class IDDecisionTreeEvaluation extends DANDecisionTreeEvaluation {
    
    
    public IDDecisionTreeEvaluation(ProbNet network, boolean computeDecisionTreeForGUI) throws NotEvaluableNetworkException, IncompatibleEvidenceException, NonProjectablePotentialException, PotentialOperationException.DifferentSizesInPotentialsAndStates {
			inferenceProcess = new IDDecisionTreeInference(network, computeDecisionTreeForGUI, false);		
	}
    
    public IDDecisionTreeEvaluation(ProbNet probNet, EvidenceCase evidenceCase) throws NotEvaluableNetworkException, IncompatibleEvidenceException, NonProjectablePotentialException, PotentialOperationException.DifferentSizesInPotentialsAndStates {
			inferenceProcess = new IDDecisionTreeInference(probNet, evidenceCase, false);		
	}
    
    public IDDecisionTreeEvaluation(ProbNet probNet, int depth, boolean computeDecisionTreeForGUI) throws NotEvaluableNetworkException, IncompatibleEvidenceException, NonProjectablePotentialException, PotentialOperationException.DifferentSizesInPotentialsAndStates {
			inferenceProcess = new IDDecisionTreeInference(probNet, depth, computeDecisionTreeForGUI, false);		
	}
	
	/**
	 * @param depth Number of levels expanded in the decision tree (the rest of levels are summarized as utilities in the leaves)
	 * @param computeDecisionTreeForGUI whether to build the tree that {@link #getDecisionTree()} returns
	 * @param evidence findings known before the evaluation; may be {@code null}
	 * @throws NotEvaluableNetworkException if the network cannot be evaluated
	 */
    public IDDecisionTreeEvaluation(ProbNet probNet, int depth, boolean computeDecisionTreeForGUI, EvidenceCase evidence) throws NotEvaluableNetworkException, IncompatibleEvidenceException, NonProjectablePotentialException, PotentialOperationException.DifferentSizesInPotentialsAndStates {
		inferenceProcess = new IDDecisionTreeInference(probNet, depth, computeDecisionTreeForGUI, evidence);		
}

	


/** Creates the evaluation without an inference process: its results cannot be read. */
public IDDecisionTreeEvaluation() {
}

}

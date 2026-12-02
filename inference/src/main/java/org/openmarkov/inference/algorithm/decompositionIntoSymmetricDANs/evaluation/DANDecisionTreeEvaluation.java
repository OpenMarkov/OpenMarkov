package org.openmarkov.inference.algorithm.decompositionIntoSymmetricDANs.evaluation;

import org.openmarkov.core.model.decisiontree.DecisionTreeNode;
import org.openmarkov.core.exception.*;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.inference.algorithm.decompositionIntoSymmetricDANs.DecisionTreeComputation;
import org.openmarkov.inference.algorithm.decompositionIntoSymmetricDANs.core.DANDecisionTreeInference;

/**
 * Evaluation of a decision analysis network by its expansion as a decision tree ({@link DANDecisionTreeInference}).
 * In the constructors, {@code depth} is the number of levels expanded in the tree (unlimited when absent),
 * {@code computeDecisionTreeForGUI} says whether the tree that {@link #getDecisionTree()} returns is built (it is
 * not when absent), and the evidence may be {@code null}.
 */
public class DANDecisionTreeEvaluation extends DANEvaluation implements DecisionTreeComputation {
    
    public DANDecisionTreeEvaluation(ProbNet network, boolean computeDecisionTreeForGUI) throws NotEvaluableNetworkException, IncompatibleEvidenceException, NonProjectablePotentialException, PotentialOperationException.DifferentSizesInPotentialsAndStates {
        inferenceProcess = new DANDecisionTreeInference(network, computeDecisionTreeForGUI, false);
    }
    
    public DANDecisionTreeEvaluation(ProbNet probNet, EvidenceCase evidence) throws NotEvaluableNetworkException, IncompatibleEvidenceException, NonProjectablePotentialException, PotentialOperationException.DifferentSizesInPotentialsAndStates {
        inferenceProcess = new DANDecisionTreeInference(probNet, evidence, false);
    }
    
    
    /** Creates the evaluation without an inference process, for subclasses that create their own. */
    public DANDecisionTreeEvaluation() {
    }
    
    public DANDecisionTreeEvaluation(ProbNet probNet, int depth, boolean computeDecisionTreeForGUI) throws NotEvaluableNetworkException, IncompatibleEvidenceException, NonProjectablePotentialException, PotentialOperationException.DifferentSizesInPotentialsAndStates {
        inferenceProcess = new DANDecisionTreeInference(probNet, depth, computeDecisionTreeForGUI, false);
    }
    
    public DANDecisionTreeEvaluation(ProbNet probNet, int depth, boolean computeDecisionTreeForGUI, EvidenceCase branchEvidence) throws NotEvaluableNetworkException, IncompatibleEvidenceException, NonProjectablePotentialException, PotentialOperationException.DifferentSizesInPotentialsAndStates {
        inferenceProcess = new DANDecisionTreeInference(probNet, branchEvidence, depth, computeDecisionTreeForGUI, false);
    }
    
    @Override
    public DecisionTreeNode getDecisionTree() {
        return ((DecisionTreeComputation) inferenceProcess).getDecisionTree();
    }
    
}

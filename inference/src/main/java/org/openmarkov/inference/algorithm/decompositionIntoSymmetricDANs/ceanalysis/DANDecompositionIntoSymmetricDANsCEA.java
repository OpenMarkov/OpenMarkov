package org.openmarkov.inference.algorithm.decompositionIntoSymmetricDANs.ceanalysis;

import org.openmarkov.core.exception.*;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.inference.algorithm.decompositionIntoSymmetricDANs.core.DANDecompositionIntoSymmetricDANsInference;

/**
 * Cost-effectiveness analysis of a decision analysis network by decomposition into symmetric decision analysis
 * networks ({@link DANDecompositionIntoSymmetricDANsInference}). The evidence given to the constructor may be
 * {@code null}.
 */
public class DANDecompositionIntoSymmetricDANsCEA extends DANCEAnalysis {
    
    public DANDecompositionIntoSymmetricDANsCEA(ProbNet network) throws NonProjectablePotentialException, IncompatibleEvidenceException, NotEvaluableNetworkException.NotApplicableNetwork, NotEvaluableNetworkException.UnsatisfiedConstraints, PotentialOperationException.DifferentSizesInPotentialsAndStates {
        this(network, null);
    }
    
    public DANDecompositionIntoSymmetricDANsCEA(ProbNet probNet, EvidenceCase evidenceCase) throws NonProjectablePotentialException, IncompatibleEvidenceException, NotEvaluableNetworkException.NotApplicableNetwork, NotEvaluableNetworkException.UnsatisfiedConstraints, PotentialOperationException.DifferentSizesInPotentialsAndStates {
        inferenceProcess = new DANDecompositionIntoSymmetricDANsInference(probNet,evidenceCase, true);
    }
    
}

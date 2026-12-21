package org.openmarkov.inference.algorithm.decompositionIntoSymmetricDANs.core;

import java.util.ArrayList;
import java.util.List;

import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.model.network.CEP;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.GTablePotential;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.operation.DiscretePotentialOperations;
import org.openmarkov.inference.algorithm.variableElimination.tasks.VECEAnalysis;
import org.openmarkov.inference.algorithm.variableElimination.tasks.VEEvaluation;
import org.openmarkov.inference.algorithm.variableElimination.tasks.VariableElimination;

/**
 * Evaluation of a symmetric decision analysis network by variable elimination ({@code VEEvaluation}, or
 * {@code VECEAnalysis} in a cost-effectiveness analysis), done in the constructor.
 */
public class DANConditionalSymmetricInference extends DANInference {
    
    /** Creates the inference without evaluating the network: the probability and the utility stay {@code null}. */
    public DANConditionalSymmetricInference(ProbNet network, boolean isCEA) {
        super(network, isCEA);
    }
    
    /**
     * Evaluates {@code dan} with the findings of {@code evidenceCase} (which may be {@code null}) and keeps
     * {@code conditioningVariables} as variables of the result. If the evidence cannot be expressed with the
     * variables of {@code dan}, as when one of them lacks the state of a finding, the probability is 0 and so is the
     * utility, which in a cost-effectiveness analysis is the partition of probability zero.
     *
     * @throws NotEvaluableNetworkException.UnsatisfiedConstraints if {@code dan} does not meet the constraints of
     *                                                             variable elimination
     */
    public DANConditionalSymmetricInference(ProbNet dan, List<Variable> conditioningVariables,
                                            EvidenceCase evidenceCase, boolean isCEA)
            throws NotEvaluableNetworkException.NotApplicableNetwork,
            NotEvaluableNetworkException.UnsatisfiedConstraints,
            IncompatibleEvidenceException, NonProjectablePotentialException {
        super(dan, isCEA);
        VariableElimination ver = null;
        TablePotential probability = null;
        Potential utility = null;
        boolean callInference = true;
        try {
            ver = (!isCEAnalysis ? new VEEvaluation(dan) : new VECEAnalysis(dan));
            ver.setPreResolutionEvidence(DANOperations.translateEvidenceTo(dan, evidenceCase));
            ver.setConditioningVariables(conditioningVariables);
        } catch (IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther |
                 IncompatibleEvidenceException.FindingVariableIsMissingAState e) {
            // The evidence of this branch cannot happen, so the branch weighs zero.
            probability = DiscretePotentialOperations.createZeroProbabilityPotential();
            utility = isCEAnalysis ? zeroPartition() : DiscretePotentialOperations.createZeroUtilityPotential(dan);
            callInference = false;
        } catch (ConstraintViolatedException e) {
            // The network does not meet what the algorithm requires: that is not a branch worth
            // zero, it is a network that cannot be evaluated.
            throw new NotEvaluableNetworkException.UnsatisfiedConstraints(dan, e.constraints());
        }
        if (callInference) {
            if (!isCEAnalysis) {
                VEEvaluation auxVer = (VEEvaluation) ver;
                probability = auxVer.getProbability();
                utility = auxVer.getUtility();
            } else {
                VECEAnalysis auxVer = (VECEAnalysis) ver;
                probability = auxVer.getProbability();
                utility = auxVer.getUtility();
            }
        }
        setProbability(probability);
        setUtility(utility);
    }
    
    private static GTablePotential<CEP> zeroPartition() {
        return new GTablePotential<>(new ArrayList<>(), PotentialRole.UNSPECIFIED,
                                     new ArrayList<>(List.of(CEP.getZeroPartition())));
    }
    
}

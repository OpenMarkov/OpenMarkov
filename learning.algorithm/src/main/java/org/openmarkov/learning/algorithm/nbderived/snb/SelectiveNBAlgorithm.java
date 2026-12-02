package org.openmarkov.learning.algorithm.nbderived.snb;

import org.openmarkov.core.action.base.linkEdits.AddLinkEdit;
import org.openmarkov.core.action.base.linkEdits.BaseLinkEdit;
import org.openmarkov.core.action.base.linkEdits.RemoveLinkEdit;
import org.openmarkov.core.model.database.CaseDatabase;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.constraint.MaxNumParents;
import org.openmarkov.core.model.network.constraint.NoCycle;
import org.openmarkov.learning.algorithm.nbderived.common.DiscriminativeAlgorithm;
import org.openmarkov.learning.core.algorithm.LearningAlgorithmType;
import org.openmarkov.learning.core.util.LearningEditProposal;
import org.openmarkov.learning.core.util.ModelNetUse;
import org.openmarkov.learning.metric.Metric;
import org.openmarkov.learning.metric.cmi.accuracy.Accuracy;

import java.util.Collection;


/**
 * Selective naive Bayes: a naive Bayes classifier that links the class only to the features chosen by the
 * classification accuracy that the metric computes. Searching forward, it starts with no feature linked to the
 * class and adds links; searching backward, it starts from naive Bayes and removes them.
 */
@LearningAlgorithmType(name = "Selective naive Bayes", discriminative = true, supportsUnobservedVariables = false,
		metrics = "Accuracy")
public class SelectiveNBAlgorithm extends DiscriminativeAlgorithm {
    
    private double currentAccuracy = 0.0;

    private boolean forward;

    /**
     * Creates the algorithm searching backward.
     *
     * @param metric the metric, which must be an {@link Accuracy}
     * @param alpha  the number added to every count when the parameters are learned and when the accuracy is
     *               computed
     */
    public SelectiveNBAlgorithm(ProbNet probNet, CaseDatabase caseDatabase, Metric metric, Double alpha) {
        super(probNet, caseDatabase, metric, alpha);
    }
    
    /**
     * Creates the algorithm.
     *
     * @param metric the metric, which must be an {@link Accuracy}
     * @param alpha  the number added to every count when the parameters are learned and when the accuracy is
     *               computed
     * @param fwd    {@code true} to search forward (adding links from the class), {@code false} to search
     *               backward (removing them)
     */
    public SelectiveNBAlgorithm(ProbNet probNet, CaseDatabase caseDatabase, Metric metric, Double alpha, boolean fwd) {
        this(probNet, caseDatabase, metric, alpha);
        forward = fwd;
    }
    
    
    @Override public void init(ModelNetUse modelNetUse) {
        if (metric instanceof Accuracy) {
            ((Accuracy) metric).setClassVariable(this.classVariableName);
            ((Accuracy) metric).setAlpha(alpha);
        }
        if (!forward) {
            setRelationsForRootVariable();
        }
        MaxNumParents maxNumParentsConstraint = new MaxNumParents(1);
        this.probNet.addConstraint(new NoCycle());
        this.probNet.addConstraint(maxNumParentsConstraint);
    }
    
    
    /**
     * Returns the addition (forward) or removal (backward) of a link from the class to a feature that gives the
     * highest accuracy, and marks it as considered; with {@code onlyPositiveEdits}, only if it does not lower the
     * accuracy to beat. The accuracy of the edit returned becomes the accuracy to beat.
     *
     * @return the edit with its accuracy, or {@code null} if there is none
     */
    @Override
    protected LearningEditProposal getOptimalEdit(boolean onlyAllowedEdits,
                                                  boolean onlyPositiveEdits) {
        double bestPartialScore = !onlyAllowedEdits && !onlyPositiveEdits ? 0.0 : currentAccuracy;
        BaseLinkEdit bestEdit = null;
        LearningEditProposal bestEditProposal = null;
        ((Accuracy) metric).resetCache();

        // In the order of the network, so that every run tries the candidates in the same order
        Collection<Node> candidates = (!forward) ? getRootNode().getChildren() :
                getNonRootNodes().stream()
                                 .filter(n -> !getRootNode().getChildren().contains(n))
                                 .toList();

        for (Node n1 : candidates) {
            BaseLinkEdit edit;
            if (forward) {
                edit = new AddLinkEdit(probNet, getRootNode().getVariable(), n1.getVariable(), true);
            } else {
                edit = new RemoveLinkEdit(probNet, getRootNode().getVariable(), n1.getVariable(), true);
            }

            double addScore = metric.getScore(edit);

            if (!isEditAlreadyConsidered(edit) && !isBlocked(edit)
                    && (!onlyAllowedEdits || isAllowed(edit))
                    // The first candidate must not worsen the accuracy; another one replaces it only if it is
                    // better, so the first one wins a tie
                    && (bestEdit == null ? (addScore >= bestPartialScore || !onlyPositiveEdits)
                                         : addScore > bestPartialScore)
            ) {
                bestEdit = edit;
                bestPartialScore = addScore;
            }
        }
        if (bestEdit != null) {
            bestEditProposal = LearningEditProposal.scored(bestEdit, bestPartialScore);
            markEditAsConsidered(bestEdit);
            currentAccuracy = bestPartialScore;
        }
        return bestEditProposal;
    }
}

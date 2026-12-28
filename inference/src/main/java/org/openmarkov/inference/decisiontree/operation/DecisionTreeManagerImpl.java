/*
* Copyright (c) CISIAD, UNED, Spain, 2024. Licensed under the GPLv3 licence
* Unless required by applicable law or agreed to in writing,
* this code is distributed on an "AS IS" basis,
* WITHOUT WARRANTIES OF ANY KIND.
*/
package org.openmarkov.inference.decisiontree.operation;

import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.exception.NotSupportedOperationException;
import org.openmarkov.core.exception.PotentialOperationException;
import org.openmarkov.core.inference.InferenceProgress;
import org.openmarkov.core.model.decisiontree.DecisionTreeBranch;
import org.openmarkov.core.model.decisiontree.DecisionTreeNode;
import org.openmarkov.core.model.decisiontree.DecisionTreeVisualNode;
import org.openmarkov.core.model.decisiontree.operation.DecisionTreeManager;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.type.DecisionAnalysisNetworkType;
import org.openmarkov.core.model.network.type.InfluenceDiagramType;
import org.openmarkov.core.model.network.type.NetworkType;
import org.openmarkov.core.inference.tasks.GenerateDecisionTree;

import java.util.ArrayList;
import java.util.List;

/**
 * {@link DecisionTreeManager} that builds the trees with the tasks of a {@link GenerateDecisionTreeTaskFactory}.
 */
public class DecisionTreeManagerImpl implements DecisionTreeManager {

    private final GenerateDecisionTreeTaskFactory taskFactory;

    /** Creates a manager that builds the trees with {@link DecisionTreeExpansionTaskFactory}. */
    public DecisionTreeManagerImpl() {
        this(new DecisionTreeExpansionTaskFactory());
    }

    public DecisionTreeManagerImpl(GenerateDecisionTreeTaskFactory taskFactory) {
        this.taskFactory = taskFactory;
    }

    @Override
    public DecisionTreeVisualNode buildDecisionTree(ProbNet probNet, int depth)
            throws NotEvaluableNetworkException, IncompatibleEvidenceException,
            NonProjectablePotentialException, PotentialOperationException.DifferentSizesInPotentialsAndStates,
            NotSupportedOperationException {
        return buildDecisionTree(probNet, depth, new EvidenceCase());
    }

    /**
     * {@inheritDoc}
     *
     * @throws NotEvaluableNetworkException.NotApplicableNetwork if the network is neither an influence diagram
     *                                                           nor a DAN
     */
    @Override
    public DecisionTreeVisualNode buildDecisionTree(ProbNet probNet, int depth, EvidenceCase branchEvidence)
            throws NotEvaluableNetworkException, IncompatibleEvidenceException,
            NonProjectablePotentialException, PotentialOperationException.DifferentSizesInPotentialsAndStates,
            NotSupportedOperationException {
        NetworkType networkType = probNet.getNetworkType();
        if (!(networkType instanceof InfluenceDiagramType || networkType instanceof DecisionAnalysisNetworkType)) {
            // A decision tree only makes sense for a decision model.
            throw new NotEvaluableNetworkException.NotApplicableNetwork(probNet,
                    List.of(InfluenceDiagramType.getUniqueInstance(),
                            DecisionAnalysisNetworkType.getUniqueInstance()));
        }
        DecisionTreeBranch root = new DecisionTreeBranch();
        GenerateDecisionTree genDT = taskFactory.createTask(probNet, depth);
        genDT.setPreResolutionEvidence(branchEvidence);
        root.setChild(genDT.getDecisionTree());
        return root;
    }

    /**
     * {@inheritDoc}
     * <p>
     * Each leaf is replaced by the tree built from its own network and evidence,
     * whose root is the variable of the leaf.
     */
    @Override
    public void expandLevels(DecisionTreeVisualNode root, int levels, InferenceProgress progress)
            throws NotEvaluableNetworkException, IncompatibleEvidenceException,
            NonProjectablePotentialException, PotentialOperationException.DifferentSizesInPotentialsAndStates,
            NotSupportedOperationException {
        List<DecisionTreeNode> leaves = leavesThatCanBeExpanded(root, new ArrayList<>());
        for (int level = 0; level < levels && !leaves.isEmpty(); level++) {
            for (DecisionTreeNode leaf : leaves) {
                progress.checkNotStopped();
                DecisionTreeBranch subtree = (DecisionTreeBranch) buildDecisionTree(leaf.getNetwork(), 1,
                                                                                    leaf.getEvidence());
                leaf.getParentBranch().setChild(subtree.getChild());
            }
            leaves = leavesThatCanBeExpanded(root, new ArrayList<>());
        }
    }

    private static List<DecisionTreeNode> leavesThatCanBeExpanded(DecisionTreeVisualNode element,
                                                                 List<DecisionTreeNode> leaves) {
        if (element instanceof DecisionTreeNode node && node.canBeExpanded()) {
            leaves.add(node);
        }
        for (DecisionTreeVisualNode child : element.getChildren()) {
            leavesThatCanBeExpanded(child, leaves);
        }
        return leaves;
    }
}

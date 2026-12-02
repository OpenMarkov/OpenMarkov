package org.openmarkov.io.amua.adatper;

import org.openmarkov.core.model.network.*;
import org.openmarkov.core.model.decisiontree.*;
import org.openmarkov.io.amua.model.AmuaModel;

import java.util.EnumSet;
import java.util.List;

/**
 * Validates an OpenMarkov decision tree for AMUA export.
 *
 * @author Hugo Manuel
 * @version 1.0
 */

public class AmuaDTValidator {

    private static final String ONLY_ONE_DECISION =
            "In a cost-effectiveness analysis, Amua supports only one decision node.";

    private final List<Criterion> criteria;
    /** How many decisions with options the tree has, and the first one found from the root down */
    private int decisionNodeCount = 0;
    private DecisionTreeNode decisionNode;

    public AmuaDTValidator(List<Criterion> criteria) {
        this.criteria = criteria;
    }

    /**
     * Determines the AMUA decision tree type. The criteria must be either one or a cost and an effectiveness. The
     * tree is of cost-effectiveness if it is evaluated in cost-effectiveness and begins with its only decision with
     * options, and unicriterion if it is evaluated in one criterion and begins with a decision.
     *
     * @throws IllegalStateException if the decision tree type is not supported, with the reason in its message
     */
    public AmuaModel determineAmuaDTType(DecisionTreeNode treeNode) {
        if (criteria == null || criteria.isEmpty()) {
            throw new IllegalStateException("The tree has no defined criteria.");
        }

        boolean hasCE = hasCECriteria();

        IllegalStateException ceError = null;

        // Try COST_EFFECTIVENESS
        if (hasCE) {
            try {
                decisionNodeCount = 0;
                decisionNode = null;
                hasValidStructure(treeNode, true);
                checkDecisionIsTheRoot(treeNode);
                // Amua would solve a decision below another with the one willingness to pay that the file carries
                if (decisionNodeCount > 1) {
                    throw new IllegalStateException(ONLY_ONE_DECISION);
                }
                return AmuaModel.COST_EFFECTIVENESS_DT;
            } catch (IllegalStateException e) {
                if (isCriticalError(e)) { // critical error
                    throw e;
                }
                ceError = e; // non-critical error
            }
        }

        // Try UNICRITERIA
        // An inferred unicriteria tree may internally include cost-effectiveness criteria
        // (hasCECriteria == true), even if they are not explicitly displayed.
        if (criteria.size() == 1 || hasCE) {
            try {
                decisionNodeCount = 0;
                decisionNode = null;
                // Amua solves the decisions below the first one by their best option, as OpenMarkov does
                hasValidStructure(treeNode, false);
                checkDecisionIsTheRoot(treeNode);
                return AmuaModel.UNICRITERIA_DT;
            } catch (IllegalStateException e) {
                if (isCriticalError(e)) {
                    throw e;
                }
                if (ceError != null && treeNode.getEvaluationType() == EvaluationType.CE){
                    throw ceError;
                }
                throw e;
            }
        }

        throw new IllegalStateException("Tree type not supported by Amua.");
    }


    /**
     * Performs DFS traversal to validate the tree structure.
     *
     * @param node current node.
     * @param isCE whether CE structure is expected.
     * @throws IllegalStateException if the subtree is invalid.
     */
    private void hasValidStructure(DecisionTreeNode node, boolean isCE){
        isValidNode(node, isCE);
        for (DecisionTreeVisualNode child : node.getChildren()) {
            if (child instanceof DecisionTreeBranch branch) {
                hasValidStructure(branch.getChild(), isCE);
            }
        }
    }


    /**
     * Checks if a single node is valid in Amua, and counts it if it is a decision with options.
     *
     * @param node current node.
     * @param isCE whether CE structure is expected.
     * @throws IllegalStateException if the node is invalid.
     */
    private void isValidNode(DecisionTreeNode node, boolean isCE) {
        // validate the kind of evaluation the node belongs to
        if (isCE && node.getEvaluationType() != EvaluationType.CE) {
            throw new IllegalStateException("Invalid node type for Cost-Effectiveness tree.");
        }

        if (!isCE && node.getEvaluationType() != EvaluationType.UNICRITERION) {
            throw new IllegalStateException("Invalid node type for Unicriteria tree.");
        }

        NodeType type = node.getNodeType();

        if (type != NodeType.UTILITY && type != NodeType.CHANCE && type != NodeType.DECISION) {
            throw new IllegalStateException("Unsupported node type: " + type);
        }

        // A node that ends the tree takes in Amua one cost and one effectiveness
        if (isCE && node.getChildBranches().isEmpty()) {
            CEP cep = ((ProbAndCEP) node.getEvaluation()).getCep();
            if (cep != null && !cep.isZero() && cep.getNumIntervals() > 1) {
                throw new IllegalStateException("The node \"" + node.getVariable().getName() + "\" ends the tree, "
                                                + "but its cost and its effectiveness depend on the willingness to "
                                                + "pay, and Amua takes only one of each. Expand the tree down to it.");
            }
        }

        // A decision without branches ends the tree in Amua, as a terminal node
        if (type == NodeType.DECISION && !node.getChildBranches().isEmpty()) {
            decisionNodeCount++;
            if (decisionNode == null) {
                decisionNode = node;
            }
        }
    }


    /**
     * Checks that the tree begins with its decision, whose options Amua takes as the strategies to compare.
     *
     * @throws IllegalStateException if the tree has no decision or its first decision is below the root.
     */
    private void checkDecisionIsTheRoot(DecisionTreeNode root) {
        if (decisionNode == null) {
            throw new IllegalStateException("The tree has no decision. Amua compares the options of the first node "
                                            + "as strategies, so the tree must begin with a decision.");
        }
        if (decisionNode != root) {
            throw new IllegalStateException("The decision \"" + decisionNode.getVariable().getName()
                                            + "\" must be the first node of the tree, but the tree begins with \""
                                            + root.getVariable().getName()
                                            + "\". Amua compares the options of the first node as strategies.");
        }
    }


    /**
     * Checks whether the criteria correspond to a Cost-Effectiveness (CEA) analysis.
     *
     * @return true if there are exactly two criteria: Cost and Effectiveness
     */
    private boolean hasCECriteria(){
        if (criteria.size() != 2) return false;
        EnumSet<Criterion.CECriterion> types = EnumSet.noneOf(Criterion.CECriterion.class);
        for (Criterion c : criteria) types.add(c.getCECriterion());
        return types.contains(Criterion.CECriterion.Cost) && types.contains(Criterion.CECriterion.Effectiveness);
    }


    /**
     * Determines whether an IllegalStateException is considered a critical error
     *
     * @return true if the exception represents a critical error that should not be suppressed or deferred; false otherwise
     */
    private boolean isCriticalError(IllegalStateException e) {
        String msg = e.getMessage();
        return msg != null && (msg.contains("Unsupported node type") || msg.equals(ONLY_ONE_DECISION));
    }

}

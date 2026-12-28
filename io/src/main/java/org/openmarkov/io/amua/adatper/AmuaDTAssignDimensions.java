package org.openmarkov.io.amua.adatper;

import org.openmarkov.core.model.network.Criterion;
import org.openmarkov.io.amua.model.AmuaDTCENode;
import org.openmarkov.io.amua.model.AmuaDTNode;
import org.openmarkov.io.amua.model.AmuaModel;
import org.openmarkov.io.amua.model.AmuaDTDimensions;
import org.openmarkov.io.amua.model.AmuaDimensionInfo;
import static org.openmarkov.io.amua.model.AmuaConstants.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Builds the dimensions of an Amua tree, and the options of its analysis, from the decision criteria of the network.
 */
public class AmuaDTAssignDimensions {

    /**
     * Creates an AmuaDTDimensions instance based on the provided criteria, tree type, and root node. The criteria of
     * cost are a single dimension, because each node of the tree has the sum of them.
     *
     * @param criteria list of decision criteria associated with the tree
     * @param mainUnit unit of the total cost, if the network has several criteria of cost
     * @param amuaModel type of AMUA tree (UNICRITERIA or COST_EFFECTIVENESS)
     * @param tree root node of the decision tree
     * @return fully populated AmuaDTDimensions instance
     * @throws IllegalStateException if required criteria are missing or type is unsupported
     */
    public AmuaDTDimensions assignDimensions(List<Criterion> criteria, String mainUnit, AmuaModel amuaModel, AmuaDTNode<?> tree) {

        Objects.requireNonNull(tree, "tree cannot be null");

        List<AmuaDimensionInfo> dimensions = new ArrayList<>();
        int analysisType;
        int objective;
        int costDim = -1;
        int effectDim = -1;
        int objectiveDim = 0;
        int extendedDim = 0;

        switch (amuaModel) {

            case COST_EFFECTIVENESS_DT:
                for (Criterion c : criteria) {
                    if (c.getCECriterion() == Criterion.CECriterion.Cost && costDim == -1) {
                        costDim = dimensions.size();
                        dimensions.add(costDimension(criteria, mainUnit));
                    } else if (c.getCECriterion() == Criterion.CECriterion.Effectiveness) {
                        effectDim = dimensions.size();
                        dimensions.add(dimensionOf(c));
                    }
                }

                if (costDim == -1 || effectDim == -1) {
                    throw new IllegalStateException("CEA requires one Cost and one Effectiveness criterion.");
                }

                analysisType = ANALYSIS_TYPE_CEA;
                objective = OBJECTIVE_MAXIMIZE;
                break;

            case UNICRITERIA_DT:
                dimensions.add(new AmuaDimensionInfo("Utility", "u", DEFAULT_DECIMALS));
                analysisType = ANALYSIS_TYPE_EV;
                objective = OBJECTIVE_MAXIMIZE;
                costDim = 0;
                effectDim = 0;
                break;

            default:
                throw new IllegalStateException("Unsupported Amua Model: " + amuaModel);
        }

        String baseScenario = (amuaModel == AmuaModel.COST_EFFECTIVENESS_DT) ? calcBaseScenario(amuaModel, tree) : null;
        double WTP = calcWTP(amuaModel, criteria);

        return new AmuaDTDimensions(
                dimensions,
                analysisType,
                objective,
                objectiveDim,
                costDim,
                effectDim,
                baseScenario,
                WTP,
                extendedDim
        );
    }


    /**
     * The dimension of the only criterion of cost or, if there are several, that of their sum: «Cost», in the main unit
     * if some of them has it, and otherwise in that of the first one.
     */
    private static AmuaDimensionInfo costDimension(List<Criterion> criteria, String mainUnit) {
        List<Criterion> costs = criteria.stream()
                                        .filter(criterion -> criterion.getCECriterion() == Criterion.CECriterion.Cost)
                                        .toList();
        Criterion first = costs.getFirst();
        if (costs.size() == 1) {
            return dimensionOf(first);
        }
        boolean isAUnitOfCost = costs.stream().anyMatch(cost -> Objects.equals(cost.getCriterionUnit(), mainUnit));
        String unit = isAUnitOfCost ? mainUnit : Objects.requireNonNullElse(first.getCriterionUnit(), "");
        return new AmuaDimensionInfo(Criterion.CECriterion.Cost.name(), unit, DEFAULT_DECIMALS);
    }

    private static AmuaDimensionInfo dimensionOf(Criterion criterion) {
        return new AmuaDimensionInfo(criterion.getCriterionName(),
                                     Objects.requireNonNullElse(criterion.getCriterionUnit(), ""), DEFAULT_DECIMALS);
    }


    /**
     * Retrieves the Willingness-To-Pay (WTP) associated with
     * the current decision tree configuration.
     *
     * @return the WTP value if defined for COST_EFFECTIVENESS; otherwise 0.
     *
     * @throws IllegalStateException if {@code amuaModel} is not a decision tree.
     */
    private static double calcWTP(AmuaModel amuaModel, List<Criterion> criteria) {
        switch (amuaModel) { // only works with Cost-Effectiveness Tree
            case COST_EFFECTIVENESS_DT:
                for (Criterion criterion : criteria) {
                    if (criterion.getCECriterion() == Criterion.CECriterion.Effectiveness) {
                        return criterion.getUnicriterizationScale();
                    }
                }
            case UNICRITERIA_DT:
                return 0;
            default:
                throw new IllegalStateException("Unsupported Amua Model: " + amuaModel);
        }
    }


    /**
     * Selects the base scenario for which the analysis will be performed: the option of the decision with the lowest
     * cost and, among those of equal cost, the highest effectiveness.
     *
     * @return the name of the base scenario, or {@code null} for a unicriterion tree.
     * @throws IllegalStateException if no decision node is found or if {@code amuaModel} is not a decision tree.
     * @throws IllegalArgumentException if no option of the decision can be chosen.
     */
    private static String calcBaseScenario(AmuaModel amuaModel, AmuaDTNode<?> tree) {
        switch(amuaModel) { // only works with Cost-Effectiveness Tree
            case COST_EFFECTIVENESS_DT:
                double bestCost = Double.POSITIVE_INFINITY;
                double bestEffectiveness = Double.NEGATIVE_INFINITY;
                AmuaDTCENode decisionNode = (AmuaDTCENode) getDecisionNode(tree);
                AmuaDTCENode bestScenario = null;

                // iterate over the children of the decision node
                for (AmuaDTNode<?> amuaChildNode : decisionNode.getChildNodes()){
                    AmuaDTCENode ceNode = (AmuaDTCENode) amuaChildNode;
                    double cost = ceNode.getPartialUtility().getCost();
                    double effectiveness = ceNode.getPartialUtility().getEffectiveness();
                    // lowest cost, and in case of a tie, highest effectiveness.
                    if (cost < bestCost || (cost == bestCost && effectiveness > bestEffectiveness)) {
                        bestScenario  = ceNode;
                        bestCost = cost;
                        bestEffectiveness = effectiveness;
                    }
                }

                if (bestScenario == null) {throw new IllegalArgumentException("Base Scenario was not found");}
                return bestScenario.getName(); // return baseScenario

            case UNICRITERIA_DT:
                return null;

            default:
                throw new IllegalStateException("Unsupported Amua model:: " + amuaModel);
        }
    }


    /**
     * Returns {@code node} if it is a decision node (type 0), or else its first child that is one.
     *
     * @throws IllegalStateException if neither {@code node} nor any of its children is a decision node
     */
    private static AmuaDTNode<?> getDecisionNode(AmuaDTNode<?> node){
        AmuaDTNode<?> decisionNode = null;
        if (node.getType()==0){
            decisionNode = node;
        } else {
            for (AmuaDTNode<?> childNode : node.getChildNodes()) {
                if (childNode.getType() == 0) {
                    decisionNode = childNode;
                    break;
                }
            }
        }
        if (decisionNode == null) {throw new IllegalStateException("Decision node not found");}
        return decisionNode;
    }
}
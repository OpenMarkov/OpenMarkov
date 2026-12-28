package org.openmarkov.gui.desnets;

import org.openmarkov.core.exception.OpenMarkovException;
import org.openmarkov.core.exception.UnrecoverableException;
import org.openmarkov.core.model.network.Configuration;
import org.openmarkov.core.model.network.Criterion;
import org.openmarkov.core.model.network.EqualCriterion;
import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Part of the evaluation algorithm corresponding to Utility nodes
 *
 * @author cmyago
 * @version 1.5
 */
public class UtilityEvaluation extends GenericEvaluation<UtilityRecord> {

    /**
     * Cumulative utility nodes
     */
    Collection<UtilityRecord> cumulativeRecords;
    /**
     * Time up to which the cumulative utilities have been accrued.
     */
    private double previousEvaluationTime;

//Text Log

    /**
     * Creates the records of the utility nodes of {@code probNet}. {@code criteria} and {@code desLogTextWriter} are
     * not used.
     *
     * @throws OpenMarkovException if a utility node cannot be simulated
     */
    UtilityEvaluation(ProbNet probNet, List<EqualCriterion> criteria, DESLogTextWriter desLogTextWriter, DESInference desInference) throws OpenMarkovException {
        super(probNet, NodeType.UTILITY, UtilityRecord.class, desInference);
        cumulativeRecords = new ArrayList<>();
        cumulativeRecords.addAll(getDesRecordHashMap().values().stream().filter(UtilityRecord::isCumulative).collect(Collectors.toList()));
    }

    /**
     * Clears the records, takes the decision of this simulation, gives every cumulative utility its value at the start
     * and sets to 0 the time up to which the utilities have been accrued.
     */
    @Override
    public void startSimulation(Finding decisionFinding) throws OpenMarkovException {
        desRecordHashMap.values().forEach(UtilityRecord::clear);
        this.decisionFinding = decisionFinding;
        valueCumulativeUtilities();
        previousEvaluationTime = 0;
    }

    /**
     * Gives every cumulative utility its value at the start, with the values its parents have then.
     */
    void valueCumulativeUtilities() throws OpenMarkovException {
        for (var utilityRecord : cumulativeRecords) {
                Configuration configuration = new Configuration();
                if (utilityRecord.hasDecisionParent()) {
                    configuration.addFinding(decisionFinding);
                }
                for (Node chanceParent : utilityRecord.getParentsByType(NodeType.CHANCE)) {
                    Variable parentVariable = chanceParent.getVariable();
                    configuration.addFinding(parentVariable, desInference.getChanceEvaluation().getDESRecord(chanceParent).getVariableValue());
                }
                utilityRecord.setVariableValue(configuration);
        }
    }

    /**
     * Computes again the values of the utility descendants of {@code eventHappened}, except those that keep their value
     * (see {@link #keepsItsValue}), and logs them.
     *
     * @param eventHappened - Event happened data
     */
    @Override
    void update(EventRecord eventHappened) throws OpenMarkovException {
        Collection<UtilityRecord> utilityDescendants = eventHappened.getUtilityDescendants();
        for (var utilityRecord : utilityDescendants) {
            if (keepsItsValue(utilityRecord, eventHappened)) {
                continue;
            }
            //                utilityRecord.setVariableValue(null);
            Configuration configuration = new Configuration();
            //FIXME duplicate code.
            if (utilityRecord.hasDecisionParent()) {
                configuration.addFinding(decisionFinding);
            }
            //FIXME When to add an event parent?
            if ((eventHappened != null) && (utilityRecord.getRecordNode().isParent(eventHappened.getRecordNode()))) {
                configuration.addFinding(eventHappened.getRecordVariable(), eventHappened.getVariableValue());
            }
            
            for (Node chanceParent : utilityRecord.getParentsByType(NodeType.CHANCE)) {
                Variable parentVariable = chanceParent.getVariable();
                configuration.addFinding(parentVariable, desInference.getChanceEvaluation()
                                                                     .getDESRecord(chanceParent)
                                                                     .getVariableValue());
            }
            utilityRecord.setVariableValue(configuration);
        }
        desInference.getDesLogTextWriter().logUtilityUpdate(utilityDescendants);
    }


    /**
     * Adds the current value of each utility child of {@code eventHappened} to its accrued utility, and that value
     * discounted to the time of the event to its accrued discounted utility, and logs them.
     *
     * @param eventHappened - Event happened data
     */
    void accrueImmediateUtility(EventRecord eventHappened) {

        Collection<UtilityRecord> utilityChildren = eventHappened.getUtilityChildren();
        utilityChildren.forEach(utilityChild -> {
            try {
                Configuration configuration = new Configuration();
                if (utilityChild.hasDecisionParent()) {
                    configuration.addFinding(decisionFinding);
                }
                configuration.addFinding(eventHappened.getRecordVariable(),0);
                for (Node chanceParent : utilityChild.getParentsByType(NodeType.CHANCE)) {
                    Variable parentVariable = chanceParent.getVariable();
                    configuration.addFinding(parentVariable, desInference.getChanceEvaluation().getDESRecord(chanceParent).getVariableValue());
                }
                utilityChild.accrueImmediateUtility(eventHappened);

            } catch (OpenMarkovException e) {
                throw new UnrecoverableException(e);
            }
        });
        desInference.getDesLogTextWriter().logImmediateUtilityAccrual(utilityChildren);

    }


    /**
     * Adds to every cumulative utility its value multiplied by the time elapsed from the last accrual to {@code clock},
     * and logs it.
     *
     * @param clock time up to which the utilities are accrued
     */
    void accrueCumulativeUtility(double clock) {
        cumulativeRecords.forEach(utilityRecord -> utilityRecord.accrueCumulativeUtility(previousEvaluationTime, clock));
        desInference.getDesLogTextWriter().logCumulativeUtilityAccrual(cumulativeRecords,previousEvaluationTime,clock);
        previousEvaluationTime = clock;
    }

    /**
     * Gets an aggregated value of each decision criteria by adding the individual values accrued in each utility node.
     * Each utility node only contributes to a single decision criteria.
     *
     * @return CriteriaValues object with the simulation utility value of each criteria
     * @see CriteriaValues
     * @see Criterion
     */
    public CriteriaValues computeCriteriaResults() {
        CriteriaValues criteriaResults = new CriteriaValues(desInference.getCriteria());
        for (Node utility : nodeList) {
            UtilityRecord utilityRecord = getDesRecordHashMap().get(utility);
            criteriaResults.sumValue(utilityRecord.getCriterion(), utilityRecord.getAccruedUtility(), utilityRecord.getAccruedDiscountedUtility());
        }
        return criteriaResults;
    }

}

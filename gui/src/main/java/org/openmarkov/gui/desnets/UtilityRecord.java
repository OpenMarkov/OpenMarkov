package org.openmarkov.gui.desnets;

import org.openmarkov.core.exception.OpenMarkovException;
import org.openmarkov.core.model.network.Criterion;
import org.openmarkov.core.model.network.CycleLength;
import org.openmarkov.core.model.network.EqualCriterion;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.inference.DES.DESRecord;
import org.openmarkov.inference.DES.exception.EventIsNotParentOf;
import org.openmarkov.inference.DES.exception.NodeMustBeUtility;

/**
 * Stores data from Variables from Utility nodes. Utilities are updated when an event is triggered
 *
 * @author cmyago
 * @version 2
 */
public class UtilityRecord extends DESRecord {

    /**
     * True if no parent of the node is an event node: its value is accrued over time. Otherwise it is an immediate
     * utility, accrued when one of its parent events happens.
     */
    private final boolean cumulative;
    /**
     * Discount rate for this recordVariable, per time unit of the network
     */
    private final double discountRate;
    private EqualCriterion criterion;
    /**
     * Accrued utility along the simulation
     */
    private double accruedUtility;
    /**
     * Accrued discounted utility along the simulation
     */
    private double accruedDiscountedUtility;


    /**
     * Creates the record of {@code utilityNode}.
     *
     * @throws OpenMarkovException if the node is not a utility node
     */
    public UtilityRecord(Node utilityNode) throws OpenMarkovException {
        super(utilityNode);
        if (utilityNode.getNodeType() != NodeType.UTILITY) throw new NodeMustBeUtility(utilityNode);
        criterion = new EqualCriterion(utilityNode.getVariable().getDecisionCriterion());
        cumulative = eventParents.isEmpty();
        discountRate = discountPerTimeUnit(utilityNode);
    }

    /** @return the discount of the criterion of {@code utilityNode}, per time unit of its network */
    private static double discountPerTimeUnit(Node utilityNode) {
        Criterion criterion = utilityNode.getVariable().getDecisionCriterion();
        return CycleLength.getTemporalAdjustedDiscount(utilityNode.getProbNet().getCycleLength().getUnit(), 1,
                                                       criterion.getDiscountUnit(), criterion.getDiscount());
    }


    /**
     * Resets the UtilityRecord
     */
    @Override
    public void clear() {
        super.clear();
        accruedUtility = 0;
        accruedDiscountedUtility = 0;
    }


    /**
     * Adds the current value of the utility to the accrued utility, and that value discounted to the time of
     * {@code eventRecord} to the accrued discounted utility.
     *
     * @param eventRecord event which has caused the computation
     * @throws OpenMarkovException if the node of eventRecord is not a parent of recordNode
     */
    public void accrueImmediateUtility(EventRecord eventRecord) throws OpenMarkovException {
        if (eventRecord.getRecordNode().isChild(recordNode)) {
            accruedUtility += variableValue;
            accruedDiscountedUtility += instantDiscount(variableValue, eventRecord.getTimeOfOccurrence());
        } else {
            throw new EventIsNotParentOf(eventRecord.getRecordNode(),  recordNode);
        }
    }


    /**
     * Adds to the accrued utility the current value of the utility multiplied by the length of the interval from
     * {@code previousEvaluationTime} to {@code clock}, and to the accrued discounted utility that amount discounted
     * continuously over the interval.
     *
     * @param previousEvaluationTime start of the interval
     * @param clock                  end of the interval
     */
    public void accrueCumulativeUtility(double previousEvaluationTime, double clock) {
        //Cumulative Utility
        double utility = variableValue * (clock - previousEvaluationTime);
        accruedUtility += utility;
        double discountedUtility = utility;
        if (discountRate != 0) {
            discountedUtility = intervalDiscountedValue(previousEvaluationTime, clock);
        }
        accruedDiscountedUtility += discountedUtility;
    }


    /**
     * Returns the discounted between startTime and endTime with instant value
     * variableValue and the discount rate given by the node Criterion discount rate.
     * DiscountedValue = (variableValue/rate)*(exp (-rate*startTime)  - exp (-rate*endTime) ),
     * where rate = ln(1 + discount rate of the criterion)
     * TODO: Problem with discount. I find different discount formulae in different models
     *
     * @param startTime start time
     * @param endTime   end time
     * @return the discounted between startTime and endTime with instant value variableValue and
     * the discount rate given by the node Criterion discount rate
     */
    private double intervalDiscountedValue(double startTime, double endTime) {
        //Graves2021 and Caro2015
        double usedRate = discountRate;
        // Davis2014
        double instantdrq = Math.log(1 + discountRate);
        usedRate = instantdrq;
        //
        double discountedValue = (variableValue / usedRate) * (Math.exp(-usedRate * startTime) - Math.exp(-usedRate * endTime));

        return discountedValue;
//        double	discountedValue = (variableValue /discountRate)*(Math.exp(-discountRate*startTime)-Math.exp(-discountRate*endTime));
//        r <- (1 + ar)^(1/365)-1
//        (exp(-r*A)-exp(-r*B)) / r
//        double r = Math.pow( (1.0 +discountRate),1.0/365.0) -1.0;
//        double a =Math.exp(-r*startTime*365);
//        double b = Math.exp(-r*endTime*365);
//        double	discountedValue = (a-b)/r;
//        discountedValue *= (instantValue/365);
//       double instantdrq = Math.log(1+discountRate);
//        double	discountedValue = (instantValue /instantdrq)*(Math.exp(-instantdrq*startTime)-Math.exp(-instantdrq*endTime));


    }

    /**
     * Returns the discounted value of variableValue at time with the discount rate given by the node Criterion discount rate
     * Discounted_value = value/(1+discount_rate)^time
     */
    private double instantDiscount(double variableValue, double time) {
        double discountedValue = variableValue * Math.pow(1 + discountRate, -time);
        return discountedValue;
    }


    /**
     * Decision criteria of recordNode
     */
    public EqualCriterion getCriterion() {
        return criterion;
    }

    public void setCriterion(EqualCriterion criterion) {
        this.criterion = criterion;
    }

    /**
     * Accrued utility since the beginning of the simulation
     */
    public double getAccruedUtility() {
        return accruedUtility;
    }

    /**
     * Accrued discounted utility since the beginning of the simulation
     */
    public double getAccruedDiscountedUtility() {
        return accruedDiscountedUtility;
    }

    public boolean isCumulative() {
        return cumulative;
    }


}

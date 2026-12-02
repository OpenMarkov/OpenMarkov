package org.openmarkov.core.model.network.modelUncertainty;

import org.openmarkov.core.exception.InvalidArgumentException;

import java.util.List;

import org.apache.commons.math3.exception.OutOfRangeException;

/**
 * Distribution of a time to event that equals {@code tte} with probability {@code probability} and is infinite
 * (the event never happens) otherwise.
 * 18/03/2023 FIXME; this distribution is only for events; should be kept?
 * @author cmyago
 * @version 1.0 - 19/03/2020 Adapted from WeibullFunction
 */
public class IndicatorFunction extends ProbDensFunctionWithKnownInverseCDF {
    /**
     * Probability that the event happens.
     */
    private double probability;


    /**
     * Time to event, when the event happens.
     */
    private double tte;



    /**
     * Creates an indicator function with probability 1 and time to event 0.
     */
    public IndicatorFunction() {
        this(1, 0);
    }

    /**
     * Creates a IndicatorFunction object
     *
     * @param probability - probability of occurrence
     * @param tte      - time-to-event
     */
    public IndicatorFunction(double probability, double tte) {
        this.probability = probability;
        this.tte = tte;

    }

    public IndicatorFunction(IndicatorFunction indicatorFunction) {
        super();
        this.probability = indicatorFunction.probability;
        this.tte = indicatorFunction.tte;
    }

    public double getProbability() {
        return probability;
    }

    public void setProbability(double probability) {
        this.probability = probability;
    }


    public double getTte() {
        return tte;
    }


    public void setTte(double tte) {
        this.tte = tte;
    }


    @Override
    public double[] getParameters() {
        double[] params = new double[2];
        params[0] = probability;
        params[1] = tte;
        return params;
    }

    @Override
    public void setParameters(double[] params) {
        probability = params[0];
        tte = params[1];
    }


    /**
     * Checks that the probability is between 0 and 1 and the time to event is not negative.
     *
     * @param isChanceVariable not used
     * @throws IllegalArgumentException if they are not
     */
    @Override
    public void verifyParametersDomain(boolean isChanceVariable) {
        if(!((probability<=1) && (probability >= 0) && (tte >= 0))){
            throw new IllegalArgumentException("Probability out of range 0=..=1 or tte out of range 0=..");
        }
    }

    /**
     * Checks that the probability ({@code parameters[0]}) is between 0 and 1 and the time to event
     * ({@code parameters[1]}) is not negative.
     *
     * @throws InvalidArgumentException if they are not
     */
    @Override
    public void verifyParameters(double[] parameters) {
        if (!((parameters[0] >= 0) && (parameters[0] <= 1) && (parameters[1] >= 0))) {
            throw new InvalidArgumentException(List.of(parameters[0], parameters[1]), "probability, tte",
                    "the probability must be in [0, 1] and the time to event must not be negative");
        }
    }


    /**
     * Returns -1: this function does not compute its mean. FIXME
     */
    @Override
    public double getMean() {
      return -1;
    }


    /**
     * Returns -1: this function does not compute its variance. FIXME
     */
    @Override
    public double getVariance() {
        return -1;
    }

    /**
     *
     * @return 0
     */
    @Override
    public double getMinimum() {
        return 0;
    }


    @Override
    public double getMaximum() {
        return Double.POSITIVE_INFINITY;
    }


    /**
     * Returns {@code tte} when {@code y} is not greater than the probability of the event, and
     * {@code Double.POSITIVE_INFINITY} otherwise.
     *
     * @param y a probability, between 0 and 1
     * @throws OutOfRangeException if {@code y} is outside [0, 1]
     */
    @Override
    public double getInverseCumulativeDistributionFunction(double y) {
        if (y < 0.0 || y > 1.0) {
            throw new OutOfRangeException(y, 0.0, 1.0);
        } else if (y<=probability) return tte;
        return Double.POSITIVE_INFINITY;

    }


    /**
     * Returns a copy of this object
     *
     * @return a copy of this object
     */
    @Override
    public ProbDensFunction copy() {
        return new IndicatorFunction(this);
    }


}

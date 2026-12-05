package org.openmarkov.core.model.network.modelUncertainty.ParametrizedFunction;

import org.openmarkov.core.model.network.modelUncertainty.IndicatorFunction;

/**
 * Parametrization of {@link IndicatorFunction} by the probability of the event and its time to event
 * FIXME provisional??
 * @author cmyago
 * @version 1
 */
@ParametrizedFunctionType(distributionName = "Indicator", parametrizationName = "Prob / TTE", parameters = {"probability", "tte"}, isValidForTTE = true)
public class IndicatorProbTte extends IndicatorFunction {

    /**
     * Default constructor
     */
    public IndicatorProbTte() {
        super(1, 0);
    }


}

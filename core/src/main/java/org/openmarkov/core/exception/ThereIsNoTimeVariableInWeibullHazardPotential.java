package org.openmarkov.core.exception;


import org.openmarkov.core.model.network.potential.WeibullHazardPotential;

/**
 * A Weibull hazard potential without a time variable, which it needs to be sampled.
 */
public class ThereIsNoTimeVariableInWeibullHazardPotential extends OpenMarkovException {
    
    public final WeibullHazardPotential weibullHazardPotential;
    
    public ThereIsNoTimeVariableInWeibullHazardPotential(WeibullHazardPotential weibullHazardPotential) {
        this.weibullHazardPotential = weibullHazardPotential;
    }
    
}

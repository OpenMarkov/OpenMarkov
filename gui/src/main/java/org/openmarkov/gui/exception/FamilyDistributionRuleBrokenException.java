package org.openmarkov.gui.exception;

import org.openmarkov.core.exception.IBundledOpenMarkovException;
import org.openmarkov.core.exception.OpenMarkovException;
import org.openmarkov.core.model.network.modelUncertainty.FamilyDistribution;

/**
 * Exception thrown when a family of uncertain values breaks one of the rules that ProbModelXML sets for sensitivity
 * analysis.
 */
public sealed abstract class FamilyDistributionRuleBrokenException extends OpenMarkovException {
    
    public FamilyDistributionRuleBrokenException(FamilyDistribution family) {
        this.family = family;
    }
    
    public final FamilyDistribution family;
    
    @Override public String toString() {
        return IBundledOpenMarkovException.toString(this);
    }
    
    /**
     * Exception for a family whose uncertain values are all complements.
     */
    public static final class Rule4Broken extends FamilyDistributionRuleBrokenException {
        public Rule4Broken(FamilyDistribution family) {
            super(family);
        }
    }
}

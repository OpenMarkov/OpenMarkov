package org.openmarkov.bnEvaluation.measures;

import org.openmarkov.core.model.database.CaseDatabase;

/**
 * Posterior probabilities of the states of the classification variable for each case of a dataset,
 * with the name of the most probable state of each case.
 */
public class MeasureMatrixIndProb {
    
    // information used when showing individual probabilities
    private final CaseDatabase caseDatabase;
    private final double[][] prob;
    private final String[] stateMaxProb;
    
    public MeasureMatrixIndProb(CaseDatabase cases, double[][] prob, String[] stateMaxProb) {
        this.caseDatabase = cases;
        this.prob = prob;
        this.stateMaxProb = stateMaxProb;
    }
    
    // Read-only accessors for the export module.

    public CaseDatabase getCaseDatabase() { return caseDatabase; }

    public double[][] getProbabilities() { return prob; }

    public String[] getMostProbableStates() { return stateMaxProb; }

}

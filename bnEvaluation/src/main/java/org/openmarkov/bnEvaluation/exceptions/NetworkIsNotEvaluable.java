package org.openmarkov.bnEvaluation.exceptions;

import org.openmarkov.core.exception.OpenMarkovException;
import org.openmarkov.core.model.network.ProbNet;

/**
 * Thrown when a network cannot be evaluated because there is no network or it is not a Bayesian
 * network.
 */
public class NetworkIsNotEvaluable extends OpenMarkovException {
    
    /** The network that cannot be evaluated; {@code null} when there was none. */
    public final ProbNet networkToEvaluate;

    // Only Bayesian networks with potentials can be evaluated, but network is {networkToEvaluate}.
    public NetworkIsNotEvaluable(ProbNet networkToEvaluate) {
        this.networkToEvaluate = networkToEvaluate;
    }
    
    @Override public String toString() {
        return super.toString();
    }
    
    /** Thrown when some node of a Bayesian network has no probability table. */
    public static class NodesWithoutTable extends NetworkIsNotEvaluable {
        
        /** The names of the nodes without table, separated by commas. */
        public final String nodeNames;
        
        // These nodes have no probability table: {nodeNames}
        public NodesWithoutTable(ProbNet networkToEvaluate, String nodeNames) {
            super(networkToEvaluate);
            this.nodeNames = nodeNames;
        }
    }
    
    
}

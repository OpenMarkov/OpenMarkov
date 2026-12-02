/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.learning.metric.bayesian;

import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.learning.metric.Metric;
import org.openmarkov.learning.metric.annotation.MetricType;
import org.openmarkov.learning.metric.util.MathUtils;

/**
 * This class implements the Bayesian metric: the logarithm of the probability of the database given the structure,
 * with a Dirichlet prior that gives {@code alpha} to every cell of the table of each node. With {@code alpha} equal
 * to 1 it is the K2 metric.
 *
 * @author joliva
 * @author manuel
 * @author fjdiez
 * @author ibermejo
 * @version 1.0
 * @since OpenMarkov 1.0
 */
@MetricType(name = "Bayesian") public class BayesianMetric extends Metric {
	//Members
	/**
	 * Parameter alpha
	 */
    protected double alpha;
	protected double logGammaAlpha = 0;

	// Constructor

	/**
     * @param alpha the prior weight given to every cell of the table of each node.
	 */
	public BayesianMetric(double alpha) {
		this.alpha = alpha;
	}
    
    @Override
    public double score(TablePotential tablePotential) {
		double nodeScore = 0;
		int numStates = tablePotential.getVariable(0).getNumStates();
		double[] freq = tablePotential.getValues();
		int position = 0;
		double n_ij;
		double n_ijk;

		double scoreCorrectionAlpha = 0.0;
		double logGammaAlpha = 0.0;

		if (alpha != 0) {
			logGammaAlpha = MathUtils.lnGamma(alpha);
			scoreCorrectionAlpha += MathUtils.lnGamma(numStates * alpha);
			scoreCorrectionAlpha -= numStates * logGammaAlpha;
		}

		while (position < freq.length) {
			n_ij = 0;
			// k-th state of the node
			for (int k = 0; k < numStates; k++) {
				if (freq[position] != 0) {
					n_ijk = freq[position];
					n_ij += n_ijk + alpha;
					nodeScore += MathUtils.lnGamma(alpha + n_ijk);
				} else if (alpha != 0) {
					n_ij += alpha;
					nodeScore += logGammaAlpha;
				}
				position++;
			}
			if (n_ij != 0)
				nodeScore -= MathUtils.lnGamma(n_ij);
			nodeScore += scoreCorrectionAlpha;
		}
		return nodeScore;
	}
}

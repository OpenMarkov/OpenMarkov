/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.learning.algorithm.scoreAndSearch;

import org.openmarkov.core.inference.InferenceProgress;
import org.openmarkov.core.model.database.CaseDatabase;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.learning.metric.Metric;
import org.openmarkov.learning.core.algorithm.LearningAlgorithm;

/**
 * Base class of the learning algorithms that search for the network structure
 * guided by a metric that scores each candidate edit. Each subclass decides
 * which edits it considers.
 *
 * @author joliva
 * @author manuel
 * @author fjdiez
 * @version 1.0
 */
public abstract class ScoreAndSearchAlgorithm extends LearningAlgorithm {

	/**
	 * Metric used as heuristic
	 */
	protected Metric metric;

	/**
	 * Constructs a score-and-search algorithm with the given metric, and initializes
	 * the metric with the network and the database.
	 *
	 * @param probNet      the probabilistic network to learn
	 * @param caseDatabase the case database to learn from
	 * @param metric       the scoring metric used to evaluate edits
	 * @param alpha        the number added to every count when the parameters are learned
	 */
	public ScoreAndSearchAlgorithm(ProbNet probNet, CaseDatabase caseDatabase, Metric metric, Double alpha) {
		super(probNet, caseDatabase, alpha);
		this.metric = metric;
		this.metric.init(probNet, caseDatabase);
	}

	@Override public void setProgress(InferenceProgress progress) {
		super.setProgress(progress);
		metric.setProgress(progress);
	}

	@Override public void stopListening() {
		metric.stopListening();
	}

}

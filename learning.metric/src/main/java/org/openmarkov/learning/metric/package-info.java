/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

/**
 * Metrics: scores that measure how well the structure of a network fits a case database, which the learning
 * algorithms use to compare the links they could add, remove or invert.
 *
 * <p>{@link Metric#init} registers the metric as a listener of the edits of the network, and
 * {@link Metric#getScore(org.openmarkov.core.action.base.PNEdit)} reads the score of an edit from a
 * {@link org.openmarkov.learning.metric.cache.Cache}, building it first if there is none. The diagram shows how the
 * metric keeps that cache up to date while the caller (the learning algorithm, or a window that undoes and redoes
 * the edits) changes the network. Some subclasses override {@code initCache()} and {@code score(edit, change)}; none
 * of them overrides the listener methods.
 *
 * <p><img src="doc-files/metric-cache.png" alt="Sequence diagram of how a Metric updates its cache of scores when the
 *         network is edited" style="max-width:100%">
 */
package org.openmarkov.learning.metric;

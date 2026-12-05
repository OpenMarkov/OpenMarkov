/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

/**
 * Evaluation of Bayesian networks against a case database, with no user interface.
 *
 * <p>{@link org.openmarkov.bnEvaluation.NetEvaluator} computes the measures of one network on a case database;
 * {@link org.openmarkov.bnEvaluation.LearningEvaluator} evaluates a learning algorithm by learning and evaluating
 * a network for each training and test split that {@link org.openmarkov.bnEvaluation.SplitSetManager} makes, and
 * {@link org.openmarkov.bnEvaluation.CrossValidationController} runs a whole cross-validation.
 * {@link org.openmarkov.bnEvaluation.NetworkDatabaseCoherence} checks whether a case database matches the
 * variables of a network, and {@link org.openmarkov.bnEvaluation.DataPreprocessor} prepares the database before
 * the evaluation.
 */
package org.openmarkov.bnEvaluation;

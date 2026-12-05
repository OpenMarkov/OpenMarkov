/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

/**
 * Preprocessing of a case database before learning: discretization, missing values, outliers, feature selection and
 * projection onto a subset of variables.
 *
 * <p>Each class handles one step: {@link Discretization} replaces numeric variables by variables whose states are
 * intervals, {@link MissingValues} keeps, removes or imputes the missing values, {@link Outliers} detects and handles
 * outliers in numeric variables, {@link FeatureSelection} chooses the variables most related to a class variable,
 * and {@link FilterDatabase} keeps only some variables. The evaluation of Bayesian networks uses all of them, and the
 * learning dialog some.
 */
package org.openmarkov.learning.core.preprocess;

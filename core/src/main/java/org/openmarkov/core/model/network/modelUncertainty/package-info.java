/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

/**
 * Probability distributions, which describe the uncertainty of a value of a potential or the distribution of a
 * numeric variable, and the classes that sample the uncertain values of a network.
 *
 * <p>Every distribution extends {@link ProbDensFunction}. {@link ProbDensFunctionManager} registers the classes
 * annotated with {@link ProbDensFunctionType}, and
 * {@link org.openmarkov.core.model.network.modelUncertainty.ParametrizedFunction.ParametrizedFunctionManager}
 * those annotated with
 * {@link org.openmarkov.core.model.network.modelUncertainty.ParametrizedFunction.ParametrizedFunctionType}. The
 * colours of the diagram show which registry, if any, finds each class.
 *
 * <p><img src="doc-files/prob-dens-functions.png" alt="Class diagram of the probability distributions"
 *         style="max-width:100%">
 */
package org.openmarkov.core.model.network.modelUncertainty;

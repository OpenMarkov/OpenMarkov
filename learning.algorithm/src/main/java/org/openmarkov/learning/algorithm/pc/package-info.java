/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

/**
 * The PC algorithm, which learns the structure of a Bayesian network from the conditional independences found in a
 * database of cases.
 *
 * <p>{@link PCAlgorithm} is the entry point. It runs three phases, each in its own class: {@code SkeletonDiscovery}
 * removes the links between variables found independent, {@code ColliderOrientation} orients the head-to-head links,
 * and {@code MeekOrientation} orients the remaining links. {@link PCEditMotivation} records why each link was
 * removed. The independence tests are in {@link org.openmarkov.learning.algorithm.pc.independencetester}.
 */
package org.openmarkov.learning.algorithm.pc;

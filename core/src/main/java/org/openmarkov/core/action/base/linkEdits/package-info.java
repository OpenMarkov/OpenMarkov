/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

/**
 * Edits of the links of a probabilistic network: adding, removing, inverting and orienting them.
 *
 * <p>All of them extend {@link BaseLinkEdit}, which holds the two variables at the ends of the link and whether it
 * is directed, except {@link MultiAddLinkEdit}, a compound edit that adds many links at once.
 * {@link InvertLinkAndUpdatePotentialsEdit} inverts a link and recomputes the probabilities of both nodes so that
 * the joint distribution is kept.
 */
package org.openmarkov.core.action.base.linkEdits;

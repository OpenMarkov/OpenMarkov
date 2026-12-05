/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

/**
 * Edits of the nodes, potentials and properties of a probabilistic network: adding and removing nodes, changing
 * the states, type or comment of a variable, replacing potentials, and changing the options of the network.
 *
 * <p>Each class is a {@link org.openmarkov.core.action.base.PNEdit}, or a compound edit built from several, and is
 * done and undone through the machinery of {@link org.openmarkov.core.action.base}. To remove a node together with
 * its links, use {@link CRemoveNodeEdit}. The edits of links are in
 * {@link org.openmarkov.core.action.base.linkEdits}.
 */
package org.openmarkov.core.action.core;

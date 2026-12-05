/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

/**
 * Graphs whose nodes are of any kind, and their directed and undirected links.
 *
 * <p>{@link Graph} keeps the parents, children and siblings of each node and a {@link Link} object for each link,
 * which holds the restrictions potential and the revealing conditions of the link. A
 * {@link org.openmarkov.core.model.network.ProbNet} keeps its nodes in a {@code Graph<Node>}.
 */
package org.openmarkov.core.model.graph;

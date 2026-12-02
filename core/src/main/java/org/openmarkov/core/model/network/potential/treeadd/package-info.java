/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

/**
 * Tree potentials. A {@link TreeADDPotential} splits on its top variable into {@link TreeADDBranch}es: each
 * branch covers some states of that variable, or an interval between two {@link Threshold}s when the variable is
 * numeric, and holds a potential, which may be another tree. The package also has the tree potentials for nodes
 * with event parents.
 *
 * <p>A branch can be labeled, and other branches of the same tree can reference that label: a reference holds no
 * potential and uses the one of the labeled branch. The diagram shows a tree over two variables, A and B, in which
 * two branches share one potential in this way.
 *
 * <p><img src="doc-files/treeadd-example.png" alt="Object diagram of a tree whose branches share a potential"
 *         style="max-width:100%">
 */
package org.openmarkov.core.model.network.potential.treeadd;

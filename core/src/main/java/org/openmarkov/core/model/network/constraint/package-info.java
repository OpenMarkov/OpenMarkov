/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

/**
 * Constraints that can be applied to a probabilistic network.
 *
 * <p>The diagram shows the two places where a constraint is checked: on a whole network, through
 * {@link PNConstraint#checkProbNet}, and before an edit is done, through {@link PNConstraint#checkChange}, for
 * each {@link NetworkChange} that the edit declares, together with what the edit checks by itself in
 * {@link org.openmarkov.core.action.base.PNEdit#checkConstraintsWillBeMet} and
 * {@link org.openmarkov.core.action.base.PNEdit#checkTheNetworkItWouldLeave}.
 *
 * <p><img src="doc-files/constraint-checking.png" alt="Sequence diagram of how the constraints of a network are
 *         checked" style="max-width:100%">
 */
package org.openmarkov.core.model.network.constraint;

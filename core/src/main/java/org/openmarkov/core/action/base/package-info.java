/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

/**
 * Edits of a probabilistic network, and the history that lets them be undone and redone.
 *
 * <p>A {@link PNEdit} is a change to a {@link org.openmarkov.core.model.network.ProbNet} that can be undone and
 * redone. {@link PNEdit#executeEdit()} checks the constraints of the network, notifies the
 * {@link PNEditListener}s, applies the edit and records it in the current {@link EditsHistory} of the network's
 * {@link PNESupport}. A {@link MultiEdit} groups several edits that are done, undone and redone as one.
 *
 * <p><img src="doc-files/edit-lifecycle.png" alt="Sequence diagram of doing and undoing an edit"
 *         style="max-width:100%">
 */
package org.openmarkov.core.action.base;

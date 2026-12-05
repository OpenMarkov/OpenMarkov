/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

/**
 * Dialogs of interactive learning, in which the user applies, one by one, the edits that the learning algorithm
 * proposes.
 *
 * <p>{@link InteractiveLearningDialog} lists the proposed edits in an {@link EditProposalTable} and lets the user
 * apply or block them, undo and redo, and move on to the next phase of the algorithm; {@link BlockedEditDialog} lets
 * the user unblock an edit.
 */
package org.openmarkov.learning.gui.interactive;

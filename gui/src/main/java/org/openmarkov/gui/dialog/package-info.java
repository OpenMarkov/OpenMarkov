/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

/**
 * General windows of the application: the splash screen, the About box with the disclaimer, the shortcuts, the
 * changelog, the error dialogs, the choice of propagation options and of language, and the check for updates.
 *
 * <p>{@link OMExceptionHandler} receives the exceptions that nothing else catches, logs them and shows them in an
 * {@link ExceptionDialog} or an {@link UnexpectedThrowableDialog}. The dialogs to edit networks, nodes, links and
 * potentials, and those of inference, are in the subpackages.
 */
package org.openmarkov.gui.dialog;

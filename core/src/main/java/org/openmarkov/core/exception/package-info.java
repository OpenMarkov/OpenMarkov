/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

/**
 * Exceptions of OpenMarkov, most of them with a title and a message read from the localization bundles.
 *
 * <p>{@link OpenMarkovException} is the base of the checked exceptions of the domain, and
 * {@link UserInputException} the base of those caused by what the user gives, such as a file that cannot be read or
 * evidence that contradicts itself. Both implement {@link IOpenMarkovException}, and
 * {@link IOpenMarkovException#of(Exception)} adapts any other Java exception to it. {@link UnreachableException}
 * wraps an exception that should never happen, and {@link UnrecoverableException} one the code cannot recover
 * from.
 */
package org.openmarkov.core.exception;

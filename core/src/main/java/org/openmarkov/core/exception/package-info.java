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
 *
 * <p>The first diagram shows the interfaces and the base classes, and the second the subclasses of
 * {@link OpenMarkovException} and {@link UserInputException}, without the nested classes of each family.
 * <p><img src="doc-files/exception-overview.png" alt="Class diagram of the interfaces and base classes of the
 * exceptions" style="max-width:100%">
 * <p><img src="doc-files/exception-families.png" alt="Class diagram of the subclasses of OpenMarkovException"
 * style="max-width:100%">
 */
package org.openmarkov.core.exception;

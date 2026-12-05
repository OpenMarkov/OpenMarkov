/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

/**
 * Writers of ProbModelXML, the native format of OpenMarkov ({@code .pgmx} files).
 *
 * <p>{@link PGMXWriter_0_2} writes a network and its evidence in version 0.2 of the format, and
 * {@link PGMXWriter_1_0} extends it to version 1.0. The readers of the same versions are in
 * {@link org.openmarkov.io.probmodel.reader}.
 */
package org.openmarkov.io.probmodel.writer;

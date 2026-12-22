/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

/**
 * Readers of ProbModelXML, the native format of OpenMarkov ({@code .pgmx} files).
 *
 * <p>{@link PGMXReader} is the entry point: it checks the root element of the file and, through
 * {@link ReaderFactory}, reads the network with the reader of the {@link Version} that the file declares.
 * {@link PGMXReader_0_2} reads version 0.2 and is the base of {@link PGMXReader_1_0}, on which {@link PGMXReader_0_5}
 * is built; each potential type is read by
 * a {@link PotentialParser}. The writers of the same versions are in {@link org.openmarkov.io.probmodel.writer}.
 */
package org.openmarkov.io.probmodel.reader;

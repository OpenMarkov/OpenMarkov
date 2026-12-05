/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

/**
 * Reading and writing of network files. A {@link ProbNetReader} reads a network and its evidence from a file and
 * returns them in a {@link ProbNetInfo}, together with the reader and the writer of the format of the file; a
 * {@link ProbNetWriter} writes a network and its evidence to a file. The readers and writers are the classes annotated
 * with {@link org.openmarkov.core.io.format.annotation.FormatType}, which
 * {@link org.openmarkov.core.io.format.annotation.FormatManager} finds and chooses by the extension of the file.
 *
 * <p>The diagram shows how a ProbModelXML file ({@code .pgmx}) is opened: the manager gives the reader for the
 * extension, and {@link org.openmarkov.io.probmodel.reader.PGMXReader} reads the file with the reader of the format
 * version that the file declares and returns the writer of that version.
 *
 * <p><img src="doc-files/open-network.png" alt="Sequence diagram of the opening of a ProbModelXML file"
 * style="max-width:100%">
 */
package org.openmarkov.core.io;

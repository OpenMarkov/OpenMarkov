/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.io;

import org.openmarkov.core.exception.WriterException;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.ProbNet;

import java.util.List;

/**
 * Interface that must be implemented to write a ProbNet.<p>
 * Every writer that implements this interface must be annotated with descriptive information, that will be used by
 * OpenMarkov to manage the set of different writers, and its class must be added to the list
 * {@link org.openmarkov.core.io.format.annotation.FormatManager#FORMAT_CLASSES}: the program does not search for
 * writers, it knows only those in that list. A test fails if an annotated class is missing from it.<p>
 * Annotation: <b>FormatType</b>
 * <ul>
 *   <li>name, for example: "PGMXWriter0_2"</li>
 *   <li>extensions, for example: {"pgmx", "xml"}</li>
 *   <li>description, for example: "OpenMarkov.0.2"</li>
 * </ul>
 */
@FunctionalInterface public interface ProbNetWriter {
    
    /**
     * Writes {@code probNet} and its evidence to a file in the format of this writer.
     *
     * @param netName  the path of the file, with its extension
     * @param evidence the evidence cases to save with the network
     *
     * @throws WriterException if the network cannot be saved in this format or the file cannot be written
     */
    void write(String netName, ProbNet probNet, List<EvidenceCase> evidence) throws WriterException;
}

/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.io;

import org.openmarkov.core.exception.ProbNetParserException;

import java.io.IOException;
import java.net.URL;

/**
 * Reader of a network, and of the evidence saved with it, from a file in one format. A new reader carries the
 * annotation {@link org.openmarkov.core.io.format.annotation.FormatType} and its class is added to the list
 * {@link org.openmarkov.core.io.format.annotation.FormatManager#FORMAT_CLASSES}: the program does not search for
 * readers, it knows only those in that list. A test fails if an annotated class is missing from it.
 */
@FunctionalInterface public interface ProbNetReader {
    
    /**
     * Reads the network in {@code networkSource}.
     *
     * @param networkSource the address of the file
     *
     * @return the network, its evidence, and the reader and the writer of its format
     *
     * @throws IOException            if the file cannot be read
     * @throws ProbNetParserException if the file is not a network in this format
     */
    ProbNetInfo read(URL networkSource) throws IOException, ProbNetParserException;
    
    
}
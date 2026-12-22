/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.io.probmodel.reader;

import org.openmarkov.core.exception.ProbNetParserException;
import org.openmarkov.io.probmodel.strings.Version;

import java.util.Arrays;

/**
 * Factory of the reader of each version of ProbModelXML.
 */
public class ReaderFactory {
    
    /**
     * @param strVersion the format version that the root element of a file writes; a version is chosen when
     *                   {@code strVersion} starts with it, so {@code "0.2.1"} gets the reader of version 0.2
     *
     * @return a new reader of that version
     *
     * @throws ProbNetParserException.WrongVersion if no version has a reader, also when {@code strVersion} is null
     */
    public static PGMXReader_0_2 getReader(String strVersion) throws ProbNetParserException.WrongVersion {
        Version version = Arrays.stream(Version.values())
                                .filter(iteratorVersion -> strVersion != null
                                        && strVersion.startsWith(iteratorVersion.start()))
                                .findFirst()
                                .orElse(null);
        return switch (version) {
            case V02 -> new PGMXReader_0_2();
            case V05 -> new PGMXReader_0_5();
            case V10 -> new PGMXReader_1_0();
            case null -> throw new ProbNetParserException.WrongVersion(strVersion);
        };
    }
}

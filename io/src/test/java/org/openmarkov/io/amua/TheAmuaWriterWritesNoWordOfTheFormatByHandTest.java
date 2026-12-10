/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.io.amua;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.io.WordsOfAFormat;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The writer of Amua writes no word of the format by hand: it takes each one from the vocabulary of Amua, in the
 * package {@code strings}.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class TheAmuaWriterWritesNoWordOfTheFormatByHandTest {

    private static final String SOURCES = "src/main/java/org/openmarkov/io/amua";

    @Test
    void theWriterWritesNoStringWithLettersOrDigits() throws Exception {
        assertThat(WordsOfAFormat.stringsWithLettersOrDigits(WordsOfAFormat.sources(AmuaExporter.class, SOURCES),
                                                             List.of("writer")))
                .isEmpty();
    }
}

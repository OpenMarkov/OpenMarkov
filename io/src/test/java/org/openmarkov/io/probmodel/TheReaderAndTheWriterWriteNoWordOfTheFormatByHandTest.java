/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.io.probmodel;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.io.WordsOfAFormat;
import org.openmarkov.io.WordsOfAFormat.Written;
import org.openmarkov.io.probmodel.reader.PGMXReader;

import java.io.IOException;
import java.net.URISyntaxException;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static java.util.Map.entry;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * The reader and the writer of ProbModelXML write no word of the format by hand: they take it from the vocabulary of
 * the format, in the package {@code strings}, or from core. The strings that their code does write are signs, regular
 * expressions and pieces of messages for the user, and the last two are listed here.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class TheReaderAndTheWriterWriteNoWordOfTheFormatByHandTest {

    private static final String SOURCES = "src/main/java/org/openmarkov/io/probmodel";

    /** The regular expressions of the reader and the writer, and how many times each is written. */
    private static final Map<String, Integer> REGULAR_EXPRESSIONS = Map.of("\\s+", 3, "$1", 1);

    /** The pieces of the messages that the reader gives to the user, and how many times each is written. */
    private static final Map<String, Integer> TEXTS_FOR_THE_USER = Map.ofEntries(
            entry("value", 1),
            entry("a property of the network", 2),
            entry("an agent", 1),
            entry("a decision criterion", 1),
            entry("a property of an agent", 1),
            entry("a finding", 1),
            entry("a constraint", 1),
            entry("a state of ", 1),
            entry("the variable ", 1),
            entry("Variable ", 1),
            entry(" or ", 1),
            entry(" and ", 1),
            entry("a relation", 3),
            entry("the relation of ", 1),
            entry("a property of ", 1),
            entry("a link", 2),
            entry("it is not a finite number", 1),
            entry("a default state of the network", 1),
            entry(": its table has no numbers. It is opened with zeros.", 1),
            entry(": its table has no numbers. It is opened as uniform.", 1),
            entry(": its canonical model has no table for the parent ", 1),
            entry(". It is opened with the table by default, in which ", 1),
            entry(" alone determines ", 1),
            entry(": its canonical model has no table for the leak. It is opened with the leak by default.", 1),
            entry(" opened as ", 1));

    @Test
    void everyStringWithLettersOrDigitsIsInOneOfTheLists() throws Exception {
        assertThat(stringsWithLettersOrDigits())
                .filteredOn(string -> !REGULAR_EXPRESSIONS.containsKey(string.text()))
                .filteredOn(string -> !TEXTS_FOR_THE_USER.containsKey(string.text()))
                .isEmpty();
    }

    @Test
    void eachStringOfTheListsIsWrittenAsManyTimesAsItsListSays() throws Exception {
        Map<String, Integer> timesWritten = new TreeMap<>();
        stringsWithLettersOrDigits().forEach(string -> timesWritten.merge(string.text(), 1, Integer::sum));
        Map<String, Integer> timesListed = new TreeMap<>(REGULAR_EXPRESSIONS);
        timesListed.putAll(TEXTS_FOR_THE_USER);

        assertThat(timesWritten).containsExactlyInAnyOrderEntriesOf(timesListed);
    }

    /** The strings that the code of the reader and of the writer writes, without those that are only signs. */
    private static List<Written> stringsWithLettersOrDigits() throws IOException, URISyntaxException {
        return WordsOfAFormat.stringsWithLettersOrDigits(WordsOfAFormat.sources(PGMXReader.class, SOURCES),
                                                         List.of("reader", "writer"));
    }
}

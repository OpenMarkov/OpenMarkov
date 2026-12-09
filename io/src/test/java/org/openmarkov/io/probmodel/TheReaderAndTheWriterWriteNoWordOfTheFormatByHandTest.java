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
import org.openmarkov.io.probmodel.reader.PGMXReader;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;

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
            entry(": its canonical model has no table for the leak. It is opened with the leak by default.", 1));

    /** A string that the code writes, and where. */
    private record Written(String file, int line, String text) {

        @Override public String toString() {
            return this.file + ":" + this.line + ": \"" + this.text + "\"";
        }
    }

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
        Path sources = sources();
        List<Written> strings = new ArrayList<>();
        for (String packageName : List.of("reader", "writer")) {
            try (Stream<Path> files = Files.list(sources.resolve(packageName))) {
                for (Path file : files.filter(file -> file.toString().endsWith(".java")).sorted().toList()) {
                    strings.addAll(stringsOf(Files.readString(file), packageName + "/" + file.getFileName()));
                }
            }
        }
        return strings.stream().filter(string -> string.text().chars().anyMatch(Character::isLetterOrDigit)).toList();
    }

    /** The folder of the sources of ProbModelXML, looked for upwards from the compiled class of the reader. */
    private static Path sources() throws URISyntaxException {
        Path folder = Path.of(PGMXReader.class.getResource("PGMXReader.class").toURI());
        while (folder != null && !Files.isDirectory(folder.resolve(SOURCES))) {
            folder = folder.getParent();
        }
        assertThat(folder).as("the folder that has " + SOURCES).isNotNull();
        return folder.resolve(SOURCES);
    }

    /** The strings that {@code code} writes, without those of its comments and of its annotations. */
    private static List<Written> stringsOf(String code, String file) {
        List<Written> strings = new ArrayList<>();
        for (int i = 0; i < code.length(); i++) {
            if (code.startsWith("//", i)) {
                int endOfLine = code.indexOf('\n', i);
                i = endOfLine < 0 ? code.length() : endOfLine;
            } else if (code.startsWith("/*", i)) {
                i = code.indexOf("*/", i) + 1;
            } else if (code.charAt(i) == '@') {
                i = endOfAnnotation(code, i);
            } else if (code.charAt(i) == '\'') {
                i = closingQuote(code, i);
            } else if (code.charAt(i) == '"') {
                int end = closingQuote(code, i);
                int line = 1 + (int) code.substring(0, i).chars().filter(character -> character == '\n').count();
                strings.add(new Written(file, line, code.substring(i + 1, end).translateEscapes()));
                i = end;
            }
        }
        return strings;
    }

    /** The position where the annotation that starts at {@code start} ends, with its arguments if it has them. */
    private static int endOfAnnotation(String code, int start) {
        int i = start + 1;
        while (Character.isJavaIdentifierPart(code.charAt(i)) || code.charAt(i) == '.') {
            i++;
        }
        if (code.charAt(i) != '(') {
            return i - 1;
        }
        int open = 0;
        do {
            if (code.charAt(i) == '"' || code.charAt(i) == '\'') {
                i = closingQuote(code, i);
            } else if (code.charAt(i) == '(') {
                open++;
            } else if (code.charAt(i) == ')') {
                open--;
            }
            i++;
        } while (open > 0);
        return i - 1;
    }

    /** The position of the quote that closes the one at {@code start}. */
    private static int closingQuote(String code, int start) {
        int i = start + 1;
        while (code.charAt(i) != code.charAt(start)) {
            i += code.charAt(i) == '\\' ? 2 : 1;
        }
        return i;
    }
}

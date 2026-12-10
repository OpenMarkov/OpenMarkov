/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.io;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * What the tests of the words of a file format need: the strings that the code of its reader or writer writes, and
 * the words of its pinned list.
 *
 * @author Manuel Arias
 */
public final class WordsOfAFormat {

    private WordsOfAFormat() {
    }

    /** A string that the code writes, and where. */
    public record Written(String file, int line, String text) {

        @Override public String toString() {
            return this.file + ":" + this.line + ": \"" + this.text + "\"";
        }
    }

    /** The folder {@code sources}, looked for upwards from the compiled class {@code compiled}. */
    public static Path sources(Class<?> compiled, String sources) throws URISyntaxException {
        Path folder = Path.of(compiled.getResource(compiled.getSimpleName() + ".class").toURI());
        while (folder != null && !Files.isDirectory(folder.resolve(sources))) {
            folder = folder.getParent();
        }
        assertThat(folder).as("the folder that has " + sources).isNotNull();
        return folder.resolve(sources);
    }

    /**
     * The strings with a letter or a digit that the code of the folders {@code packages} of {@code sources} writes,
     * without those of its comments and of its annotations.
     */
    public static List<Written> stringsWithLettersOrDigits(Path sources, List<String> packages) throws IOException {
        List<Written> strings = new ArrayList<>();
        for (String packageName : packages) {
            try (Stream<Path> files = Files.list(sources.resolve(packageName))) {
                for (Path file : files.filter(file -> file.toString().endsWith(".java")).sorted().toList()) {
                    strings.addAll(stringsOf(Files.readString(file), packageName + "/" + file.getFileName()));
                }
            }
        }
        return strings.stream().filter(string -> string.text().chars().anyMatch(Character::isLetterOrDigit)).toList();
    }

    /**
     * The words of the list {@code list}, a resource, by kind. A line in square brackets starts a kind, and a line
     * that starts with {@code #} or is blank is skipped.
     */
    public static Map<String, List<String>> wordsOfTheList(String list) throws IOException {
        Map<String, List<String>> words = new LinkedHashMap<>();
        List<String> ofTheKind = null;
        try (InputStream stream = WordsOfAFormat.class.getClassLoader().getResourceAsStream(list)) {
            assertThat(stream).as("the list " + list).isNotNull();
            BufferedReader lines = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
            for (String line = lines.readLine(); line != null; line = lines.readLine()) {
                if (line.isBlank() || line.startsWith("#")) {
                    continue;
                }
                if (line.startsWith("[") && line.endsWith("]")) {
                    ofTheKind = new ArrayList<>();
                    words.put(line.substring(1, line.length() - 1), ofTheKind);
                } else {
                    assertThat(ofTheKind).as("the kind of the word " + line).isNotNull();
                    ofTheKind.add(line);
                }
            }
        }
        return words;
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

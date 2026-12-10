/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.integrationTests.staticAnalysis;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.localize.StringDatabase;
import org.openmarkov.core.testTags.TestSpeed;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Every key that the code of the program writes whole when it asks the text database for a text has its text, so no
 * window shows ">>> key <<<". Keys built by joining pieces or kept in a variable are not checked, nor the code of
 * {@code integrationTests}, which is not part of the program.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class EveryKeyOfATextWrittenInTheCodeHasItsTextTest {

    private static final Set<String> METHODS = Set.of("getString", "getNullableString", "getFormattedString");

    /** A key that the code writes, and where. */
    private record Key(String file, int line, String key) {

        @Override public String toString() {
            return this.file + ":" + this.line + ": \"" + this.key + "\"";
        }
    }

    @Test
    void everyKeyWrittenWholeHasItsText() throws Exception {
        List<Key> keys = keysWrittenWhole();
        StringDatabase texts = StringDatabase.getUniqueInstance();

        assertThat(keys).as("the keys written whole in the code").isNotEmpty();
        assertThat(keys).filteredOn(key -> texts.getNullableString(key.key()) == null).isEmpty();
    }

    /** The keys written whole in the main code of every module of the program. */
    private static List<Key> keysWrittenWhole() throws IOException, URISyntaxException {
        Path root = root();
        List<Key> keys = new ArrayList<>();
        try (Stream<Path> modules = Files.list(root)) {
            for (Path module : modules.filter(module -> Files.isDirectory(module.resolve("src/main/java")))
                                      .filter(module -> !module.getFileName().toString().equals("integrationTests"))
                                      .sorted().toList()) {
                try (Stream<Path> files = Files.walk(module.resolve("src/main/java"))) {
                    for (Path file : files.filter(file -> file.toString().endsWith(".java")).sorted().toList()) {
                        keys.addAll(keysOf(Files.readString(file), root.relativize(file).toString()));
                    }
                }
            }
        }
        return keys;
    }

    /** The folder of the project, looked for upwards from the compiled class of this test. */
    private static Path root() throws URISyntaxException {
        Class<?> test = EveryKeyOfATextWrittenInTheCodeHasItsTextTest.class;
        Path folder = Path.of(test.getResource(test.getSimpleName() + ".class").toURI());
        while (folder != null && !Files.isDirectory(folder.resolve("core/src/main/java"))) {
            folder = folder.getParent();
        }
        assertThat(folder).as("the folder of the project").isNotNull();
        return folder;
    }

    /** The keys that {@code code} writes whole in a call to the text database, without its comments. */
    private static List<Key> keysOf(String code, String file) {
        List<Key> keys = new ArrayList<>();
        for (int i = 0; i < code.length(); i++) {
            if (code.startsWith("//", i)) {
                int endOfLine = code.indexOf('\n', i);
                i = endOfLine < 0 ? code.length() : endOfLine;
            } else if (code.startsWith("/*", i)) {
                i = code.indexOf("*/", i) + 1;
            } else if (code.startsWith("\"\"\"", i)) {
                i = code.indexOf("\"\"\"", i + 3) + 2;
            } else if (code.charAt(i) == '\'') {
                i = closingQuote(code, i);
            } else if (code.charAt(i) == '"') {
                int end = closingQuote(code, i);
                if (isAKeyWrittenWhole(code, i, end)) {
                    int line = 1 + (int) code.substring(0, i).chars().filter(character -> character == '\n').count();
                    keys.add(new Key(file, line, code.substring(i + 1, end).translateEscapes()));
                }
                i = end;
            }
        }
        return keys;
    }

    /**
     * Whether the string between the quotes at {@code start} and {@code end} is the whole first argument of a call to
     * one of the {@link #METHODS} on the text database: not on another class, such as {@code GUIDefaultStates}, which
     * builds its own key.
     */
    private static boolean isAKeyWrittenWhole(String code, int start, int end) {
        int after = skipSpaces(code, end + 1, 1);
        if (after >= code.length() || (code.charAt(after) != ',' && code.charAt(after) != ')')) {
            return false;
        }
        int parenthesis = skipSpaces(code, start - 1, -1);
        if (parenthesis < 0 || code.charAt(parenthesis) != '(') {
            return false;
        }
        int endOfMethod = skipSpaces(code, parenthesis - 1, -1);
        int startOfMethod = startOfIdentifier(code, endOfMethod);
        if (!METHODS.contains(code.substring(startOfMethod, endOfMethod + 1))) {
            return false;
        }
        int dot = skipSpaces(code, startOfMethod - 1, -1);
        if (dot < 0 || code.charAt(dot) != '.') {
            return false;
        }
        int endOfReceiver = skipSpaces(code, dot - 1, -1);
        String receiver = code.substring(startOfIdentifier(code, endOfReceiver), endOfReceiver + 1);
        return !isAClass(receiver) || receiver.equals("StringDatabase");
    }

    /** Whether {@code name} is written as the name of a class: a capital letter first, and some small letter. */
    private static boolean isAClass(String name) {
        return !name.isEmpty() && Character.isUpperCase(name.charAt(0)) && name.chars().anyMatch(Character::isLowerCase);
    }

    /** The first position from {@code from}, going in {@code direction}, that is not a space. */
    private static int skipSpaces(String code, int from, int direction) {
        int i = from;
        while (i >= 0 && i < code.length() && Character.isWhitespace(code.charAt(i))) {
            i += direction;
        }
        return i;
    }

    /** The position where the identifier that ends at {@code end} starts; {@code end + 1} if there is none. */
    private static int startOfIdentifier(String code, int end) {
        int i = end;
        while (i >= 0 && Character.isJavaIdentifierPart(code.charAt(i))) {
            i--;
        }
        return i + 1;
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

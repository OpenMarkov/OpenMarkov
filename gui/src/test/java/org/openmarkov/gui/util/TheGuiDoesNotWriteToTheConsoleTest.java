/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.util;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.testTags.TestSpeed;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * No class of the gui module writes to the standard output, which fills the terminal that OpenMarkov was launched
 * from: a message for developers goes to the log (OpenMarkovLogger) instead. The only exceptions are classes whose
 * writing code nothing runs.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class TheGuiDoesNotWriteToTheConsoleTest {

    private static final Path SOURCES = Path.of("src/main/java/org/openmarkov/gui");

    /** The old menu loader, which nothing uses, and ValuesTableWithEvents.printTable, which nothing calls. */
    private static final Set<String> NOT_RUN = Set.of("loader/menu/DynamicMenuItemHandler.java",
                                                      "loader/menu/MenuItemAdapter.java",
                                                      "loader/menu/ToolBarItemAdapter.java",
                                                      "component/ValuesTableWithEvents.java");

    @Test
    void noClassWritesToTheStandardOutput() throws IOException {
        assertThat(SOURCES).isDirectory();
        assertThat(NOT_RUN).allSatisfy(file -> assertThat(SOURCES.resolve(file)).exists());
        List<String> writes;
        try (Stream<Path> files = Files.walk(SOURCES)) {
            writes = files.filter(file -> file.toString().endsWith(".java"))
                          .filter(file -> !NOT_RUN.contains(SOURCES.relativize(file).toString().replace('\\', '/')))
                          .flatMap(TheGuiDoesNotWriteToTheConsoleTest::writesToTheStandardOutput)
                          .toList();
        }
        assertThat(writes).isEmpty();
    }

    private static Stream<String> writesToTheStandardOutput(Path file) {
        List<String> lines;
        try {
            lines = Files.readAllLines(file);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return IntStream.range(0, lines.size())
                        .filter(i -> {
                            String line = lines.get(i).strip();
                            return !line.startsWith("//") && line.contains("System.out.print");
                        })
                        .mapToObj(i -> SOURCES.relativize(file) + ":" + (i + 1) + ": " + lines.get(i).strip());
    }
}

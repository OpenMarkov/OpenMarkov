/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.configuration;

import com.jthemedetecor.OsThemeDetector;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.openmarkov.core.testTags.TestSpeed;

import java.io.File;
import java.net.URISyntaxException;
import java.nio.file.Path;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * On Linux, the program that tells of the changes of the system theme ends when OpenMarkov does.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.MEDIUM)
@EnabledOnOs(OS.LINUX)
class TheSystemThemeWatcherEndsWithOpenMarkovTest {

    @Test void noWatcherIsLeftOpen() throws Exception {
        assumeTrue(OsThemeDetector.isSupported(), "This desktop does not tell its theme");
        Process java = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                                          "-cp", classPath(), LoadsTheThemeAndEnds.class.getName())
                .redirectError(ProcessBuilder.Redirect.DISCARD).start();
        String output = new String(java.getInputStream().readAllBytes());
        Optional<String> watcherId = output.lines().filter(line -> line.startsWith(LoadsTheThemeAndEnds.WATCHER))
                                           .map(line -> line.substring(LoadsTheThemeAndEnds.WATCHER.length()))
                                           .findFirst();
        assumeTrue(watcherId.isPresent(), "No program was opened to hear of the changes of the theme");

        Optional<ProcessHandle> watcher = ProcessHandle.of(Long.parseLong(watcherId.get()));
        try {
            assertDoesNotThrow(() -> {
                if (watcher.isPresent()) {
                    watcher.get().onExit().get(5, TimeUnit.SECONDS);
                }
            }, "The watcher is still open after the program has ended");
        } finally {
            watcher.ifPresent(ProcessHandle::destroy);
        }
    }

    /** What this test runs with, whether it was given to Java as modules or as a class path, and its own classes. */
    private static String classPath() throws URISyntaxException {
        Path ownClass = Path.of(LoadsTheThemeAndEnds.class.getResource(
                LoadsTheThemeAndEnds.class.getSimpleName() + ".class").toURI());
        Path testClasses = ownClass;
        for (int i = 0; i < LoadsTheThemeAndEnds.class.getName().split("\\.").length; i++) {
            testClasses = testClasses.getParent();
        }
        return Stream.of(testClasses.toString(), System.getProperty("jdk.module.path"),
                         System.getProperty("java.class.path"))
                     .filter(path -> path != null && !path.isEmpty())
                     .collect(Collectors.joining(File.pathSeparator));
    }
}

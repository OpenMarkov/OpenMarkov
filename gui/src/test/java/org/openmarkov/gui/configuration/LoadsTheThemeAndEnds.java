/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.configuration;

import java.util.Optional;

/**
 * A program that loads the theme, writes the number of the process that watches the system theme and ends.
 *
 * @author Manuel Arias
 */
final class LoadsTheThemeAndEnds {

    static final String WATCHER = "watcher ";

    public static void main(String[] args) throws InterruptedException {
        Theme.OSisDark();
        Optional<ProcessHandle> watcher = Optional.empty();
        for (int i = 0; i < 100 && watcher.isEmpty(); i++) {
            Thread.sleep(50);
            watcher = ProcessHandle.current().children()
                                   .filter(child -> child.info().commandLine().orElse("").contains("gsettings monitor"))
                                   .findFirst();
        }
        watcher.ifPresent(process -> System.out.println(WATCHER + process.pid()));
        System.exit(0);
    }
}

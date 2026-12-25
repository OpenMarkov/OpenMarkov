/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.window.settings;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.openmarkov.core.exception.InvalidArgumentException;
import org.openmarkov.core.exception.UnrecoverableException;
import org.openmarkov.core.testTags.TestSpeed;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * «Restore config backup file...» with a file that is not a backup of the configuration, or that does not exist, is
 * refused with a message that names the file.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class AFileThatIsNotABackupIsNamedTest {

    @TempDir Path folder;

    @Test void anotherJsonFile() throws IOException {
        assertRefused("{\"theme\": \"dark\"}", "is not a backup of the configuration.");
    }

    @Test void anEmptyFile() throws IOException {
        assertRefused("", "is not a backup of the configuration.");
    }

    @Test void aFileThatIsNotText() throws IOException {
        File file = Files.write(folder.resolve("image.json"), new byte[]{(byte) 0x89, 'P', 'N', 'G', (byte) 0xff}).toFile();

        assertEquals("The file " + file + " is not a backup of the configuration.", messageFor(file));
    }

    @Test void aFileThatDoesNotExist() {
        File file = folder.resolve("missing.json").toFile();

        assertEquals("The file " + file + " does not exist.", messageFor(file));
    }

    @Test void aBackupIsRead() throws IOException {
        File file = Files.writeString(folder.resolve("backup.json"), """
                [
                  [
                    [
                      "ui",
                      "theme"
                    ],
                    "dark"
                  ]
                ]""").toFile();

        assertEquals(Map.of(List.of("ui", "theme"), "dark"), SettingsDialog.readBackup(file));
    }

    private void assertRefused(String content, String reason) throws IOException {
        File file = Files.writeString(folder.resolve("other.json"), content).toFile();

        assertEquals("The file " + file + " " + reason, messageFor(file));
    }

    private static String messageFor(File file) {
        var thrown = assertThrows(UnrecoverableException.class, () -> SettingsDialog.readBackup(file));
        return assertInstanceOf(InvalidArgumentException.class, thrown.getCause()).getExceptionMessage();
    }
}

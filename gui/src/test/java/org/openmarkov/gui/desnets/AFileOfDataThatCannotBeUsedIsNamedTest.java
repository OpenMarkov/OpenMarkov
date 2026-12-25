/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.desnets;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.openmarkov.core.exception.InvalidArgumentException;
import org.openmarkov.core.exception.UnrecoverableException;
import org.openmarkov.core.testTags.TestSpeed;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A simulation of events whose file of data cannot be used says which file it is and what happens to it.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class AFileOfDataThatCannotBeUsedIsNamedTest {

    @TempDir Path folder;

    @Test void aFileThatDoesNotExist() {
        assertRefused(folder.resolve("missing.csv"), "does not exist");
    }

    @Test void aFileInAnotherEncoding() throws Exception {
        Path file = folder.resolve("latin1.csv");
        Files.write(file, "Sex,City\nmale,Málaga\n".getBytes(StandardCharsets.ISO_8859_1));

        assertRefused(file, "UTF-8");
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
            "'';                                has no data",
            "Sex,Age;                           has no data",
            "Sex,Age|male,50|female;            has no value for «Age» in line 3",
            "Sex,Age|male,50|female,;           has no value for «Age» in line 3",
            "Sex,Age|male,50||,61;              has no value for «Sex» in line 4"})
    void aFileThatLacksData(String text, String reason) throws Exception {
        assertRefused(Files.writeString(folder.resolve("data.csv"), text.replace('|', '\n')), reason);
    }

    @Test void blankLinesAreSkipped() throws Exception {
        DataFromFile data = new DataFromFile(Files.writeString(folder.resolve("data.csv"), "Sex,Age\nmale,50\n\nfemale,61\n\n"));

        assertEquals(Map.of("Sex", "male", "Age", "50"), data.getInputValues(data.nextDataIndex()));
        assertEquals(Map.of("Sex", "female", "Age", "61"), data.getInputValues(data.nextDataIndex()));
        assertEquals(0, data.nextDataIndex());
    }

    private static void assertRefused(Path file, String reason) {
        Throwable refused = assertThrows(UnrecoverableException.class, () -> new DataFromFile(file)).getCause();
        assertInstanceOf(InvalidArgumentException.class, refused);
        assertTrue(refused.getMessage().contains(file.toString()) && refused.getMessage().contains(reason),
                   refused.getMessage());
    }
}

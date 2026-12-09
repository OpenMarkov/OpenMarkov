/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.io.probmodel;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.openmarkov.core.exception.ProbNetParserException;
import org.openmarkov.core.io.format.annotation.FormatManager;
import org.openmarkov.core.testTags.TestSpeed;

import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * A ProbModelXML file whose version begins as a supported one but is not exactly 0.2.0 or 1.0.0 is refused with the
 * message of the XML validator, which ends with a period; the sentence that shows it added another one (error 588 of
 * the pending list). Now the message ends with a single period, whether the reason ends with one or not.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class AVersionThatIsNotSupportedIsReportedWithASinglePeriodTest {

    @TempDir Path directory;

    @ParameterizedTest(name = "{1} in {0}")
    @CsvSource({"test-ici-reading.pgmx, 0.2.0, 0.2.1", "ID-CEA-minimal-1-0.pgmx, 1.0.0, 1.0"})
    void aVersionThatBeginsAsASupportedOne(String network, String version, String changed) throws Exception {
        String text = Files.readString(Path.of(getClass().getClassLoader().getResource(network).toURI()));
        String from = "formatVersion=\"" + version + "\"";
        assertThat(text).containsOnlyOnce(from);
        URL url = Files.writeString(directory.resolve(network), text.replace(from, "formatVersion=\"" + changed + "\""))
                       .toUri().toURL();

        var refused = assertThrows(ProbNetParserException.PGMXInvalid.class,
                                   () -> FormatManager.getInstance().getProbNetReader(url).read(url));

        // The validator writes its message in the language of the system
        assertThat(refused.getExceptionMessage())
                .startsWith("Invalid PGMX Structure due to: cvc-enumeration-valid: ")
                .contains("'" + changed + "'")
                .endsWith(".")
                .doesNotEndWith("..");
    }

    @Test
    void aReasonWithoutAPeriodGetsOne() {
        assertThat(new ProbNetParserException.PGMXInvalid("the file was taken away").getExceptionMessage())
                .isEqualTo("Invalid PGMX Structure due to: the file was taken away.");
    }
}

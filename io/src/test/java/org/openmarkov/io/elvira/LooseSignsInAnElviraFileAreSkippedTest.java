/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.io.elvira;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.openmarkov.core.exception.ProbNetParserException;
import org.openmarkov.core.testTags.TestSpeed;

import java.net.URL;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

/**
 * A row of loose signs in a file of Elvira is skipped, however long it is, and a file that ends before its last «}»
 * is refused.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class LooseSignsInAnElviraFileAreSkippedTest {

    private static final Charset ELVIRA = Charset.forName("windows-1252");

    @TempDir Path folder;

    @Test void aLongRowOfSignsIsReadAsAShortOne() throws Exception {
        String asia = asia();
        for (int signs : new int[]{3, 30_000}) {
            assertEquals(8, new ElviraParser().read(file("; ".repeat(signs) + asia)).probNet().getNumNodes());
        }
        for (int signs : new int[]{1, 30_001}) {
            Path file = folder.resolve("one-more.elv");
            Files.writeString(file, "; ".repeat(signs) + asia, ELVIRA);
            assertThrows(ProbNetParserException.ProbabilisticNetworkTypeMissing.class,
                         () -> new ElviraParser().read(file.toUri().toURL()));
        }
    }

    @Test void aFileWithoutItsLastSignIsRefused() throws Exception {
        String asia = asia();
        URL cutShort = file(asia.substring(0, asia.lastIndexOf('}')));

        assertTimeoutPreemptively(Duration.ofSeconds(10), () -> assertThrows(
                ProbNetParserException.MissingToken.class, () -> new ElviraParser().read(cutShort)));
    }

    private String asia() throws Exception {
        return new String(getClass().getClassLoader().getResourceAsStream("asia.elv").readAllBytes(), ELVIRA);
    }

    private URL file(String text) throws Exception {
        return Files.writeString(folder.resolve("network.elv"), text, ELVIRA).toUri().toURL();
    }
}

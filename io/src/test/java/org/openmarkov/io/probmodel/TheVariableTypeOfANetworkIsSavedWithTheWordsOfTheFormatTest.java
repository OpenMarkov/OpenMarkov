/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.io.probmodel;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.constraint.OnlyContinuousVariables;
import org.openmarkov.core.model.network.constraint.OnlyDiscreteVariables;
import org.openmarkov.core.model.network.constraint.PNConstraint;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.io.probmodel.reader.PGMXReader;
import org.openmarkov.io.probmodel.writer.PGMXWriter_0_2;
import org.openmarkov.io.probmodel.writer.PGMXWriter_1_0;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * A network with only discrete or only continuous variables was saved in {@code <VariableType>} with the text that the
 * window of its properties shows for that option, and read by comparing with that same text: changing the text would
 * make the networks saved before lose the constraint, and without the texts of the interface, as in these tests, the
 * writer wrote an internal mark that could not be read back (error 622 of the pending list). Now the format has its own
 * words, the same as before, so the files already saved still open.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class TheVariableTypeOfANetworkIsSavedWithTheWordsOfTheFormatTest {

    @TempDir Path folder;

    @ParameterizedTest(name = "{1} in format {0}")
    @CsvSource({"0.2, Only discrete", "0.2, Only continuous", "1.0, Only discrete", "1.0, Only continuous"})
    void theConstraintIsSavedWithItsWordsAndReadBack(String format, String words) throws Exception {
        ProbNet network = new PGMXReader().read(
                getClass().getClassLoader().getResource("BN-conditional-gaussian.pgmx")).probNet();
        Class<? extends PNConstraint> constraint = words.equals("Only discrete") ? OnlyDiscreteVariables.class
                                                                                 : OnlyContinuousVariables.class;
        network.addConstraint(constraint.getDeclaredConstructor().newInstance());
        Path file = folder.resolve("saved.pgmx");

        if (format.equals("0.2")) {
            new PGMXWriter_0_2().write(file.toString(), network, List.of());
        } else {
            new PGMXWriter_1_0().write(file.toString(), network, List.of());
        }

        assertThat(Files.readString(file)).contains("<VariableType>" + words + "</VariableType>");
        assertThat(new PGMXReader().read(file.toUri().toURL()).probNet().hasConstraintOfClass(constraint)).isTrue();
    }
}

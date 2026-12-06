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
import org.openmarkov.core.exception.OpenMarkovException;
import org.openmarkov.core.io.ProbNetInfo;
import org.openmarkov.core.io.format.annotation.FormatManager;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.potential.canonical.TuningPotential;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.io.probmodel.exception.PGMXParserException;

import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/**
 * A canonical model whose name the program does not know is rejected with a message that names the node, the model
 * and the models it knows; the known names are still read.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class AnUnknownCanonicalModelIsRejectedTest {

    private static final String NETWORK = "test-ici-reading.pgmx";
    private static final String MODEL_OF_H = "<Model>OR / MAX</Model>";

    @TempDir Path directory;

    /** A copy of the test network whose node H has the canonical model {@code model}. */
    private URL hWithModel(String model) throws Exception {
        String text = Files.readString(Path.of(getClass().getClassLoader().getResource(NETWORK).toURI()));
        assertEquals(1, text.split(MODEL_OF_H, -1).length - 1, NETWORK + " has no single OR / MAX");
        Path copy = Files.writeString(directory.resolve(NETWORK),
                                      text.replace(MODEL_OF_H, "<Model>" + model + "</Model>"));
        return copy.toUri().toURL();
    }

    private static ProbNetInfo open(URL url) throws Exception {
        return FormatManager.getInstance().getProbNetReader(url).read(url);
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', value = {"OR / MAX | MaxPotential", "GeneralizedMax | MaxPotential",
                                         "AND / MIN | MinPotential", "GeneralizedMin | MinPotential"})
    void aKnownModelIsRead(String model, String potentialClass) throws Exception {
        ProbNet net = open(hWithModel(model)).probNet();

        assertEquals(potentialClass, net.getNode("H").getPotentials().getFirst().getClass().getSimpleName());
        assertInstanceOf(TuningPotential.class, net.getNode("I").getPotentials().getFirst());
    }

    @Test
    void anUnknownModelIsNamed() throws Exception {
        URL url = hWithModel("Noisy OR");

        OpenMarkovException exception = assertThrows(PGMXParserException.UnknownCanonicalModel.class, () -> open(url));
        assertEquals("The relation of H cannot be read: the program does not know the canonical model Noisy OR. "
                     + "The known models are OR / MAX, AND / MIN and Tuning.", exception.getExceptionMessage());
    }
}

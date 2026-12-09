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
import org.junit.jupiter.params.provider.ValueSource;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.potential.FunctionPotential;
import org.openmarkov.core.model.network.potential.GLMPotential;
import org.openmarkov.core.model.network.potential.PiecewiseExponentialPotential;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.canonical.MaxPotential;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.io.probmodel.reader.PGMXReader;
import org.openmarkov.io.probmodel.writer.PGMXWriter_1_0;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * In a .pgmx file, the numbers of a list are separated by blanks. Tables were read with any blanks and line breaks
 * between their numbers, but the coefficients and the matrices of a regression and the times and values of a life
 * table were not, nor the name of a canonical model with blanks around it: a file written by hand, with a row of a
 * matrix on each line, could not be opened (error 512 of the pending list). Now each of them is read as if it were
 * written on a single line with a blank between numbers. In the tests, {@code ~} stands for a line break.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.MEDIUM)
class NumbersOnSeveralLinesOrWithExtraBlanksAreReadTest {

    private static final String COEFFICIENTS = "<Coefficients>0.0012229 3.09E-17</Coefficients>";

    @TempDir Path folder;

    private ProbNet read(String text) throws Exception {
        Path file = Files.writeString(folder.resolve("read.pgmx"), text);
        return new PGMXReader().read(file.toUri().toURL()).probNet();
    }

    private String resource(String name) throws Exception {
        return Files.readString(Path.of(getClass().getClassLoader().getResource(name).toURI()));
    }

    private static String with(String text, String from, String to) {
        assertThat(text).as("the file has " + from).containsOnlyOnce(from);
        return text.replace(from, to.replace("~", "\n"));
    }

    private GLMPotential regressionIn(String text) throws Exception {
        return (GLMPotential) read(text).getNode("Death (OC) [1]").getPotential();
    }

    @ParameterizedTest
    @ValueSource(strings = {"0.0012229 3.09E-17", " 0.0012229 3.09E-17", "0.0012229  3.09E-17", "0.0012229~3.09E-17",
            "~    0.0012229~    3.09E-17~  ", "0.0012229\t3.09E-17"})
    void theCoefficientsOfARegression(String coefficients) throws Exception {
        String text = with(resource("MID-mammography.pgmx"), COEFFICIENTS, "<Coefficients>" + coefficients
                                                                          + "</Coefficients>");

        assertThat(regressionIn(text).getCoefficients()).containsExactly(0.0012229, 3.09E-17);
    }

    @ParameterizedTest
    @ValueSource(strings = {"CovarianceMatrix", "CholeskyDecomposition"})
    void aMatrixOfARegressionWithARowOnEachLine(String matrix) throws Exception {
        String text = with(resource("MID-mammography.pgmx"), COEFFICIENTS,
                           COEFFICIENTS + "<" + matrix + ">~  0.1~  0.0 0.2~</" + matrix + ">");

        GLMPotential regression = regressionIn(text);

        assertThat(matrix.equals("CovarianceMatrix") ? regression.getCovarianceMatrix()
                                                     : regression.getCholeskyDecomposition())
                .containsExactly(0.1, 0.0, 0.2);
    }

    @ParameterizedTest
    @ValueSource(strings = {"OR / MAX", " OR / MAX ", "~      OR / MAX~    ", "OR  /  MAX"})
    void theNameOfACanonicalModel(String model) throws Exception {
        String text = with(resource("test-ici-reading.pgmx"), "<Model>OR / MAX</Model>", "<Model>" + model
                                                                                          + "</Model>");

        assertThat(read(text).getNode("H").getPotentials().getFirst()).isInstanceOf(MaxPotential.class);
    }

    /** The network of events of the tests, where Onset is given by a life table of rates: 0.1 from 0, 1.5 from 5. */
    private String lifeTable() throws Exception {
        ProbNet network = new PGMXReader().read(getClass().getClassLoader().getResource("DES-illness.pgmx")).probNet();
        Potential old = network.getNode("Onset").getPotentials().getFirst();
        FunctionPotential fromTimeZero = new FunctionPotential(old.getVariables(), PotentialRole.CONDITIONAL_PROBABILITY);
        network.getNode("Onset").setPotential(new PiecewiseExponentialPotential(
                old.getVariables(), PotentialRole.CONDITIONAL_PROBABILITY, new TreeMap<>(Map.of(0.0, 0.1, 5.0, 1.5)),
                fromTimeZero, true));
        Path file = folder.resolve("saved.pgmx");
        new PGMXWriter_1_0().write(file.toString(), network, List.of());
        return Files.readString(file);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0.0 5.0", " 0.0 5.0", "0.0  5.0 ", "0.0~5.0", "~    0.0~    5.0~  "})
    void theTimesOfALifeTable(String times) throws Exception {
        String text = with(lifeTable(), "<Slices>0.0 5.0</Slices>", "<Slices>" + times + "</Slices>");

        assertThat(((PiecewiseExponentialPotential) read(text).getNode("Onset").getPotentials().getFirst())
                           .getPiecewiseTable()).isEqualTo(Map.of(0.0, 0.1, 5.0, 1.5));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0.1 1.5", " 0.1 1.5", "0.1  1.5 ", "0.1~1.5", "~    0.1~    1.5~  "})
    void theValuesOfALifeTable(String values) throws Exception {
        String text = with(lifeTable(), "<Values>0.1 1.5</Values>", "<Values>" + values + "</Values>");

        assertThat(((PiecewiseExponentialPotential) read(text).getNode("Onset").getPotentials().getFirst())
                           .getPiecewiseTable()).isEqualTo(Map.of(0.0, 0.1, 5.0, 1.5));
    }
}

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
import org.openmarkov.core.model.network.constraint.AllChanceVariablesHaveChancePotentials;
import org.openmarkov.core.model.network.constraint.EveryCycleHasAnEvent;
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
 * A network may have constraints that its network type does not apply. The writer saved each of them with its
 * description in English instead of the name of its class, which is what the reader looks for, and skipped the first
 * one, so the file was saved without a warning but could not be opened again (error 618 of the pending list). Now
 * each one is saved with the name of its class, and the network opened again has them all.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class AddedConstraintsAreSavedSoThatTheFileOpensAgainTest {

    @TempDir Path folder;

    private ProbNet network() throws Exception {
        return new PGMXReader().read(getClass().getClassLoader().getResource("BN-conditional-gaussian.pgmx")).probNet();
    }

    private Path saved(ProbNet network, String format) throws Exception {
        Path file = folder.resolve("saved.pgmx");
        if (format.equals("0.2")) {
            new PGMXWriter_0_2().write(file.toString(), network, List.of());
        } else {
            new PGMXWriter_1_0().write(file.toString(), network, List.of());
        }
        return file;
    }

    private static List<Class<?>> classesOf(List<PNConstraint> constraints) {
        return constraints.stream().<Class<?>>map(PNConstraint::getClass).toList();
    }

    @ParameterizedTest(name = "in format {0}")
    @ValueSource(strings = {"0.2", "1.0"})
    void twoConstraintsThatTheBayesianNetworkDoesNotApply(String format) throws Exception {
        ProbNet network = network();
        network.addConstraint(new AllChanceVariablesHaveChancePotentials());
        network.addConstraint(new EveryCycleHasAnEvent());
        assertThat(network.getAdditionalConstraints().stream()
                          .noneMatch(constraint -> network.getNetworkType().isApplicableConstraint(constraint)))
                .as("the Bayesian network type does not apply them").isTrue();

        Path file = saved(network, format);

        assertThat(Files.readString(file)).contains("name=\"" + AllChanceVariablesHaveChancePotentials.class.getName(),
                                                    "name=\"" + EveryCycleHasAnEvent.class.getName());
        ProbNet opened = new PGMXReader().read(file.toUri().toURL()).probNet();
        assertThat(classesOf(opened.getAdditionalConstraints()))
                .containsExactlyInAnyOrder(AllChanceVariablesHaveChancePotentials.class, EveryCycleHasAnEvent.class);
    }

    @ParameterizedTest(name = "in format {0}")
    @ValueSource(strings = {"0.2", "1.0"})
    void oneConstraintThatTheBayesianNetworkDoesNotApply(String format) throws Exception {
        ProbNet network = network();
        network.addConstraint(new EveryCycleHasAnEvent());

        ProbNet opened = new PGMXReader().read(saved(network, format).toUri().toURL()).probNet();

        assertThat(classesOf(opened.getAdditionalConstraints())).containsExactly(EveryCycleHasAnEvent.class);
    }

    @ParameterizedTest(name = "in format {0}")
    @ValueSource(strings = {"0.2", "1.0"})
    void aNetworkWithoutAddedConstraintsIsSavedWithoutTheElement(String format) throws Exception {
        assertThat(Files.readString(saved(network(), format))).doesNotContain("AdditionalConstraints");
    }
}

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
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.constraint.EveryCycleHasAnEvent;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.io.probmodel.exception.PGMXParserException;
import org.openmarkov.io.probmodel.reader.PGMXReader;

import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * A constraint without a name in {@code <AdditionalConstraints>} was refused with «Constraint >>> constraintName is
 * null <<< does not exist or cannot be instantiated.», an internal mark instead of what is wrong with the file
 * (error 619 of the pending list). Now it is refused saying that a constraint has no name.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class AConstraintWithoutANameIsRefusedSayingSoTest {

    @TempDir Path folder;

    private URL withConstraints(String constraints) throws Exception {
        String text = Files.readString(Path.of(
                getClass().getClassLoader().getResource("BN-conditional-gaussian.pgmx").toURI()));
        String probNet = "<ProbNet type=\"BayesianNetwork\">";
        assertThat(text).containsOnlyOnce(probNet);
        String changed = text.replace(probNet, probNet + "<AdditionalConstraints>" + constraints
                                               + "</AdditionalConstraints>");
        return Files.writeString(folder.resolve("read.pgmx"), changed).toUri().toURL();
    }

    @Test
    void aConstraintWithoutANameIsRefused() throws Exception {
        URL file = withConstraints("<Constraint />");

        var refused = assertThrows(PGMXParserException.DataMissing.class, () -> new PGMXReader().read(file));

        assertThat(refused.getExceptionMessage()).isEqualTo("The file cannot be read: a constraint has no name.");
    }

    @Test
    void aConstraintWithItsNameIsRead() throws Exception {
        URL file = withConstraints("<Constraint name=\"" + EveryCycleHasAnEvent.class.getName() + "\" />");

        ProbNet network = new PGMXReader().read(file).probNet();

        assertThat(network.getAdditionalConstraints()).hasSize(1).first().isInstanceOf(EveryCycleHasAnEvent.class);
    }
}

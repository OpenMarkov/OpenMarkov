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
import org.openmarkov.core.io.format.annotation.FormatManager;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.constraint.AllChanceVariablesHaveChancePotentials;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.io.probmodel.exception.PGMXParserException;

import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Opening a .pgmx creates only the constraints the program knows: a class named in {@code <AdditionalConstraints>}
 * that is not one of them is refused without running its constructor (error 604).
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class OnlyAKnownConstraintIsCreatedOnOpeningTest {

    /** A class that is not a constraint and records whether its constructor ran. */
    public static class Marker {
        static boolean created;

        public Marker() {
            Marker.created = true;
        }
    }

    private static final String NETWORK = "BN-conditional-gaussian.pgmx";

    private Path withTheConstraint(Path folder, String className) throws Exception {
        String text = Files.readString(Path.of(getClass().getClassLoader().getResource(NETWORK).toURI()));
        String probNet = "<ProbNet type=\"BayesianNetwork\">";
        Path file = folder.resolve(NETWORK);
        Files.writeString(file, text.replace(probNet, probNet + "<AdditionalConstraints><Constraint name=\"" + className
                                                      + "\"/></AdditionalConstraints>"));
        return file;
    }

    private static ProbNet open(Path file) throws Exception {
        URL url = file.toUri().toURL();
        return FormatManager.getInstance().getProbNetReader(url).read(url).probNet();
    }

    @Test void aClassThatIsNotAConstraintIsRefusedWithoutCreatingIt(@TempDir Path folder) throws Exception {
        Marker.created = false;
        Path file = withTheConstraint(folder, Marker.class.getName());

        PGMXParserException.ConstraintNotFound refused = assertThrows(PGMXParserException.ConstraintNotFound.class,
                                                                      () -> open(file));
        assertEquals(Marker.class.getName(), refused.constraintName);
        assertFalse(Marker.created, "The constructor of the class named by the file ran");
    }

    @Test void aKnownConstraintIsAddedByItsName(@TempDir Path folder) throws Exception {
        ProbNet probNet = open(withTheConstraint(folder, "AllChanceVariablesHaveChancePotentials"));

        assertTrue(probNet.getAdditionalConstraints().stream()
                          .anyMatch(constraint -> constraint instanceof AllChanceVariablesHaveChancePotentials));
    }

    /** Older files name a constraint by the full name of its class. */
    @Test void aKnownConstraintIsAddedByItsOldName(@TempDir Path folder) throws Exception {
        ProbNet probNet = open(withTheConstraint(
                folder, "org.openmarkov.core.model.network.constraint.AllChanceVariablesHaveChancePotentials"));

        assertTrue(probNet.getAdditionalConstraints().stream()
                          .anyMatch(constraint -> constraint instanceof AllChanceVariablesHaveChancePotentials));
    }
}

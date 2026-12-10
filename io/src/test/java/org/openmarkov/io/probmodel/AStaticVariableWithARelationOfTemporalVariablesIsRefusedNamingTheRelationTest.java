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
import org.openmarkov.core.exception.UserInputException;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.io.probmodel.exception.PGMXParserException;
import org.openmarkov.io.probmodel.reader.PGMXReader;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * A file that gives a variable that does not change over time a relation that only a temporal variable can have is
 * refused with a message that names the relation.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class AStaticVariableWithARelationOfTemporalVariablesIsRefusedNamingTheRelationTest {

    /** The relation of the variable Age, the first of the network. */
    private static final String TABLE = "<Potential type=\"Table\" role=\"conditionalProbability\">";

    @ParameterizedTest
    @ValueSource(strings = {"Same as previous", "CycleLengthShift"})
    void isRefusedNamingTheRelation(String relation, @TempDir Path folder) throws Exception {
        String network;
        try (InputStream stream = getClass().getResourceAsStream("/BN-conditional-gaussian.pgmx")) {
            network = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
        int firstTable = network.indexOf(TABLE);
        assertThat(firstTable).as("the table of the variable Age").isPositive();
        Path file = folder.resolve("network.pgmx");
        Files.writeString(file, network.substring(0, firstTable) + TABLE.replace("Table", relation)
                                + network.substring(firstTable + TABLE.length()));

        assertThatThrownBy(() -> new PGMXReader().read(file.toUri().toURL()))
                .isInstanceOf(PGMXParserException.CannotAssignPotentialToStaticVariable.class)
                .extracting(refusal -> ((UserInputException) refusal).getExceptionMessage())
                .isEqualTo("Cannot assign a potential of type " + relation + " to a static variable.");
    }
}

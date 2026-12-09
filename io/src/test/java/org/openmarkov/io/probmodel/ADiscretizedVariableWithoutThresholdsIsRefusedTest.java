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
import org.junit.jupiter.params.provider.ValueSource;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.io.probmodel.exception.PGMXParserException;
import org.openmarkov.io.probmodel.reader.PGMXReader;

import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * A discretized variable writes in {@code <Thresholds>} the limits of its intervals, one more than its states. A file
 * without that element used to be opened without a warning, with the variable turned into one of finite states that
 * was saved so afterwards, while an empty {@code <Thresholds/>} was refused (error 514 of the pending list). Now both
 * are refused with the same message, which names the variable and says how many limits it needs.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class ADiscretizedVariableWithoutThresholdsIsRefusedTest {

    /** Age, of finite states with two states, in a network of the tests. */
    private static final Pattern AGE = Pattern.compile(
            "(<Variable name=\"Age\") type=\"finiteStates\"([^>]*>(?:(?!</Variable>).)*?</States>)", Pattern.DOTALL);
    private static final String THRESHOLDS = "<Thresholds><Threshold value=\"-Infinity\" belongsTo=\"right\" />"
                                             + "<Threshold value=\"40\" belongsTo=\"right\" />"
                                             + "<Threshold value=\"Infinity\" belongsTo=\"right\" /></Thresholds>";

    @TempDir Path folder;

    /** The network with Age as a discretized variable, followed by {@code thresholds}. */
    private URL withAgeDiscretized(String thresholds) throws Exception {
        String text = Files.readString(Path.of(
                getClass().getClassLoader().getResource("BN-conditional-gaussian.pgmx").toURI()));
        assertThat(AGE.matcher(text).find()).as("the network has Age of finite states").isTrue();
        String changed = AGE.matcher(text).replaceFirst("$1 type=\"discretized\"$2" + thresholds);
        return Files.writeString(folder.resolve("read.pgmx"), changed).toUri().toURL();
    }

    @Test
    void withItsThresholdsItIsReadAsDiscretized() throws Exception {
        Variable age = new PGMXReader().read(withAgeDiscretized(THRESHOLDS)).probNet().getVariable("Age");

        assertThat(age.getVariableType()).isEqualTo(VariableType.DISCRETIZED);
        assertThat(age.getPartitionedInterval().getLimits()).containsExactly(Double.NEGATIVE_INFINITY, 40.0,
                                                                             Double.POSITIVE_INFINITY);
    }

    @ParameterizedTest(name = "with \"{0}\"")
    @ValueSource(strings = {"", "<Thresholds />", "<Thresholds></Thresholds>"})
    void withoutThresholdsItIsRefused(String thresholds) throws Exception {
        URL file = withAgeDiscretized(thresholds);

        var refused = assertThrows(PGMXParserException.WrongNumberOfValues.class,
                                   () -> new PGMXReader().read(file));
        assertThat(refused.getExceptionMessage())
                .isEqualTo("The file cannot be read: the variable Age needs 3 numbers in Thresholds, and it has 0.");
    }
}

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
import org.openmarkov.core.model.network.PartitionedInterval;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.io.probmodel.reader.PGMXReader;

import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * A numeric variable saves the two limits of its domain, each with the side that it belongs to. At an infinite limit
 * the reader does not look at that side, however the file writes the limit: {@code Infinity}, as the program does, or
 * {@code +Infinity}.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class TheSideOfAnInfiniteLimitIsNotReadTest {

    /** The two limits of Age in the first time slice of a network of the tests, whose domain is [10, infinity). */
    private static final Pattern LIMITS_OF_AGE = Pattern.compile(
            "(<Variable name=\"Age\" timeSlice=\"0\"(?:(?!</Variable>).)*?<Thresholds>\\s*)"
            + "<Threshold value=\"10.0\" belongsTo=\"right\" />(\\s*)<Threshold value=\"Infinity\" belongsTo=\"right\" />",
            Pattern.DOTALL);

    @TempDir Path folder;

    /** The domain of Age read from the network with its two limits written as given. */
    private PartitionedInterval domainOfAge(String lower, String upper) throws Exception {
        String text = Files.readString(Path.of(
                getClass().getClassLoader().getResource("HPV-model-0.2.0.pgmx").toURI()));
        Matcher limits = LIMITS_OF_AGE.matcher(text);
        assertThat(limits.find()).as("the network has Age with the domain [10, infinity)").isTrue();
        String changed = limits.replaceFirst("$1" + Matcher.quoteReplacement(lower) + "$2"
                                             + Matcher.quoteReplacement(upper));
        URL file = Files.writeString(folder.resolve("read.pgmx"), changed).toUri().toURL();
        return new PGMXReader().read(file).probNet().getVariable("Age", 0).getPartitionedInterval();
    }

    private static String threshold(String value, String side) {
        return "<Threshold value=\"" + value + "\" belongsTo=\"" + side + "\" />";
    }

    @ParameterizedTest(name = "upper limit \"{0}\" that belongs to the {1}")
    @CsvSource({"Infinity, right", "Infinity, left", "+Infinity, right", "+Infinity, left", "+infinity, left"})
    void anInfiniteUpperLimitIsOutOfTheDomain(String value, String side) throws Exception {
        PartitionedInterval domain = domainOfAge(threshold("10.0", "right"), threshold(value, side));

        assertThat(domain.getMin()).isEqualTo(10.0);
        assertThat(domain.getMax()).isEqualTo(Double.POSITIVE_INFINITY);
        assertThat(domain.isLeftClosed()).as("10 belongs to the domain").isTrue();
        assertThat(domain.isRightClosed()).as("the domain is closed at infinity").isFalse();
    }

    @ParameterizedTest(name = "lower limit \"{0}\" that belongs to the {1}")
    @CsvSource({"-Infinity, right", "-Infinity, left", "-infinity, left"})
    void anInfiniteLowerLimitIsReadTheSameWithEitherSide(String value, String side) throws Exception {
        PartitionedInterval domain = domainOfAge(threshold(value, side), threshold("Infinity", "right"));

        assertThat(domain.getMin()).isEqualTo(Double.NEGATIVE_INFINITY);
        assertThat(domain.getMax()).isEqualTo(Double.POSITIVE_INFINITY);
        assertThat(domain.getBelongsTo(0)).isEqualTo("right");
        assertThat(domain.getBelongsTo(1)).isEqualTo("right");
    }
}

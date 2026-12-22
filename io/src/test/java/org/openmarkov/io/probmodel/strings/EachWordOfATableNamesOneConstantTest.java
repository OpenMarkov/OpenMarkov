/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.io.probmodel.strings;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Each word of a table of {@link XMLWords} names one constant, and a file reads it as the constant it was written for.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class EachWordOfATableNamesOneConstantTest {

    private enum Colour { RED, GREEN }

    private static final List<Words<?>> TABLES = List.of(
            XMLWords.NODE_TYPES, XMLWords.VARIABLE_TYPES, XMLWords.POTENTIAL_ROLES, XMLWords.TIME_UNITS, XMLWords.CYCLE_UNITS,
            XMLWords.DISCOUNT_UNITS, XMLWords.ANALYSIS_TYPES, XMLWords.TRANSITION_TIMES, XMLWords.CE_CRITERIA);

    @Test
    void eachWordWrittenIsReadAsTheConstantItWasWrittenFor() {
        TABLES.forEach(EachWordOfATableNamesOneConstantTest::readsWhatItWrites);
    }

    private static <E extends Enum<E>> void readsWhatItWrites(Words<E> table) {
        for (String word : table.written()) {
            assertThat(table.constantOf(word)).as(word).hasValueSatisfying(
                    constant -> assertThat(table.of(constant)).isEqualTo(word));
        }
    }

    @Test
    void aWordThatNamesTwoConstantsIsRefused() {
        assertThatThrownBy(() -> new Words<>(Colour.class, colour -> "colour"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Words<>(Colour.class, colour -> colour == Colour.RED ? "red" : "green",
                                             Map.of("green", Colour.RED)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void aWordOnlyReadIsReadButNotWritten() {
        Words<Colour> colours = new Words<>(Colour.class, colour -> colour == Colour.RED ? "red" : "green",
                                            Map.of("crimson", Colour.RED));

        assertThat(colours.constantOf("crimson")).hasValue(Colour.RED);
        assertThat(colours.of(Colour.RED)).isEqualTo("red");
        assertThat(colours.written()).containsExactly("red", "green");
        assertThat(colours.read()).containsExactlyInAnyOrder("red", "green", "crimson");
    }

    @Test
    void aWordIsReadOnlyAsItIsWritten() {
        assertThat(XMLWords.NODE_TYPES.constantOf("Chance")).isEmpty();
        assertThat(XMLWords.CYCLE_UNITS.constantOf("Year")).isEmpty();
    }
}

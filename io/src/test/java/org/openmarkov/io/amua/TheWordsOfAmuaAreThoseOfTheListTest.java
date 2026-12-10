/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.io.amua;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.io.WordsOfAFormat;
import org.openmarkov.io.amua.strings.AmuaTags;
import org.openmarkov.io.amua.strings.AmuaValues;

import java.io.IOException;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The words that the exporter writes in the files of Amua are those of the list {@code amua-words.txt}. Amua reads
 * them, so a word changes only on purpose: by changing the list too.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class TheWordsOfAmuaAreThoseOfTheListTest {

    private static List<String> inOrder(Object[] words) {
        return Arrays.stream(words).map(Object::toString).sorted().toList();
    }

    @Test
    void theWordsOfEachKindAreThoseOfTheList() throws IOException {
        Map<String, List<String>> words = new LinkedHashMap<>();
        words.put("elements", inOrder(AmuaTags.values()));
        words.put("values", inOrder(AmuaValues.values()));
        Map<String, List<String>> list = WordsOfAFormat.wordsOfTheList("amua-words.txt");

        assertThat(list.keySet()).as("the kinds of the list").containsExactlyElementsOf(words.keySet());
        words.forEach((kind, ofTheKind) -> assertThat(ofTheKind).as("the " + kind + " of Amua")
                                                                .containsExactlyElementsOf(list.get(kind)));
    }
}

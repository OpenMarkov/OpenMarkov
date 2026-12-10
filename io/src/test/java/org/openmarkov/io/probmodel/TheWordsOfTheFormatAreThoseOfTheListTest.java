/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.io.probmodel;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.model.network.constraint.ConstraintManager;
import org.openmarkov.core.model.network.modelUncertainty.ParametrizedFunction.ParametrizedFunctionManager;
import org.openmarkov.core.model.network.modelUncertainty.ProbDensFunctionManager;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.plugin.PotentialUtils;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.io.probmodel.strings.Version;
import org.openmarkov.io.probmodel.strings.Words;
import org.openmarkov.io.probmodel.strings.XMLAttributes;
import org.openmarkov.io.probmodel.strings.XMLTags;
import org.openmarkov.io.probmodel.strings.XMLValues;
import org.openmarkov.io.probmodel.strings.XMLWords;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The words of the ProbModelXML format are those of the list {@code pgmx-words.txt}. The files that users keep have
 * those words, so a word changes only on purpose: by changing the list too. The names of the relations are those
 * of the registry of core, the words of the concepts of core are those of their tables, the written and the read, and
 * the names of the constraints are those of the registry of constraints, with their old names, and the names of the
 * distributions, alone or with their parametrization, are those of the two registries of distributions.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class TheWordsOfTheFormatAreThoseOfTheListTest {

    private static final String LIST = "pgmx-words.txt";

    /** The words that the format has, by kind and in alphabetical order. */
    private static Map<String, List<String>> wordsOfTheFormat() {
        Map<String, List<String>> words = new LinkedHashMap<>();
        words.put("elements", inOrder(XMLTags.values()));
        words.put("attributes", inOrder(XMLAttributes.values()));
        words.put("values", inOrder(XMLValues.values()));
        words.put("versions", Arrays.stream(Version.values())
                                    .flatMap(version -> Stream.of(version.start(), version.written()))
                                    .sorted().toList());
        words.put("relations", PotentialUtils.POTENTIAL_CLASSES.stream()
                                             .flatMap(relation -> PotentialUtils.getNames(relation).stream())
                                             .sorted().toList());
        words.put("node types", inOrder(XMLWords.NODE_TYPES));
        words.put("variable types", inOrder(XMLWords.VARIABLE_TYPES));
        words.put("roles of relations", inOrder(XMLWords.POTENTIAL_ROLES));
        words.put("cycle units", inOrder(XMLWords.CYCLE_UNITS));
        words.put("discount units", inOrder(XMLWords.DISCOUNT_UNITS));
        words.put("analysis types", inOrder(XMLWords.ANALYSIS_TYPES));
        words.put("transition times", inOrder(XMLWords.TRANSITION_TIMES));
        words.put("cost-effectiveness criteria", inOrder(XMLWords.CE_CRITERIA));
        words.put("constraints", ConstraintManager.getUniqueInstance().namesRead().stream().sorted().toList());
        ProbDensFunctionManager distributions = ProbDensFunctionManager.getUniqueInstance();
        words.put("distributions", distributions.getValidProbDensFunctionsAsString().stream().sorted().toList());
        words.put("distributions with their parametrization", distributions.getDistributions().stream()
                .flatMap(distribution -> distributions.getParametrizations(distribution).stream()
                        .map(parametrization -> pair(distribution, parametrization[0])))
                .sorted().toList());
        words.put("distributions of tables", ParametrizedFunctionManager.getUniqueInstance().getDistributionsMap()
                .entrySet().stream()
                .flatMap(distribution -> distribution.getValue().stream()
                        .map(parametrization -> pair(distribution.getKey(), parametrization)))
                .sorted().toList());
        return words;
    }

    /** A distribution and its parametrization, as a line of the list. */
    private static String pair(String distribution, String parametrization) {
        return distribution + " | " + parametrization;
    }

    private static List<String> inOrder(Words<?> words) {
        return words.read().stream().sorted().toList();
    }

    private static List<String> inOrder(Object[] words) {
        return Arrays.stream(words).map(Object::toString).sorted().toList();
    }

    /**
     * The words of the list, by kind. A line in square brackets starts a kind, and a line that starts with {@code #}
     * or is blank is skipped.
     */
    private static Map<String, List<String>> wordsOfTheList() throws IOException {
        Map<String, List<String>> words = new LinkedHashMap<>();
        List<String> ofTheKind = null;
        try (InputStream list = TheWordsOfTheFormatAreThoseOfTheListTest.class.getClassLoader()
                                                                              .getResourceAsStream(LIST)) {
            assertThat(list).as("the list " + LIST).isNotNull();
            BufferedReader lines = new BufferedReader(new InputStreamReader(list, StandardCharsets.UTF_8));
            for (String line = lines.readLine(); line != null; line = lines.readLine()) {
                if (line.isBlank() || line.startsWith("#")) {
                    continue;
                }
                if (line.startsWith("[") && line.endsWith("]")) {
                    ofTheKind = new ArrayList<>();
                    words.put(line.substring(1, line.length() - 1), ofTheKind);
                } else {
                    assertThat(ofTheKind).as("the kind of the word " + line).isNotNull();
                    ofTheKind.add(line);
                }
            }
        }
        return words;
    }

    @Test
    void theWordsOfEachKindAreThoseOfTheList() throws IOException {
        Map<String, List<String>> format = wordsOfTheFormat();
        Map<String, List<String>> list = wordsOfTheList();

        assertThat(list.keySet()).as("the kinds of the list").containsExactlyElementsOf(format.keySet());
        format.forEach((kind, words) -> assertThat(words).as("the " + kind + " of the format")
                                                         .containsExactlyElementsOf(list.get(kind)));
    }

    @Test
    void theWordOfTheVocabularyForATableIsANameOfTheTableInTheRegistry() {
        assertThat(PotentialUtils.getClassByName(XMLValues.TABLE_RELATION.toString())).isEqualTo(TablePotential.class);
    }
}

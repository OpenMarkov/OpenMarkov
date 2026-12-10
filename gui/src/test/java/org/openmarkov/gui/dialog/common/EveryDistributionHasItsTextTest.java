/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.dialog.common;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.localize.StringDatabase;
import org.openmarkov.core.model.network.modelUncertainty.ParametrizedFunction.ParametrizedFunctionManager;
import org.openmarkov.core.model.network.modelUncertainty.ParametrizedFunction.ParametrizedFunctionType;
import org.openmarkov.core.model.network.modelUncertainty.ProbDensFunctionManager;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Every distribution has, in the selectables, the text that the windows show for it and for its parametrization,
 * so that no window shows the name written in the files.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class EveryDistributionHasItsTextTest {

    private final StringDatabase strings = StringDatabase.getUniqueInstance();

    /** The keys of the texts of {@code distributions} in {@code block} that the selectables do not have. */
    private List<String> missingTexts(String block, List<? extends Class<?>> distributions) {
        return distributions.stream()
                            .flatMap(distribution -> Stream.of("Text", "Parametrization")
                                                           .map(entry -> block + "." + distribution.getSimpleName()
                                                                         + "." + entry))
                            .filter(key -> this.strings.getNullableString(key) == null).toList();
    }

    @Test
    void everyDistributionHasItsTextAndThatOfItsParametrization() {
        assertEquals(List.of(), missingTexts("distribution", ProbDensFunctionManager.PROB_DENS_FUNCTION_CLASSES));
    }

    @Test
    void everyDistributionOfTablesHasItsTextAndThatOfItsParametrization() {
        assertEquals(List.of(), missingTexts("tableDistribution",
                                             ParametrizedFunctionManager.PARAMETRIZED_FUNCTION_CLASSES));
    }

    @Test
    void theParametrizationsOfADistributionOfTablesShowTheSameDistribution() {
        Map<String, Set<String>> textsOfEachDistribution = ParametrizedFunctionManager.PARAMETRIZED_FUNCTION_CLASSES
                .stream().collect(Collectors.groupingBy(
                        distribution -> distribution.getAnnotation(ParametrizedFunctionType.class).distributionName(),
                        Collectors.mapping(distribution -> this.strings.getString(
                                "tableDistribution." + distribution.getSimpleName() + ".Text"), Collectors.toSet())));

        textsOfEachDistribution.forEach((distribution, texts) -> assertEquals(1, texts.size(), distribution + ": " + texts));
    }

    @Test
    void eachUnivariateDistributionIsShownByTheDistributionWithItsName() {
        ProbDensFunctionManager distributions = ProbDensFunctionManager.getUniqueInstance();
        List<String> withoutDistribution = distributions.getDistributions().stream()
                .filter(univariateName -> distributions.getProbDensFunctionClass(univariateName) == null).toList();
        assertEquals(List.of(), withoutDistribution);
    }
}

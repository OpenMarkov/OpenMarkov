/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.model.network.modelUncertainty;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * A file names a distribution by its name, or by its univariate name and its parameters, so the registry of
 * distributions refuses two that a file could not tell apart.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class EachDistributionHasItsOwnNameTest {

    @ProbDensFunctionType(name = "Beta", parameters = {"a", "b"})
    static class AnotherBeta extends BetaFunction {
    }

    @ProbDensFunctionType(name = "AnotherNormal", univariateName = "Normal", parameters = {"mu", "sigma"})
    static class AnotherNormal extends NormalFunction {
    }

    @Test
    void theDistributionsOfTheProgramCanBeToldApart() {
        assertThatCode(() -> new ProbDensFunctionManager(ProbDensFunctionManager.PROB_DENS_FUNCTION_CLASSES))
                .doesNotThrowAnyException();
    }

    @Test
    void twoDistributionsWithTheSameNameAreRefused() {
        assertThatThrownBy(() -> new ProbDensFunctionManager(List.of(BetaFunction.class, AnotherBeta.class)))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("the same name, Beta");
    }

    @Test
    void twoDistributionsWithTheSameUnivariateNameAndParametersAreRefused() {
        assertThatThrownBy(() -> new ProbDensFunctionManager(List.of(NormalFunction.class, AnotherNormal.class)))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("Normal with parameters mu, sigma");
    }

    @Test
    void theSameParametersUnderAnotherUnivariateNameAreAccepted() {
        ProbDensFunctionManager distributions =
                new ProbDensFunctionManager(List.of(NormalFunction.class, LogNormalFunction.class));

        assertThat(distributions.getProbDensFunctionClass("Normal", "mu, sigma")).isEqualTo(NormalFunction.class);
        assertThat(distributions.getProbDensFunctionClass("LogNormal", "mu, sigma")).isEqualTo(LogNormalFunction.class);
    }
}

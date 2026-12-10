/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.model.network.modelUncertainty.ParametrizedFunction;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.testTags.TestSpeed;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * A file names the distribution of a table of distributions by the name of the distribution and that of its
 * parametrization, so the registry refuses two with the same pair.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class EachDistributionOfATableHasItsOwnNameTest {

    @ParametrizedFunctionType(distributionName = "Weibull", parametrizationName = "Scale (b)/ Shape",
                              parameters = {"b", "k"})
    static class AnotherWeibull extends WeibullFunctionBShape {
    }

    @Test
    void theDistributionsOfTheProgramCanBeToldApart() {
        assertThatCode(() -> new ParametrizedFunctionManager(ParametrizedFunctionManager.PARAMETRIZED_FUNCTION_CLASSES))
                .doesNotThrowAnyException();
    }

    @Test
    void twoWithTheSameDistributionAndParametrizationAreRefused() {
        assertThatThrownBy(() -> new ParametrizedFunctionManager(List.of(WeibullFunctionBShape.class,
                                                                         AnotherWeibull.class)))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("Weibull with Scale (b)/ Shape");
    }

    @Test
    void theSameParametrizationOfAnotherDistributionIsAccepted() {
        ParametrizedFunctionManager distributions = new ParametrizedFunctionManager(
                List.of(NormalFunctionMeanSd.class, TruncNormalFunctionMeanSd.class));

        assertThat(distributions.getParameters("Normal", "Mean / Sd")).containsExactly("mu", "sigma");
        assertThat(distributions.getParameters("Truncated Normal", "Mean / Sd")).containsExactly("mu", "sigma");
    }
}

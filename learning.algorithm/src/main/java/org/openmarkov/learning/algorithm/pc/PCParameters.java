/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.learning.algorithm.pc;

import org.openmarkov.core.exception.InvalidArgumentException;
import org.openmarkov.learning.algorithm.pc.independencetester.AdaptativeTester;
import org.openmarkov.learning.algorithm.pc.independencetester.CrossEntropyIndependenceTester;
import org.openmarkov.learning.algorithm.pc.independencetester.G2IndependenceTester;
import org.openmarkov.learning.algorithm.pc.independencetester.IndependenceTester;
import org.openmarkov.learning.core.algorithm.AlphaParameters;
import org.openmarkov.learning.core.algorithm.LearningParameters;

import java.util.Objects;
import java.util.function.Supplier;

/**
 * The parameters of the PC algorithm.
 *
 * @param alpha                 between 0 and 1
 * @param independenceTest      the test that decides whether two variables are independent
 * @param significanceLevel     the significance level of that test, between 0 and 1
 * @param orientWithANM         whether the links left undirected are oriented with the additive noise model test
 * @author Manuel Arias
 */
public record PCParameters(double alpha, IndependenceTest independenceTest, double significanceLevel,
                           boolean orientWithANM) implements LearningParameters {

    /** The independence tests, in the order the dialog of the algorithm offers them. */
    public enum IndependenceTest {
        CROSS_ENTROPY(CrossEntropyIndependenceTester::new),
        G2(G2IndependenceTester::new),
        ADAPTIVE(AdaptativeTester::new);

        private final Supplier<IndependenceTester> creator;

        IndependenceTest(Supplier<IndependenceTester> creator) {
            this.creator = creator;
        }

        /** Creates the tester that makes this test. */
        public IndependenceTester createTester() {
            return this.creator.get();
        }
    }

    public static final PCParameters DEFAULT =
            new PCParameters(AlphaParameters.DEFAULT_ALPHA, IndependenceTest.CROSS_ENTROPY, 0.05, true);

    /**
     * @throws InvalidArgumentException if alpha or the significance level is not between 0 and 1
     */
    public PCParameters {
        AlphaParameters.checkAlpha(alpha);
        Objects.requireNonNull(independenceTest, "independenceTest");
        if (!(significanceLevel >= 0 && significanceLevel <= 1)) {
            throw new InvalidArgumentException(significanceLevel, "significanceLevel", "must be between 0 and 1");
        }
    }
}

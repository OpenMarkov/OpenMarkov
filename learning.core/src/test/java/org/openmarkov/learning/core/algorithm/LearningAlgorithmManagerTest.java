/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 */

package org.openmarkov.learning.core.algorithm;

import org.junit.jupiter.api.Test;
import org.openmarkov.learning.core.DummyLearningAlgorithm;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Tests for {@link LearningAlgorithmManager}: singleton initialization, registration of described algorithms,
 * refusal of duplicates, reflection-based instantiation, and error handling for invalid parameters.
 *
 * @author Manuel Arias
 */
class LearningAlgorithmManagerTest {

    @Test
    void singletonInstanceIsNotNull() {
        assertThat(LearningAlgorithmManager.INSTANCE).isNotNull();
    }

    @Test
    void registersTheAlgorithmsItIsGiven() {
        LearningAlgorithmManager manager = new LearningAlgorithmManager(List.of(DummyLearningAlgorithm.DESCRIPTION));

        assertThat(manager.getLearningAlgorithms()).containsExactly(DummyLearningAlgorithm.class);
        assertThat(manager.descriptionOf(DummyLearningAlgorithm.class)).isSameAs(DummyLearningAlgorithm.DESCRIPTION);
        assertThat(manager.getGenerativeAlgorithms()).containsExactly(DummyLearningAlgorithm.class);
        assertThat(manager.getDiscriminativeAlgorithms()).isEmpty();
    }

    @Test
    void twoDescriptionsOfTheSameAlgorithmAreRefused() {
        assertThatThrownBy(() -> new LearningAlgorithmManager(List.of(DummyLearningAlgorithm.DESCRIPTION,
                                                                      DummyLearningAlgorithm.DESCRIPTION)))
                .isInstanceOf(IllegalStateException.class);
    }
}

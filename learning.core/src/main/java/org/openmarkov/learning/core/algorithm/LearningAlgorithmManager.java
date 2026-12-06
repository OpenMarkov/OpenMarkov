/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.learning.core.algorithm;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.ServiceLoader;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * Registry of the learning algorithms that the modules declare as services implementing
 * {@link LearningAlgorithmDescription}.
 */
public class LearningAlgorithmManager {

    private static final Logger logger = LogManager.getLogger(LearningAlgorithmManager.class);

    public static final LearningAlgorithmManager INSTANCE = new LearningAlgorithmManager();

    /** The descriptions, by the class of their algorithm, in the order they were declared. */
    private final Map<Class<? extends LearningAlgorithm>, LearningAlgorithmDescription<?>> descriptions =
            new LinkedHashMap<>();

    /** Registers the algorithms declared by the modules. */
    private LearningAlgorithmManager() {
        this(ServiceLoader.load(LearningAlgorithmDescription.class).stream()
                          .<LearningAlgorithmDescription<?>>map(ServiceLoader.Provider::get).toList());
    }

    /**
     * Registers the given algorithms.
     *
     * @throws IllegalStateException if two descriptions are of the same class of algorithm or have the same name
     */
    public LearningAlgorithmManager(Collection<? extends LearningAlgorithmDescription<?>> descriptions) {
        Map<String, LearningAlgorithmDescription<?>> byName = new HashMap<>();
        for (LearningAlgorithmDescription<?> description : descriptions) {
            LearningAlgorithmDescription<?> sameClass = this.descriptions.putIfAbsent(description.algorithm(), description);
            LearningAlgorithmDescription<?> sameName = byName.putIfAbsent(description.name(), description);
            LearningAlgorithmDescription<?> other = (sameClass != null) ? sameClass : sameName;
            if (other != null) {
                throw new IllegalStateException("The learning algorithm descriptions " + other.getClass().getName()
                                                + " and " + description.getClass().getName()
                                                + " have the same class of algorithm or the same name");
            }
        }
    }

    /** Returns the classes of the registered algorithms. */
    public Stream<Class<? extends LearningAlgorithm>> getLearningAlgorithms() {
        return this.descriptions.keySet().stream();
    }

    /**
     * Returns the description of a registered algorithm, or {@code null} if it is not registered.
     */
    public @Nullable LearningAlgorithmDescription<?> descriptionOf(Class<? extends LearningAlgorithm> algorithm) {
        return this.descriptions.get(algorithm);
    }

    /**
     * Returns the description of an algorithm registered in {@link #INSTANCE}, or {@code null} if it is not
     * registered.
     */
    public static @Nullable LearningAlgorithmDescription<?> info(Class<? extends LearningAlgorithm> algorithm) {
        return INSTANCE.descriptionOf(algorithm);
    }

    /**
     * Returns the registered generative (non-discriminative) learning algorithms.
     */
    public Stream<Class<? extends LearningAlgorithm>> getGenerativeAlgorithms() {
        return algorithmsWhere(description -> !description.discriminative());
    }

    /**
     * Returns the registered generative learning algorithms that learn the links, so they need no model network.
     */
    public Stream<Class<? extends LearningAlgorithm>> getGenerativeAlgorithmsThatLearnTheStructure() {
        return algorithmsWhere(description -> !description.discriminative() && description.learnsStructure());
    }

    /**
     * Returns the registered discriminative learning algorithms.
     */
    public Stream<Class<? extends LearningAlgorithm>> getDiscriminativeAlgorithms() {
        return algorithmsWhere(LearningAlgorithmDescription::discriminative);
    }

    private Stream<Class<? extends LearningAlgorithm>> algorithmsWhere(
            Predicate<LearningAlgorithmDescription<?>> condition) {
        return this.descriptions.values().stream().filter(condition).map(LearningAlgorithmDescription::algorithm);
    }
}

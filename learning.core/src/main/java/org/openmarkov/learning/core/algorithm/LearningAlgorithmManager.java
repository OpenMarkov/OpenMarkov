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
import org.openmarkov.core.exception.InvalidArgumentException;

import java.lang.reflect.InvocationTargetException;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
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

    /**
     * Instantiates a learning algorithm by its class, using reflection to find a public constructor
     * whose parameters match the given ones in number and type; a {@code null} parameter matches any type.
     *
     * @param algorithmClass the class of the learning algorithm to instantiate
     * @param parameters     the constructor arguments
     * @return the instantiated learning algorithm
     * @throws InvalidArgumentException if no matching constructor is found, or every matching constructor fails
     */
    public final LearningAlgorithm instantiateByClass(Class<? extends LearningAlgorithm> algorithmClass, List<Object> parameters) {
        LearningAlgorithm instance = Arrays
                .stream(algorithmClass.getConstructors())
                .filter(constructor -> isTypeCompatible(constructor.getParameterTypes(), parameters))
                .map(constructor -> {
                    try {
                        return (LearningAlgorithm) constructor.newInstance(parameters.toArray());
                    } catch (InstantiationException | IllegalAccessException |
                             InvocationTargetException e) {
                        logger.warn("Failed to instantiate {} via constructor with {} parameters: {}",
                                algorithmClass.getSimpleName(), parameters.size(), e.getMessage(), e);
                        return null;
                    }
                })
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
        if (instance == null) {
            throw new InvalidArgumentException("there is no Learning Algorithm that can be constructed with these arguments: " + parameters);
        }
        return instance;
    }

    private static boolean isTypeCompatible(Class<?>[] paramTypes, List<Object> parameters) {
        if (paramTypes.length != parameters.size()) return false;
        for (int i = 0; i < paramTypes.length; i++) {
            Object param = parameters.get(i);
            if (param == null) continue;
            Class<?> expected = wrap(paramTypes[i]);
            if (!expected.isAssignableFrom(param.getClass())) {
                return false;
            }
        }
        return true;
    }

    private static final Map<Class<?>, Class<?>> PRIMITIVE_TO_WRAPPER = Map.of(
            boolean.class, Boolean.class,
            int.class, Integer.class,
            long.class, Long.class,
            double.class, Double.class,
            float.class, Float.class,
            byte.class, Byte.class,
            short.class, Short.class,
            char.class, Character.class
    );

    private static Class<?> wrap(Class<?> type) {
        return type.isPrimitive() ? PRIMITIVE_TO_WRAPPER.get(type) : type;
    }
}

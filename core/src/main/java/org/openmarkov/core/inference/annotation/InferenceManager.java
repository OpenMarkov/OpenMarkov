/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.core.inference.annotation;

import org.jetbrains.annotations.Nullable;
import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.inference.InferenceAlgorithm;
import org.openmarkov.core.inference.InferenceAlgorithmFactory;
import org.openmarkov.core.model.network.ProbNet;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.ServiceLoader;
import java.util.TreeMap;
import java.util.function.Predicate;

/**
 * Offers the inference algorithms that the modules declare as services implementing {@link InferenceAlgorithmFactory},
 * by name, and chooses the algorithm for a network.
 * <p>
 * Whether an algorithm can evaluate a network is decided by building it: the {@link InferenceAlgorithm} constructor
 * checks the network type and the constraints, and refuses the network by throwing
 * {@link NotEvaluableNetworkException} or {@link ConstraintViolatedException}.
 *
 * @author mpalacios
 * @author myebra
 * @author ibermejo
 */
public class InferenceManager {
    /** The algorithms by name. Sorted, so that "any algorithm that accepts this network" is always the same one. */
    private final Map<String, InferenceAlgorithmFactory> algorithms = new TreeMap<>();
    private final @Nullable InferenceAlgorithmFactory defaultAlgorithm;
    private final @Nullable InferenceAlgorithmFactory defaultApproximateAlgorithm;

    /** Offers the algorithms declared by the modules. */
    public InferenceManager() {
        this(ServiceLoader.load(InferenceAlgorithmFactory.class).stream().map(ServiceLoader.Provider::get).toList());
    }

    /**
     * Offers the given algorithms.
     *
     * @throws IllegalStateException if two algorithms have the same name, or two claim the same default role
     */
    public InferenceManager(Collection<? extends InferenceAlgorithmFactory> algorithms) {
        for (InferenceAlgorithmFactory algorithm : algorithms) {
            InferenceAlgorithmFactory other = this.algorithms.putIfAbsent(algorithm.name(), algorithm);
            if (other != null) {
                throw new IllegalStateException("The inference algorithms " + other.getClass().getName() + " and "
                                                + algorithm.getClass().getName() + " have the same name, "
                                                + algorithm.name());
            }
        }
        this.defaultAlgorithm = theOnlyOne(InferenceAlgorithmFactory::isTheDefault, "the default");
        this.defaultApproximateAlgorithm = theOnlyOne(InferenceAlgorithmFactory::isTheDefaultApproximate,
                                                      "the default approximate");
    }

    private @Nullable InferenceAlgorithmFactory theOnlyOne(Predicate<InferenceAlgorithmFactory> role, String roleName) {
        List<InferenceAlgorithmFactory> withTheRole = this.algorithms.values().stream().filter(role).toList();
        if (withTheRole.size() > 1) {
            throw new IllegalStateException("Several inference algorithms claim to be " + roleName + " algorithm: "
                                            + withTheRole.stream().map(InferenceAlgorithmFactory::name).toList());
        }
        return withTheRole.isEmpty() ? null : withTheRole.getFirst();
    }

    /**
     * Returns the names of the algorithms that can evaluate the network.
     */
    public List<String> getInferenceAlgorithmNames(ProbNet probNet) {
        List<String> names = new ArrayList<>();
        for (InferenceAlgorithmFactory algorithm : this.algorithms.values()) {
            if (buildIfItAccepts(algorithm, probNet) != null) {
                names.add(algorithm.name());
            }
        }
        return names;
    }

    /**
     * Returns an instance of every algorithm that can evaluate the network.
     */
    public List<InferenceAlgorithm> getInferenceAlgorithms(ProbNet probNet) {
        List<InferenceAlgorithm> applicableAlgorithms = new ArrayList<>();
        for (InferenceAlgorithmFactory algorithm : this.algorithms.values()) {
            InferenceAlgorithm built = buildIfItAccepts(algorithm, probNet);
            if (built != null) {
                applicableAlgorithms.add(built);
            }
        }
        return applicableAlgorithms;
    }

    /**
     * Returns an instance of the algorithm of that name for the network.
     *
     * @return the algorithm, or {@code null} if no algorithm has that name
     *
     * @throws NotEvaluableNetworkException if the algorithm exists but refuses the network
     * @throws ConstraintViolatedException  if the network breaks a constraint the algorithm imposes
     */
    public @Nullable InferenceAlgorithm getInferenceAlgorithmByName(String algorithmName, ProbNet probNet)
            throws NotEvaluableNetworkException, ConstraintViolatedException {
        InferenceAlgorithmFactory algorithm = this.algorithms.get(algorithmName);
        return (algorithm == null) ? null : algorithm.create(probNet);
    }

    /**
     * Returns an instance of the default algorithm when it accepts the network, and otherwise of the first algorithm,
     * by name, that does.
     *
     * @return the algorithm, or {@code null} if none can evaluate the network
     */
    public @Nullable InferenceAlgorithm getDefaultInferenceAlgorithm(ProbNet probNet) {
        InferenceAlgorithm preferred = buildIfItAccepts(this.defaultAlgorithm, probNet);
        if (preferred != null) {
            return preferred;
        }
        for (InferenceAlgorithmFactory algorithm : this.algorithms.values()) {
            InferenceAlgorithm built = buildIfItAccepts(algorithm, probNet);
            if (built != null) {
                return built;
            }
        }
        return null;
    }

    /**
     * Returns an instance of the default approximate algorithm for the network.
     *
     * @return the algorithm, or {@code null} if there is none or it does not accept the network
     */
    public @Nullable InferenceAlgorithm getDefaultApproximateAlgorithm(ProbNet probNet) {
        return buildIfItAccepts(this.defaultApproximateAlgorithm, probNet);
    }

    /** Builds the algorithm for the network, or returns {@code null} if there is none or it refuses the network. */
    private static @Nullable InferenceAlgorithm buildIfItAccepts(@Nullable InferenceAlgorithmFactory algorithm,
                                                                 ProbNet probNet) {
        if (algorithm == null) {
            return null;
        }
        try {
            return algorithm.create(probNet);
        } catch (NotEvaluableNetworkException | ConstraintViolatedException e) {
            return null;
        }
    }
}

/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.learning.metric.annotation;

import org.jetbrains.annotations.NotNull;
import org.openmarkov.core.exception.UnreachableException;
import org.openmarkov.learning.metric.Metric;
import org.openmarkov.learning.metric.aic.AICMetric;
import org.openmarkov.learning.metric.bayesian.BayesianMetric;
import org.openmarkov.learning.metric.bde.BDeMetric;
import org.openmarkov.learning.metric.cmi.accuracy.Accuracy;
import org.openmarkov.learning.metric.cmi.conditional.ConditionalMutualInformationMetric;
import org.openmarkov.learning.metric.cmi.mutualInformation.MutualInformationMetric;
import org.openmarkov.learning.metric.entropy.EntropyMetric;
import org.openmarkov.learning.metric.k2.K2Metric;
import org.openmarkov.learning.metric.mdl.MDLMetric;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.util.HashMap;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Registry of the metrics, indexed by the name in their {@link MetricType} annotation. A new metric is added to
 * {@link #METRIC_CLASSES}: the program does not search for metrics, it knows only those in that list. A test fails if
 * an annotated class is missing from it.
 */
public class MetricManager {
    /** The classes of all the metrics, each one annotated with {@link MetricType}. */
    public static final List<Class<? extends Metric>> METRIC_CLASSES = List.of(
            AICMetric.class,
            Accuracy.class,
            BDeMetric.class,
            BayesianMetric.class,
            ConditionalMutualInformationMetric.class,
            EntropyMetric.class,
            K2Metric.class,
            MDLMetric.class,
            MutualInformationMetric.class
    );
    
    private HashMap<String, Class<? extends Metric>> metrics;
    private HashMap<String, Class<? extends Metric>> classConditionedMetrics;
    
    /**
     * Indexes the metrics of {@link #METRIC_CLASSES} by name, keeping apart the metrics conditioned on a class
     * variable.
     */
    @SuppressWarnings("unchecked") public MetricManager() {
        metrics = new HashMap<>();
        classConditionedMetrics = new HashMap<>();
        findAllMetrics().forEach(plugin->{
            MetricType lAnnotation = plugin.getAnnotation(MetricType.class);
            if (!plugin.getAnnotation(MetricType.class).classConditionedMetric()) {
                metrics.put(lAnnotation.name(), plugin);
            } else {
                classConditionedMetrics.put(lAnnotation.name(), plugin);
            }
        });
    }
    
    /**
     * Finds a metric by name, looking first among the metrics not conditioned on a class variable.
     *
     * @param name the metric name.
     * @return the metric class, or {@code null} if there is no metric with that name.
     */
    public final Class<? extends Metric> getMetricByName(String name) {
        return (metrics.get(name) != null ? metrics : classConditionedMetrics).get(name);
    }
    
    /**
     * Returns the names of the metrics that are not conditioned on a class variable.
     */
    public final Set<String> getAllMetricNames() {
        return metrics.keySet();
    }
    
    /**
     * Finds all metrics.
     *
     * @return the subclasses of {@code Metric} annotated with {@code MetricType}.
     */
    private static @NotNull Stream<Class<? extends Metric>> findAllMetrics() {
        return MetricManager.METRIC_CLASSES.stream();
    }
    
    /**
     * Returns the names of those metrics whose score is conditioned to a class variable
     *
     * @return A set of metric names
     */
    public final Set<String> getClassConditionedMetrics() {
        return classConditionedMetrics.keySet();
    }

    /**
     * Creates a metric instance using its no-arg constructor.
     */
    public Metric createInstance(String name) {
        try {
            return getMetricByName(name).getDeclaredConstructor().newInstance();
        } catch (IllegalAccessException | InstantiationException | InvocationTargetException |
                 NoSuchMethodException e) {
            throw new UnreachableException(e);
        }
    }

    /**
     * Creates a metric instance, preferring a constructor that accepts a {@code double}
     * (alpha/Laplace correction). Falls back to the no-arg constructor if none exists.
     */
    public Metric createInstance(String name, double alpha) {
        Class<? extends Metric> metricClass = getMetricByName(name);
        try {
            for (Constructor<?> constructor : metricClass.getConstructors()) {
                Class<?>[] params = constructor.getParameterTypes();
                if (params.length == 1 && params[0] == double.class) {
                    return (Metric) constructor.newInstance(alpha);
                }
            }
            return metricClass.getDeclaredConstructor().newInstance();
        } catch (InstantiationException | InvocationTargetException | NoSuchMethodException |
                 IllegalAccessException e) {
            throw new UnreachableException(e);
        }
    }

}


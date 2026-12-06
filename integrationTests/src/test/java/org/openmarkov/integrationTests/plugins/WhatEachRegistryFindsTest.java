/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.integrationTests.plugins;

import networks.Networks;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.inference.InferenceAlgorithm;
import org.openmarkov.core.inference.annotation.InferenceManager;
import org.openmarkov.core.io.database.plugin.CaseDatabaseManager;
import org.openmarkov.core.io.format.annotation.FormatManager;
import org.openmarkov.core.localize.StringDatabase;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.constraint.ConstraintManager;
import org.openmarkov.core.model.network.constraint.PNConstraint;
import org.openmarkov.core.model.network.modelUncertainty.ParametrizedFunction.ParametrizedFunctionManager;
import org.openmarkov.core.model.network.modelUncertainty.ProbDensFunctionManager;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.plugin.PotentialUtils;
import org.openmarkov.core.model.network.type.NetworkType;
import org.openmarkov.core.model.network.type.plugin.NetworkTypeUtils;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.dialog.common.PotentialPanelManager;
import org.openmarkov.gui.productTour.tour.Tour;
import org.openmarkov.gui.productTour.tour.TourManager;
import org.openmarkov.gui.toolplugin.ToolPlugin;
import org.openmarkov.gui.toolplugin.ToolPluginManager;
import org.openmarkov.io.probmodel.reader.PGMXReader;
import org.openmarkov.learning.core.algorithm.LearningAlgorithmManager;
import org.openmarkov.learning.gui.AlgorithmConfigurationManager;
import org.openmarkov.learning.metric.annotation.MetricManager;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * What each plugin registry finds and offers, compared with what it found on 6-12-2026, before the registries stop
 * scanning the classpath. Each line is «registry | key | value»; every list is sorted, so that only what is found
 * counts, not the order in which it is found.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.MEDIUM)
class WhatEachRegistryFindsTest {

    private static final String EXPECTED = "/plugins/what-each-registry-finds.txt";

    private final TreeSet<String> lines = new TreeSet<>();

    private void add(String registry, String key, Object value) {
        this.lines.add(registry + " | " + key + " | " + value);
    }

    private static String names(Iterable<? extends Class<?>> classes) {
        TreeSet<String> names = new TreeSet<>();
        classes.forEach(aClass -> names.add(aClass.getName()));
        return names.toString();
    }

    private static Object orFailure(Supplier<?> value) {
        try {
            return value.get();
        } catch (RuntimeException e) {
            return "fails with " + e.getClass().getName();
        }
    }

    private static List<NetworkType> networkTypes() {
        return NetworkTypeUtils.NETWORK_TYPES;
    }

    private static List<ProbNet> networksOfTheRepository() {
        List<ProbNet> networks = new ArrayList<>();
        Networks.getNetworks().filter(url -> url.getPath().endsWith(".pgmx")).forEach(url -> {
            try {
                networks.add(new PGMXReader().read(url).probNet());
            } catch (Exception _) {
                // A network that cannot be read says nothing about the registries.
            }
        });
        return networks;
    }

    private void networkTypesAndConstraints() {
        ConstraintManager constraints = ConstraintManager.getUniqueInstance();
        for (NetworkType type : networkTypes()) {
            String typeName = type.getClass().getName();
            add("NetworkTypeUtils", typeName, "name=\"" + type.getName() + "\", visualName=\"" + type.getVisualName()
                                               + "\", alternativeNames=" + type.getAlternativeNames());
            TreeSet<String> ofTheType = new TreeSet<>();
            for (PNConstraint constraint : constraints.buildConstraintList(type)) {
                ofTheType.add(constraint.getClass().getName() + "=" + constraints.getDefaultBehavior(constraint.getClass()));
            }
            add("ConstraintManager", typeName, ofTheType);
        }
        ConstraintManager.findAllConstraints().forEach(constraint -> add("ConstraintManager", constraint.getName(),
                                                                          constraints.getDefaultBehavior(constraint)));
    }

    private void potentialsAndTheirPanels(List<ProbNet> networks) {
        TreeSet<Class<? extends Potential>> potentialClasses = new TreeSet<>(
                (one, other) -> one.getName().compareTo(other.getName()));
        new TreeMap<>(PotentialUtils.POTENTIALS_BY_NAME).forEach((name, potentialClass) -> {
            add("PotentialUtils", "name " + name, potentialClass.getName());
            potentialClasses.add(potentialClass);
        });
        TreeMap<String, TreeSet<String>> offeredByKind = new TreeMap<>();
        for (ProbNet probNet : networks) {
            for (Node node : probNet.getNodes()) {
                node.getPotentials().forEach(potential -> potentialClasses.add(potential.getClass()));
                Object offered = orFailure(() -> {
                    try {
                        TreeSet<String> simpleNames = new TreeSet<>();
                        PotentialUtils.getFilteredPotentialClasses(node).forEach(c -> simpleNames.add(c.getSimpleName()));
                        return simpleNames;
                    } catch (Exception e) {
                        throw new IllegalStateException(e);
                    }
                });
                String kind = probNet.getNetworkType().getClass().getSimpleName() + " " + node.getNodeType() + " "
                              + node.getVariable().getVariableType();
                offeredByKind.computeIfAbsent(kind, _ -> new TreeSet<>()).add(offered.toString());
            }
        }
        offeredByKind.forEach((kind, offered) -> add("PotentialUtils", "offered to " + kind, offered));
        for (Class<? extends Potential> potentialClass : potentialClasses) {
            Class<?> panel = PotentialPanelManager.getInstance().getPotentialPanelClassOf(potentialClass);
            add("PotentialPanelManager", potentialClass.getName(), panel == null ? "none" : panel.getName());
        }
    }

    private void distributions() {
        ProbDensFunctionManager functions = ProbDensFunctionManager.getUniqueInstance();
        add("ProbDensFunctionManager", "for chance nodes", new TreeSet<>(functions.getValidProbDensFunctionsAsString(true)));
        add("ProbDensFunctionManager", "for other nodes", new TreeSet<>(functions.getValidProbDensFunctionsAsString(false)));
        add("ProbDensFunctionManager", "for events", new TreeSet<>(functions.getDESValidProbDensFunctions()));
        for (String distribution : functions.getDistributions()) {
            add("ProbDensFunctionManager", distribution, functions.getParametrizations(distribution).stream()
                                                                  .map(Arrays::toString).collect(Collectors.toCollection(TreeSet::new)));
        }
        new TreeMap<>(ParametrizedFunctionManager.getUniqueInstance().getDistributionsMap())
                .forEach((distribution, parametrizations) -> add("ParametrizedFunctionManager", distribution,
                                                                 new TreeSet<>(parametrizations)));
    }

    private void formatsAndDatabases() {
        FormatManager.readersClasses().forEach(reader -> add("FormatManager", "reader " + reader.getName(),
                                                             FormatManager.info(reader)));
        FormatManager.writersClasses().forEach(writer -> add("FormatManager", "writer " + writer.getName(),
                                                             FormatManager.info(writer)));
        CaseDatabaseManager databases = new CaseDatabaseManager();
        add("CaseDatabaseManager", "readers", new TreeMap<>(databases.getAllReaders()));
        add("CaseDatabaseManager", "writers", new TreeMap<>(databases.getAllWriters()));
    }

    private void learning() throws ReflectiveOperationException {
        MetricManager metrics = new MetricManager();
        for (String metric : metrics.getAllMetricNames()) {
            add("MetricManager", metric, metrics.getMetricByName(metric).getName());
        }
        for (String metric : metrics.getClassConditionedMetrics()) {
            add("MetricManager", "class-conditioned " + metric, metrics.getMetricByName(metric).getName());
        }
        LearningAlgorithmManager algorithms = LearningAlgorithmManager.INSTANCE;
        algorithms.getLearningAlgorithms().forEach(algorithm -> {
            var info = LearningAlgorithmManager.info(algorithm);
            add("LearningAlgorithmManager", algorithm.getName(),
                "name=" + info.name() + ", discriminative=" + info.discriminative() + ", supportsUnobservedVariables="
                + info.supportsUnobservedVariables() + ", learnsStructure=" + info.learnsStructure() + ", metrics="
                + info.metrics());
        });
        add("LearningAlgorithmManager", "generative", names(algorithms.getGenerativeAlgorithms().toList()));
        add("LearningAlgorithmManager", "generative that learn the structure",
            names(algorithms.getGenerativeAlgorithmsThatLearnTheStructure().toList()));
        add("LearningAlgorithmManager", "discriminative", names(algorithms.getDiscriminativeAlgorithms().toList()));
        Field dialogs = AlgorithmConfigurationManager.class.getDeclaredField("algorithmConfigurations");
        dialogs.setAccessible(true);
        @SuppressWarnings("unchecked")
        List<Class<?>> dialogClasses = (List<Class<?>>) dialogs.get(new AlgorithmConfigurationManager(null));
        add("AlgorithmConfigurationManager", "dialogs", names(dialogClasses));
    }

    private void inference() {
        InferenceManager inference = new InferenceManager();
        for (NetworkType type : networkTypes()) {
            ProbNet empty = new ProbNet(type);
            String typeName = type.getClass().getName();
            add("InferenceManager", typeName + " names",
                orFailure(() -> new TreeSet<>(inference.getInferenceAlgorithmNames(empty))));
            add("InferenceManager", typeName + " default", orFailure(() -> {
                InferenceAlgorithm algorithm = inference.getDefaultInferenceAlgorithm(empty);
                return algorithm == null ? "none" : algorithm.getClass().getName();
            }));
            add("InferenceManager", typeName + " default approximate", orFailure(() -> {
                InferenceAlgorithm algorithm = inference.getDefaultApproximateAlgorithm(empty);
                return algorithm == null ? "none" : algorithm.getClass().getName();
            }));
        }
    }

    private void userInterface() {
        for (ToolPlugin tool : ToolPluginManager.getInstance().getAllToolPlugins()) {
            add("ToolPluginManager", tool.getClass().getName(), tool.pluginGroup() + " " + tool.priorityInGroup()
                                                                  + (tool.isDeveloperTool() ? " developer" : ""));
        }
        TourManager.availableProductTours().forEach((provider, tours) -> add(
                "TourManager", provider.getClass().getName(),
                tours.stream().map(Tour::getName).collect(Collectors.toCollection(TreeSet::new))));
        StringDatabase.getBundleProviders().forEach(provider -> add(
                "StringDatabase", provider.getClass().getName(),
                new TreeSet<>(provider.getBundlesMap(Locale.ENGLISH).keySet())));
    }

    /** What the registries find today, one line each, in order. */
    private List<String> found() throws ReflectiveOperationException {
        networkTypesAndConstraints();
        potentialsAndTheirPanels(networksOfTheRepository());
        distributions();
        formatsAndDatabases();
        learning();
        inference();
        userInterface();
        return new ArrayList<>(this.lines);
    }

    private static List<String> expected() throws IOException {
        URL expected = WhatEachRegistryFindsTest.class.getResource(EXPECTED);
        assertNotNull(expected, EXPECTED);
        try (InputStream input = expected.openStream()) {
            return new String(input.readAllBytes(), StandardCharsets.UTF_8).replace("\r\n", "\n").lines().toList();
        }
    }

    @Test void theRegistriesFindWhatTheyFoundBefore() throws Exception {
        List<String> found = found();
        Path written = Path.of(System.getProperty("java.io.tmpdir"), "what-each-registry-finds.txt");
        Files.write(written, found, StandardCharsets.UTF_8);
        List<String> expected = expected();
        Set<String> missing = new TreeSet<>(expected);
        found.forEach(missing::remove);
        Set<String> extra = new TreeSet<>(found);
        expected.forEach(extra::remove);
        assertEquals(Map.of(), missing.isEmpty() && extra.isEmpty() ? Map.of()
                                                                     : Map.of("no longer found", missing, "new", extra),
                     "What the registries find now is in " + written);
    }
}

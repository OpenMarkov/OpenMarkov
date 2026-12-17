/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.integrationTests.plugins;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.openmarkov.core.inference.InferenceAlgorithmFactory;
import org.openmarkov.core.localize.spi.LocalizeResourcesProvider;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.productTour.tour.ToursProvider;
import org.openmarkov.gui.toolplugin.ToolPlugin;
import org.openmarkov.learning.algorithm.em.EMAlgorithm;
import org.openmarkov.learning.algorithm.hillclimbing.HillClimbingAlgorithm;
import org.openmarkov.learning.algorithm.pc.PCAlgorithm;
import org.openmarkov.learning.core.algorithm.LearningAlgorithm;
import org.openmarkov.learning.core.algorithm.LearningAlgorithmDescription;
import org.openmarkov.learning.core.algorithm.LearningAlgorithmManager;
import org.openmarkov.plugin.PluginSearch;

import java.io.IOException;
import java.io.InputStream;
import java.lang.module.ModuleDescriptor;
import java.lang.reflect.Modifier;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Every class of the program that implements a service is declared in the {@code module-info.java} of its module, read
 * when the program runs as modules, and in the file {@code META-INF/services/<service>} of its module, read when it
 * runs from a single jar; and nothing else is declared in either.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class EveryServiceProviderIsDeclaredInBothPlacesTest {

    static Stream<Class<?>> services() {
        return Stream.of(LocalizeResourcesProvider.class, ToolPlugin.class, ToursProvider.class,
                         InferenceAlgorithmFactory.class, LearningAlgorithmDescription.class);
    }

    private static boolean fromTheTests(URL url) {
        return url.toString().contains("/test-classes");
    }

    private static List<URL> resources(String name) throws IOException {
        return Collections.list(EveryServiceProviderIsDeclaredInBothPlacesTest.class.getClassLoader()
                                                                                  .getResources(name))
                          .stream().filter(url -> !fromTheTests(url)).toList();
    }

    private static Set<String> implementations(Class<?> service) {
        return PluginSearch.init().childrenOf(service).stream()
                           .filter(aClass -> !aClass.isInterface() && !Modifier.isAbstract(aClass.getModifiers()))
                           .filter(aClass -> !EveryAnnotatedClassIsInTheListOfItsRegistryTest.isATestClass(aClass))
                           .map(Class::getName)
                           .collect(Collectors.toCollection(TreeSet::new));
    }

    private static Set<String> inServiceFiles(Class<?> service) throws IOException {
        Set<String> names = new TreeSet<>();
        for (URL url : resources("META-INF/services/" + service.getName())) {
            try (InputStream input = url.openStream()) {
                new String(input.readAllBytes(), StandardCharsets.UTF_8).lines()
                        .map(line -> line.replaceFirst("#.*", "").strip())
                        .filter(line -> !line.isEmpty())
                        .forEach(names::add);
            }
        }
        return names;
    }

    private static Set<String> inModuleDescriptors(Class<?> service) throws IOException {
        Set<String> names = new TreeSet<>();
        for (URL url : resources("module-info.class")) {
            try (InputStream input = url.openStream()) {
                ModuleDescriptor.read(input).provides().stream()
                                .filter(provides -> provides.service().equals(service.getName()))
                                .forEach(provides -> names.addAll(provides.providers()));
            }
        }
        return names;
    }

    @ParameterizedTest @MethodSource("services")
    void everyImplementationIsInTheServiceFileOfItsModule(Class<?> service) throws IOException {
        assertEquals(implementations(service), inServiceFiles(service));
    }

    @ParameterizedTest @MethodSource("services")
    void everyImplementationIsInTheModuleInfoOfItsModule(Class<?> service) throws IOException {
        assertEquals(implementations(service), inModuleDescriptors(service));
    }

    @Test
    void everyLearningAlgorithmIsDescribed() {
        assertEquals(implementations(LearningAlgorithm.class),
                     LearningAlgorithmManager.INSTANCE.getLearningAlgorithms().map(Class::getName)
                                                      .collect(Collectors.toCollection(TreeSet::new)));
    }

    /** The learning window selects the first algorithm, and shows the others in this order. */
    @Test
    void hillClimbingIsTheFirstAlgorithmOfferedAndEmTheLast() {
        assertEquals(List.of(HillClimbingAlgorithm.class, PCAlgorithm.class, EMAlgorithm.class),
                     LearningAlgorithmManager.INSTANCE.getGenerativeAlgorithms().toList());
    }
}

/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.integrationTests.plugins;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.io.database.plugin.CaseDatabaseFormat;
import org.openmarkov.core.io.database.plugin.CaseDatabaseManager;
import org.openmarkov.core.io.format.annotation.FormatManager;
import org.openmarkov.core.io.format.annotation.FormatType;
import org.openmarkov.core.model.network.constraint.ConstraintManager;
import org.openmarkov.core.model.network.constraint.PNConstraint;
import org.openmarkov.core.model.network.modelUncertainty.ParametrizedFunction.ParametrizedFunctionManager;
import org.openmarkov.core.model.network.modelUncertainty.ParametrizedFunction.ParametrizedFunctionType;
import org.openmarkov.core.model.network.modelUncertainty.ProbDensFunction;
import org.openmarkov.core.model.network.modelUncertainty.ProbDensFunctionManager;
import org.openmarkov.core.model.network.modelUncertainty.ProbDensFunctionType;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.plugin.PotentialUtils;
import org.openmarkov.core.model.network.type.NetworkType;
import org.openmarkov.core.model.network.type.plugin.NetworkTypeUtils;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.dialog.common.PotentialPanel;
import org.openmarkov.gui.dialog.common.PotentialPanelManager;
import org.openmarkov.learning.gui.AlgorithmConfigurationManager;
import org.openmarkov.learning.gui.AlgorithmParametersDialog;
import org.openmarkov.learning.metric.Metric;
import org.openmarkov.learning.metric.annotation.MetricManager;
import org.openmarkov.learning.metric.annotation.MetricType;
import org.openmarkov.plugin.PluginSearch;

import java.lang.reflect.Modifier;
import java.security.CodeSource;
import java.util.Collection;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Every class of the program that a registry should hold is in the list of that registry, and the list holds nothing
 * else: the classes that carry the annotation of the registry or, for a registry without annotation, the classes that
 * extend its base type.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class EveryAnnotatedClassIsInTheListOfItsRegistryTest {

    /** Whether {@code aClass} comes from the compiled tests of a module rather than from the program. */
    static boolean isATestClass(Class<?> aClass) {
        CodeSource source = aClass.getProtectionDomain().getCodeSource();
        return source != null && source.getLocation().getPath().replace('\\', '/').contains("/test-classes");
    }

    private static Set<String> namesOf(Stream<? extends Class<?>> classes) {
        return classes.filter(aClass -> !isATestClass(aClass)).map(Class::getName)
                      .collect(Collectors.toCollection(TreeSet::new));
    }

    private static Set<String> annotated(Class<?> annotation, Class<?> base) {
        return namesOf(PluginSearch.init().annotatedWith(annotation).childrenOf(base).stream());
    }

    /** The classes of the program that extend {@code base} and can be created. */
    private static Set<String> concrete(Class<?> base) {
        return namesOf(PluginSearch.init().childrenOf(base).stream()
                                   .filter(aClass -> !aClass.isInterface() && !aClass.isAnonymousClass()
                                                     && !Modifier.isAbstract(aClass.getModifiers())));
    }

    private static Set<String> listed(Collection<? extends Class<?>> list) {
        return namesOf(list.stream());
    }

    /**
     * {@code ValidName} is left out: no network carries it, and {@code NoEmptyName} and {@code DistinctVariableNames}
     * make its checks.
     */
    @Test void constraints() {
        Set<String> expected = concrete(PNConstraint.class);
        expected.remove("org.openmarkov.core.model.network.constraint.ValidName");
        assertEquals(expected, namesOf(ConstraintManager.findAllConstraints()));
    }

    @Test void networkTypes() {
        assertEquals(concrete(NetworkType.class),
                     namesOf(NetworkTypeUtils.NETWORK_TYPES.stream().map(NetworkType::getClass)));
    }

    @Test void probabilityDensityFunctions() {
        assertEquals(annotated(ProbDensFunctionType.class, ProbDensFunction.class),
                     listed(ProbDensFunctionManager.PROB_DENS_FUNCTION_CLASSES));
    }

    @Test void parametrizedFunctions() {
        assertEquals(annotated(ParametrizedFunctionType.class, Object.class),
                     listed(ParametrizedFunctionManager.PARAMETRIZED_FUNCTION_CLASSES));
    }

    /**
     * Left out, because nothing creates them from variables and a role: {@code GTablePotential}, the results of a
     * cost-effectiveness analysis, and {@code StrategyTree} and {@code SDAGStrategyTree}, which the inference builds.
     * The abstract {@code ICIPotential} is in: the names of the canonical models in network files are its names.
     */
    @Test void potentials() {
        Set<String> expected = concrete(Potential.class);
        expected.removeAll(Set.of("org.openmarkov.core.model.network.potential.GTablePotential",
                                  "org.openmarkov.core.model.network.potential.StrategyTree",
                                  "org.openmarkov.core.model.network.potential.sdag.SDAGStrategyTree"));
        expected.add("org.openmarkov.core.model.network.potential.canonical.ICIPotential");
        assertEquals(expected,
                     namesOf(PotentialUtils.POTENTIAL_KINDS.stream().map(PotentialUtils.PotentialKind::type)));
    }

    @Test void formatsOfNetworkFiles() {
        assertEquals(annotated(FormatType.class, Object.class), listed(FormatManager.FORMAT_CLASSES));
    }

    @Test void formatsOfCaseDatabases() {
        assertEquals(annotated(CaseDatabaseFormat.class, Object.class), listed(CaseDatabaseManager.CASE_DATABASE_CLASSES));
    }

    @Test void metrics() {
        assertEquals(annotated(MetricType.class, Metric.class), listed(MetricManager.METRIC_CLASSES));
    }

    @Test void dialogsOfTheLearningAlgorithms() {
        assertEquals(concrete(AlgorithmParametersDialog.class),
                     namesOf(AlgorithmConfigurationManager.DIALOGS.stream()
                                     .map(AlgorithmConfigurationManager.DialogKind::type)));
    }

    /**
     * Left out, because their callers create them: {@code CPTablePanel}, by the panel of the canonical models;
     * {@code TableWithEventsPanel}, the parent of two panels; {@code LinkRestrictionPanel}, by the dialog of the
     * restrictions of a link; and {@code NotEditablePotentialPanel}, by the registry when no panel edits a potential.
     */
    @Test void panelsOfThePotentials() {
        Set<String> expected = concrete(PotentialPanel.class);
        expected.removeAll(Set.of("org.openmarkov.gui.dialog.common.CPTablePanel",
                                  "org.openmarkov.gui.dialog.common.TableWithEventsPanel",
                                  "org.openmarkov.gui.dialog.link.LinkRestrictionPanel",
                                  "org.openmarkov.gui.dialog.common.NotEditablePotentialPanel"));
        assertEquals(expected,
                     namesOf(PotentialPanelManager.PANELS.stream().map(PotentialPanelManager.PanelKind::type)));
    }
}

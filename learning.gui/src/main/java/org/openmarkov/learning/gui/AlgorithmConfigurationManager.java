/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.learning.gui;

import org.jetbrains.annotations.NotNull;
import org.openmarkov.core.exception.UnreachableException;
import org.openmarkov.learning.core.algorithm.LearningAlgorithm;
import org.openmarkov.plugin.PluginSearch;

import javax.swing.*;
import java.lang.reflect.InvocationTargetException;
import java.util.List;
import java.util.stream.Stream;

/**
 * Registry that discovers {@link AlgorithmParametersDialog} classes annotated with
 * {@link AlgorithmConfiguration} and provides factory methods to instantiate
 * the appropriate dialog for a given learning algorithm.
 */
public class AlgorithmConfigurationManager {
    private final List<Class<? extends AlgorithmParametersDialog>> algorithmConfigurations;
    private final JFrame parent;
    
    /**
     * Creates a manager that finds the parameters dialogs on the classpath and creates them
     * as modal dialogs of {@code parent}.
     */
    @SuppressWarnings("unchecked") public AlgorithmConfigurationManager(JFrame parent) {
        this.parent = parent;
        algorithmConfigurations =        AlgorithmConfigurationManager.findAllAlgorithmsConfigurations().toList();
        
    }
    
    private static AlgorithmConfiguration info(Class<? extends AlgorithmParametersDialog> plugin) {
        return plugin.getAnnotation(AlgorithmConfiguration.class);
    }
    
    /**
     * Finds and instantiates the parameters dialog for the given learning algorithm class.
     * There must be a dialog annotated for {@code algorithmClass}: this method never returns {@code null}.
     *
     * @param algorithmClass the learning algorithm class
     * @return the corresponding parameters dialog
     */
    public final AlgorithmParametersDialog instanciateForAlgorithm(Class<? extends LearningAlgorithm> algorithmClass) {
        return instanciate(algorithmConfigurations.stream().filter(config-> info(config).algorithm()==algorithmClass )
                                                  .findFirst().orElse(null));
    }
    
    /**
     * Creates a modal parameters dialog of the given class, owned by the parent frame of this manager.
     *
     * @throws UnreachableException if the class has no public constructor taking a {@link JFrame}
     *                              and a {@code boolean}, or that constructor fails
     */
    public final AlgorithmParametersDialog instanciate(Class<? extends AlgorithmParametersDialog> algorithmOptionsGUIClass) {
        try {
            return algorithmOptionsGUIClass.getConstructor(JFrame.class, boolean.class)
                                           .newInstance(parent, true);
        } catch (IllegalAccessException | NoSuchMethodException | InstantiationException |
                 InvocationTargetException e) {
            throw new UnreachableException(e);
        }
    }
    
    /**
     * Finds the subclasses of {@link AlgorithmParametersDialog} annotated with {@link AlgorithmConfiguration}.
     */
    private static @NotNull Stream<Class<? extends AlgorithmParametersDialog>> findAllAlgorithmsConfigurations() {
        return PluginSearch.init()
                           .annotatedWith(AlgorithmConfiguration.class)
                           .childrenOf(AlgorithmParametersDialog.class)
                           .stream();
    }
    
}

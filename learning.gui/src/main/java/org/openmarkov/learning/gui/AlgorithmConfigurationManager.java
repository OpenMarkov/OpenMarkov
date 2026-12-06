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
import org.openmarkov.learning.algorithm.em.gui.EMParametersDialog;
import org.openmarkov.learning.algorithm.hillclimbing.gui.HillClimbingParametersDialog;
import org.openmarkov.learning.algorithm.naivebayes.gui.NaiveBayesParametersDialog;
import org.openmarkov.learning.algorithm.nbderived.fanb.gui.ForestAugmentedNBParametersDialog;
import org.openmarkov.learning.algorithm.nbderived.kdb.gui.KDBParametersDialog;
import org.openmarkov.learning.algorithm.nbderived.snb.gui.SelectiveNBParametersDialog;
import org.openmarkov.learning.algorithm.nbderived.spnb.gui.SuperParentNaiveBayesParametersDialog;
import org.openmarkov.learning.algorithm.nbderived.treeaugmentednb.gui.TreeAugmentedNBParametersDialog;
import org.openmarkov.learning.algorithm.pc.gui.PCParametersDialog;

import javax.swing.*;
import java.lang.reflect.InvocationTargetException;
import java.util.List;
import java.util.stream.Stream;

/**
 * Registry of the {@link AlgorithmParametersDialog} classes annotated with {@link AlgorithmConfiguration}, with
 * factory methods to instantiate the dialog of a learning algorithm. A new dialog is added to
 * {@link #DIALOG_CLASSES}: the program does not search for dialogs, it knows only those in that list. A test fails if
 * an annotated class is missing from it.
 */
public class AlgorithmConfigurationManager {
    /** The classes of all the dialogs, each one annotated with {@link AlgorithmConfiguration}. */
    public static final List<Class<? extends AlgorithmParametersDialog<?>>> DIALOG_CLASSES = List.of(
            EMParametersDialog.class,
            ForestAugmentedNBParametersDialog.class,
            HillClimbingParametersDialog.class,
            KDBParametersDialog.class,
            NaiveBayesParametersDialog.class,
            PCParametersDialog.class,
            SelectiveNBParametersDialog.class,
            SuperParentNaiveBayesParametersDialog.class,
            TreeAugmentedNBParametersDialog.class
    );
    
    private final List<Class<? extends AlgorithmParametersDialog<?>>> algorithmConfigurations;
    private final JFrame parent;
    
    /**
     * Creates a manager that finds the parameters dialogs on the classpath and creates them
     * as modal dialogs of {@code parent}.
     */
    @SuppressWarnings("unchecked") public AlgorithmConfigurationManager(JFrame parent) {
        this.parent = parent;
        algorithmConfigurations =        AlgorithmConfigurationManager.findAllAlgorithmsConfigurations().toList();
        
    }
    
    private static AlgorithmConfiguration info(Class<? extends AlgorithmParametersDialog<?>> plugin) {
        return plugin.getAnnotation(AlgorithmConfiguration.class);
    }
    
    /**
     * Finds and instantiates the parameters dialog for the given learning algorithm class.
     * There must be a dialog annotated for {@code algorithmClass}: this method never returns {@code null}.
     *
     * @param algorithmClass the learning algorithm class
     * @return the corresponding parameters dialog
     */
    public final AlgorithmParametersDialog<?> instanciateForAlgorithm(Class<? extends LearningAlgorithm> algorithmClass) {
        return instanciate(algorithmConfigurations.stream().filter(config-> info(config).algorithm()==algorithmClass )
                                                  .findFirst().orElse(null));
    }
    
    /**
     * Creates a modal parameters dialog of the given class, owned by the parent frame of this manager.
     *
     * @throws UnreachableException if the class has no public constructor taking a {@link JFrame}
     *                              and a {@code boolean}, or that constructor fails
     */
    public final AlgorithmParametersDialog<?> instanciate(Class<? extends AlgorithmParametersDialog<?>> algorithmOptionsGUIClass) {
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
    private static @NotNull Stream<Class<? extends AlgorithmParametersDialog<?>>> findAllAlgorithmsConfigurations() {
        return AlgorithmConfigurationManager.DIALOG_CLASSES.stream();
    }
    
}

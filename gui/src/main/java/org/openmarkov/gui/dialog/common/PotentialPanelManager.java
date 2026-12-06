/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.dialog.common;

import org.openmarkov.core.exception.ThereIsNoPotentialInNodeException;
import org.openmarkov.core.exception.UnreachableException;
import org.openmarkov.core.exception.UnrecoverableException;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.gui.dialog.node.PotentialEditPanel;
import org.openmarkov.java.classUtils.ClassUtils;
import org.openmarkov.gui.dialog.treeadd.TreeADDPanel;
import org.openmarkov.gui.dialog.treeadd.TreeWithEventsPanel;
import org.openmarkov.gui.dialog.treeadd.TreeWithExcludedEventsPanel;

import javax.swing.JComponent;
import java.lang.reflect.InvocationTargetException;
import java.util.HashMap;
import java.util.List;

/**
 * Singleton manager of the {@link PotentialPanel} plugins, which creates the appropriate panel instance for editing a
 * given node's potential. A potential class with no panel of its own gets the panel of one of its superclasses, if any
 * has one. A new panel is added to {@link #PANEL_CLASSES}: the program does not search for panels, it knows only those
 * in that list. A test fails if an annotated class is missing from it.
 */
public class PotentialPanelManager {
    /** The classes of all the panels, each one annotated with {@link PotentialPanelPlugin}. */
    public static final List<Class<? extends PotentialPanel>> PANEL_CLASSES = List.of(
            AugmentedProbTablePotentialPanel.class,
            BinomialPotentialPanel.class,
            ConditionalGaussianPotentialPanel.class,
            DeltaPotentialPanel.class,
            DiscretizedCauchyPotentialPanel.class,
            DistributionTablePotentialPanel.class,
            EmptyPotentialPanel.class,
            FunctionPotentialPanel.class,
            GLMPotentialPanel.class,
            GTablePotentialPanel.class,
            ICIPotentialsTablePanel.class,
            IndicatorPotentialPanel.class,
            PiecewiseExponentialPanel.class,
            TablePotentialPanel.class,
            TransitionTablePotentialPanel.class,
            TreeADDPanel.class,
            TreeWithEventsPanel.class,
            TreeWithExcludedEventsPanel.class,
            UnivariateDistrPotentialPanel.class,
            WeibullPotentialPanel.class
    );
    
    /**
     * Singleton instance
     */
    private static final PotentialPanelManager INSTANCE = new PotentialPanelManager();
    
    private final HashMap<Class<? extends Potential>, Class<? extends PotentialPanel>> potentialPanelClassesByClass;
    
    /**
     * Maps each potential class to its panel class: the one whose {@link PotentialPanelPlugin} names it or, for a
     * concrete class that no plugin names, that of its most general superclass that has one.
     */
    private PotentialPanelManager() {
        this.potentialPanelClassesByClass = new HashMap<>();
        PotentialPanelManager.PANEL_CLASSES.forEach(plugin -> {
            PotentialPanelPlugin lAnnotation = plugin.getAnnotation(PotentialPanelPlugin.class);
            for (var potentialClass : lAnnotation.potentialClasses()) {
                potentialPanelClassesByClass.put(potentialClass, plugin);
            }
        });
    }
    
    /**
     * Returns the panel of {@code potentialClass} or, when it has none of its own, that of its most distant superclass
     * that has one; {@code null} if none has one.
     */
    public Class<? extends PotentialPanel> getPotentialPanelClassOf(Class<? extends Potential> potentialClass) {
        Class<? extends PotentialPanel> ownPanel = this.potentialPanelClassesByClass.get(potentialClass);
        if (ownPanel != null) {
            return ownPanel;
        }
        for (Class<?> superClass : ClassUtils.superClassesOf(potentialClass).reversed()) {
            Class<? extends PotentialPanel> panel = this.potentialPanelClassesByClass.get(superClass);
            if (panel != null) {
                return panel;
            }
        }
        return null;
    }
    
    /**
     * Returns the singleton instance.
     *
     * @return the {@link PotentialPanelManager} singleton
     */
    public static PotentialPanelManager getInstance() {
        return INSTANCE;
    }
    
    /**
     * Returns a new panel for editing the potential of the node, or a {@link NotEditablePotentialPanel} if its type has
     * no editing panel. The panel is built with its constructor that takes the node and the owner component, or with
     * the one that takes only the node if that fails.
     */
    public final PotentialPanel createPotentialPanel(Node node, PotentialEditPanel potentialEditPanel) {
        Class<? extends PotentialPanel> potentialPanelClass = getPotentialPanelClassOf(node.getPotential().getClass());
        if (potentialPanelClass == null) {
            return new NotEditablePotentialPanel(node);
        }

        try {
            return potentialPanelClass.getConstructor(Node.class, JComponent.class)
                                      .newInstance(node, potentialEditPanel);
        } catch (NoSuchMethodException | InstantiationException | IllegalAccessException |
                 InvocationTargetException _) {
            try {
                return potentialPanelClass.getConstructor(Node.class).newInstance(node);
            } catch (NoSuchMethodException | InstantiationException | IllegalAccessException |
                     InvocationTargetException e) {
                throw new UnreachableException(e);
            }
        }
    }
}

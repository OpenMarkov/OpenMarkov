/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.dialog.common;

import org.jetbrains.annotations.NotNull;
import org.openmarkov.core.exception.ThereIsNoPotentialInNodeException;
import org.openmarkov.core.exception.UnreachableException;
import org.openmarkov.core.exception.UnrecoverableException;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.plugin.PotentialUtils;
import org.openmarkov.gui.dialog.node.PotentialEditPanel;
import org.openmarkov.java.classUtils.ClassUtils;
import org.openmarkov.plugin.ExtensionTree;
import org.openmarkov.plugin.PluginSearch;

import javax.swing.JComponent;
import java.lang.reflect.InvocationTargetException;
import java.util.HashMap;
import java.util.stream.Stream;

/**
 * Singleton manager that discovers {@link PotentialPanel} plugins at startup and creates
 * the appropriate panel instance for editing a given node's potential. A potential class with no panel of its own
 * gets the panel of one of its superclasses, if any has one.
 */
public class PotentialPanelManager {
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
        PotentialPanelManager.findAllPotentialPanels().forEach(plugin -> {
            PotentialPanelPlugin lAnnotation = plugin.getAnnotation(PotentialPanelPlugin.class);
            for (var potentialClass : lAnnotation.potentialClasses()) {
                potentialPanelClassesByClass.put(potentialClass, plugin);
            }
        });
        
        PluginSearch.init()
                    .childrenOf(Potential.class)
                    .filter(ClassUtils::isConcrete)
                    .filter(potentialClass -> !this.potentialPanelClassesByClass.containsKey(potentialClass))
                    .extensionTree()
                    .breathFirstLevelOrderQueue()
                    .reversed()
                    .stream().map(ExtensionTree::getCurrentClass)
                    .filter(potentialClass -> !this.potentialPanelClassesByClass.containsKey(potentialClass))
                    .forEach(potentialClass -> {
                        for (Class<?> superClass : ClassUtils.superClassesOf(potentialClass).reversed()) {
                            var potentialPanelClass = this.potentialPanelClassesByClass.get(superClass);
                            if (potentialPanelClass != null) {
                                this.potentialPanelClassesByClass.put(potentialClass, potentialPanelClass);
                                return;
                            }
                        }
                    });
        
    }
    
    /**
     * Returns the panel class registered for the given potential type.
     *
     * @param potentialClass the potential class to look up
     *
     * @return the corresponding panel class, or {@code null} if none is registered
     */
    public Class<? extends PotentialPanel> getPotentialPanelClassOf(Class<? extends Potential> potentialClass) {
        return this.potentialPanelClassesByClass.get(potentialClass);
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
        Object potentialClass = node.getPotential().getClass();

        Class<? extends PotentialPanel> potentialPanelClass =
                potentialPanelClassesByClass.get(potentialClass);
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
    
    /**
     * Finds all the subclasses of {@link PotentialPanel} annotated with {@link PotentialPanelPlugin}.
     */
    private static @NotNull Stream<Class<? extends PotentialPanel>> findAllPotentialPanels() {
        return PluginSearch.init()
                           .annotatedWith(PotentialPanelPlugin.class)
                           .childrenOf(PotentialPanel.class)
                           .stream();
    }
    
    
}

/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.dialog.common;

import org.openmarkov.core.exception.UnreachableException;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.potential.*;
import org.openmarkov.core.model.network.potential.canonical.ICIPotential;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDPotential;
import org.openmarkov.core.model.network.potential.treeadd.TreeWithEventsPotential;
import org.openmarkov.core.model.network.potential.treeadd.TreeWithExcludedEventsPotential;
import org.openmarkov.gui.dialog.node.PotentialEditPanel;
import org.openmarkov.java.classUtils.ClassUtils;
import org.openmarkov.gui.dialog.treeadd.TreeADDPanel;
import org.openmarkov.gui.dialog.treeadd.TreeWithEventsPanel;
import org.openmarkov.gui.dialog.treeadd.TreeWithExcludedEventsPanel;

import javax.swing.JComponent;
import java.util.HashMap;
import java.util.List;

/**
 * Singleton manager of the {@link PotentialPanel}s, which creates the panel for editing a given node's potential. A
 * potential class with no panel of its own gets the panel of one of its superclasses, if any has one. A new panel is
 * added, with its constructor and the potentials it edits, to {@link #PANELS}: the program does not search for panels,
 * it knows only those in that list. A test fails if a panel of the program is missing from it.
 */
public class PotentialPanelManager {

    /** Creates a panel that edits the potential of {@code node} inside {@code owner}. */
    @FunctionalInterface public interface PanelCreator {
        PotentialPanel create(Node node, JComponent owner) throws Exception;
    }

    /** A panel: its class, how to create it and the potential classes it edits. */
    public record PanelKind(Class<? extends PotentialPanel> type, PanelCreator creator,
                            List<Class<? extends Potential>> potentialClasses) {
    }

    @SafeVarargs
    private static PanelKind panel(Class<? extends PotentialPanel> type, PanelCreator creator,
                                   Class<? extends Potential>... potentialClasses) {
        return new PanelKind(type, creator, List.of(potentialClasses));
    }

    /** Every panel. */
    public static final List<PanelKind> PANELS = List.of(
            panel(AugmentedProbTablePotentialPanel.class, (node, owner) -> new AugmentedProbTablePotentialPanel(node),
                  AugmentedProbTablePotential.class),
            panel(BinomialPotentialPanel.class, (node, owner) -> new BinomialPotentialPanel(node),
                  BinomialPotential.class),
            panel(ConditionalGaussianPotentialPanel.class, (node, owner) -> new ConditionalGaussianPotentialPanel(node),
                  ConditionalGaussianPotential.class),
            panel(DeltaPotentialPanel.class, (node, owner) -> new DeltaPotentialPanel(node),
                  DeltaPotential.class),
            panel(DiscretizedCauchyPotentialPanel.class, (node, owner) -> new DiscretizedCauchyPotentialPanel(node),
                  DiscretizedCauchyPotential.class),
            panel(DistributionTablePotentialPanel.class, (node, owner) -> new DistributionTablePotentialPanel(node),
                  DistributionTablePotential.class),
            panel(EmptyPotentialPanel.class, (node, owner) -> new EmptyPotentialPanel(node),
                  UniformPotential.class, CycleLengthShift.class, ProductPotential.class, SameAsPrevious.class, SumPotential.class),
            panel(FunctionPotentialPanel.class, (node, owner) -> new FunctionPotentialPanel(node),
                  FunctionPotential.class),
            panel(GLMPotentialPanel.class, (node, owner) -> new GLMPotentialPanel(node),
                  GLMPotential.class),
            panel(GTablePotentialPanel.class, (node, owner) -> new GTablePotentialPanel(node),
                  GTablePotential.class),
            panel(ICIPotentialsTablePanel.class, (node, owner) -> new ICIPotentialsTablePanel(node),
                  ICIPotential.class),
            panel(IndicatorPotentialPanel.class, (node, owner) -> new IndicatorPotentialPanel(node),
                  IndicatorPotential.class),
            panel(PiecewiseExponentialPanel.class, (node, owner) -> new PiecewiseExponentialPanel(node),
                  PiecewiseExponentialPotential.class),
            panel(TablePotentialPanel.class, (node, owner) -> new TablePotentialPanel(node, owner),
                  ExactDistrPotential.class, TablePotential.class),
            panel(TransitionTablePotentialPanel.class, (node, owner) -> new TransitionTablePotentialPanel(node),
                  TransitionTablePotential.class),
            panel(TreeADDPanel.class, (node, owner) -> new TreeADDPanel(node),
                  TreeADDPotential.class),
            panel(TreeWithEventsPanel.class, (node, owner) -> new TreeWithEventsPanel(node),
                  TreeWithEventsPotential.class),
            panel(TreeWithExcludedEventsPanel.class, (node, owner) -> new TreeWithExcludedEventsPanel(node),
                  TreeWithExcludedEventsPotential.class),
            panel(UnivariateDistrPotentialPanel.class, (node, owner) -> new UnivariateDistrPotentialPanel(node),
                  UnivariateDistrPotential.class),
            panel(WeibullPotentialPanel.class, (node, owner) -> new WeibullPotentialPanel(node),
                  WeibullHazardPotential.class)
    );

    /**
     * Singleton instance
     */
    private static final PotentialPanelManager INSTANCE = new PotentialPanelManager(PANELS);

    private final HashMap<Class<? extends Potential>, PanelKind> panelsByPotentialClass = new HashMap<>();

    /**
     * Maps each potential class to the panel that edits it.
     *
     * @throws IllegalStateException if two panels edit the same potential class
     */
    PotentialPanelManager(List<PanelKind> panels) {
        for (PanelKind panel : panels) {
            for (Class<? extends Potential> potentialClass : panel.potentialClasses()) {
                PanelKind other = this.panelsByPotentialClass.putIfAbsent(potentialClass, panel);
                if (other != null) {
                    throw new IllegalStateException("The panels " + other.type().getName() + " and "
                                                    + panel.type().getName() + " edit the same potential, "
                                                    + potentialClass.getName());
                }
            }
        }
    }

    private PanelKind panelOf(Class<? extends Potential> potentialClass) {
        PanelKind ownPanel = this.panelsByPotentialClass.get(potentialClass);
        if (ownPanel != null) {
            return ownPanel;
        }
        for (Class<?> superClass : ClassUtils.superClassesOf(potentialClass).reversed()) {
            PanelKind panel = this.panelsByPotentialClass.get(superClass);
            if (panel != null) {
                return panel;
            }
        }
        return null;
    }

    /**
     * Returns the panel of {@code potentialClass} or, when it has none of its own, that of its most distant superclass
     * that has one; {@code null} if none has one.
     */
    public Class<? extends PotentialPanel> getPotentialPanelClassOf(Class<? extends Potential> potentialClass) {
        PanelKind panel = panelOf(potentialClass);
        return panel == null ? null : panel.type();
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
     * no editing panel.
     */
    public final PotentialPanel createPotentialPanel(Node node, PotentialEditPanel potentialEditPanel) {
        PanelKind panel = panelOf(node.getPotential().getClass());
        if (panel == null) {
            return new NotEditablePotentialPanel(node);
        }
        try {
            return panel.creator().create(node, potentialEditPanel);
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new UnreachableException(e);
        }
    }
}

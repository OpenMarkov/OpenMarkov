
/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.dialog.node;

import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.ThereIsNoPotentialInNodeException;
import org.openmarkov.core.exception.UnrecoverableException;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.canonical.ICIPotential;
import org.openmarkov.gui.dialog.common.CPTablePanel;
import org.openmarkov.gui.dialog.common.ICIPotentialsTablePanel;

import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Container;
import java.awt.event.ItemEvent;
import java.awt.event.ItemListener;
import java.util.ArrayList;

/**
 * Listener of the two radio buttons of an {@link ICIOptionsPanel}. When the
 * user chooses the whole table, it hides the table of canonical parameters of
 * the enclosing {@link ICIPotentialsTablePanel} and shows the conditional
 * probability table computed from the ICI potential, built on a copy of the
 * node; when the user chooses the canonical parameters again, it shows the
 * canonical table back.
 *
 * @author myebra
 */
public class ICIOptionListenerAssistant implements ItemListener {
    private static final int CANONICAL = 0;
    private static final int TPC = 1;
    /**
     * Option that was deselected last, {@code CANONICAL} or {@code TPC}, or -1 before any change.
     */
    private int previousModel = -1;
    private final ICIOptionsPanel iciOptionPanel;
    private Container parentPanel;
    /**
     * Panel built for a copy of the node whose potential is the conditional probability table of the ICI potential.
     */
    private CPTablePanel cpTablePanel;
    private JScrollPane iciValuesTablePanel = null;
    
    public ICIOptionListenerAssistant(ICIOptionsPanel iciOptionPanel) {
        this.iciOptionPanel = iciOptionPanel;
    }
    
    /**
     * Returns the node of the enclosing {@link ICIPotentialsTablePanel}. That panel is known only after the first
     * item event; before it, this method throws {@link NullPointerException}.
     */
    public Node getNodeParentPanel() {
        return ((ICIPotentialsTablePanel) parentPanel).getNode();
    }
    
    @Override public void itemStateChanged(ItemEvent e) {
        // to identify what is the panel container it could be CPTTablePanel or
        // ICIPotentialsTablePanel
        this.parentPanel = iciOptionPanel.getParent();
        if (e.getItem().equals(iciOptionPanel.getJRadioButtonTPC())) {
            try {
                itemStateChangedTPC(e);
            } catch (NonProjectablePotentialException | IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther |
                     ThereIsNoPotentialInNodeException ex) {
                throw new UnrecoverableException(ex);
            }
        }
        if (e.getItem().equals(iciOptionPanel.getJRadioButtonCanonical())) {
            itemStateChangedCanonical(e);
        }
    }
    
    private void itemStateChangedCanonical(ItemEvent e) {
        if (e.getStateChange() == ItemEvent.DESELECTED) {
            // has been deselected canonical
            previousModel = CANONICAL;
        }
        if (previousModel == TPC) {
            // tpc --&gt; Canonical
            for (Component component : parentPanel.getComponents()) {
                if (component instanceof ICIOptionsPanel) {
                    continue;
                }
                component.setVisible(false);
            }
            parentPanel.validate();
            // cpTablePanel.setVisible(false);
            parentPanel.repaint();
            // parentPanel.add(iciValuesTablePanel, BorderLayout.CENTER);
            iciValuesTablePanel.setVisible(true);
            parentPanel.repaint();
        }
    }
    
    private void itemStateChangedTPC(ItemEvent e) throws NonProjectablePotentialException, IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther, ThereIsNoPotentialInNodeException {
        if (e.getStateChange() == ItemEvent.DESELECTED) {
            // has been deselected tpc
            previousModel = TPC;
        } else if (e.getStateChange() == ItemEvent.SELECTED) {
        }
        if (previousModel == CANONICAL) { // Canonical --&gt; tpc
            // show TPC do not allow edit
            // Copy of the parents panel node
            Node iciNode = new Node(((ICIPotentialsTablePanel) parentPanel).getNode());
            ICIPotential iciPotential = (ICIPotential) iciNode.getPotentials().get(0);
            TablePotential tablePotential = iciPotential.getCPT();
            ArrayList<Potential> potentials = new ArrayList<Potential>();
            potentials.add(tablePotential);
            iciNode.setPotentials(potentials);
            this.cpTablePanel = new CPTablePanel(iciNode, null);
            var cptValuesTablePanel = cpTablePanel.getValuesTable();
            ICIPotentialsTablePanel iciPotentialTablePanel = (ICIPotentialsTablePanel) parentPanel;
            this.iciValuesTablePanel = iciPotentialTablePanel.getValuesTableScrollPane();
            for (Component component : parentPanel.getComponents()) {
                if (component instanceof ICIOptionsPanel) {
                    continue;
                }
                component.setVisible(false);
            }
            parentPanel.repaint();
            parentPanel.validate();
            parentPanel.add(cptValuesTablePanel, BorderLayout.CENTER);
            parentPanel.repaint();
            parentPanel.validate();
        } else if (previousModel == TPC) {
            // do nothing
        }
    }
}
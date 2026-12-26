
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
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.canonical.ICIPotential;
import org.openmarkov.gui.dialog.common.CPTablePanel;
import org.openmarkov.gui.dialog.common.ICIPotentialsTablePanel;

import java.awt.BorderLayout;
import java.awt.event.ItemEvent;
import java.awt.event.ItemListener;
import java.util.ArrayList;
import java.util.List;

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
    private final ICIOptionsPanel iciOptionPanel;
    private ICIPotentialsTablePanel parentPanel;
    /**
     * Panel built for a copy of the node whose potential is the conditional probability table of the ICI potential;
     * null while the parameters are shown.
     */
    private CPTablePanel cpTablePanel;
    
    public ICIOptionListenerAssistant(ICIOptionsPanel iciOptionPanel) {
        this.iciOptionPanel = iciOptionPanel;
    }
    
    /**
     * Returns the node of the enclosing {@link ICIPotentialsTablePanel}. That panel is known only after the first
     * item event; before it, this method throws {@link NullPointerException}.
     */
    public Node getNodeParentPanel() {
        return parentPanel.getNode();
    }
    
    /** Shows the whole table or the parameters of the canonical model, according to the option that is selected. */
    @Override public void itemStateChanged(ItemEvent e) {
        this.parentPanel = (ICIPotentialsTablePanel) iciOptionPanel.getParent();
        if (e.getStateChange() != ItemEvent.SELECTED) {
            return;
        }
        if (e.getItem().equals(iciOptionPanel.getJRadioButtonTPC())) {
            try {
                showTheWholeTable();
            } catch (NonProjectablePotentialException | IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther |
                     ThereIsNoPotentialInNodeException ex) {
                throw new UnrecoverableException(ex);
            }
        } else if (e.getItem().equals(iciOptionPanel.getJRadioButtonCanonical())) {
            showTheParameters();
        }
    }
    
    private void showTheParameters() {
        if (cpTablePanel == null) {
            return;
        }
        parentPanel.remove(cpTablePanel.getValuesTable());
        cpTablePanel.close();
        cpTablePanel = null;
        parentPanel.add(parentPanel.getValuesTableScrollPane(), BorderLayout.CENTER);
        parentPanel.revalidate();
        parentPanel.repaint();
    }
    
    /** Shows the conditional probability table of the model, which cannot be edited. */
    private void showTheWholeTable() throws NonProjectablePotentialException, IncompatibleEvidenceException.EvidenceIsIncompatibleWithOther, ThereIsNoPotentialInNodeException {
        if (cpTablePanel != null) {
            return;
        }
        Node iciNode = new Node(parentPanel.getNode());
        TablePotential wholeTable = ((ICIPotential) iciNode.getPotentials().getFirst()).getCPT();
        iciNode.setPotentials(new ArrayList<>(List.of(wholeTable)));
        cpTablePanel = new CPTablePanel(iciNode, null);
        cpTablePanel.setReadOnly(true);
        parentPanel.remove(parentPanel.getValuesTableScrollPane());
        parentPanel.add(cpTablePanel.getValuesTable(), BorderLayout.CENTER);
        parentPanel.revalidate();
        parentPanel.repaint();
    }
}

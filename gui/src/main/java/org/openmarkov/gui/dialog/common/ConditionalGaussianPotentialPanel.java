/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.dialog.common;

import org.openmarkov.core.action.core.PotentialChangeEdit;
import org.openmarkov.core.exception.*;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.potential.ConditionalGaussianPotential;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.gui.dialog.node.RelationParameterDialog;
import org.openmarkov.gui.exception.BinomialPotentialWrongValueException;
import org.openmarkov.gui.util.GUIUtils;
import org.openmarkov.java.swing.ComponentUtilities;

import javax.swing.*;
import java.awt.*;


/**
 * Panel for editing a {@link ConditionalGaussianPotential}, providing buttons to
 * edit the mean and variance sub-potentials in separate dialogs. The edits act on a copy of the potential, which
 * replaces the potential of the node when the changes are saved.
 */
@SuppressWarnings("serial") public class ConditionalGaussianPotentialPanel
        extends PotentialPanel {

    private final ProbNet probNet;
    private final Node node;
    private final Potential oldPotential;
    private final ConditionalGaussianPotential newPotential;
    
    public ConditionalGaussianPotentialPanel(Node node) {
        super();
        initComponents();
        this.probNet = node.getProbNet();
        this.node = node;
        this.oldPotential = node.getPotentials().get(0);
        this.newPotential = (ConditionalGaussianPotential) oldPotential.copy();
    }
    
    private void initComponents() {
        setLayout(new BorderLayout());
        JPanel buttonPanel = new JPanel();
        JButton editMeanButton = new JButton("Edit mean potential");
        editMeanButton.addActionListener(e -> editMeanPotential());
        JButton editVarianceButton = new JButton("Edit variance potential");
        editVarianceButton.addActionListener(e -> editVariancePotential());
        buttonPanel.add(editMeanButton);
        buttonPanel.add(editVarianceButton);
        add(buttonPanel, BorderLayout.PAGE_START);
    }
    
    private void editMeanPotential() {
        Potential mean = RelationParameterDialog.edit(ComponentUtilities.getOwner(this), newPotential, "Mean",
                                                      newPotential.getMean(), false, isReadOnly());
        if (mean != null) {
            newPotential.setMean(mean);
        }
    }
    
    private void editVariancePotential() {
        Potential variance = RelationParameterDialog.edit(ComponentUtilities.getOwner(this), newPotential, "Variance",
                                                          newPotential.getVariance(), true, isReadOnly());
        if (variance != null) {
            newPotential.setVariance(variance);
        }
    }
    
    /** Does nothing: the parameters are read when their dialogs are opened. */
    @Override public void setData(Node node) {
    }
    
    @Override public void close() {
    }
    
    @Override
    public boolean saveChanges() throws BinomialPotentialWrongValueException.ThetaValueIsWrong, BinomialPotentialWrongValueException.NValuesIsWrong, DoEditException {
        boolean result = super.saveChanges();
        newPotential.setComment(oldPotential.getComment());
        PotentialChangeEdit edit = new PotentialChangeEdit(node, oldPotential, newPotential);
        edit.executeEdit();
        return result;
    }
}

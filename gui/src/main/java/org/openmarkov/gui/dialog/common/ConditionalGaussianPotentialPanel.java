/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.dialog.common;

import org.jetbrains.annotations.UnknownNullability;
import org.openmarkov.core.action.base.PNEdit;
import org.openmarkov.core.action.base.PNEditListener;
import org.openmarkov.core.action.core.PotentialChangeEdit;
import org.openmarkov.core.exception.*;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.potential.ConditionalGaussianPotential;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.gui.dialog.node.PotentialEditDialog;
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
        extends PotentialPanel implements PNEditListener {

    private JButton editMeanButton;
    private JButton editVarianceButton;
    private final ProbNet probNet;
    private Node meanDummyNode = null;
    private Node varianceDummyNode = null;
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
        setData(node);
    }
    
    private void initComponents() {
        setLayout(new BorderLayout());
        JPanel buttonPanel = new JPanel();
        editMeanButton = new JButton("Edit mean potential");
        editMeanButton.addActionListener(e -> {
            try {
                editMeanPotential();
            } catch (ThereIsNoPotentialInNodeException ex) {
                throw new UnrecoverableException(ex);
            }
        });
        editVarianceButton = new JButton("Edit variance potential");
        editVarianceButton.addActionListener(e -> {
            try {
                editVariancePotential();
            } catch (ThereIsNoPotentialInNodeException ex) {
                throw new UnrecoverableException(ex);
            }
        });
        buttonPanel.add(editMeanButton);
        buttonPanel.add(editVarianceButton);
        add(buttonPanel, BorderLayout.PAGE_START);
    }
    
    private void editMeanPotential() throws ThereIsNoPotentialInNodeException {
        PotentialEditDialog potentialEditDialog = new PotentialEditDialog(ComponentUtilities.getOwner(this), meanDummyNode,
                                                                          isReadOnly());
        if (potentialEditDialog.requestValues() == OkCancelDialog.ChosenOption.Ok) {
            // TODO: Do nothing?
            // Answer: Yes, and apparently, it still does the operation. Just try the following scenarios in a
            // Conditional Gaussian and be amazed:
            // 1 - Press the "Edit mean" and then in the table change a value and press Ok. Close the remaining
            // PotentialEditDialogs until going back to the probnet and then open the potential to see the changes
            // taking effect as you specified.
            // 2 - Press the "Edit mean" and then in the table change a value and press Cancel. Close the remaining
            // PotentialEditDialogs until going back to the probnet and then open the potential to see the changes
            // taking effect, which you specified it should NOT. This will be confusing as if from the initial
            // PotentialEditDialog you were to open the mean again, you would see that the table would be as you
            // expected it to be, but by reopening the potential, you will see it is not.
        } else {
        
        }
    }
    
    private void editVariancePotential() throws ThereIsNoPotentialInNodeException {
        PotentialEditDialog potentialEditDialog = new PotentialEditDialog(ComponentUtilities.getOwner(this), varianceDummyNode,
                                                                          isReadOnly());
        if (potentialEditDialog.requestValues() == OkCancelDialog.ChosenOption.Ok) {
            // TODO: Do nothing?
        } else {
        
        }
    }
    
    /**
     * Puts the mean and the variance of the copy being edited each in a network of its own, which the edit dialogs
     * show, and listens to the edits done in them. If one of them has no variables, as in a node without parents, there
     * is no table to edit and its button is disabled. The argument is not used.
     */
    @Override public void setData(Node node) {
        ProbNet meanDummyNet = new ProbNet(probNet.getNetworkType());
        meanDummyNode = meanDummyNet.addPotential(newPotential.getMean());
        meanDummyNet.getPNESupport().addListener(this);
        
        ProbNet varianceDummyNet = new ProbNet(probNet.getNetworkType());
        varianceDummyNode = varianceDummyNet.addPotential(newPotential.getVariance());
        varianceDummyNet.getPNESupport().addListener(this);
        
        editMeanButton.setEnabled(meanDummyNode != null);
        editVarianceButton.setEnabled(varianceDummyNode != null);
    }
    
    @Override public void close() {
        if (meanDummyNode != null) {
            meanDummyNode.getProbNet().getPNESupport().removeListener(this);
        }
        if (varianceDummyNode != null) {
            varianceDummyNode.getProbNet().getPNESupport().removeListener(this);
        }
    }
    
    @Override
    public boolean saveChanges() throws BinomialPotentialWrongValueException.ThetaValueIsWrong, BinomialPotentialWrongValueException.NValuesIsWrong, DoEditException {
        boolean result = super.saveChanges();
        newPotential.setComment(oldPotential.getComment());
        PotentialChangeEdit edit = new PotentialChangeEdit(node, oldPotential, newPotential);
        edit.executeEdit();
        return result;
    }
    
    private void update() throws NonProjectablePotentialException {
        TablePotential projectedPotential = newPotential.tableProject(new EvidenceCase(), null);
        // TODO update table with projected potential
    }
    
    @Override public void afterEditExecutes(@UnknownNullability PNEdit edit) {
        // Update new potential
        if (edit instanceof PotentialChangeEdit pcEdit) {
            if (meanDummyNode != null) {
                newPotential.setMean(meanDummyNode.getPotentials().get(0));
            }
            if (varianceDummyNode != null) {
                newPotential.setVariance(varianceDummyNode.getPotentials().get(0));
            }
            //update();
        }
    }
}

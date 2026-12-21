package org.openmarkov.gui.dialog.common;

import org.openmarkov.core.action.core.PotentialChangeEdit;
import org.openmarkov.core.exception.*;
import org.openmarkov.gui.dialog.node.RelationParameterDialog;
import org.openmarkov.gui.exception.BinomialPotentialWrongValueException;
import org.openmarkov.gui.util.GUIUtils;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.potential.DiscretizedCauchyPotential;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.java.swing.ComponentUtilities;

import javax.swing.JButton;
import javax.swing.JPanel;
import java.awt.BorderLayout;

/**
 * Panel for editing a {@link DiscretizedCauchyPotential}, providing buttons to
 * edit the median and scale sub-potentials in separate dialogs. The edits act on a copy of the potential, which
 * replaces the potential of the node when the changes are saved.
 */
@SuppressWarnings("serial")
public class DiscretizedCauchyPotentialPanel extends PotentialPanel {
    
    private final ProbNet probNet;
    private final Potential oldPotential;
    private final DiscretizedCauchyPotential newPotential;
    
    public DiscretizedCauchyPotentialPanel(Node node) {
        super();
        initComponents();
        this.probNet = node.getProbNet();
        this.oldPotential = node.getPotentials().get(0);
        this.newPotential = (DiscretizedCauchyPotential) oldPotential.copy();
    }
    
    private void initComponents() {
        setLayout(new BorderLayout());
        JPanel buttonPanel = new JPanel();
        JButton editMedianButton = new JButton("Edit median potential");
        editMedianButton.addActionListener(e -> editMedianPotential());
        JButton editScaleButton = new JButton("Edit scale potential");
        editScaleButton.addActionListener(e -> editScalePotential());
        buttonPanel.add(editMedianButton);
        buttonPanel.add(editScaleButton);
        add(buttonPanel, BorderLayout.PAGE_START);
    }
    
    private void editMedianPotential() {
        Potential median = RelationParameterDialog.edit(ComponentUtilities.getOwner(this), newPotential, "Median",
                                                        newPotential.getMedian(), false, isReadOnly());
        if (median != null) {
            newPotential.setMedian(median);
        }
    }
    
    private void editScalePotential() {
        Potential scale = RelationParameterDialog.edit(ComponentUtilities.getOwner(this), newPotential, "Scale",
                                                       newPotential.getScale(), true, isReadOnly());
        if (scale != null) {
            newPotential.setScale(scale);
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
        Node node = probNet.getNode(newPotential.getVariable(0));
        PotentialChangeEdit edit = new PotentialChangeEdit(node, oldPotential, newPotential);
        edit.executeEdit();
        return result;
    }
}

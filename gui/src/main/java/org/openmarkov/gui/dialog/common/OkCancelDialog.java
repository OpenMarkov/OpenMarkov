/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.dialog.common;

import org.openmarkov.core.exception.ThereIsNoPotentialInNodeException;
import org.openmarkov.core.exception.UnrecoverableException;
import org.openmarkov.core.localize.StringDatabase;
import org.openmarkov.gui.loader.element.IconBind;
import org.openmarkov.java.swing.ComponentUtilities;

import javax.swing.JButton;
import javax.swing.JComponent;
import java.awt.Window;
import java.io.Serial;
import java.util.List;

/**
 * This class implements a dialog box with a horizontal buttons panel placed in
 * the bottom of the window. This panel has two buttons: a 'OK' button that is
 * activated pressing the ENTER key and a 'CANCEL' button activated pressing the
 * ESC key.
 *
 * @author jmendoza
 * @version 1.2 jlgozalo - 30/05/2010 set OK_BUTTON to default
 */
public class OkCancelDialog extends BottomPanelButtonDialog {
    
    @Serial
    private static final long serialVersionUID = 1176820837760605949L;
    
    /**
     * The button with which the user closed the dialog.
     */
    public enum ChosenOption {
        Ok, Cancel
    }
    
    /**
     * Button selected by the user.
     */
    private ChosenOption selectedOption = ChosenOption.Ok;
    
    protected final StringDatabase stringDatabase = StringDatabase.getUniqueInstance();
    
    /**
     * Ok button.
     */
    private final JButton jButtonOK;
    
    /**
     * Creates the dialog with its OK and Cancel buttons; subclasses put their content in
     * {@link #getComponentsPanel()}.
     *
     * @param owner window that owns the dialog.
     */
    public OkCancelDialog(Window owner) {
        super(owner);
        // setSize(550, 310);
        this.setName("OKCancelHorizontalDialog");
        
        this.jButtonOK = new JButton();
        this.jButtonOK.setName("jButtonApply");
        this.jButtonOK.setIcon(IconBind.ACCEPT_ENABLED.icon());
        this.jButtonOK.setText(this.stringDatabase.getString("OKCancelHorizontalDialog.jButtonOK.Text"));
        this.jButtonOK.setMnemonic(this.stringDatabase.getString("OKCancelHorizontalDialog.jButtonOK.Mnemonic")
                                                      .charAt(0));
        this.jButtonOK.addActionListener(e1 -> {
            try {
                if (this.doOkClickBeforeHide()) {
                    selectedOption = ChosenOption.Ok;
                    this.dispose();
                }
            } catch (RuntimeException ex) {
                throw ex;
            } catch (Exception ex) {
                throw new UnrecoverableException(ex);
            }
        });
        this.addButtonToButtonsPanel(jButtonOK);
        this.setDefaultButton(jButtonOK);
        
        var jButtonCancel = generateGenericCancelButton();
        while (jButtonCancel.getActionListeners().length > 0) {
            jButtonCancel.removeActionListener(jButtonCancel.getActionListeners()[0]);
        }
        jButtonCancel.addActionListener(e -> {
            try {
                this.doCancelClickBeforeHide();
            } catch (ThereIsNoPotentialInNodeException ex) {
                throw new UnrecoverableException(ex);
            }
            this.selectedOption = ChosenOption.Cancel;
            this.setVisible(false);
            this.dispose();
        });
        this.setCancelButton(jButtonCancel);
        ComponentUtilities.assignButtonsToKeys((JComponent) this.getContentPane(), List.of(jButtonOK, jButtonCancel), _ -> {
            jButtonCancel.doClick();
        });
        this.pack();
    }
    
    public JButton getOKButton() {
        return this.jButtonOK;
    }
    
    
    /**
     * Shows or hides this Dialog depending on the value of parameter visible. If visible is
     * true, the selected option is set to {@link ChosenOption#Ok}.
     *
     * @param visible if true, makes the dialog visible, otherwise hides the dialog.
     */
    @Override public void setVisible(boolean visible) {
        if (visible) {
            this.selectedOption = ChosenOption.Ok;
        }
        super.setVisible(visible);
    }
    
    /**
     * This method carries out the actions when the user presses the Ok button
     * before hiding the dialog. A checked exception it throws is rethrown as an
     * {@link UnrecoverableException}.
     *
     * @return true if the dialog box can be closed.
     */
    protected boolean doOkClickBeforeHide() throws Exception {
        selectedOption = ChosenOption.Ok;
        return true;
    }
    
    /**
     * This method carries out the actions when the user presses the Cancel button,
     * presses ESC or closes the window, before the dialog is hidden.
     */
    protected void doCancelClickBeforeHide() throws ThereIsNoPotentialInNodeException {
        selectedOption = ChosenOption.Cancel;
    }
    
    /**
     * Returns the option chosen by the user when the dialog was closed.
     *
     * @return {@link ChosenOption#Ok} or {@link ChosenOption#Cancel}
     */
    public ChosenOption getSelectedOption() {
        return this.selectedOption;
    }
    
}

/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.dialog.common;

import org.openmarkov.java.swing.ComponentUtilities;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Window;
import java.io.Serial;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * This class implements a dialog that has a horizontal button panel in the
 * bottom of the window. The buttons can also be pressed with keys (see {@link #reassignButtonsToKeys()}).
 *
 * @author jmendoza
 * @version 1.0 jmendoza
 */
public class BottomPanelButtonDialog extends DialogBase {
    
    @Serial
    private static final long serialVersionUID = -4648589019411570235L;
    
    private final JPanel componentsPanel;
    private final JPanel buttonsPanel;
    
    
    /**
     * Creates a dialog with a content area and a horizontal button panel at the bottom.
     *
     * @param owner the parent window that owns this dialog
     */
    public BottomPanelButtonDialog(Window owner) {
        super(owner);
        this.setName("BottomPanelButtonDialog");
        this.setResizable(false);
        this.setModal(true);
        
        JPanel jContentPane = new JPanel();
        jContentPane.setLayout(new BorderLayout());
        this.componentsPanel = new JPanel();
        jContentPane.add(this.getComponentsPanel(), BorderLayout.CENTER);
        
        JPanel bottomPanel = new JPanel();
        bottomPanel.setLayout(new FlowLayout(FlowLayout.CENTER, 0, 0));
        this.buttonsPanel = new JPanel();
        this.buttonsPanel.setLayout(new GridLayout(1, 0, 10, 10));
        this.buttonsPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        bottomPanel.add(this.buttonsPanel);
        jContentPane.add(bottomPanel, BorderLayout.PAGE_END);
        this.setContentPane(jContentPane);
    }
    
    /**
     * Returns the panel in the centre of the dialog, where subclasses put their content.
     */
    public final JPanel getComponentsPanel() {
        return this.componentsPanel;
    }
    
    /**
     * Adds the button at the end of the buttons panel, moving it there if it was already in it, and reassigns the
     * keys of the buttons.
     *
     * @param button button that will be added to the panel.
     */
    public final void addButtonToButtonsPanel(JButton button) {
        this.buttonsPanel.remove(button);
        this.buttonsPanel.add(button);
        reassignButtonsToKeys();
    }
    
    /**
     * Adds the button to the buttons panel at {@code index}, moving it there if it was already in it, and reassigns
     * the keys of the buttons.
     */
    public void addButtonToButtonsPanel(JButton button, int index) {
        this.buttonsPanel.remove(button);
        this.buttonsPanel.add(button, index);
        reassignButtonsToKeys();
    }
    
    /**
     * Removes the button from the buttons panel and reassigns the keys of the buttons; does nothing if
     * {@code button} is {@code null}.
     */
    public final void removeButtonFromButtonsPanel(JButton button) {
        if(button==null) {
            return;
        }
        this.buttonsPanel.remove(button);
        reassignButtonsToKeys();
    }
    
    /**
     * Binds each button to the key of the first letter of its text, underlined, giving priority to the last buttons
     * of the panel when two share a letter, and binds ESC to the cancel button.
     */
    public final void reassignButtonsToKeys() {
        var buttons = new ArrayList<>(this.getButtons().toList());
        Collections.reverse(buttons);
        ComponentUtilities.assignButtonsToKeys((JComponent) this.getContentPane(), buttons, _ -> {
            if (this.getCancelButton() instanceof JButton cancelButton) {
                cancelButton.doClick();
            }
        });
    }
    
    public final Stream<JButton> getButtons() {
        return Arrays.stream(this.buttonsPanel.getComponents()).map(JButton.class::cast);
    }
    
    /**
     * Sets the cancel button and puts it in the buttons panel: in the place of the previous cancel button if there
     * was one in the panel, otherwise at the end.
     */
    @Override public void setCancelButton(JButton cancelButton) {
        JButton oldCancelButton = getCancelButton();
        super.setCancelButton(cancelButton);
        if (oldCancelButton == null) {
            this.addButtonToButtonsPanel(cancelButton);
            return;
        }
        var buttonPanelComponents = this.buttonsPanel.getComponents();
        int oldButtonIndex = IntStream.range(0, buttonPanelComponents.length)
                                      .filter(componentIndex -> oldCancelButton == buttonPanelComponents[componentIndex])
                                      .findFirst()
                                      .orElse(-1);
        if (oldButtonIndex == -1) {
            this.buttonsPanel.add(getCancelButton());
        } else {
            this.buttonsPanel.remove(oldButtonIndex);
            this.buttonsPanel.add(getCancelButton(), oldButtonIndex);
        }
    }
}

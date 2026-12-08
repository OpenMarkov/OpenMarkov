/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.dialog.link;

import org.openmarkov.core.model.graph.Link;
import org.openmarkov.core.model.network.LinkOperations;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.gui.dialog.common.OkCancelDialog;
import org.openmarkov.gui.dialog.common.ProbabilityTablePanel;
import org.openmarkov.core.localize.StringDatabase;

import java.awt.*;
import java.text.MessageFormat;

/**
 * Dialog that edits the restriction of a link: which pairs of states of the parent and the child are compatible. The
 * changes are recorded in a sub-history of edits of the network, which OK keeps and Cancel undoes.
 */

@SuppressWarnings("serial") public class LinkRestrictionEditDialog extends OkCancelDialog {
    
    /****
     * The link containing the link restrictions
     */
    private final Link<Node> link;
    
    private final ProbNet probNet;
    
    /**
     * Panel with the table of the restriction.
     */
    private LinkRestrictionPanel linkRestrictionPanel;
    
    /**
     * Creates the dialog for {@code link} and opens a sub-history of edits in its network. A link without
     * restrictions gets, inside that sub-history, a table in which everything is compatible.
     */
    public LinkRestrictionEditDialog(Window owner, Link<Node> link) {
        super(owner);
        this.link = link;
        probNet = link.getFrom().getProbNet();
        probNet.getPNESupport().openNewSubEditHistory();
        if (!link.hasRestrictions()) {
            LinkOperations.initializesRestrictionsPotential(link);
        }
        initialize();
        setLocationRelativeTo(owner);
        setMinimumSize(new Dimension(750, 450));
        setResizable(true);
    }
    
    /**
     * This method configures the dialog box.
     */
    private void initialize() {
        Node node1 = link.getFrom();
        Node node2 = link.getTo();
        String title = "";
        if (link != null) {
            MessageFormat messageForm = new MessageFormat(
                    StringDatabase.getUniqueInstance().getString("LinkRestrictionDialog.Title"));
            Object[] labelArgs = new Object[]{node1.getName(), node2.getName()};
            title = messageForm.format(labelArgs);
        }
        setTitle(title);
        configureComponentsPanel();
        pack();
    }
    
    /**
     * Sets up the panel where all components, except the buttons of the buttons
     * panel, will be appear.
     */
    private void configureComponentsPanel() {
        getComponentsPanel().setLayout(new BorderLayout(5, 5));
        getComponentsPanel().add(getLinkRestrictionPanel(), BorderLayout.CENTER);
    }
    
    private ProbabilityTablePanel getLinkRestrictionPanel() {
        if (this.linkRestrictionPanel == null) {
            this.linkRestrictionPanel = new LinkRestrictionPanel(link);
        }
        return linkRestrictionPanel;
    }
    
    /**
     * Shows the dialog and returns the button the user pressed to close it.
     */
    public ChosenOption requestValues() {
        setVisible(true);
        return getSelectedOption();
    }
    
    /**
     * Closes the sub-history of edits, keeping the changes made in the table. A table in which everything is
     * compatible is removed from the link first.
     *
     * @return always true, so the dialog closes
     */
    @Override protected boolean doOkClickBeforeHide() {
        ProbabilityTablePanel linkRestrictionPanel = getLinkRestrictionPanel();
        linkRestrictionPanel.close();
        link.tryResetRestrictionsPotential();
        link.getFrom().getProbNet().getPNESupport().closeSubEditHistory();
        return true;
    }
    
    /**
     * Undoes the changes made in the table.
     */
    @Override protected void doCancelClickBeforeHide() {
        link.getFrom().getProbNet().getPNESupport().cancelLastSubEditHistory();
    }
    
}

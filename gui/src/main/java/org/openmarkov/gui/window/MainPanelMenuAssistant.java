/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.window;

import org.jetbrains.annotations.Nullable;
import org.openmarkov.core.localize.StringDatabase;
import org.openmarkov.gui.graphic.SelectionListener;
import org.openmarkov.gui.menutoolbar.common.ActionCommands;
import org.openmarkov.gui.menutoolbar.common.MenuAssistant;
import org.openmarkov.gui.menutoolbar.common.MenuToolBarBasic;
import org.openmarkov.gui.menutoolbar.common.ZoomMenuToolBar;
import org.openmarkov.gui.window.edition.networkEditorPanel.NetworkEditorPanel;

import java.awt.Component;

/**
 * Keeps the menus and toolbars of the main window in step with what the window shows. Whoever changes something (the
 * tab in front, its working mode, the selection, the network, the evidence) calls {@link #refresh()}, which asks the
 * rule of every command ({@link CommandRules}) and sets all the options again.
 *
 * @author jmendoza
 * @version 1.2.1
 */
public class MainPanelMenuAssistant extends MenuAssistant implements SelectionListener {

    /**
     * Menus and toolbars that show the zoom.
     */
    private final ZoomMenuToolBar[] zoomMenus;
    /**
     * MainPanel from which this object depends.
     */
    private final MainPanel mainPanel;

    private boolean refreshing = false;
    private boolean refreshAgain = false;

    /**
     * Constructor that registers the arrays of menus.
     *
     * @param newBasicMenus array of basic menus and toolbars.
     * @param newZoomMenus  array of zoomManager menus and toolbars.
     * @param mainPanel     MainPanel that creates this MainPanelMenuAssistant.
     */
    public MainPanelMenuAssistant(MenuToolBarBasic[] newBasicMenus, ZoomMenuToolBar[] newZoomMenus,
                                  MainPanel mainPanel) {
        super(newBasicMenus);
        ZoomMenuToolBar[] menus = newZoomMenus;
        if (menus == null) {
            menus = new ZoomMenuToolBar[0];
        }
        zoomMenus = menus;
        this.mainPanel = mainPanel;
    }

    /**
     * Brings the menus and toolbars in step with what the window shows now: the toolbars and menus of the tab in
     * front, each command enabled or not by its rule, and the texts and pressed buttons that depend on the situation.
     * A call made while another one is at work makes that one start over when it ends.
     */
    public void refresh() {
        if (this.refreshing) {
            this.refreshAgain = true;
            return;
        }
        this.refreshing = true;
        try {
            do {
                this.refreshAgain = false;
                showToolbarsAndMenus();
                showOptions(WindowSituation.of(getCurrentEditor()));
            } while (this.refreshAgain);
        } finally {
            this.refreshing = false;
        }
    }

    /** Shows the toolbars and menus of the tab in front, its zoom and, in inference mode, its evidence case. */
    private void showToolbarsAndMenus() {
        EditorPanel editor = getCurrentEditor();
        NetworkEditorPanel network = getCurrentNetworkEditorPanel();
        boolean inference = network != null && network.getWorkingMode() == NetworkEditorPanel.WorkingMode.INFERENCE;
        boolean propagateNow = network != null && !network.isAutomaticPropagation();
        this.mainPanel.updateFor(editor);
        if (network != null) {
            this.mainPanel.getInferenceToolBar().showPropagateNowButton(propagateNow);
        }
        if (inference) {
            this.mainPanel.getInferenceToolBar().setCurrentEvidenceCaseName(network.getCurrentCase());
        }
        this.mainPanel.getMainMenu().showInferenceMenu(inference, propagateNow);
        if (editor != null) {
            for (ZoomMenuToolBar menu : this.zoomMenus) {
                menu.setZoom(editor.getZoom());
            }
        }
    }

    /** Enables each command by its rule and sets the texts and the pressed buttons of {@code situation}. */
    private void showOptions(WindowSituation situation) {
        for (ActionCommands command : CommandRules.commands()) {
            setOptionEnabled(command, CommandRules.isOffered(command, situation));
        }
        setText(ActionCommands.EDIT_POTENTIAL.getCommandName(), CommandRules.potentialText(situation));
        setText(ActionCommands.NODE_ADD_FINDING.getCommandName(), CommandRules.findingText(situation));
        this.mainPanel.getMainMenu().getSwitchWorkingMode().setText(CommandRules.switchModeText(situation));

        // When the network in front is of a type without inference mode, the button and the menu item say so
        boolean inferenceModeOffered = !situation.hasNetwork() || CommandRules.hasInferenceMode(situation.probNet());
        this.mainPanel.getStandardToolBar().setInferenceModeOffered(inferenceModeOffered);
        this.mainPanel.getMainMenu().getSwitchWorkingMode().setToolTipText(inferenceModeOffered ? null
                : StringDatabase.getUniqueInstance().getString(ActionCommands.CHANGE_WORKING_MODE + ".NotOffered"));

        this.mainPanel.changeWorkingModeButton(situation.workingMode());
        this.mainPanel.getStandardToolBar().getDecisionTreeButton().setSelected(false);
        if (situation.hasNetwork()) {
            setOptionSelected(situation.network().getByTitle() ? ActionCommands.BYTITLE_NODES
                                      : ActionCommands.BYNAME_NODES, true);
        }
    }

    @Override public void objectsSelected() {
        refresh();
    }

    /**
     * Returns the network editor of the selected tab, or {@code null} if no tab is selected or it shows a decision tree.
     */
    public @Nullable NetworkEditorPanel getCurrentNetworkEditorPanel() {
        return getCurrentEditor() instanceof NetworkEditorPanel networkPanel ? networkPanel : null;
    }

    /**
     * Returns the editor of the selected tab, or {@code null} if no tab is selected.
     */
    public @Nullable EditorPanel getCurrentEditor() {
        int selectedIndex = mainPanel.getTabPanels().getSelectedIndex();
        if (selectedIndex <= -1 || selectedIndex >= mainPanel.getTabPanels().getTabCount()) return null;
        Component componentAt = mainPanel.getTabPanels().getComponentAt(selectedIndex);
        if (componentAt instanceof EditorPanel editorPanel) {
            return editorPanel;
        }
        return null;
    }
}

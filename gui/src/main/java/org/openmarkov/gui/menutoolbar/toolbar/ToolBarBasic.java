/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.menutoolbar.toolbar;

import org.jetbrains.annotations.Nullable;
import org.openmarkov.core.developmentStaticAnalysis.requirements.ImplementationRequirements;
import org.openmarkov.core.developmentStaticAnalysis.requirements.RequiredConstructor;
import org.openmarkov.core.localize.StringDatabase;
import org.openmarkov.gui.menutoolbar.common.MenuToolBarBasic;
import org.openmarkov.gui.menutoolbar.common.MenuToolBarBasicImpl;
import org.openmarkov.gui.window.EditorPanel;

import javax.swing.*;
import javax.swing.border.EtchedBorder;
import java.awt.event.ActionListener;

/**
 * Abstract base class for all application toolbars: a horizontal toolbar fixed to the window whose options are
 * enabled and selected by their action commands, through {@link MenuToolBarBasic}. A subclass needs a public
 * constructor that takes the {@link ActionListener} of the user's actions.
 *
 * @author jmendoza
 */
@ImplementationRequirements(hasToExtendOneOfTheseClasses = ToolBarBasic.class, requiresOneOfTheseConstructors = @RequiredConstructor(ActionListener.class))
public abstract class ToolBarBasic extends JToolBar implements MenuToolBarBasic {
    
    private static final long serialVersionUID = 3038855074348761900L;
    
    /**
     * Suffix to retrieve tooltip strings from a string resource.
     */
    protected final String STRING_TOOLTIP_SUFFIX = ".ToolTip";
    
    /**
     * String database
     */
    protected final StringDatabase stringDatabase = StringDatabase.getUniqueInstance();
    
    /**
     * Object that listen to the user's actions.
     */
    protected final ActionListener listener;
    
    /**
     * Creates a horizontal toolbar, with a lowered border, that cannot be dragged out of the window.
     *
     * @param newListener listener that listen to the user's actions.
     */
    public ToolBarBasic(ActionListener newListener) {
        
        super();
        listener = newListener;
        initialize();
    }
    
    /**
     * This method initialises this instance.
     */
    private void initialize() {
        
        setFloatable(false);
        setBorder(new EtchedBorder(EtchedBorder.LOWERED));
        setOrientation(SwingConstants.HORIZONTAL);
        setRollover(false);
    }
    
    /**
     * Returns the component that correspond to an action command.
     *
     * @param actionCommand action command that identifies the component.
     * @return the component identified by the action command, or null if this toolbar has none.
     */
    protected abstract JComponent getJComponentActionCommand(String actionCommand);
    
    /**
     * Enables or disables an option identified by an action command.
     *
     * @param actionCommand action command that identifies the option.
     * @param b             true to enable the option, false to disable.
     */
    @Override public void setOptionEnabled(String actionCommand, boolean b) {
        
        MenuToolBarBasicImpl.setOptionEnabled(getJComponentActionCommand(actionCommand), b);
    }
    
    /**
     * Selects or unselects an option identified by an action command. Only
     * selects or unselects the components that are AbstractButton.
     *
     * @param actionCommand action command that identifies the option.
     * @param b             true to select the option, false to unselect.
     */
    @Override public void setOptionSelected(String actionCommand, boolean b) {
        
        MenuToolBarBasicImpl.setOptionSelected(getJComponentActionCommand(actionCommand), b);
    }
    
    /**
     * Does nothing: the options of a toolbar keep their labels.
     */
    @Override public void addOptionText(String actionCommand, String text) {
    
    }
    
    /**
     * Does nothing: the options of a toolbar keep their labels.
     */
    @Override public void setText(String actionCommand, String text) {
    
    }

    /**
     * Adapts the toolbar to the editor panel of the selected tab, or to none if {@code editorPanel} is null. Does
     * nothing unless a subclass overrides it.
     */
    public void updateFor(@Nullable EditorPanel editorPanel) {

    }

}


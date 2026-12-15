/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.menutoolbar.menu;

import org.openmarkov.gui.localize.LocalizedMenuItem;
import org.openmarkov.gui.menutoolbar.common.ActionCommands;
import org.openmarkov.gui.menutoolbar.common.MenuItemNames;

import javax.swing.JComponent;
import javax.swing.JMenuItem;
import java.awt.event.ActionListener;

/**
 * Contextual menu of the table of a {@code TableWithEvents} potential, with the item 'Add Function' that asks for a
 * function for the selected cell.
 *
 * @author cyago
 * @version 2
 *
 */
public class TableWithEventsContextualMenu extends ContextualMenu {
    
    /**
     * Static field for serializable class.
     */
    private static final long serialVersionUID = 8556550568033250304L;
    
    /**
     * Selected to introduce a formula instead of a number
     */
    private JMenuItem addFunctionMenuItem = null;
    
    
    /**
     * Creates the menu with the item 'Add Function', whose action goes to {@code newListener}.
     */
    public TableWithEventsContextualMenu(ActionListener newListener) {
        this(newListener, true);
    }
    
    
    /**
     * Creates the menu with the item 'Add Function', whose action goes to {@code newListener}. The item is added
     * whatever the value of {@code setAddFunction}, which is not used.
     */
    public TableWithEventsContextualMenu(ActionListener newListener, boolean setAddFunction) {
        super(newListener);
//		initialize(setAddFunction);
        initialize(true);
    }
    
    /**
     * Adds the item 'Add Function' if {@code setAddFunction} is true.
     */
    private void initialize(boolean setAddFunction) {

        if (setAddFunction) {
            add(getAddFunctionMenuItem());
        }
    }
    
    /**
     * Returns the item 'Add Function', creating it the first time.
     *
     * @return the 'Add Function' menu item.
     */
    private JMenuItem getAddFunctionMenuItem() {
        if (addFunctionMenuItem == null) {
            addFunctionMenuItem = new LocalizedMenuItem(MenuItemNames.ADD_FUNCTION,
                                                        ActionCommands.ADD_FUNCTION.getCommandName());
            addFunctionMenuItem.addActionListener(listener);
        }
        
        return addFunctionMenuItem;
        
        
    }


    
    /**
     * Returns the component that corresponds to an action command.
     *
     * @param actionCommand action command that identifies the component.
     *
     * @return the item 'Add Function' for its action command, or null for another command of {@link ActionCommands}.
     * @throws NullPointerException if {@code actionCommand} is not the name of any {@link ActionCommands}.
     */
    @Override public JComponent getJComponentActionCommand(String actionCommand) {
        return switch (ActionCommands.of(actionCommand)) {
            case ActionCommands.ADD_FUNCTION -> addFunctionMenuItem;
            default -> null;
        };
    }
    
}


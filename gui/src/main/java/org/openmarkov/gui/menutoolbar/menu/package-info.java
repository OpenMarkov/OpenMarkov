/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

/**
 * Menus of the main window: the menu bar and the contextual menus.
 *
 * <p>{@link MainMenu} is the menu bar. {@link ContextualMenuFactory} creates the contextual menus of a network
 * (background, node or link) and of a decision tree, which extend {@link ContextualMenu}. The options of every menu
 * are identified by the action commands of {@link org.openmarkov.gui.menutoolbar.common.ActionCommands}, through
 * which they are enabled and selected.
 */
package org.openmarkov.gui.menutoolbar.menu;

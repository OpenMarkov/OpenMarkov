/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

/**
 * The main window of OpenMarkov, with its tabs of networks and decision trees, and the handlers of its menus and
 * toolbars.
 *
 * <p>{@link MainGUI} is the window and {@link MainPanel} its content: the toolbars and one tab for each open network
 * or decision tree, each holding an {@link EditorPanel}. {@link MainPanelListenerAssistant} receives the actions of
 * the menus and toolbars and passes each one to the handler in charge of it, such as {@link NetworkFileHandler} for
 * opening and saving networks, or to the editor of the selected tab. {@link MainPanelMenuAssistant} enables, disables
 * and relabels the options of the menus and toolbars according to the selected tab.
 *
 * <p>The network editor is in {@link org.openmarkov.gui.window.edition.networkEditorPanel}, and the decision tree
 * editor in {@link org.openmarkov.gui.window.decisiontree}.
 */
package org.openmarkov.gui.window;

/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.window;

import org.jetbrains.annotations.Nullable;
import org.openmarkov.core.exception.ProbNetParserException;
import org.openmarkov.core.exception.UnrecoverableException;
import org.openmarkov.core.exception.WriterException;
import org.openmarkov.core.io.format.annotation.NoReaderForFileException;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.gui.configuration.GUIColors;
import org.openmarkov.gui.exception.CorruptNetworkFile;
import org.openmarkov.gui.menutoolbar.common.ActionCommands;
import org.openmarkov.gui.menutoolbar.common.MenuToolBarBasic;
import org.openmarkov.gui.menutoolbar.common.ZoomMenuToolBar;
import org.openmarkov.gui.menutoolbar.menu.ContextualMenuFactory;
import org.openmarkov.gui.menutoolbar.menu.MainMenu;
import org.openmarkov.gui.menutoolbar.toolbar.EditionToolBar;
import org.openmarkov.gui.menutoolbar.toolbar.InferenceToolBar;
import org.openmarkov.gui.menutoolbar.toolbar.StandardToolBar;
import org.openmarkov.gui.menutoolbar.toolbar.plugin.ToolbarManager;
import org.openmarkov.gui.window.decisiontree.DecisionTreeEditor;
import org.openmarkov.gui.window.edition.networkEditorPanel.NetworkEditorPanel;

import javax.swing.InputMap;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JSeparator;
import javax.swing.KeyStroke;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Insets;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * The content of the main window of OpenMarkov: the toolbars on top and, below them, one closable tab for each open
 * network and each decision tree. It also gives the window its menu bar. Each tab has a contextual menu (right click
 * on its title) to save its network and to close it or other tabs.
 *
 * @author jmendoza
 * @version 1.2 asaez	Added InferenceToolBar. Layout changed for having the
 * main and the secondary toolbar in the same line
 */
public class MainPanel extends JPanel {
    
    private static final long serialVersionUID = -7852474978327911654L;
    /**
     * Main menu.
     */
    private final MainMenu mainMenu;
    /**
     * Panel that contains the toolbars.
     */
    private JPanel toolBarPanel = null;
    /**
     * Standard toolbar.
     */
    private StandardToolBar standardToolBar = null;
    /**
     * Edition toolbar.
     */
    private EditionToolBar editionToolBar = null;
    /**
     * Inference toolbar.
     */
    private InferenceToolBar inferenceToolBar = null;
    /**
     * Object that supplies the contextual menus.
     */
    private ContextualMenuFactory contextualMenuFactory = null;
    /**
     * Object that assists this in the management of the menus and toolbars.
     */
    private MainPanelMenuAssistant mainPanelMenuAssistant = null;
    /**
     * Object that listens and manages the user's actions on the menus, contextual
     * menus and toolbars. This object also listens to the window events of the main frame.
     */
    private final MainPanelListenerAssistant mainPanelListenerAssistant;
    /**
     * The frame where this panel belongs to.
     */
    private final JFrame mainFrame;
    
    
    public final MainGUI mainGUI;
    
    public AutoScrollableTabbedPane getTabPanels() {
        return this.tabPanels;
    }
    
    public List<NetworkEditorPanel> getNetworkEditors() {
        return IntStream.range(0, this.tabPanels.getTabCount())
                        .mapToObj(this.tabPanels::getComponentAt)
                        .filter(NetworkEditorPanel.class::isInstance)
                        .map(NetworkEditorPanel.class::cast)
                        .toList();
    }
    
    
    /**
     * Networks tabs come from here.
     */
    private final AutoScrollableTabbedPane tabPanels;
    
    private final ToolbarManager toolbarManager;
    
    /**
     * Creates a new instance with a clear declared parent.
     *
     * @param mainGUI the parent Frame of the Main Panel
     */
    public MainPanel(MainGUI mainGUI) {
        this.setName("MainPanel");
        this.mainGUI = mainGUI;
        mainFrame = mainGUI;
        mainFrame.setName(mainGUI.getName());
        toolbarManager = new ToolbarManager(this);
        this.tabPanels = new AutoScrollableTabbedPane(new OMTabbedPane());
        
        //Movement for right and left.
        InputMap inputMap = this.tabPanels.getjTabbedPane()
                                          .getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT);
        inputMap.put(KeyStroke.getKeyStroke(
                KeyEvent.VK_RIGHT,
                InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK
        ), "navigateNext");
        inputMap.put(KeyStroke.getKeyStroke(
                KeyEvent.VK_LEFT,
                InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK
        ), "navigatePrevious");
        
        this.mainPanelListenerAssistant = new MainPanelListenerAssistant(this);
        this.mainMenu = new MainMenu(this, mainPanelListenerAssistant);
        
        this.tabPanels.getjTabbedPane().addChangeListener(e -> {
            var selectedComponent = this.tabPanels.getSelectedComponent();
            switch (selectedComponent) {
                case NetworkEditorPanel networkPanel -> {
                    this.getMainPanelMenuAssistant().updateOptionsNetworkDependent(networkPanel);
                    this.getInferenceToolBar().setCurrentEvidenceCaseName(networkPanel.getCurrentCase());
                    this.getMainPanelMenuAssistant().updateOptionsWindowSelected(true);
                    this.getMainPanelMenuAssistant().setOptionEnabled(ActionCommands.CLOSE_TAB, true);
                }
                case DecisionTreeEditor decisionTreeEditor -> {
                    this.getMainPanelMenuAssistant().updateOptionsWindowSelected(false);
                    this.getMainPanelMenuAssistant().updateOptionsDecisionTree(decisionTreeEditor);
                    this.getMainPanelMenuAssistant().setOptionEnabled(ActionCommands.CLOSE_TAB, true);
                }
                case null, default -> {
                }
            }
            this.mainMenu.reInitialize();
        });
        this.updateFor(null);
    }
    
    /**
     * Returns the network of the network editor in the selected tab of the main window, or {@code null} if there is
     * none (no tab is selected, or the selected tab shows a decision tree).
     */
    public static @Nullable ProbNet getCurrentProbNet() {
        NetworkEditorPanel currentNetworkEditorPanel = MainPanel.getCurrentNetworkEditorPanel();
        if (currentNetworkEditorPanel == null) {
            return null;
        }
        return currentNetworkEditorPanel.getProbNet();
    }
    
    /**
     * Returns the network editor in the selected tab of the main window, or {@code null} if there is none (no tab is
     * selected, or the selected tab shows a decision tree).
     */
    public static @Nullable NetworkEditorPanel getCurrentNetworkEditorPanel() {
        if (MainGUI.INSTANCE == null) {
            return null;
        }
        MainPanel panelInstance = MainGUI.INSTANCE.mainPanel;
        if (panelInstance == null) {
            return null;
        }
        MainPanelListenerAssistant listenerAssistant = panelInstance.getMainPanelListenerAssistant();
        if (listenerAssistant == null) {
            return null;
        }
        return listenerAssistant.getCurrentNetworkEditorPanel();
    }
    
    /**
     * Lays out the panel, with the toolbar panel on top and the tabs in the center, and gives it a size of at least
     * 600 by 500.
     */
    private void initialize() {
        this.getMainPanelListenerAssistant();
        this.getMainMenu();
        this.getContextualMenuFactory();
        this.setLayout(new BorderLayout());
        int previousWidth = this.getWidth();
        int previousHeight = this.getHeight();
        //Setting the dimensions to 0 causes a refresh when setting them back
        this.setSize(new Dimension(0, 0));
        this.setSize(new Dimension(Math.max(600, previousWidth), Math.max(500, previousHeight)));
        this.add(this.getToolBarPanel(), BorderLayout.NORTH);
        this.getMainPanelMenuAssistant();
        this.add(tabPanels.getjTabbedPane(), BorderLayout.CENTER);
    }
    
    /**
     * When this panel is added to a frame, gives the frame the main menu bar and makes the
     * {@link MainPanelListenerAssistant} listen to the window events of the frame.
     */
    @Override public void addNotify() {
        
        JFrame frame;
        
        super.addNotify();
        Component container = this.getTopLevelAncestor();
        if (container != null) {
            if (container instanceof JFrame) {
                frame = (JFrame) container;
                frame.setJMenuBar(this.getMainMenu());
                frame.addWindowListener(mainPanelListenerAssistant);
//            } else if (container instanceof JApplet) {
//                ((JApplet) container).setJMenuBar(this.getMainMenu());
            }
        }
        
    }
    
    public MainMenu getMainMenu() {
        return mainMenu;
    }
    
    ContextualMenuFactory getContextualMenuFactory() {
        
        if (contextualMenuFactory == null) {
            contextualMenuFactory = new ContextualMenuFactory(mainPanelListenerAssistant);
        }
        
        return contextualMenuFactory;
        
    }
    
    public JPanel getToolBarPanel() {
        if (toolBarPanel == null) {
            toolBarPanel = new JPanel();
				/* This way, the main toolbar and the secondary are in different lines
				toolBarPanel.setLayout(new BoxLayout(getToolBarPanel(),
					BoxLayout.Y_AXIS));
				toolBarPanel.add(getStandardToolBar());
				toolBarPanel.add(getEditionToolBar());
				*/
            // The toolbars share a row, and go on to the next one when they do not fit
            toolBarPanel.setLayout(new WrappingFlowLayout(FlowLayout.LEFT));
            toolBarPanel.add(this.getStandardToolBar());
            toolBarPanel.add(this.getEditionToolBar());
        }
        return toolBarPanel;
        
    }
    
    /**
     * Shows the toolbars that fit {@code currentNetworkEditorPanel}: the standard toolbar and, for a network editor,
     * also the edition or the inference toolbar, according to its working mode; then lays out the panel again.
     *
     * @param currentNetworkEditorPanel the editor of the selected tab, or {@code null} if no tab is open
     */
    public void updateFor(@Nullable EditorPanel currentNetworkEditorPanel) {
        var toolbars = switch (currentNetworkEditorPanel) {
            case DecisionTreeEditor _ -> List.of(getStandardToolBar());
            case NetworkEditorPanel networkEditorPanel -> switch (networkEditorPanel.getWorkingMode()) {
                case EDITION -> List.of(getStandardToolBar(), getEditionToolBar());
                case INFERENCE -> {
                    getInferenceToolBar().setExpansionThreshold(this.getMainPanelListenerAssistant().
                                                                    getCurrentNetworkEditorPanel()
                                                                    .getExpansionThreshold());
                    yield List.of(getStandardToolBar(), getInferenceToolBar());
                }
            };
            case null -> List.of(getStandardToolBar());
        };
        getToolBarPanel().removeAll();
        toolbars.forEach(toolBarPanel::add);
        toolbars.forEach(toolBarBasic -> toolBarBasic.updateFor(currentNetworkEditorPanel));
        initialize();
    }
    
    /**
     * This method sets the button for switching between Edition/inference to
     * the pertinent value (pressed or not)
     *
     * @param workingMode the working mode of the currently selected NetworkEditorPanel.
     *                    Depending on this value, the button will be set pressed or not.
     */
    public void changeWorkingModeButton(NetworkEditorPanel.WorkingMode workingMode) {
        this.getStandardToolBar().changeWorkingModeButton(workingMode);
    }
    
    public StandardToolBar getStandardToolBar() {
        
        if (standardToolBar == null) {
            standardToolBar = new StandardToolBar(mainPanelListenerAssistant);
        }
        
        return standardToolBar;
        
    }
    
    public EditionToolBar getEditionToolBar() {
        if (editionToolBar == null) {
            editionToolBar = new EditionToolBar(mainPanelListenerAssistant);
        }
        return editionToolBar;
        
    }
    
    public InferenceToolBar getInferenceToolBar() {
        if (inferenceToolBar == null) {
            inferenceToolBar = new InferenceToolBar(mainPanelListenerAssistant);
        }
        return inferenceToolBar;
    }
    
    public MainPanelMenuAssistant getMainPanelMenuAssistant() {
        
        if (mainPanelMenuAssistant == null) {
            mainPanelMenuAssistant = new MainPanelMenuAssistant(
                    new MenuToolBarBasic[]{mainMenu, standardToolBar, editionToolBar, this.getInferenceToolBar(),
                            contextualMenuFactory}, new ZoomMenuToolBar[]{standardToolBar}, this);
            mainPanelMenuAssistant.updateOptionsAllNetworkClosed();
        }
        
        return mainPanelMenuAssistant;
        
    }
    
    public MainPanelListenerAssistant getMainPanelListenerAssistant() {
        return mainPanelListenerAssistant;
    }
    
    public JFrame getMainFrame() {
        
        return mainFrame;
    }
    
    /**
     * Opens the network in the file {@code fileName}, as {@link #openNetworkSource} does.
     */
    public void openNetwork(String fileName) throws ProbNetParserException, IOException, NoReaderForFileException, CorruptNetworkFile {
        this.getMainPanelListenerAssistant().openNetwork(fileName);
    }
    
    /**
     * Opens the network of {@code source} (a file or an address) in a new tab and selects it. The tabs that already
     * show the same source are removed; if one of them has unsaved changes, the user is first asked whether to reload
     * the network, and nothing is done if not. Afterwards it warns about the problems found in the file, such as tables
     * left out or constraints of the network type that are not met.
     */
    public void openNetworkSource(NetworkEditorPanel.NetworkSource source) throws NoReaderForFileException, ProbNetParserException, IOException, CorruptNetworkFile {
        this.getMainPanelListenerAssistant().openNetworkSource(source);
    }
    
    public ToolbarManager getToolbarManager() {
        return toolbarManager;
    }
    
    private static class TabHeader extends JPanel {
        
        private final JLabel titleLabel;
        private final JButton closeButton;
        
        TabHeader(String title) {
            super(new FlowLayout());
            this.setFocusable(false);
            this.setOpaque(false);
            
            this.titleLabel = new JLabel(title);
            this.add(titleLabel);
            
            this.closeButton = new JButton("✖");
            closeButton.setFocusable(false);
            closeButton.setMargin(new Insets(0, 0, 0, 0));
            this.add(closeButton);
        }
    }
    
    /**
     * Removes the tab of {@code networkPanel} without asking to save its network.
     */
    public void forceClose(NetworkEditorPanel networkPanel) {
        this.tabPanels.remove(networkPanel);
    }
    
    /**
     * Adds a tab that shows {@code component}, with a button that closes it. The title is {@code title}, followed by a
     * number when another tab already has it. For a network editor, the title then follows the name of the network
     * without its extension, takes the attention color while the network has unsaved changes, and its tooltip says
     * where the network comes from.
     */
    public void addCloseableTab(String title, EditorPanel component) {
        var uniqueTitle = getUniqueTitle(title, null);
        this.tabPanels.addTab(uniqueTitle, component.getScrollPanel());
        
        TabHeader header = new TabHeader(uniqueTitle);
        header.closeButton.addActionListener(e -> component.close());
        this.tabPanels.setTabComponentAt(this.tabPanels.getTabCount() - 1, header);
        Component tabComponent = this.tabPanels.getTabComponentAt(this.tabPanels.getTabCount() - 1);
        
        if (component instanceof NetworkEditorPanel networkPanel) {
            Consumer<NetworkEditorPanel> reloadNamesAndColor = networkP -> {
                if (networkP.getModified()) {
                    header.titleLabel.setForeground(GUIColors.General.ATTENTION_TEXT.getColor());
                } else {
                    header.titleLabel.setForeground(null);
                }
                String name = networkPanel.getProbNet().getName();
                if (name.contains(".")) {
                    name = name.substring(0, name.lastIndexOf('.'));
                }
                String uniqueTitleOnChange = this.getUniqueTitle(name, Set.of(this.tabPanels.indexOfTabComponent(tabComponent)));
                header.titleLabel.setText(uniqueTitleOnChange);
                
                header.titleLabel.setToolTipText(switch (networkP.source()) {
                    case NetworkEditorPanel.NetworkSource.NoSource noSource -> "This network hasn't been saved yet.";
                    case NetworkEditorPanel.NetworkSource.SourceFile sourceFile ->
                            "This network is located at: " + sourceFile.file().getAbsolutePath();
                    case NetworkEditorPanel.NetworkSource.SourceURL sourceURL ->
                            "This network comes from: " + sourceURL.url();
                });
                networkP.getEditorPanel().updateName(uniqueTitleOnChange);
            };
            networkPanel.addOnModification(reloadNamesAndColor);
            reloadNamesAndColor.accept(networkPanel);
        }
        
        MouseListener onClick = new MouseListener() {
            @Override public void mouseClicked(MouseEvent e) {
            
            }
            
            @Override public void mousePressed(MouseEvent e) {
                MainPanel mainPanel = MainPanel.this;
                int tabIndex = mainPanel.tabPanels.indexOfTabComponent(tabComponent);
                switch (e.getButton()) {
                    //LEFT_CLICK
                    case 1 -> mainPanel.tabPanels.setSelectedIndex(tabIndex);
                    //RIGHT_CLICK
                    case 3 -> {
                        JPopupMenu tabContextMenu = new JPopupMenu();
                        
                        if (component instanceof NetworkEditorPanel networkPanel) {
                            JMenuItem saveButton = new JMenuItem("Save");
                            saveButton.addActionListener(e1 -> {
                                try {
                                    MainPanel.this.mainPanelListenerAssistant.saveNetwork(networkPanel);
                                } catch (WriterException ex) {
                                    throw new UnrecoverableException(ex);
                                }
                            });
                            tabContextMenu.add(saveButton);
                            JMenuItem saveAsButton = new JMenuItem("Save as");
                            saveAsButton.addActionListener(e1 -> {
                                try {
                                    MainPanel.this.mainPanelListenerAssistant.saveNetworkAs(networkPanel);
                                } catch (WriterException ex) {
                                    throw new UnrecoverableException(ex);
                                }
                            });
                            tabContextMenu.add(saveAsButton);
                            
                        }
                        
                        JMenuItem closeThisTab = new JMenuItem("Close this tab");
                        closeThisTab.addActionListener(e2 -> multiClose(List.of(tabIndex)));
                        tabContextMenu.add(closeThisTab);
                        
                        
                        tabContextMenu.add(new JSeparator());
                        JMenuItem closeAllTab = new JMenuItem("Close all tabs");
                        closeAllTab.addActionListener(e2 -> closeAllTabs());
                        tabContextMenu.add(closeAllTab);
                        
                        JMenuItem closeAllTabsButThis = new JMenuItem("Close all tabs but this");
                        closeAllTabsButThis.addActionListener(e2 -> multiClose(Stream.concat(
                                IntStream.range(0, tabIndex).boxed(),
                                IntStream.range(tabIndex + 1, MainPanel.this.tabPanels.getTabCount()).boxed()
                        ).toList()));
                        tabContextMenu.add(closeAllTabsButThis);
                        JMenuItem closeTabsToTheLeft = new JMenuItem("Close tabs to the left");
                        closeTabsToTheLeft.addActionListener(e2 -> {
                            multiClose(IntStream.range(0, tabIndex).boxed().toList());
                        });
                        tabContextMenu.add(closeTabsToTheLeft);
                        JMenuItem closeTabsToTheRight = new JMenuItem("Close tabs to the right");
                        closeTabsToTheRight.addActionListener(e2 -> {
                            multiClose(IntStream.range(tabIndex + 1, MainPanel.this.tabPanels.getTabCount())
                                                .boxed()
                                                .toList());
                        });
                        tabContextMenu.add(closeTabsToTheRight);
                        tabContextMenu.show(tabComponent, e.getX(), e.getY());
                    }
                }
            }
            
            @Override public void mouseReleased(MouseEvent e) {
            
            }
            
            @Override public void mouseEntered(MouseEvent e) {
            
            }
            
            @Override public void mouseExited(MouseEvent e) {
            
            }
        };
        tabComponent.addMouseListener(onClick);
        header.titleLabel.addMouseListener(onClick);
    }
    
    /**
     * Closes all the tabs as {@link #multiClose} does.
     *
     * @return {@code true} if all the tabs were closed; {@code false} if the user kept one open, for example by
     * cancelling the question about saving a modified network
     */
    public boolean closeAllTabs() {
        List<Integer> tabsToClose = IntStream.range(0, MainPanel.this.tabPanels.getTabCount())
                                             .boxed()
                                             .toList();
        var closedTabs = multiClose(tabsToClose);
        return tabsToClose.size() == closedTabs.size();
    }
    
    /**
     * Closes the tabs at {@code tabIndexesToClose}, from the last to the first, as their close buttons do, and stops at
     * the first one that is not closed. If all were closed and the tab selected before was not among them, selects
     * again the index it had.
     *
     * @return the indexes of the tabs closed
     */
    public ArrayList<Integer> multiClose(List<Integer> tabIndexesToClose) {
        tabIndexesToClose = tabIndexesToClose.stream().distinct().sorted(Comparator.reverseOrder()).toList();
        ArrayList<Integer> closedTabs = new ArrayList<>(tabIndexesToClose.size());
        int initialTab = MainPanel.this.tabPanels.getSelectedIndex();
        boolean initialTabClosed = false;
        for (int tabIndexToClose : tabIndexesToClose) {
            MainPanel.this.tabPanels.setSelectedIndex(tabIndexToClose);
            if (!((EditorPanel) MainPanel.this.tabPanels.getSelectedComponent()).close()) {
                return closedTabs;
            }
            closedTabs.add(tabIndexToClose);
            initialTabClosed = initialTabClosed || initialTab == tabIndexToClose;
        }
        if (!initialTabClosed) {
            MainPanel.this.tabPanels.setSelectedIndex(initialTab);
        }
        return closedTabs;
    }
    
    private String getUniqueTitle(String title, @Nullable Set<Integer> tabIndexesToSkip) {
        String uniqueTitle = title;
        IntStream indexes = IntStream.range(0, this.tabPanels.getTabCount());
        if (tabIndexesToSkip != null && !tabIndexesToSkip.isEmpty()) {
            indexes = indexes.filter(index -> !tabIndexesToSkip.contains(index));
        }
        var presentNames = indexes
                .mapToObj(index -> ((TabHeader) this.tabPanels.getTabComponentAt(index)).titleLabel.getText())
                .collect(Collectors.toSet());
        int appendedIndex = 2;
        while (presentNames.contains(uniqueTitle)) {
            uniqueTitle = title + " (" + appendedIndex + ")";
            appendedIndex++;
        }
        return uniqueTitle;
    }
    
    
}
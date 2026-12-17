/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.window;

import org.apache.commons.io.FilenameUtils;
import org.jetbrains.annotations.Nullable;
import org.openmarkov.core.exception.CannotNormalizePotentialException;
import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.exception.EmptyDatabaseException;
import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.exception.ParsingSourceException;
import org.openmarkov.core.exception.ProbNetParserException;
import org.openmarkov.core.exception.ThereIsNoPotentialInNodeException;
import org.openmarkov.core.exception.UnrecoverableException;
import org.openmarkov.core.exception.WriterException;
import org.openmarkov.core.io.ProbNetInfo;
import org.openmarkov.core.io.ProbNetReader;
import org.openmarkov.core.io.ProbNetWriter;
import org.openmarkov.core.io.database.CaseDatabaseReader;
import org.openmarkov.core.io.database.plugin.CaseDatabaseManager;
import org.openmarkov.core.io.exception.NoReaderForExtension;
import org.openmarkov.core.io.format.annotation.FormatManager;
import org.openmarkov.core.io.format.annotation.NoReaderForFileException;
import org.openmarkov.core.localize.StringDatabase;
import org.openmarkov.core.logging.OpenMarkovLogger;
import org.openmarkov.core.model.database.CaseDatabase;
import org.openmarkov.core.model.network.Criterion;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.NetworkCurrency;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.constraint.OnlyChanceNodes;
import org.openmarkov.core.model.network.potential.ColumnsThatDoNotAddUpToOne;
import org.openmarkov.core.model.network.potential.DistributionsOfAColumn;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDPotential;
import org.openmarkov.core.model.network.potential.treeadd.TreeProblem;
import org.openmarkov.gui.configuration.LastOpenFiles;
import org.openmarkov.gui.configuration.StartupAction;
import org.openmarkov.gui.configuration.UserPreferences;
import org.openmarkov.gui.dialog.common.CommentHTMLScrollPane;
import org.openmarkov.gui.dialog.common.CommonOptions;
import org.openmarkov.gui.dialog.common.OkCancelDialog;
import org.openmarkov.gui.dialog.common.OptionDialog;
import org.openmarkov.gui.dialog.io.CaseDatabaseLoading;
import org.openmarkov.gui.dialog.io.DBReaderOMFileChooser;
import org.openmarkov.gui.dialog.io.FileFilterByExtension;
import org.openmarkov.gui.dialog.io.NetsIO;
import org.openmarkov.gui.dialog.io.NetworkOMFileChooser;
import org.openmarkov.gui.dialog.io.OMFileChooser;
import org.openmarkov.gui.dialog.io.URLNetworkChooserDialog;
import org.openmarkov.gui.dialog.network.NetworkPropertiesDialog;
import org.openmarkov.gui.exception.CorruptNetworkFile;
import org.openmarkov.gui.exception.NotEnoughMemoryException;
import org.openmarkov.gui.window.edition.networkEditorPanel.NetworkEditorPanel;
import org.openmarkov.io.probmodel.reader.PGMXReader;
import org.openmarkov.io.probmodel.reader.RelevancesThatAreNotNumbers;
import org.openmarkov.io.probmodel.reader.RestrictionsThatAreNotZeroOrOne;
import org.openmarkov.io.probmodel.reader.TablesAFileLeavesOut;
import org.openmarkov.io.probmodel.writer.PGMXWriter_1_0;
import org.openmarkov.java.swing.ComponentUtilities;

import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.net.URL;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Handles all file I/O operations: open, save, close, backup, evidence, and network creation.
 * It is reached through {@link MainPanelListenerAssistant}.
 *
 * @author Manuel Arias
 */
public class NetworkFileHandler {
    
    private final MainPanel mainPanel;
    private final List<NetworkEditorPanel> networkPanels;
    private final StringDatabase stringDatabase;
    
    NetworkFileHandler(MainPanel mainPanel, List<NetworkEditorPanel> networkPanels, StringDatabase stringDatabase) {
        this.mainPanel = mainPanel;
        this.networkPanels = networkPanels;
        this.stringDatabase = stringDatabase;
    }
    
    // ── Network creation ──────────────────────────────────────────
    
    /**
     * Asks the user for the properties of a new network and, if the user accepts, opens it in a new tab. A network that
     * admits decisions and has no decision criteria gets one default criterion.
     */
    public void createNewNetwork() {
        ProbNet newNetwork = new ProbNet();
        newNetwork.setName("New network");
        NetworkCurrency.forANewNetwork(UserPreferences.NEW_NETWORKS_CURRENCY.get()).giveToANewNetwork(newNetwork);
        NetworkPropertiesDialog dialogProperties = new NetworkPropertiesDialog(ComponentUtilities.getOwner(mainPanel), newNetwork, false);
        if (dialogProperties.showProperties() != OkCancelDialog.ChosenOption.Ok) {
            return;
        }
        newNetwork = dialogProperties.getProbNet();
        
        if (!newNetwork.hasConstraintOfClass(OnlyChanceNodes.class) && (
                newNetwork.getDecisionCriteria() == null || newNetwork.getDecisionCriteria().isEmpty()
        )) {
            List<Criterion> criteria = new ArrayList<>();
            criteria.add(new Criterion());
            newNetwork.setDecisionCriteria(criteria);
        }
        String networkName = stringDatabase.getString("InternalFrame.Title");
        newNetwork.setName(networkName);
        newNetwork.getPNESupport().setWithUndo(true);
        newNetwork.getPNESupport().removeDoneEdits();
        networkPanels.add(this.createNewFrame(newNetwork, null));
        newNetwork.getPNESupport().addListener(mainPanel.getMainPanelMenuAssistant());
    }
    
    /**
     * Opens {@code probNet} in a new tab, selects it and updates the menus for it; {@code networkFile}, if not
     * {@code null}, is the file the network comes from. It does not add the editor to {@link #getNetworkEditorPanels()}.
     *
     * @return the editor of the new tab
     */
    NetworkEditorPanel createNewFrame(ProbNet probNet, String networkFile) {
        probNet.getPNESupport().setWithUndo(true);
        NetworkEditorPanel networkPanel = new NetworkEditorPanel(probNet, mainPanel);
        if (networkFile != null) {
            networkPanel.setSource(new NetworkEditorPanel.NetworkSource.SourceFile(new File(networkFile)));
        }
        probNet.getPNESupport().addListener(mainPanel.getMainPanelMenuAssistant());
        mainPanel.addCloseableTab(probNet.getName(), networkPanel);
        mainPanel.getTabPanels().setSelectedComponent(networkPanel);
        networkPanel.setContextualMenuFactory(mainPanel.getContextualMenuFactory());
        networkPanel.getEditorPanel().getVisualNetwork().addSelectionListener(mainPanel.getMainPanelMenuAssistant());
        mainPanel.getMainPanelMenuAssistant().updateOptionsNewNetworkOpen();
        mainPanel.getMainPanelMenuAssistant().updateOptionsNetworkDependent(networkPanel);
        mainPanel.getInferenceToolBar().setCurrentEvidenceCaseName(networkPanel.getCurrentCase());
        networkPanel.requestFocusInWindow();
        return networkPanel;
    }
    
    // ── Open ──────────────────────────────────────────────────────
    
    /**
     * Asks the user for one or more network files and opens each of them; an error in one file is passed to the
     * handler of uncaught exceptions of the thread, and the rest are still opened.
     */
    void requestAndOpenNetwork() {
        for (var file : this.requestNetworkFilesToOpen()) {
            try {
                openNetworkSource(new NetworkEditorPanel.NetworkSource.SourceFile(new File(file)));
            } catch (ProbNetParserException | IOException | NoReaderForFileException | CorruptNetworkFile ex) {
                Thread.currentThread().getUncaughtExceptionHandler().uncaughtException(Thread.currentThread(), ex);
            }
        }
    }
    
    void openNetwork(ProbNet probNet) {
        NetworkEditorPanel newNetworkEditorPanel = this.createNewFrame(probNet, null);
        networkPanels.add(newNetworkEditorPanel);
    }
    
    void openNetwork(@Nullable String fileName) throws NoReaderForFileException, ProbNetParserException, IOException, CorruptNetworkFile {
        openNetworkSource(new NetworkEditorPanel.NetworkSource.SourceFile(new File(fileName)));
    }
    
    /**
     * Asks the user for the address of a network and opens it; does nothing if the user cancels.
     */
    void openNetworkURL() throws NoReaderForFileException, ProbNetParserException, IOException, CorruptNetworkFile {
        URL url = this.requestURLFileToOpen();
        if (url == null) {
            return;
        }
        openNetworkSource(new NetworkEditorPanel.NetworkSource.SourceURL(url));
    }
    
    /**
     * Opens the network of {@code source} as {@link MainPanel#openNetworkSource} says. If the file holds evidence cases,
     * the first one becomes the pre-resolution evidence of the editor and the others its evidence cases. A file or an
     * address becomes the most recent network of the File menu.
     */
    public void openNetworkSource(NetworkEditorPanel.NetworkSource source) throws NoReaderForFileException, ProbNetParserException, IOException, CorruptNetworkFile {
        ProbNetInfo probNetInfo = switch (source) {
            case NetworkEditorPanel.NetworkSource.SourceFile sourceFile ->
                    NetsIO.openNetworkFile(sourceFile.file().getAbsolutePath());
            case NetworkEditorPanel.NetworkSource.SourceURL sourceURL -> NetsIO.openNetworkURL(sourceURL.url());
            case NetworkEditorPanel.NetworkSource.NoSource noSource ->
                    new ProbNetInfo(new ProbNet(), new ArrayList<>(), new PGMXReader(), new PGMXWriter_1_0());
        };
        ProbNet netReadFrom = probNetInfo.probNet();
        netReadFrom.getPNESupport().addListener(mainPanel.getMainPanelMenuAssistant());
        netReadFrom.getPNESupport().setWithUndo(true);
        netReadFrom.setName((switch (source) {
            case NetworkEditorPanel.NetworkSource.SourceFile sourceFile -> sourceFile.file().getName();
            // The reader names it after the address that has the file, which may not be the one written
            case NetworkEditorPanel.NetworkSource.SourceURL sourceURL -> netReadFrom.getName();
            case NetworkEditorPanel.NetworkSource.NoSource noSource -> "Untitled";
        }));
        String networkFile = switch (source) {
            case NetworkEditorPanel.NetworkSource.SourceFile sourceFile -> sourceFile.file().getAbsolutePath();
            case NetworkEditorPanel.NetworkSource.SourceURL sourceURL -> sourceURL.url().getFile();
            case NetworkEditorPanel.NetworkSource.NoSource noSource -> null;
        };
        var networksMatchingThisOne = mainPanel.getNetworkEditors()
                                               .stream()
                                               .filter(editor -> editor.source().isSpecific() && editor.source()
                                                                                                       .equals(source))
                                               .toList();
        var anyOfTheNetworksIsModified = networksMatchingThisOne.stream().anyMatch(NetworkEditorPanel::getModified);
        
        if (!networksMatchingThisOne.isEmpty() && anyOfTheNetworksIsModified) {
            OptionDialog<CommonOptions.YesNo> dialog = new OptionDialog<>(MainGUI.INSTANCE,
                                                                          "Network already opened",
                                                                          "<html>The network " + networkFile + " is already open, do you want to reload it?<br><br>This will cause you to lose all of your changes done to the network.</html>",
                                                                          CommonOptions.YesNo.class);
            if (dialog.request(CommonOptions.YesNo.NO) != CommonOptions.YesNo.YES) {
                return;
            }
        }
        networksMatchingThisOne.forEach(networkEditor -> mainPanel.getTabPanels().remove(networkEditor));
        NetworkEditorPanel networkPanel = this.createNewFrame(netReadFrom, networkFile);
        networkPanel.setSource(source);
        networkPanel.setWriter(probNetInfo.writer());
        networkPanel.setReader(probNetInfo.reader());
        List<EvidenceCase> evidence = probNetInfo.evidence();
        if (evidence != null && !evidence.isEmpty()) {
            EvidenceCase preResolutionEvidence = evidence.getFirst();
            evidence.removeFirst();
            networkPanel.getEditorPanel().getEvidenceManager().setEvidence(preResolutionEvidence, evidence);
        }
        networkPanels.add(networkPanel);
        switch (source) {
            case NetworkEditorPanel.NetworkSource.SourceFile sourceFile -> {
                LastOpenFiles.setLastSource(source);
                getDirectoryFileName(sourceFile.file().getAbsolutePath());
                UserPreferences.LATEST_OPEN_DIRECTORY.set(sourceFile.file().getAbsoluteFile());
            }
            case NetworkEditorPanel.NetworkSource.SourceURL sourceURL -> {
                LastOpenFiles.setLastSource(source);
            }
            case NetworkEditorPanel.NetworkSource.NoSource noSource -> {
            }
        }
        OpenMarkovLogger.LOGGER.debug(stringDatabase.getString("NetworkLoaded.Text"));
        mainPanel.getMainMenu().rechargeFileMenu();
        
        if (source.isSpecific()) {
            List<String> schemaProblems = FormatManager.getInstance().schemaProblems(switch (source) {
                case NetworkEditorPanel.NetworkSource.SourceFile sourceFile -> sourceFile.file().toURI().toURL();
                case NetworkEditorPanel.NetworkSource.SourceURL sourceURL -> sourceURL.finalUrl();
                case NetworkEditorPanel.NetworkSource.NoSource noSource -> null;
            });
            if (!schemaProblems.isEmpty()) {
                this.showColumns(netReadFrom, schemaProblems, "FileDoesNotFollowTheSchema");
            }
        }
        List<String> tablesLeftOut = switch (source) {
            case NetworkEditorPanel.NetworkSource.SourceFile sourceFile ->
                    TablesAFileLeavesOut.in(sourceFile.file().toURI().toURL());
            case NetworkEditorPanel.NetworkSource.SourceURL sourceURL -> TablesAFileLeavesOut.in(sourceURL.url());
            case NetworkEditorPanel.NetworkSource.NoSource noSource -> List.<String>of();
        };
        if (!tablesLeftOut.isEmpty()) {
            this.showColumns(netReadFrom, tablesLeftOut, "TablesLeftOutOfTheFile");
        }
        List<String> wrongRelevances = switch (source) {
            case NetworkEditorPanel.NetworkSource.SourceFile sourceFile ->
                    RelevancesThatAreNotNumbers.in(sourceFile.file().toURI().toURL());
            case NetworkEditorPanel.NetworkSource.SourceURL sourceURL -> RelevancesThatAreNotNumbers.in(sourceURL.url());
            case NetworkEditorPanel.NetworkSource.NoSource noSource -> List.<String>of();
        };
        if (!wrongRelevances.isEmpty()) {
            this.showColumns(netReadFrom, wrongRelevances, "RelevancesThatAreNotNumbers");
        }
        List<String> wrongRestrictions = switch (source) {
            case NetworkEditorPanel.NetworkSource.SourceFile sourceFile ->
                    RestrictionsThatAreNotZeroOrOne.in(sourceFile.file().toURI().toURL());
            case NetworkEditorPanel.NetworkSource.SourceURL sourceURL -> RestrictionsThatAreNotZeroOrOne.in(sourceURL.url());
            case NetworkEditorPanel.NetworkSource.NoSource noSource -> List.<String>of();
        };
        if (!wrongRestrictions.isEmpty()) {
            this.showColumns(netReadFrom, wrongRestrictions, "RestrictionsThatAreNotZeroOrOne");
        }
        List<String> wrongColumns = ColumnsThatDoNotAddUpToOne.in(netReadFrom);
        if (!wrongColumns.isEmpty()) {
            this.showColumns(netReadFrom, wrongColumns, "ColumnsDoNotAddUpToOne");
        }
        List<String> wrongDistributions = DistributionsOfAColumn.wrongIn(netReadFrom);
        if (!wrongDistributions.isEmpty()) {
            this.showColumns(netReadFrom, wrongDistributions, "DistributionsCannotGoTogether");
        }
        List<String> statesWithoutABranch = warningsOfTheTreesOf(netReadFrom);
        if (!statesWithoutABranch.isEmpty()) {
            this.showColumns(netReadFrom, statesWithoutABranch, "TreesWithStatesWithoutABranch");
        }
        // A file may hold a network that breaks the constraints of its type, a cycle in a Bayesian network say. It
        // opens, so that it can be corrected, with a warning (error 37 of the pending list)
        List<String> violations = constraintsNotMet(netReadFrom);
        if (!violations.isEmpty()) {
            this.showColumns(netReadFrom, violations, "ConstraintsNotMet");
        }
        if (netReadFrom.getShowCommentWhenOpening()) {
            this.showNetworkComment(netReadFrom);
        }
    }
    
    /** The problems of the trees of the network that only warn, a line for each, after the name of its node. */
    static List<String> warningsOfTheTreesOf(ProbNet probNet) {
        List<String> warnings = new ArrayList<>();
        for (Potential potential : probNet.getPotentials()) {
            for (TreeADDPotential tree : TreeADDPotential.treesIn(potential)) {
                for (TreeProblem problem : tree.problems()) {
                    if (problem.onlyWarns()) {
                        warnings.add(potential.getVariables().getFirst().getName() + ": " + problem);
                    }
                }
            }
        }
        return warnings;
    }
    
    /** What the network does not meet of the constraints of its type, a paragraph for each breach. */
    static List<String> constraintsNotMet(ProbNet probNet) {
        return probNet.getConstraintViolations().stream().map(violation -> violation.toString() + "\n").toList();
    }
    
    /** Warns about some lines on a network, with the title and the text that the messages have under a key. */
    private void showColumns(ProbNet probNet, List<String> wrongColumns, String messageKey) {
        JTextArea columns = new JTextArea(String.join("\n", wrongColumns));
        columns.setEditable(false);
        columns.setLineWrap(true);
        columns.setWrapStyleWord(true);
        JScrollPane scrollPane = new JScrollPane(columns);
        scrollPane.setPreferredSize(new Dimension(600, 250));
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.add(new JLabel("<html><body style='width: 450px'>"
                                     + stringDatabase.getFormattedString(messageKey + ".Text", probNet.getName())
                                     + "</body></html>"),
                  BorderLayout.NORTH);
        panel.add(scrollPane, BorderLayout.CENTER);
        JOptionPane.showMessageDialog(ComponentUtilities.getOwner(mainPanel), panel,
                                      stringDatabase.getString(messageKey + ".Title"),
                                      JOptionPane.WARNING_MESSAGE);
    }
    
    private void showNetworkComment(ProbNet probNet) {
        CommentHTMLScrollPane commentPane = new CommentHTMLScrollPane();
        commentPane.setEditable(false);
        commentPane.setCommentHTMLTextPaneText(probNet.getComment());
        commentPane.setPreferredSize(new Dimension(500, 300));
        JOptionPane networkMessagePane = new JOptionPane(commentPane, JOptionPane.INFORMATION_MESSAGE);
        JDialog networkMessageDialog = networkMessagePane.createDialog(ComponentUtilities.getOwner(mainPanel),
                                                                       stringDatabase.getString("NetworkCommentWindow.Title"));
        networkMessageDialog.setResizable(true);
        networkMessageDialog.setMinimumSize(new Dimension(500, 300));
        networkMessageDialog.setVisible(true);
    }
    
    // ── Save ──────────────────────────────────────────────────────
    
    /** Does what {@link MainPanelListenerAssistant#saveNetwork} says. */
    boolean saveNetwork(NetworkEditorPanel networkPanel) throws WriterException {
        String fileName = switch (networkPanel.source()) {
            case NetworkEditorPanel.NetworkSource.SourceFile sourceFile -> sourceFile.file().getAbsolutePath();
            case NetworkEditorPanel.NetworkSource.SourceURL _, NetworkEditorPanel.NetworkSource.NoSource _ -> null;
        };
        if (fileName != null) {
            this.createBackUpNetworkFile(fileName, toBakExtension(fileName));
        }
        return (fileName != null && networkPanel.getWriter() != null)
                ? this.saveNetworkActions(networkPanel, fileName)
                : this.saveNetworkAs(networkPanel);
    }
    
    /** Does what {@link MainPanelListenerAssistant#saveNetworkAs} says. */
    boolean saveNetworkAs(NetworkEditorPanel networkPanel) throws WriterException {
        ArrayList<Object> fileNameAndFormat = this.requestNetworkFileAndFormatToSave(networkPanel);
        String fileName = (String) fileNameAndFormat.get(0);
        if (fileName == null) {
            return false;
        }
        String fileFormat = (String) fileNameAndFormat.get(1);
        // If the network cannot be saved in that format, the tab keeps its file and its format
        ProbNetWriter previousWriter = networkPanel.getWriter();
        ProbNetReader previousReader = networkPanel.getReader();
        var formatInfo = FormatManager.info((Class<?>) fileNameAndFormat.get(2));
        networkPanel.setWriter(
                FormatManager.writersInstances()
                             .filter(probNetWriter -> FormatManager.formatEquals(formatInfo, FormatManager.info(probNetWriter)))
                             .findFirst()
                             .orElse(null));
        networkPanel.setReader(
                FormatManager.readersInstances()
                             .filter(probNetReader -> FormatManager.formatEquals(formatInfo, FormatManager.info(probNetReader)))
                             .findFirst()
                             .orElse(null));
        try {
            return this.saveNetworkActions(networkPanel, fileName, fileFormat);
        } catch (WriterException notSaved) {
            networkPanel.setWriter(previousWriter);
            networkPanel.setReader(previousReader);
            throw notSaved;
        }
    }
    
    /**
     * Saves the network of {@code networkPanel} as {@link #saveNetwork} does and, unless the user cancelled, closes the
     * network of the selected tab and opens again the file just saved.
     */
    void saveOpenNetwork(NetworkEditorPanel networkPanel) throws ProbNetParserException, IOException, NoReaderForFileException, CorruptNetworkFile, WriterException {
        String fileName = switch (networkPanel.source()) {
            case NetworkEditorPanel.NetworkSource.SourceFile sourceFile -> sourceFile.file().getAbsolutePath();
            case NetworkEditorPanel.NetworkSource.SourceURL _, NetworkEditorPanel.NetworkSource.NoSource _ -> null;
        };
        if (fileName != null) {
            this.createBackUpNetworkFile(fileName, toBakExtension(fileName));
        }
        // Without a file, saving asks where; if the user does not choose, there is nothing to reopen
        if (!this.saveNetwork(networkPanel)) {
            return;
        }
        var source = (NetworkEditorPanel.NetworkSource.SourceFile) networkPanel.source();
        this.closeCurrentNetwork();
        this.openNetworkSource(source);
    }
    
    /**
     * Writes the network of {@code networkPanel} into {@code fileName} with the writer of the editor, and makes that
     * file the source of the editor and the most recent network; {@code fileFormat} is not used.
     */
    private boolean saveNetworkActions(NetworkEditorPanel networkPanel, String fileName, String fileFormat) throws WriterException {
        OpenMarkovLogger.LOGGER.debug(stringDatabase.getString("SavingNetwork.Text") + " " + fileName);
        NetsIO.saveNetworkFile(networkPanel, fileName);
        networkPanel.onSave();
        NetworkEditorPanel.NetworkSource.SourceFile sourceFile = new NetworkEditorPanel.NetworkSource.SourceFile(new File(fileName));
        networkPanel.setSource(sourceFile);
        networkPanel.getProbNet().setName(sourceFile.file().getName());
        
        mainPanel.getMainPanelMenuAssistant().updateOptionsNetworkSaved();
        LastOpenFiles.setLastSource(sourceFile);
        UserPreferences.LATEST_SAVED_DIRECTORY.set(new File(fileName).getAbsoluteFile());
        OpenMarkovLogger.LOGGER.debug(stringDatabase.getString("NetworkSaved.Text"));
        mainPanel.getMainMenu().rechargeFileMenu();
        return true;
    }
    
    private boolean saveNetworkActions(NetworkEditorPanel networkPanel, String fileName) throws WriterException {
        String fileFormat = UserPreferences.LATEST_NETWORK_FORMAT.get();
        return this.saveNetworkActions(networkPanel, fileName, fileFormat);
    }
    
    /** Copies the file {@code fileName} into {@code newFileName}; if that fails, only logs an error. */
    private void createBackUpNetworkFile(String fileName, String newFileName) {
        File inFile = new File(fileName);
        File outFile = new File(newFileName);
        try (
                FileInputStream in = new FileInputStream(inFile);
                FileOutputStream out = new FileOutputStream(outFile);
        ) {
            while (true) {
                int c = in.read();
                if (c == -1) break;
                out.write(c);
            }
        } catch (IOException e) {
            OpenMarkovLogger.LOGGER.error(stringDatabase.getString("NetworkBackupError.Text"));
        }
    }
    
    /**
     * Returns {@code nameFile} with the part from its last dot replaced by {@code .bak}, or with {@code .bak} added if
     * it has no dot after its first character.
     */
    private static String toBakExtension(String nameFile) {
        String newName;
        int index = nameFile.lastIndexOf('.');
        if (index > 0) {
            newName = nameFile.substring(0, index);
        } else
            newName = nameFile;
        return newName + ".bak";
    }
    
    // ── Close ─────────────────────────────────────────────────────
    
    /**
     * Closes the selected tab. For a network, first asks the user whether to save its unsaved changes, and leaves the
     * tab open if the user cancels; another tab is removed at once.
     */
    void closeCurrentTab() throws WriterException {
        var selectedComponent = mainPanel.getTabPanels().getSelectedComponent();
        switch (selectedComponent) {
            case NetworkEditorPanel networkPanel -> this.closeCurrentNetwork();
            case null -> {
            }
            default -> mainPanel.getTabPanels().remove(selectedComponent);
        }
    }
    
    private boolean closeCurrentNetwork() throws WriterException {
        return this.closeNetwork(this.getCurrentNetworkEditorPanel());
    }
    
    private boolean closeNetwork(NetworkEditorPanel currentNetworkEditorPanel) throws WriterException {
        if (currentNetworkEditorPanel == null) {
            return true;
        }
        boolean canClose = this.networkCanBeClosed(currentNetworkEditorPanel);
        if (canClose) {
            mainPanel.getTabPanels().remove(currentNetworkEditorPanel);
            if (networkPanels.isEmpty()) {
                mainPanel.getMainPanelMenuAssistant().updateOptionsAllNetworkClosed();
                
                mainPanel.updateFor(mainPanel.getMainPanelMenuAssistant().getCurrentNetworkEditorPanel());
            }
        }
        return canClose;
    }
    
    /** Does what {@link MainPanelListenerAssistant#networkCanBeClosed} says. */
    boolean networkCanBeClosed(NetworkEditorPanel networkPanel) throws WriterException {
        boolean canClose = requestUserToSaveNetworkIfNeccesary(networkPanel);
        if (canClose) {
            networkPanels.remove(networkPanel);
        }
        return canClose;
    }
    
    public boolean requestUserToSaveNetworkIfNeccesary(NetworkEditorPanel networkPanel) throws WriterException {
        if(!networkPanel.getModified()){
            return true;
        }
        String title = StringDatabase.getUniqueInstance()
                                     .getFormattedString("NetworkNotSaved.Title", networkPanel.getProbNet()
                                                                                              .getName());
        String message = StringDatabase.getUniqueInstance()
                                       .getFormattedString("NetworkNotSaved.Text", networkPanel.getProbNet()
                                                                                               .getName());
        
        OptionDialog<CommonOptions.YesNoCancel> dialog = new OptionDialog<>(MainGUI.INSTANCE, title, message, CommonOptions.YesNoCancel.class);
        return switch (dialog.request(CommonOptions.YesNoCancel.CANCEL)) {
            case CommonOptions.YesNoCancel.YES -> this.saveNetwork(networkPanel);
            case CommonOptions.YesNoCancel.NO -> true;
            case CommonOptions.YesNoCancel.CANCEL -> false;
        };
    }
    
    /**
     * Closes all the tabs, asking the user whether to save each network with unsaved changes, and ends the program. If
     * the user keeps a tab open, the program goes on. When the user chose to restore the last session at startup, the
     * files and addresses of the networks that were open are saved for the next start.
     */
    void closeApplication() throws WriterException {
        var editors = this.mainPanel.getNetworkEditors();
        if (this.mainPanel.closeAllTabs()) {
            if (UserPreferences.STARTUP_ACTIONS.get().contains(StartupAction.RESTORE_LAST_SESSION)) {
                var sources = editors.stream()
                                     .map(NetworkEditorPanel::source)
                                     .filter(s -> s.getClass() != NetworkEditorPanel.NetworkSource.NoSource.class)
                                     .toList();
                UserPreferences.LAST_SESSION_NETWORK_FILES.set(new ArrayList<>(sources));
            }
            System.exit(0);
        }
    }
    
    // ── Evidence ──────────────────────────────────────────────────
    
    /**
     * Asks the user for a case database and adds, to the evidence cases of {@code currentNetworkEditorPanel}, one case
     * for each row that gives some finding; then tells the user which columns, values and rows were left out.
     */
    void loadEvidence(NetworkEditorPanel currentNetworkEditorPanel) throws NotEvaluableNetworkException, NonProjectablePotentialException, NotEnoughMemoryException, IncompatibleEvidenceException, ParsingSourceException, IOException, EmptyDatabaseException, ConstraintViolatedException, CannotNormalizePotentialException, ThereIsNoPotentialInNodeException {
        OMFileChooser evidenceOMFileChooser = new DBReaderOMFileChooser(false);
        evidenceOMFileChooser.setDialogTitle(stringDatabase.getString("LoadEvidence.Title"));
        String lastFileFilter = UserPreferences.LATEST_LOADED_EVIDENCE_FORMAT.get();
        evidenceOMFileChooser.setFileFilter(lastFileFilter);
        if ((evidenceOMFileChooser.showOpenDialog(ComponentUtilities.getOwner(mainPanel)) == JFileChooser.APPROVE_OPTION)) {
            OpenMarkovLogger.LOGGER.debug("Load evidence file " + evidenceOMFileChooser.getSelectedFile().getAbsolutePath());
            CaseDatabaseManager caseDbManager = new CaseDatabaseManager();
            CaseDatabaseReader caseDbReader;
            try {
                caseDbReader = caseDbManager
                        .getReader(FilenameUtils.getExtension(evidenceOMFileChooser.getSelectedFile().getName()));
            } catch (NoReaderForExtension e) {
                throw new UnrecoverableException(e);
            }
            ProbNet currentNet = currentNetworkEditorPanel.getProbNet();
            CaseDatabase caseDatabase = CaseDatabaseLoading.load(ComponentUtilities.getOwner(mainPanel), caseDbReader,
                                                                 evidenceOMFileChooser.getSelectedFile());
            if (caseDatabase == null) {
                // The file starts with a byte order mark, and the user did not want it removed
                return;
            }
            EvidenceOfADatabase evidence = EvidenceOfADatabase.of(currentNet, caseDatabase);
            for (EvidenceCase newEvidenceCase : evidence.cases()) {
                currentNetworkEditorPanel.getEditorPanel().getEvidenceManager().addNewEvidenceCase(newEvidenceCase);
            }
            if (!evidence.leftOut().isEmpty()) {
                this.showColumns(currentNet, evidence.leftOut(),
                                 evidence.cases().isEmpty() ? "NoEvidenceLoaded" : "EvidenceLeftOut");
            }
            UserPreferences.LATEST_LOADED_EVIDENCE_FORMAT.set(((FileFilterByExtension<?>) evidenceOMFileChooser.getFileFilter()).getExtensions()
                                                                                                                                .getFirst());
            UserPreferences.LATEST_OPEN_DIRECTORY.set(evidenceOMFileChooser.getSelectedFile());
        }
    }
    
    /**
     * Asks the user for a file to save the evidence cases of {@code currentNetworkEditorPanel} in; it writes nothing
     * to that file.
     */
    void saveEvidence(NetworkEditorPanel currentNetworkEditorPanel) {
        List<EvidenceCase> evidence = currentNetworkEditorPanel.getEditorPanel().getEvidenceManager().getEvidence();
        evidence.add(0, currentNetworkEditorPanel.getEditorPanel().getEvidenceManager().getPreResolutionEvidence());
        OMFileChooser omFileChooser = new OMFileChooser();
        File currentDirectory = UserPreferences.LATEST_OPEN_DIRECTORY.get();
        omFileChooser.setCurrentDirectory(currentDirectory);
        String suggestedFileName = currentNetworkEditorPanel.getProbNet().getName();
        omFileChooser.setSelectedFile(new File(suggestedFileName));
        omFileChooser.setAcceptAllFileFilterUsed(false);
        if (omFileChooser.showSaveDialog(ComponentUtilities.getOwner(mainPanel)) == JFileChooser.APPROVE_OPTION) {
            OpenMarkovLogger.LOGGER.debug("Save evidence file " + omFileChooser.getSelectedFile().getAbsolutePath());
        }
    }
    
    // ── File chooser dialogs ──────────────────────────────────────
    
    private List<String> requestNetworkFilesToOpen() {
        NetworkOMFileChooser fileChooser = new NetworkOMFileChooser();
        fileChooser.setDialogTitle(stringDatabase.getString("OpenNetwork.Title"));
        String fileName = null;
        fileChooser.setMultiSelectionEnabled(true);
        if (fileChooser.showOpenDialog(ComponentUtilities.getOwner(mainPanel)) == JFileChooser.APPROVE_OPTION) {
            return Arrays.stream(fileChooser.getSelectedFiles()).map(File::getAbsolutePath).toList();
        }
        return Collections.emptyList();
    }
    
    private URL requestURLFileToOpen() {
        URLNetworkChooserDialog urlNetworkChooserDialog = new URLNetworkChooserDialog(ComponentUtilities.getOwner(mainPanel));
        if (urlNetworkChooserDialog.requestNetworkURL() == OkCancelDialog.ChosenOption.Ok) {
            return urlNetworkChooserDialog.getNetworkURL();
        }
        return null;
    }
    
    /**
     * Asks the user for a file and a format to save the network of {@code networkPanel} in.
     *
     * @return the absolute path of the file, the description of the format and the format information of its filter;
     * the three are {@code null} if the user cancelled
     */
    private ArrayList<Object> requestNetworkFileAndFormatToSave(NetworkEditorPanel networkPanel) {
        String suggestedFileName = switch (networkPanel.source()) {
            case NetworkEditorPanel.NetworkSource.NoSource noSource -> new File(networkPanel.getProbNet()
                                                                                            .getName()).getName();
            case NetworkEditorPanel.NetworkSource.SourceFile sourceFile -> sourceFile.file().getName();
            case NetworkEditorPanel.NetworkSource.SourceURL sourceURL -> new File(networkPanel.getProbNet()
                                                                                              .getName()).getName();
        };
        NetworkOMFileChooser fileChooser = new NetworkOMFileChooser(false, false);
        String title = stringDatabase.getString("SaveNetwork.Title");
        fileChooser.setDialogTitle(title);
        fileChooser.setCurrentDirectory(UserPreferences.LATEST_SAVED_DIRECTORY.get());
        fileChooser.setSelectedFile(new File(fileChooser.getCurrentDirectory(), new File(suggestedFileName).getName()));
        if (networkPanel.getWriter() != null) {
            for (var filter : fileChooser.getChoosableFileFilters()) {
                if (filter instanceof FileFilterByExtension<?> fileFilterByExtension) {
                    if (fileFilterByExtension.getFormatInfo() instanceof Class<?> formatClass && formatClass == networkPanel.getWriter()
                                                                                                                            .getClass()) {
                        fileChooser.setFileFilter(fileFilterByExtension);
                        break;
                    }
                }
            }
        }
        if (networkPanel.source() instanceof NetworkEditorPanel.NetworkSource.SourceFile sourceFile) {
            fileChooser.setSelectedFile(sourceFile.file());
        }
        ArrayList<Object> fileNameAndFormat = new ArrayList<>();
        String filename = null;
        FileFilterByExtension<?> fileFormat = null;
        if (fileChooser.showSaveDialog(ComponentUtilities.getOwner(mainPanel)) == JFileChooser.APPROVE_OPTION) {
            filename = fileChooser.getSelectedFile().getAbsolutePath();
            fileFormat = (FileFilterByExtension<?>) fileChooser.getFileFilter();
        }
        fileNameAndFormat.add(filename);
        fileNameAndFormat.add(fileFormat == null ? null : fileFormat.getFileDescription());
        fileNameAndFormat.add(fileFormat == null ? null : fileFormat.getFormatInfo());
        return fileNameAndFormat;
    }
    
    // ── Helpers ───────────────────────────────────────────────────
    
    private NetworkEditorPanel getCurrentNetworkEditorPanel() {
        return mainPanel.getMainPanelMenuAssistant().getCurrentNetworkEditorPanel();
    }
    
    List<NetworkEditorPanel> getNetworkEditorPanels() {
        return networkPanels;
    }
    
    private static String getDirectoryFileName(String fileName) {
        return (new File(fileName)).getAbsolutePath();
    }
}

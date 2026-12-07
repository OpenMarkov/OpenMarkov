package org.openmarkov.bnEvaluation.component;

import org.openmarkov.bnEvaluation.view.ErrorText;
import org.apache.commons.io.FilenameUtils;
import org.jetbrains.annotations.Nullable;
import org.openmarkov.bnEvaluation.view.BackgroundEvaluation;
import org.openmarkov.core.exception.ParsingSourceException;
import org.openmarkov.core.model.database.CaseDatabase;
import org.openmarkov.core.io.database.plugin.CaseDatabaseManager;
import org.openmarkov.gui.dialog.io.CaseDatabaseLoading;
import org.openmarkov.gui.dialog.io.DBReaderOMFileChooser;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Optional;

/**
 * Reusable Swing panel that lets the user open a case database file.
 * Notifies registered listeners when a database is successfully loaded.
 */
public class DBOpenerPanel extends JPanel {
    /** Width, in pixels, the field with the name of the file asks for. */
    private static final int PREFERRED_WIDTH = 600;
    
    private @Nullable CaseDatabase database;
    private @Nullable File databaseFile;
    
    
    private final Component parent;
    
    private final CaseDatabaseManager caseDbManager;
    
    private final DBReaderOMFileChooser databaseFileChooser;
    private final ArrayList<OnOpenDb> onOpen;
    
    
    private JTextPane caseFileTextPane;
    
    
    public DBOpenerPanel(Component parent) {
        super();
        this.parent = parent;
        this.caseDbManager = new CaseDatabaseManager();
        this.databaseFileChooser = new DBReaderOMFileChooser(false);
        this.onOpen = new ArrayList<>();
        
        this.setBorder(BorderFactory.createTitledBorder("Dataset"));
        
        // create components
        caseFileTextPane = new JTextPane();
        JScrollPane jScrollCaseFileTextPane = new JScrollPane();
        JButton loadCaseFileButton = new JButton();

        // component properties
        caseFileTextPane.setEditable(false);
        caseFileTextPane.setEnabled(false);
        jScrollCaseFileTextPane.setViewportView(caseFileTextPane);
        loadCaseFileButton.setText("Open");
        loadCaseFileButton.addActionListener(e -> open());
        
        // add components to caseDatabasePanel with a GroupLayout
        GroupLayout layout = new GroupLayout(this);
        this.setLayout(layout);
        layout.setHorizontalGroup(layout.createSequentialGroup()
                                        .addGap(10)
                                        .addComponent(jScrollCaseFileTextPane, GroupLayout.DEFAULT_SIZE, PREFERRED_WIDTH, Short.MAX_VALUE)
                                        .addGap(10)
                                        .addComponent(loadCaseFileButton)
                                        .addGap(10));
        layout.setVerticalGroup(layout.createParallelGroup()
                                      .addGap(5)
                                      .addComponent(jScrollCaseFileTextPane, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                      .addGap(5)
                                      .addComponent(loadCaseFileButton)
                                      .addGap(5));
    }
    
    
    private void open() {
        this.databaseFileChooser.setDialogTitle("Open dataset");
        if (this.databaseFileChooser.showOpenDialog(this.parent) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        load(this.databaseFileChooser.getSelectedFile());
    }

    private void load(File file) {
        if (!CaseDatabaseLoading.userAgreesToReadTheErrorCellsAsUnknown(this, file)) {
            return;
        }
        Window window = SwingUtilities.getWindowAncestor(this);
        // Load off the event-dispatch thread so the window stays responsive; a read error becomes a
        // message instead of crashing the application. A file that starts with a byte order mark comes
        // back empty, so that the user is asked here, on the event-dispatch thread, whether to remove it.
        BackgroundEvaluation.run(window, "Loading dataset",
                progress -> {
                    try {
                        return Optional.of(this.caseDbManager.getReader(FilenameUtils.getExtension(file.getName()))
                                                             .load(file));
                    } catch (ParsingSourceException.StartsWithAByteOrderMark mark) {
                        return Optional.<CaseDatabase>empty();
                    }
                },
                loadedDatabase -> loadedDatabase.ifPresentOrElse(database -> {
                    this.database = database;
                    this.databaseFile = file;
                    this.caseFileTextPane.setText(file.getName());
                    this.onOpen.forEach(callback -> callback.onOpen(this.databaseFile, this.database));
                }, () -> loadWithoutTheByteOrderMark(file)));
    }

    private void loadWithoutTheByteOrderMark(File file) {
        try {
            if (CaseDatabaseLoading.removeTheMarkIfTheUserAgrees(this, file)) {
                load(file);
            }
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, ErrorText.of(e), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
    
    /**
     * Registers a callback to be invoked when a database is opened.
     *
     * @param onOpenDb the callback to register
     */
    public void onOpen(OnOpenDb onOpenDb) {
        this.onOpen.add(onOpenDb);
    }
    
    /** Callback invoked when a case database file is successfully opened. */
    @FunctionalInterface
    public interface OnOpenDb {
        public void onOpen(File databaseFile, CaseDatabase database);
    }
    
    /** Clears the currently loaded database and resets the display. */
    public void removeCurrentDB() {
        this.database = null;
        this.databaseFile = null;
        caseFileTextPane.setText("");
    }
    
    public @Nullable CaseDatabase getDatabase() {
        return this.database;
    }
    
    public @Nullable File getDatabaseFile() {
        return this.databaseFile;
    }
}

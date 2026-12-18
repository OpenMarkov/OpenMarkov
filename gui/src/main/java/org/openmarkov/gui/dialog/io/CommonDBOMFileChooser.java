/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.dialog.io;

import org.apache.commons.io.FilenameUtils;
import org.openmarkov.core.io.database.plugin.CaseDatabaseManager;
import org.openmarkov.gui.configuration.UserPreferences;

import javax.swing.JFileChooser;
import javax.swing.JList;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.awt.event.HierarchyEvent;
import java.io.File;

/**
 * File chooser for case databases. When shown, it starts in the folder of the last database opened, or of the last
 * one saved if it is shown to save, selects the filter of the extension of the file already chosen or, if none
 * matches, of the last extension used, and puts the keyboard focus on the list of files.
 */
public abstract class CommonDBOMFileChooser extends OMFileChooser {
    
    protected static CaseDatabaseManager caseDbManager = new CaseDatabaseManager();
    
    public CommonDBOMFileChooser(boolean acceptAllFiles) {
        super();
        setAcceptAllFileFilterUsed(acceptAllFiles);
        setCurrentDirectory(UserPreferences.LATEST_OPEN_DATASET_DIRECTORY.get());
        rescanCurrentDirectory();
        addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && isShowing()) {
                SwingUtilities.invokeLater(this::focusDirectoryList);
            }
        });
    }

    private void focusDirectoryList() {
        JList<?> directoryList = findFirstJList(this);
        if (directoryList != null) {
            directoryList.requestFocusInWindow();
        }
    }

    private static JList<?> findFirstJList(Container container) {
        for (Component comp : container.getComponents()) {
            if (comp instanceof JList<?> list) {
                return list;
            } else if (comp instanceof Container subContainer) {
                JList<?> found = findFirstJList(subContainer);
                if (found != null) return found;
            }
        }
        return null;
    }
    
    /**
     * Shows the dialog and, if the user accepts, stores in the user preferences the chosen file, whose folder the next
     * dialog starts in, and its extension.
     */
    @Override
    public int showOpenDialog(Component parent) {
        setCurrentDirectory(UserPreferences.LATEST_OPEN_DATASET_DIRECTORY.get());
        autoPickFilter();
        int result = super.showOpenDialog(parent);
        if (result == JFileChooser.APPROVE_OPTION) {
            UserPreferences.LATEST_OPEN_DATASET_DIRECTORY.set(getSelectedFile().getAbsoluteFile());
            UserPreferences.LATEST_SAVED_DATASET_EXTENSION.set(FilenameUtils.getExtension(getSelectedFile().getAbsoluteFile()
                                                                                                           .getName()));
        }
        return result;
    }
    
    /**
     * Shows the dialog and, if the user accepts, stores in the user preferences the extension and the folder of the
     * chosen file.
     */
    @Override
    public int showSaveDialog(Component parent) {
        setCurrentDirectory(UserPreferences.LATEST_SAVED_DATASET_DIRECTORY.get());
        autoPickFilter();
        int result = super.showSaveDialog(parent);
        if (result == JFileChooser.APPROVE_OPTION) {
            UserPreferences.LATEST_SAVED_DATASET_EXTENSION.set(FilenameUtils.getExtension(getSelectedFile().getAbsoluteFile()
                                                                                                           .getName()));
            UserPreferences.LATEST_SAVED_DATASET_DIRECTORY.set(getSelectedFile().getParentFile());
        }
        return result;
    }
    
    /**
     * Selects the filter of the extension of the file already chosen or, if none matches, of the last extension used.
     */
    private void autoPickFilter() {
        File selectedFile = getRawSelectedFile();
        if (selectedFile != null) {
            var extension = FilenameUtils.getExtension(selectedFile.getName());
            for (var filter : getChoosableFileFilters()) {
                if (filter instanceof FileFilterByExtension<?> fileFilterByExtension) {
                    for (var filterExtension : fileFilterByExtension.getExtensions()) {
                        if (filterExtension.equals(extension)) {
                            setFileFilter(filter);
                            return;
                        }
                    }
                }
            }
        }
        for (var filter : getChoosableFileFilters()) {
            if (filter instanceof FileFilterByExtension<?> fileFilterByExtension) {
                for (var filterExtension : fileFilterByExtension.getExtensions()) {
                    if (filterExtension.equals(UserPreferences.LATEST_SAVED_DATASET_EXTENSION.get())) {
                        setFileFilter(filter);
                        return;
                    }
                }
            }
        }
    }
    
}

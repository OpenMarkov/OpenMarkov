/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.dialog.io;

import org.openmarkov.core.io.ProbNetReader;
import org.openmarkov.core.io.ProbNetWriter;
import org.openmarkov.core.io.format.annotation.FormatManager;
import org.openmarkov.gui.configuration.UserPreferences;
import org.openmarkov.io.elvira.ElviraParser;
import org.openmarkov.io.elvira.ElviraWriter;
import org.openmarkov.io.probmodel.reader.PGMXReader;
import org.openmarkov.io.probmodel.writer.PGMXWriter_0_2;
import org.openmarkov.io.probmodel.writer.PGMXWriter_1_0;

import javax.swing.JFileChooser;
import java.awt.Component;
import java.io.File;
import java.util.Comparator;
import java.util.List;

/**
 * File chooser for opening or saving networks, with one filter for each network format that OpenMarkov can read or
 * write.
 *
 * @author ibermejo
 */
@SuppressWarnings("serial")
public class NetworkOMFileChooser extends OMFileChooser {
    /**
     * Creates a file chooser with the filters of the formats that can be read, when opening, or written, when saving,
     * sorted by description. It selects the filter of the reader or writer stored in the user preferences when a
     * network was last saved. When opening, it starts in the folder of {@link UserPreferences#LATEST_OPEN_DIRECTORY};
     * when saving, in the default folder of Swing's file chooser.
     *
     * @param acceptAllfile whether the filter that accepts every file is offered
     * @param isOpening     true for opening a network, false for saving one
     */
    public NetworkOMFileChooser(boolean acceptAllfile, boolean isOpening) {
        super();
        setName("NetworkOMFileChooser");
        setAcceptAllFileFilterUsed(acceptAllfile);
        rescanCurrentDirectory();
        var parsers = isOpening ? FormatManager.readersClasses() : FormatManager.writersClasses();
        parsers
                .sorted(Comparator.comparing(readerClass -> FormatManager.info(readerClass).description()))
                .forEach(readerClass -> {
                    String description = FormatManager.info(readerClass).description();
                    addChoosableFileFilter(new FileFilterByExtension<>(readerClass, List.of(FormatManager.info(readerClass)
                                                                                                         .extensions()), description));
                });
        
        File currentDirectory = null;
        if (isOpening) {
            currentDirectory = UserPreferences.LATEST_OPEN_DIRECTORY.get();
            for (var filter : getChoosableFileFilters()) {
                if (filter instanceof FileFilterByExtension<?> fileFilterByExtension) {
                    if (fileFilterByExtension.getFormatInfo() instanceof Class<?> formatClass && formatClass == UserPreferences.LATEST_SAVED_NETWORK_READER_CLASS.get()) {
                        this.setFileFilter(fileFilterByExtension);
                        break;
                    }
                    ;
                }
            }
        } else {
            for (var filter : getChoosableFileFilters()) {
                if (filter instanceof FileFilterByExtension<?> fileFilterByExtension) {
                    if (fileFilterByExtension.getFormatInfo() instanceof Class<?> formatClass && formatClass == UserPreferences.LATEST_SAVED_NETWORK_WRITER_CLASS.get()) {
                        this.setFileFilter(fileFilterByExtension);
                        break;
                    }
                }
            }
        }
        
        setCurrentDirectory(currentDirectory);
    }
    
    /**
     * Creates a file chooser for opening a network, without the filter that accepts every file.
     */
    public NetworkOMFileChooser() {
        this(false, true);
    }
    
    /**
     * Shows the dialog and, if the user accepts, stores the chosen file in
     * {@link UserPreferences#LATEST_OPEN_DIRECTORY}.
     */
    @Override
    public int showOpenDialog(Component parent) {
        int result = super.showOpenDialog(parent);
        if (result == JFileChooser.APPROVE_OPTION) {
            UserPreferences.LATEST_OPEN_DIRECTORY.set(getSelectedFile());
        }
        return result;
    }
    
    /**
     * Shows the dialog and, if the user accepts, stores the chosen file in
     * {@link UserPreferences#LATEST_OPEN_DIRECTORY}. If the format chosen is Elvira or ProbModelXML, it also stores
     * its writer and the matching reader, whose filters later choosers select.
     */
    @Override
    public int showSaveDialog(Component parent) {
        int result = super.showSaveDialog(parent);
        if (result == JFileChooser.APPROVE_OPTION) {
            UserPreferences.LATEST_OPEN_DIRECTORY.set(getSelectedFile());
            if (getFileFilter() instanceof FileFilterByExtension fileFilterByExtension) {
                var writerClass = (Class<? extends ProbNetWriter>) fileFilterByExtension.getFormatInfo();
                Class<? extends ProbNetReader> readerClass = null;
                if (writerClass == ElviraWriter.class) {
                    readerClass = ElviraParser.class;
                } else if (writerClass == PGMXWriter_0_2.class || writerClass == PGMXWriter_1_0.class) {
                    readerClass = PGMXReader.class;
                }
                if (readerClass != null) {
                    UserPreferences.LATEST_SAVED_NETWORK_READER_CLASS.set(readerClass);
                    UserPreferences.LATEST_SAVED_NETWORK_WRITER_CLASS.set(writerClass);
                }
            }
        }
        return result;
    }
}

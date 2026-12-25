/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.dialog.io;

import org.jetbrains.annotations.Nullable;
import org.openmarkov.gui.configuration.OperatingSystem;
import org.openmarkov.gui.configuration.UserPreferences;
import org.openmarkov.gui.dialog.common.CommonOptions;
import org.openmarkov.gui.dialog.common.OptionDialog;

import javax.swing.JFileChooser;
import javax.swing.SwingUtilities;
import javax.swing.filechooser.FileFilter;
import java.io.File;
import java.util.Arrays;

/**
 * File chooser of OpenMarkov. It starts in the user's home folder, adds the extension of the selected filter to the
 * names chosen without it, and asks before replacing an existing file when saving.
 *
 * @author jmendoza
 * @author m.arias
 * @version 1.1
 */
public class OMFileChooser extends JFileChooser {
    
    /**
     * Name of the format selected by {@link #setFileFilter(String)} when the name it receives has no filter.
     */
    public static final String DEFAULT_FILE_FORMAT = "OpenMarkov.1.0";
    /**
     * Static field for serializable class.
     */
    private static final long serialVersionUID = 9076351651764305920L;
    
    /**
     * Folder where the chooser starts: the user's home folder.
     */
    private static final String directoryPath = System.getProperty("user.home");
    
    /**
     * Creates a file chooser that starts in the user's home folder.
     */
    public OMFileChooser() {
        super();
        setName("OMFileChooser");
        setCurrentDirectory(new File(directoryPath));
        rescanCurrentDirectory();
    }
    
    /**
     * Returns the chosen file, or null if there is none. If the selected filter is a {@link FileFilterByExtension} and
     * the name does not end with one of its extensions, the first one is added. On Windows, a name typed in quotes is
     * taken without them.
     */
    @Override public @Nullable File getSelectedFile() {
        File selectedFile = super.getSelectedFile();
        if (selectedFile == null) return null;
        
        return OMFileChooser.applyFilter(correctQuotes(selectedFile), getFileFilter());
    }
    
    
    /**
     * Returns the chosen file as Swing gives it, without the changes of {@link #getSelectedFile()}.
     */
    public @Nullable File getRawSelectedFile() {
        return super.getSelectedFile();
    }
    
    private static @Nullable File applyFilter(File file, FileFilter fileFilter) {
        if (fileFilter instanceof FileFilterByExtension<?> fileFilterByExtension) {
            var lowercasedName = file.getName().toLowerCase();
            boolean properIsExtensionOnFile = fileFilterByExtension.getExtensions().stream()
                                                                   .anyMatch(extension -> lowercasedName.endsWith("." + extension));
            if (!properIsExtensionOnFile) {
                file = new File(file.getParentFile(), file.getName() + "." + fileFilterByExtension.getExtensions()
                                                                                                  .getFirst());
            }
        }
        return file;
    }
    
    private File correctQuotes(File selectedFile) {
        return OperatingSystem.CURRENT_OS == OperatingSystem.WINDOWS
                ? withoutQuotes(selectedFile, getCurrentDirectory()) : selectedFile;
    }
    
    /** Returns {@code file} without the quotes around its name; a name left without its folder is in {@code folder}. */
    static File withoutQuotes(File file, File folder) {
        String path = file.getPath();
        int first = path.indexOf('"');
        int last = path.lastIndexOf('"');
        File unquoted = first == last ? file : new File(path.substring(first + 1, last));
        return unquoted.isAbsolute() ? unquoted : new File(folder, unquoted.getPath());
    }
    
    /**
     * Returns the chosen files, each with the extension of the filter if it was typed without it, as
     * {@link #getSelectedFile()} (error 444). Swing leaves without folder a name typed in quotes that is not in the
     * folder as written, so it gets the folder shown.
     */
    @Override public File[] getSelectedFiles() {
        File[] selectedFiles = super.getSelectedFiles();
        if (selectedFiles == null) return null;
        return Arrays.stream(selectedFiles)
                     .map(this::correctQuotes)
                     .map(file -> file.isAbsolute() ? file : new File(getCurrentDirectory(), file.getPath()))
                     .map(file -> OMFileChooser.applyFilter(file, getFileFilter()))
                     .toArray(File[]::new);
    }
    
    /**
     * Selects the filter whose format name is {@code description}. If there is none, stores
     * {@link #DEFAULT_FILE_FORMAT} as the latest network format in the user preferences and selects the filter of that
     * format, if there is one.
     *
     * @param description name of the format, such as "Elvira" or "OpenMarkov.1.0"
     */
    public void setFileFilter(String description) {
        boolean isSet = false;
        for (FileFilter filter : getChoosableFileFilters()) {
            if (filter instanceof FileFilterByExtension && ((FileFilterByExtension) filter).getFileDescription()
                                                                                           .equals(description)) {
                setFileFilter(filter);
                isSet = true;
                break;
            }
        }
        // In case there is an outdated value in the register
        if (!isSet) {
            UserPreferences.LATEST_NETWORK_FORMAT.set(OMFileChooser.DEFAULT_FILE_FORMAT);
            description = OMFileChooser.DEFAULT_FILE_FORMAT;
            for (FileFilter filter : getChoosableFileFilters()) {
                if (filter instanceof FileFilterByExtension && ((FileFilterByExtension) filter).getFileDescription()
                                                                                               .equals(description)) {
                    setFileFilter(filter);
                    break;
                }
            }
        }
        rescanCurrentDirectory();
    }
    
    /**
     * When saving, asks the user before replacing an existing file, and keeps the chooser open if they do not agree.
     */
    @Override
    public void approveSelection() {
        if (getDialogType() == SAVE_DIALOG) {
            File selectedFile = getSelectedFile();
            if ((selectedFile != null) && selectedFile.exists()) {
                OptionDialog<CommonOptions.YesNo> dialog = new OptionDialog<>(SwingUtilities.windowForComponent(this),
                                                                              "Overwrite file",
                                                                              "The file " + selectedFile.getName() + " already exists. Do you want to replace the existing file?", CommonOptions.YesNo.class);
                var option = dialog.request(CommonOptions.YesNo.NO);
                if (option != CommonOptions.YesNo.YES) {
                    return;
                }
            }
        }
        super.approveSelection();
    }
    
}

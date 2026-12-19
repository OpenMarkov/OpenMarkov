package org.openmarkov.gui.toolplugin;

import org.jetbrains.annotations.NotNull;
import org.openmarkov.core.logging.OpenMarkovLogger;
import org.openmarkov.gui.componentBuilder.JMenuItemBuilder;
import org.openmarkov.gui.configuration.UserPreferences;
import org.openmarkov.gui.dialog.io.FileFilterByExtension;
import org.openmarkov.gui.dialog.io.OMFileChooser;
import org.openmarkov.gui.window.MainGUI;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Tool plugin that adds the item {@code Save log file} to the {@code Tools} menu, which saves the log messages kept in
 * memory during this run to a file the user chooses.
 */
public class SaveLogToolPlugin implements ToolPlugin {
    
    
    @Override public JMenuItem toMenuItem(ToolContext context) {
        return new JMenuItemBuilder("Save log file")
                .onClick(() -> SaveLogToolPlugin.requestSaveLog(MainGUI.INSTANCE, SaveLogToolPlugin.generateDefaultLogFileName()))
                .build();
    }
    
    @Override public @NotNull ToolPluginGroup pluginGroup() {
        return ToolPluginGroup.UNCATEGORIZED;
    }
    
    @Override public int priorityInGroup() {
        return 0;
    }
    
    /** The file chooser for the log, which starts in the last folder where the user saved a log. */
    public static final OMFileChooser LOG_SAVE_FILE_CHOOSER = new OMFileChooser();
    
    static {
        try {
            SaveLogToolPlugin.LOG_SAVE_FILE_CHOOSER.setCurrentDirectory(UserPreferences.LATEST_LOGS_DIRECTORY.get());
        } catch (IndexOutOfBoundsException _) {
        }
    }
    
    /**
     * Asks the user where to save the log, proposing {@code defaultLogFileName}, and writes there the log messages
     * kept in memory. The folder the chooser shows when it closes is remembered for the next time.
     *
     * @return {@code true} if the log was written, {@code false} if the user cancelled
     * @throws IOException if the file cannot be written
     */
    public static boolean requestSaveLog(Component parent, String defaultLogFileName) throws IOException {
        File defaultFile = switch (SaveLogToolPlugin.LOG_SAVE_FILE_CHOOSER.getSelectedFile()) {
            case File file -> file.toPath().resolve(defaultLogFileName).toFile();
            case null -> new File(defaultLogFileName);
        };
        SaveLogToolPlugin.LOG_SAVE_FILE_CHOOSER.setSelectedFile(defaultFile);
        SaveLogToolPlugin.LOG_SAVE_FILE_CHOOSER.setFileFilter(new FileFilterByExtension<>(null, List.of("log"), "Log"));
        int saveResult = SaveLogToolPlugin.LOG_SAVE_FILE_CHOOSER.showSaveDialog(parent);
        UserPreferences.LATEST_LOGS_DIRECTORY.set(SaveLogToolPlugin.LOG_SAVE_FILE_CHOOSER.getCurrentDirectory());
        if (saveResult != JFileChooser.APPROVE_OPTION) {
            return false;
        }
        Files.write(SaveLogToolPlugin.LOG_SAVE_FILE_CHOOSER.getSelectedFile().toPath(),
                    OpenMarkovLogger.getCapturedLogs().getBytes());
        return true;
    }
    
    
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss");
    
    /** Returns a file name made of the current date and time, such as {@code 2026-12-02_10-30-00.log}. */
    public static String generateDefaultLogFileName() {
        return LocalDateTime.now().format(SaveLogToolPlugin.TIME_FORMATTER) + ".log";
    }
}

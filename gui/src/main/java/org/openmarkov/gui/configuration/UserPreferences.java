package org.openmarkov.gui.configuration;

import com.google.gson.reflect.TypeToken;
import org.jetbrains.annotations.Nullable;
import org.openmarkov.core.io.ProbNetReader;
import org.openmarkov.core.io.ProbNetWriter;
import org.openmarkov.gui.bindings.InputCombination;
import org.openmarkov.gui.dialog.common.WindowDimensions;
import org.openmarkov.gui.dialog.io.OMFileChooser;
import org.openmarkov.gui.window.edition.networkEditorPanel.NetworkEditorPanel;
import org.openmarkov.io.probmodel.reader.PGMXReader;
import org.openmarkov.io.probmodel.writer.PGMXWriter_1_0;

import javax.swing.UnsupportedLookAndFeelException;
import javax.swing.filechooser.FileSystemView;
import java.awt.Dimension;
import java.awt.Point;
import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;

/**
 * Central registry of all persistent user preferences for OpenMarkov.
 * Each preference is a typed {@link UserPreference} stored as JSON text by the first storage that works on this
 * machine (see {@link UserPreference}). Preferences cover directories, recent networks, UI settings, key bindings,
 * formats, language, the default domains and the currency of new networks.
 */
public final class UserPreferences {
    
    /** Whether the developers' tool that logs the component under the mouse pointer is switched on. */
    public static final UserPreference<Boolean> HOVER_LOGGER_ENABLED = UserPreference
            .of("dev_tools/hover_logger_enabled", () -> false, null, new TypeToken<>() {
            });
    
    /** Whether the Tools menu offers the tools meant for the developers of OpenMarkov. */
    public static final UserPreference<Boolean> SHOW_DEVELOPER_TOOLS = UserPreference
            .of("dev_tools/show_developer_tools", () -> false, new UserPreference.BackupInfo(true,
                                                                                            "Show developer tools",
                                                                                            "The tools for the developers of OpenMarkov in the Tools menu",
                                                                                            () -> {
                                                                                            }),
                new TypeToken<>() {
                });
    
    public static final UserPreference<File> LATEST_OPEN_DIRECTORY = UserPreference
            .of("directories/latest_open_directory", () -> new File("."), null, new TypeToken<>() {
            });
    
    public static final UserPreference<File> LATEST_SAVED_DIRECTORY = UserPreference
            .of("directories/latest_saved_directory", () -> new File("."), null, new TypeToken<>() {
            });
    
    public static final UserPreference<File> LATEST_OPEN_DATASET_DIRECTORY = UserPreference
            .of("directories/latest_open_dataset_directory", () -> new File("."), null, new TypeToken<>() {
            });
    
    public static final UserPreference<File> LATEST_SAVED_DATASET_DIRECTORY = UserPreference
            .of("directories/latest_saved_dataset_directory", () -> new File("."), null, new TypeToken<>() {
            });
    
    /** The recently opened networks, the most recent first; {@link LastOpenFiles} manages this list. */
    public static final UserPreference<ArrayList<NetworkEditorPanel.NetworkSource>> LAST_OPEN_NETWORKS_SOURCES = UserPreference
            .of("directories/last_open_networks_files", () -> new ArrayList<>(), null, new TypeToken<>() {
            });
    
    /** How many networks the list of recent networks keeps. */
    public static final UserPreference<Integer> LAST_OPEN_NETWORKS_SOURCES_MAX = UserPreference
            .of("directories/last_open_networks_files_max", () -> 10, null, new TypeToken<>() {
            });
    
    
    public static final UserPreference<Boolean> UPDATE_RECENTS_ON_OPEN_NETWORK = UserPreference
            .of("directories/update_recents_on_open_network",
                () -> true, new UserPreference.BackupInfo(true,
                                                          "Add opened network to recent files",
                                                          "When opening a network, it is added to the list of recent files of the OS (This is currently limited to Windows systems)",
                                                          () -> {
                                                          }),
                new TypeToken<>() {
                });
    
    /**
     * The files and addresses of the networks open when OpenMarkov was last closed; they are saved and reopened only
     * when {@link #STARTUP_ACTIONS} contains {@link StartupAction#RESTORE_LAST_SESSION}.
     */
    public static final UserPreference<ArrayList<NetworkEditorPanel.NetworkSource>> LAST_SESSION_NETWORK_FILES = UserPreference
            .of("directories/last_session_networks_files", ArrayList::new, null, new TypeToken<>() {
            });
    
    public static final UserPreference<EnumSet<StartupAction>> STARTUP_ACTIONS = UserPreference
            .of("user_interface/startup_actions",
                () -> EnumSet.of(StartupAction.RESTORE_LAST_SESSION, StartupAction.RESTORE_LAST_GUI_DIMENSIONS), new UserPreference.BackupInfo(true,
                                                                                                                                               "Startup actions",
                                                                                                                                               "When opening OpenMarkov, certain actions take place",
                                                          () -> {
                                                          }),
                new TypeToken<>() {
                });
    
    /** Whether the user accepted the disclaimer, which OpenMarkov asks for each time it starts until then. */
    public static final UserPreference<Boolean> DISCLAIMER_ACCEPTED = UserPreference
            .of("user_interface/disclaimer_accepted", () -> false, null, new TypeToken<>() {
            });
    
    public static final UserPreference<WindowDimensions> LATEST_MAIN_GUI_DIMENSIONS = UserPreference
            .of("user_interface/latest_main_gui_dimensions",
                () -> new WindowDimensions(new Point(0, 0), new Dimension(600, 400), 0),
                null, new TypeToken<>() {
                    });
    
    /** Scale of the interface: 1 is the normal size; icons and cursors are drawn bigger or smaller with it. */
    public static final UserPreference<Double> UI_SCALE = UserPreference
            .of("user_interface/ui_scale", () -> 1.0, null,
                
                new TypeToken<>() {
                });
    
    public static final UserPreference<Theme> PREFERRED_THEME = UserPreference
            .of("user_interface/prefered_theme", () -> Theme.SYNC_OS, new UserPreference.BackupInfo(true, "Prefered theme", "The appearance of OpenMarkov", () -> {
                try {
                    Theme.updateInterfaceToLook();
                } catch (ClassNotFoundException | InstantiationException | IllegalAccessException |
                         UnsupportedLookAndFeelException e) {
                }
            }), new TypeToken<>() {
            });
    
    /** The key and mouse combinations the user has assigned to bindings, by the locator of each binding. */
    public static final UserPreference<HashMap<String, InputCombination>> COMBINATIONS = UserPreference
            .of("user_interface/user_bindings", HashMap::new, null, new TypeToken<>() {
            });
    
    public static final UserPreference<@Nullable String> LAST_COMMIT = UserPreference
            .of("version_control/last_commit_before_update", () -> null, null, new TypeToken<>() {
            });
    
    public static final UserPreference<String> PREFERENCE_LANGUAGE = UserPreference
            .of("languages/user_preferred_language", () -> System.getProperty("user.language"), null, new TypeToken<>() {
            });
    
    public static final UserPreference<String> LATEST_NETWORK_FORMAT = UserPreference
            .of("formats/latest_network_format", () -> OMFileChooser.DEFAULT_FILE_FORMAT, null, new TypeToken<>() {
            });
    
    public static final UserPreference<File> LATEST_LOGS_DIRECTORY = UserPreference
            .of("formats/latest_logs_directory", () -> FileSystemView.getFileSystemView()
                                                                     .getHomeDirectory(), null, new TypeToken<>() {
            });
    
    public static final UserPreference<Class<? extends ProbNetWriter>> LATEST_SAVED_NETWORK_WRITER_CLASS = UserPreference
            .of("formats/latest_saved_network_writer", () -> PGMXWriter_1_0.class, null, new TypeToken<>() {
            });
    
    /** The reader of the format in which a network was last saved. */
    public static final UserPreference<Class<? extends ProbNetReader>> LATEST_SAVED_NETWORK_READER_CLASS = UserPreference
            .of("formats/latest_saved_network_reader", () -> PGMXReader.class, null, new TypeToken<>() {
            });
    
    public static final UserPreference<String> LATEST_LOADED_EVIDENCE_FORMAT = UserPreference
            .of("formats/latest_loaded_evidence_format", () -> "xlsx", null, new TypeToken<>() {
            });
    
    public static final UserPreference<String> LATEST_SAVED_DATASET_EXTENSION = UserPreference
            .of("formats/latest_saved_dataset_format", () -> "xlsx", null, new TypeToken<>() {
            });
    
    /** Domains defined by the user, each a list of state names, offered together with the standard domains. */
    public static final UserPreference<ArrayList<ArrayList<String>>> CUSTOM_DOMAINS = UserPreference
            .of("network/custom_domains", () -> new ArrayList<>(), new UserPreference.BackupInfo(true, "Custom domains", "Custom domain used for new nodes", () -> {

            }), new TypeToken<>() {
            });

    /** Code of the currency given to new networks; empty means the currency of the machine. */
    public static final UserPreference<String> NEW_NETWORKS_CURRENCY = UserPreference
            .of("network/new_networks_currency", () -> "", new UserPreference.BackupInfo(true, "Currency of new networks", "Currency in which the cost of a new network is measured", () -> {

            }), new TypeToken<>() {
            });
    
    private static final List<UserPreference<?>> ALL_PREFERENCES;
    
    static {
        List<UserPreference<?>> allPreferences = new ArrayList<>();
        for (var field : UserPreferences.class.getDeclaredFields()) {
            if (!UserPreference.class.isAssignableFrom(field.getType())) continue;
            try {
                allPreferences.add((UserPreference<?>) field.get(null));
            } catch (IllegalAccessException ignored) {
            }
        }
        ALL_PREFERENCES = Collections.unmodifiableList(allPreferences);
    }
    
    /**
     * Returns an unmodifiable list of all declared preferences.
     *
     * @return all local preferences
     */
    public static List<UserPreference<?>> getAllPreferences() {
        return ALL_PREFERENCES;
    }
    
    /**
     * Eagerly initializes all preferences, loading their values from persistent storage.
     */
    public static void initializeAllPreferences() {
        ALL_PREFERENCES.forEach(UserPreference::initialize);
    }
}

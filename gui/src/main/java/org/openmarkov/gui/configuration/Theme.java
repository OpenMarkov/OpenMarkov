package org.openmarkov.gui.configuration;

import com.formdev.flatlaf.FlatDarculaLaf;
import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;
import com.formdev.flatlaf.util.UIScale;
import org.openmarkov.core.exception.UnreachableException;

import javax.swing.JLabel;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.UnsupportedLookAndFeelException;
import java.awt.Font;
import java.awt.Window;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * A look of the interface that the user can choose in the settings.
 */
public enum Theme {
    SYNC_OS,
    LIGHT,
    DARK,
    SYSTEM_LF;
    
    /** Pixels a table row has beyond the height of its text. */
    private static final int ROW_PADDING = 4;
    
    /** Whether the system was dark when it was asked at the start or, after that, in its last notice of a change. */
    static final AtomicBoolean systemIsDark =
            new AtomicBoolean(com.jthemedetecor.OsThemeDetector.getDetector().isDark());
    
    public String toUIString() {
        return switch (this) {
            case SYNC_OS -> "Sync with OS";
            case LIGHT -> "Light";
            case DARK -> "Dark (Beta)";
            case SYSTEM_LF -> "System (Might be unsupported)";
        };
    }
    
    /**
     * Makes this theme's look and feel the one of Swing. Windows already open are not redrawn: see
     * {@link #updateInterfaceToLook()}.
     */
    public void setlookAndFeel() throws UnsupportedLookAndFeelException, ClassNotFoundException, InstantiationException, IllegalAccessException {
        if (this == Theme.SYSTEM_LF) {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } else {
            UIManager.setLookAndFeel(switch (this) {
                case DARK -> new FlatDarculaLaf();
                case SYNC_OS -> OSisDark() ?
                        new FlatDarculaLaf() : new FlatLightLaf();
                case LIGHT -> new FlatLightLaf();
                case SYSTEM_LF -> null;
            });
        }
        fitTableRowsToFont();
    }
    
    /**
     * Makes the rows of the tables at least as tall as the text of the look and feel needs. FlatLaf scales the value
     * itself, so it is given unscaled.
     */
    private static void fitTableRowsToFont() {
        UIManager.put("Table.rowHeight", null);
        Font font = UIManager.getFont("Table.font");
        if (font == null) {
            return;
        }
        int needed = new JLabel().getFontMetrics(font).getHeight() + ROW_PADDING;
        if (UIManager.getLookAndFeel() instanceof FlatLaf) {
            needed = (int) Math.ceil(needed / UIScale.getUserScaleFactor());
        }
        UIManager.put("Table.rowHeight", Math.max(UIManager.getInt("Table.rowHeight"), needed));
    }
    
    /** Returns whether the system is dark. The system is asked once; after that, its notices keep the answer. */
    public static boolean OSisDark() {
        return systemIsDark.get();
    }
    
    /** Applies the theme the user prefers and redraws all open windows with it. */
    public static void updateInterfaceToLook() throws ClassNotFoundException, InstantiationException, IllegalAccessException, UnsupportedLookAndFeelException {
        UserPreferences.PREFERRED_THEME.get().setlookAndFeel();
        Arrays.stream(Window.getWindows()).forEach(SwingUtilities::updateComponentTreeUI);
    }
    
    static {
        Runtime.getRuntime().addShutdownHook(new Thread(Theme::closeSystemThemeWatcher));
        com.jthemedetecor.OsThemeDetector.getDetector().registerListener(newIsDark -> {
            if (!mustFollowTheSystem(systemIsDark, UserPreferences.PREFERRED_THEME.get(), newIsDark)) {
                return;
            }
            SwingUtilities.invokeLater(() -> {
                try {
                    Theme.updateInterfaceToLook();
                } catch (ClassNotFoundException | InstantiationException | IllegalAccessException |
                         UnsupportedLookAndFeelException e) {
                    throw new UnreachableException(e);
                }
            });
        });
    }

    /** Closes the program that the theme detector opens on Linux to hear of the changes of the system theme. */
    private static void closeSystemThemeWatcher() {
        ProcessHandle.current().children()
                     .filter(child -> child.info().command().orElse("").endsWith("/gsettings"))
                     .forEach(ProcessHandle::destroy);
    }

    /**
     * Records whether the system is now dark, whatever the preferred theme, and tells whether the interface has to
     * change with it.
     */
    static boolean mustFollowTheSystem(AtomicBoolean lastWasDark, Theme preferred, boolean newIsDark) {
        boolean changed = lastWasDark.getAndSet(newIsDark) != newIsDark;
        return changed && preferred == Theme.SYNC_OS;
    }
}

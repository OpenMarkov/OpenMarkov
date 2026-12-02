package org.openmarkov.gui.dialog.common;

import java.awt.*;
import java.io.Serializable;

/**
 * Immutable snapshot of a window's location, size, and extended state (e.g. maximized),
 * used for persisting and restoring window geometry.
 */
public record WindowDimensions(Point location, Dimension size, int extendedState) implements Serializable {
    
    /**
     * Returns the current geometry of {@code window}. The location of a maximized frame is taken as (0, 0); a window
     * that is not a {@link Frame} gets the extended state {@link Frame#NORMAL}.
     */
    public static WindowDimensions of(Window window){
        var isMaximized = window instanceof Frame frame && frame.getExtendedState() == Frame.MAXIMIZED_BOTH;
        Point location = isMaximized ? new Point(0,0) : window.getLocation();
        Dimension size = window.getSize();
        return new WindowDimensions(location, size, window instanceof Frame frame? frame.getExtendedState() : Frame.NORMAL);
    }
    
    /**
     * Returns the current geometry of {@code window}, but keeps the location and size of {@code previousDimensions}
     * while the window is a maximized frame. With {@code previousDimensions} null it is the same as
     * {@link #of(Window)}.
     */
    public static WindowDimensions of(Window window, WindowDimensions previousDimensions){
        if(previousDimensions == null){
            return WindowDimensions.of(window);
        }
        var isMaximized = window instanceof Frame frame && frame.getExtendedState() == Frame.MAXIMIZED_BOTH;
        Point location = isMaximized ? previousDimensions.location() : window.getLocation();
        Dimension size = isMaximized ? previousDimensions.size() : window.getSize();
        return new WindowDimensions(location, size, window instanceof Frame frame? frame.getExtendedState() : Frame.NORMAL);
    }
    
    /**
     * Gives {@code window} this location and size and, when it is a {@link Frame}, this extended state.
     */
    public void set(Window window){
        window.setLocation(this.location());
        window.setSize(this.size());
        if(window instanceof Frame frame){
            frame.setExtendedState(this.extendedState());
        }
    }
    
}

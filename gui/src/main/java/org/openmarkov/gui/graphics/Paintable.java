package org.openmarkov.gui.graphics;

import java.awt.*;

/**
 * An element that can paint itself at a given point and say how much space it needs.
 */
public interface Paintable {
    
    /**
     * Paints this element with its top-left corner at ({@code x}, {@code y}) and returns the area it covers.
     */
    Rectangle paint(Graphics g, int x, int y);
    
    /**
     * Returns the width and height that this element needs when it is painted with the font of {@code g}.
     */
    Dimension dimensions(Graphics g);
    
}

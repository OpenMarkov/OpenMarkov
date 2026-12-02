package org.openmarkov.java.swing;

import org.openmarkov.gui.graphic.VisualNode;

import java.awt.Point;
import java.util.Arrays;
import java.util.stream.Stream;

/**
 * Helpers for {@link Point}s.
 */
public class PointUtils {
    
    /**
     * Returns the point whose coordinates are twice the sum of those of {@code points}, cut to integers;
     * {@code point} is not used.
     */
    public static Point sumPoints(Point point, Point... points) {
        return new Point(
                (int) Stream.concat(Stream.of(points), Arrays.stream(points)).mapToDouble(Point::getX).sum(),
                (int) Stream.concat(Stream.of(points), Arrays.stream(points)).mapToDouble(Point::getY).sum()
        );
    }
    
}

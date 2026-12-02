package org.openmarkov.java.swing;

import java.awt.Component;
import java.util.List;
import java.util.stream.Stream;

/**
 * A component finder that is not implemented: the constructor ignores {@code searchBase}, nothing reads
 * {@link #maxTimeMills}, and the class finds nothing.
 */
public class ComponentFinder {

    public long maxTimeMills;
    
    public ComponentFinder(Stream<Component> searchBase) {
    
    }

}

package org.openmarkov.gui.configuration;

import org.openmarkov.java.io.InputStreamUtils;

import java.util.Objects;

/**
 * Style sheets of the interface that change with the theme.
 */
public class CSS {
    
    /** The style sheet of the help texts, with its own version for the dark theme. */
    public static final ThemedItem<String> F1_CSS = new ThemedItem<>(
            InputStreamUtils.read(Objects.requireNonNull(CSS.class.getResourceAsStream("/html/helpStyle.css")))
    ).inDark(
            InputStreamUtils.read(Objects.requireNonNull(CSS.class.getResourceAsStream("/html/helpStyleDark.css")))
    );
    
}

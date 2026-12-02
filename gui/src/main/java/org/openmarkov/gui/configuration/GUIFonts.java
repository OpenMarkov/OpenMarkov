/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.gui.configuration;

import org.apache.logging.log4j.LogManager;

import java.awt.Font;
import java.awt.FontFormatException;
import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.io.InputStream;

/**
 * The font OpenMarkov draws its networks with. It travels with the program, so that the same network
 * is drawn the same everywhere. The width of a node depends on the width of its name, so the font
 * also decides how big the nodes are.
 * <p>
 * The font is IBM Plex Sans, in its regular weight. Its licence travels beside it, in the same directory.
 */
public final class GUIFonts {

    /** The family the bundled file registers itself under. */
    private static final String FAMILY = "IBM Plex Sans";

    private static final boolean AVAILABLE = registerAll("/fonts/IBMPlexSans-Regular.ttf");

    private GUIFonts() {
    }

    /**
     * Returns the bundled font in the given style and size, or the sans-serif font of the system if the
     * bundled file could not be read.
     */
    public static Font of(int style, int size) {
        return new Font(AVAILABLE ? FAMILY : Font.SANS_SERIF, style, size);
    }

    private static boolean registerAll(String... resources) {
        GraphicsEnvironment environment = GraphicsEnvironment.getLocalGraphicsEnvironment();
        for (String resource : resources) {
            try (InputStream stream = GUIFonts.class.getResourceAsStream(resource)) {
                if (stream == null) {
                    LogManager.getLogger(GUIFonts.class).warn("The font {} is not in the program", resource);
                    return false;
                }
                environment.registerFont(Font.createFont(Font.TRUETYPE_FONT, stream));
            } catch (IOException | FontFormatException cannotBeRead) {
                LogManager.getLogger(GUIFonts.class).warn("The font {} cannot be read", resource, cannotBeRead);
                return false;
            }
        }
        return true;
    }
}

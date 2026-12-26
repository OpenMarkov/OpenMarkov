/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.dialog;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.configuration.GUIColors;
import org.openmarkov.gui.configuration.Theme;
import org.openmarkov.gui.configuration.UserPreference;
import org.openmarkov.gui.configuration.UserPreferences;

import javax.imageio.ImageIO;
import javax.swing.ImageIcon;
import java.awt.Color;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The splash screen and the About window show the light image in the light theme and the dark one in the dark theme. In both, the progress
 * bar and the message are written on an empty part of the image, and they can be seen on it: the bar needs a contrast
 * of 3 and the message one of 4.5, on a scale from 1 (the same colour) to 21 (black on white).
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class TheSplashScreenFollowsTheThemeTest {

    private boolean ignoreStorage;
    private Theme theme;

    @BeforeEach void keepTheTheme() {
        ignoreStorage = UserPreference.IGNORE_STORAGE;
        UserPreference.IGNORE_STORAGE = true;
        theme = UserPreferences.PREFERRED_THEME.get();
    }

    @AfterEach void restoreTheTheme() {
        UserPreferences.PREFERRED_THEME.set(theme);
        UserPreference.IGNORE_STORAGE = ignoreStorage;
    }

    @ParameterizedTest @CsvSource({"LIGHT, /images/openmarkov-splash-light.png", "DARK, /images/openmarkov-splash-dark.png"})
    void eachThemeHasItsImage(Theme theme, String file) {
        UserPreferences.PREFERRED_THEME.set(theme);
        assertEquals(file, SplashScreenLoader.IMAGE_FILE.get());
    }

    @ParameterizedTest @EnumSource(names = {"LIGHT", "DARK"})
    void theAboutWindowShowsTheSameImage(Theme theme) throws IOException {
        UserPreferences.PREFERRED_THEME.set(theme);
        ImageIcon logo = AboutBox.logo();
        assertEquals(AboutBox.LOGO_WIDTH, logo.getIconWidth());
        BufferedImage shown = new BufferedImage(logo.getIconWidth(), logo.getIconHeight(), BufferedImage.TYPE_INT_RGB);
        logo.paintIcon(null, shown.getGraphics(), 0, 0);
        assertEquals(image().getRGB(3, 3), shown.getRGB(2, 2));
    }

    @ParameterizedTest @EnumSource(names = {"LIGHT", "DARK"})
    void theBarAndTheMessageAreOnAnEmptyPartOfTheImage(Theme theme) throws IOException {
        UserPreferences.PREFERRED_THEME.set(theme);
        BufferedImage image = image();
        assertOneColour(image, SplashScreenLoader.PROGRESS_BAR_BOUNDS);
        assertOneColour(image, SplashScreenLoader.MESSAGE_BOUNDS);
    }

    @ParameterizedTest @EnumSource(names = {"LIGHT", "DARK"})
    void theBarAndTheMessageCanBeSeen(Theme theme) throws IOException {
        UserPreferences.PREFERRED_THEME.set(theme);
        BufferedImage image = image();
        assertAtLeast(3, GUIColors.SplashScreen.PROGRESS_BAR_FOREGROUND.getColor(),
                      GUIColors.SplashScreen.PROGRESS_BAR_BACKGROUND.getColor());
        assertAtLeast(3, GUIColors.SplashScreen.PROGRESS_BAR_FOREGROUND.getColor(),
                      colourAt(image, SplashScreenLoader.PROGRESS_BAR_BOUNDS));
        assertAtLeast(4.5, GUIColors.SplashScreen.MESSAGE_FOREGROUND.getColor(),
                      colourAt(image, SplashScreenLoader.MESSAGE_BOUNDS));
    }

    private static BufferedImage image() throws IOException {
        return ImageIO.read(Objects.requireNonNull(
                SplashScreenLoader.class.getResource(SplashScreenLoader.IMAGE_FILE.get())));
    }

    private static Color colourAt(BufferedImage image, Rectangle bounds) {
        return new Color(image.getRGB(bounds.x, bounds.y));
    }

    /** The part of the image that will be covered is inside it and has nothing drawn. */
    private static void assertOneColour(BufferedImage image, Rectangle bounds) {
        assertTrue(new Rectangle(image.getWidth(), image.getHeight()).contains(bounds), bounds.toString());
        int colour = image.getRGB(bounds.x, bounds.y);
        for (int y = bounds.y; y < bounds.y + bounds.height; y++) {
            for (int x = bounds.x; x < bounds.x + bounds.width; x++) {
                assertEquals(colour, image.getRGB(x, y), "something is drawn at " + x + ", " + y);
            }
        }
    }

    private static void assertAtLeast(double minimum, Color colour, Color background) {
        double lighter = Math.max(luminance(colour), luminance(background));
        double darker = Math.min(luminance(colour), luminance(background));
        double contrast = (lighter + 0.05) / (darker + 0.05);
        assertTrue(contrast >= minimum, colour + " on " + background + " has a contrast of " + contrast);
    }

    /** Relative luminance of the WCAG. */
    private static double luminance(Color colour) {
        return 0.2126 * linear(colour.getRed()) + 0.7152 * linear(colour.getGreen()) + 0.0722 * linear(colour.getBlue());
    }

    private static double linear(int channel) {
        double value = channel / 255.0;
        return value <= 0.03928 ? value / 12.92 : Math.pow((value + 0.055) / 1.055, 2.4);
    }
}

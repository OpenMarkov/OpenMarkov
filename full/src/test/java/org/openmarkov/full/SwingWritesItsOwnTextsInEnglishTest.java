/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.full;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.testTags.TestSpeed;

import javax.swing.JComponent;
import javax.swing.UIManager;
import java.text.NumberFormat;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * On a computer in Spanish, once OpenMarkov has chosen its language, the buttons of the dialogs of Swing read in
 * English and numbers are written with a decimal point.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class SwingWritesItsOwnTextsInEnglishTest {

    private static final Locale SPANISH = Locale.of("es", "ES");

    private Locale language;

    private Locale display;

    private Locale format;

    private Locale components;

    @BeforeEach void aComputerInSpanish() {
        language = Locale.getDefault();
        display = Locale.getDefault(Locale.Category.DISPLAY);
        format = Locale.getDefault(Locale.Category.FORMAT);
        components = JComponent.getDefaultLocale();
        Locale.setDefault(SPANISH);
        JComponent.setDefaultLocale(SPANISH);
    }

    @AfterEach void restoreTheLanguage() {
        Locale.setDefault(language);
        Locale.setDefault(Locale.Category.DISPLAY, display);
        Locale.setDefault(Locale.Category.FORMAT, format);
        JComponent.setDefaultLocale(components);
    }

    @Test void theButtonsAndTheNumbers() {
        OpenMarkov.useEnglish();

        Locale ofTheDialogs = JComponent.getDefaultLocale();
        assertEquals("OK", UIManager.getString("OptionPane.okButtonText", ofTheDialogs));
        assertEquals("Yes", UIManager.getString("OptionPane.yesButtonText", ofTheDialogs));
        assertEquals("Cancel", UIManager.getString("OptionPane.cancelButtonText", ofTheDialogs));
        assertEquals("1.5", NumberFormat.getInstance(Locale.getDefault()).format(1.5));
    }
}

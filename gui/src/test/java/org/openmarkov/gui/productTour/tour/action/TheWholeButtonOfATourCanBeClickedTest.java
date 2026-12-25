/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.productTour.tour.action;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.productTour.tour.MessagePlacement;
import org.openmarkov.gui.productTour.tour.TourEffects;

import javax.swing.JButton;
import javax.swing.JTextField;
import java.awt.Rectangle;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The area of a click, of a text or of a message of a tour is, when none is given, the whole component, wherever the
 * component is in its panel.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class TheWholeButtonOfATourCanBeClickedTest {

    @Test void theAreaDoesNotDependOnThePlaceOfTheComponent() {
        Rectangle whole = new Rectangle(0, 0, 34, 32);
        JButton button = new JButton();
        button.setBounds(70, 2, 34, 32);
        JTextField text = new JTextField();
        text.setBounds(70, 2, 34, 32);

        assertEquals(whole, ClickRequest.of(button).getAt().apply(button));
        assertEquals(whole, new TextRequest(text, "", _ -> true).getAt().apply(text));
        assertEquals(whole, new TourEffects.ShowMessage(button, "").componentBounds().apply(button));
        assertEquals(whole, new TourEffects.ShowMessage(button, "", MessagePlacement.TOP).componentBounds().apply(button));
    }
}

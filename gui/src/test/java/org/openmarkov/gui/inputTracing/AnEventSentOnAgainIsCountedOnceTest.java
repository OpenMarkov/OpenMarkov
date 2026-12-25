/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.inputTracing;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.bindings.Binding;
import org.openmarkov.gui.bindings.Input;
import org.openmarkov.gui.bindings.InputCombination;

import javax.swing.JPanel;
import java.awt.Component;
import java.awt.event.InputEvent;
import java.awt.event.MouseEvent;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * During a product tour, a transparent layer receives each click and sends it on to the canvas. The canvas still sees
 * the button as just pressed, and then as just let go, so that its right click opens the menu.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class AnEventSentOnAgainIsCountedOnceTest {

    private static final InputCombination RIGHT_CLICK = new InputCombination(new Input.Click(MouseEvent.BUTTON3, 1));

    private final Component layer = new JPanel();
    private final Component canvas = new JPanel();

    @BeforeEach void nothingIsHeld() {
        GlobalInputTracker.start();
        GlobalInputTracker.focusLost();
        GlobalInputTracker.LET_GO_BY_THE_FOCUS.clear();
    }

    private static boolean just(Binding.MeetCondition pressedOrLetGo) {
        return RIGHT_CLICK.isMet(pressedOrLetGo, Binding.Exclusivity.EXCLUSIVE, true);
    }

    private static void send(Component component, int kind, long instant) {
        component.dispatchEvent(new MouseEvent(component, kind, instant, InputEvent.BUTTON3_DOWN_MASK, 5, 5, 1, true,
                                               MouseEvent.BUTTON3));
    }

    @Test void aClickSentOnFromTheLayerIsAClickOnTheCanvas() {
        send(layer, MouseEvent.MOUSE_PRESSED, 1000);
        send(canvas, MouseEvent.MOUSE_PRESSED, 1000);
        assertTrue(just(Binding.MeetCondition.ON_GAIN));

        send(layer, MouseEvent.MOUSE_RELEASED, 1080);
        send(canvas, MouseEvent.MOUSE_RELEASED, 1080);
        assertTrue(just(Binding.MeetCondition.ON_LOSE));
    }

    @Test void aReleaseThatIsNotSentOnLetsTheButtonGo() {
        send(layer, MouseEvent.MOUSE_PRESSED, 1000);
        send(canvas, MouseEvent.MOUSE_PRESSED, 1000);
        send(layer, MouseEvent.MOUSE_RELEASED, 1080);

        assertFalse(GlobalInputTracker.getHeldMouseButtons().contains(MouseEvent.BUTTON3));
    }
}

/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.learning.algorithm.nbderived.kdb.gui;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.condition.DisabledIf;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openmarkov.core.exception.InvalidArgumentException;
import org.openmarkov.core.exception.UnrecoverableException;
import org.openmarkov.core.testTags.TestSpeed;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

/**
 * In the options of KDB, a k that is not a whole number from 0 gives the warning of an invalid value and keeps the
 * previous k; spaces around it are ignored.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The dialog needs a screen")
class KMustBeAWholeNumberTest {

    private static <T extends Component> List<T> all(Container container, Class<T> type) {
        List<T> found = new ArrayList<>();
        for (Component component : container.getComponents()) {
            if (type.isInstance(component)) {
                found.add(type.cast(component));
            }
            if (component instanceof Container inner) {
                found.addAll(all(inner, type));
            }
        }
        return found;
    }

    /** Writes {@code k} and presses «OK»; returns what «OK» threw, or the k accepted. */
    private static Object accept(String k) throws Exception {
        AtomicReference<Object> result = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            JFrame owner = new JFrame();
            KDBParametersDialog dialog = new KDBParametersDialog(owner, false);
            all(dialog.getContentPane(), JTextField.class).getFirst().setText(k);
            try {
                all(dialog.getContentPane(), JButton.class).getFirst().doClick();
                result.set(dialog.configured().parameters().kDependence());
            } catch (RuntimeException e) {
                result.set(e);
            }
            dialog.dispose();
            owner.dispose();
        });
        return result.get();
    }

    @ParameterizedTest @ValueSource(strings = {"1.5", "2.0", "1e3", "-1", "abc"})
    void anInvalidKGivesTheWarning(String k) throws Exception {
        UnrecoverableException warning = assertInstanceOf(UnrecoverableException.class, accept(k));
        assertInstanceOf(InvalidArgumentException.class, warning.getCause());
    }

    @ParameterizedTest @ValueSource(strings = {" 2", "2 "})
    void spacesAreIgnored(String k) throws Exception {
        assertEquals(2, accept(k));
    }
}

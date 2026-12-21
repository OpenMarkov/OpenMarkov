/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.dialog.io;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIf;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openmarkov.core.exception.InvalidArgumentException;
import org.openmarkov.core.exception.UnrecoverableException;
import org.openmarkov.core.testTags.TestSpeed;

import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.net.URI;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * «Open network from URL» refuses what is not a complete address with a message for the user, and stays open.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class AnAddressThatIsNotCompleteIsRefusedTest {

    @ParameterizedTest(name = "«{0}»")
    @ValueSource(strings = {"one.invalid/asia.pgmx", "/home/ana/asia.pgmx", "C:\\networks\\asia.pgmx",
            "https://one.invalid/my networks/asia.pgmx", "htps://one.invalid/asia.pgmx", "https://",
            "https:one.invalid/asia.pgmx"})
    void theMessageNamesTheAddress(String written) {
        UnrecoverableException refused = assertThrows(UnrecoverableException.class,
                                                      () -> URLNetworkChooserDialog.urlWritten(written));

        assertTrue(assertInstanceOf(InvalidArgumentException.class, refused.getCause()).getMessage()
                           .startsWith("Argument Network URL (" + written + ") is invalid"));
    }

    @ParameterizedTest(name = "«{0}»")
    @ValueSource(strings = {"https://one.invalid/asia.pgmx", "http://one.invalid:8080/my%20networks/asia.pgmx",
            "file:/home/ana/asia.pgmx"})
    void aCompleteAddressIsAccepted(String written) throws Exception {
        assertEquals(URI.create(written).toURL(), URLNetworkChooserDialog.urlWritten(" " + written + " "));
    }

    @Test void aBlankFieldIsNoAddress() {
        assertNull(URLNetworkChooserDialog.urlWritten("  "));
    }

    @Test
    @DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The dialog needs a screen")
    void theDialogStaysOpen() throws Exception {
        AtomicReference<RuntimeException> thrown = new AtomicReference<>();
        AtomicReference<Boolean> stillOpen = new AtomicReference<>();
        AtomicReference<URLNetworkChooserDialog> dialog = new AtomicReference<>();
        try {
            SwingUtilities.invokeAndWait(() -> {
                dialog.set(new URLNetworkChooserDialog(null));
                dialog.get().setModal(false);
                dialog.get().setVisible(true);
                address(dialog.get().getContentPane()).setText("one.invalid/asia.pgmx");
                try {
                    dialog.get().getOKButton().doClick();
                } catch (RuntimeException exception) {
                    thrown.set(exception);
                }
                stillOpen.set(dialog.get().isShowing());
            });
        } finally {
            SwingUtilities.invokeAndWait(dialog.get()::dispose);
        }

        assertInstanceOf(UnrecoverableException.class, thrown.get());
        assertTrue(stillOpen.get());
        assertNull(dialog.get().getNetworkURL());
    }

    private static JTextField address(Container container) {
        for (Component component : container.getComponents()) {
            if (component instanceof JTextField field) {
                return field;
            }
            if (component instanceof Container inner) {
                JTextField field = address(inner);
                if (field != null) {
                    return field;
                }
            }
        }
        return null;
    }
}

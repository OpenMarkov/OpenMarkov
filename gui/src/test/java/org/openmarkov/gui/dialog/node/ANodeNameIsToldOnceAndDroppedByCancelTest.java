/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.dialog.node;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIf;
import org.openmarkov.core.exception.ConstraintViolatedException;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.configuration.UserPreference;
import org.openmarkov.gui.window.MainGUI;
import org.openmarkov.gui.window.edition.networkEditorPanel.NetworkEditorPanel;

import javax.swing.AbstractButton;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.awt.event.ActionEvent;
import java.awt.event.FocusEvent;
import java.awt.event.FocusListener;
import java.awt.event.KeyEvent;
import java.awt.event.WindowEvent;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The name field of the properties of a node, with each gesture in the order the window sends it: a click on a button
 * takes the focus from the field before the button acts; Enter, Escape and the window's X make the button act first,
 * and the field loses the focus when the dialog closes or a message opens. A repeated name is told once, by "OK";
 * cancelling keeps the old name and tells nothing.
 *
 * @author Manuel Arias
 */
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The dialog needs a screen")
@Tag(TestSpeed.MEDIUM)
class ANodeNameIsToldOnceAndDroppedByCancelTest {

    private static final String REPEATED = "Table";
    private static boolean ignoreStorage;

    private Node node;
    private NetworkEditorPanel tab;
    private NodePropertiesDialog dialog;

    /** Building the main window must not read or write the preferences of whoever runs the tests. */
    @BeforeAll static void ignoreTheStoredPreferences() {
        ignoreStorage = UserPreference.IGNORE_STORAGE;
        UserPreference.IGNORE_STORAGE = true;
    }

    @AfterAll static void restoreTheStoredPreferences() {
        UserPreference.IGNORE_STORAGE = ignoreStorage;
    }

    @BeforeEach void theDialogOfXWithAnotherNodeCalledTable() throws Exception {
        ProbNet net = new ProbNet(BayesianNetworkType.getUniqueInstance());
        net.setName("names");
        Variable x = new Variable("X", "x0", "x1");
        node = net.addNode(x, NodeType.CHANCE);
        node.setPotential(new TablePotential(List.of(x), PotentialRole.CONDITIONAL_PROBABILITY, new double[] {0.4, 0.6}));
        net.addNode(new Variable(REPEATED, "absent", "present"), NodeType.CHANCE);
        tab = MainGUI.INSTANCE.mainPanel.getMainPanelListenerAssistant().createNewFrame(net);
        net.getPNESupport().setWithUndo(true);
        SwingUtilities.invokeAndWait(() -> {
            try {
                dialog = new NodePropertiesDialog(MainGUI.INSTANCE, tab, tab.getVisualNetwork().getVisualNodeOf(node), false, false);
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        });
        SwingUtilities.invokeLater(() -> dialog.setVisible(true));
        long end = System.currentTimeMillis() + 10_000;
        while (!dialog.isShowing() && System.currentTimeMillis() < end) {
            Thread.sleep(100);
        }
    }

    @AfterEach void closeEverything() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            if (dialog != null) {
                dialog.dispose();
            }
            MainGUI.INSTANCE.mainPanel.forceClose(tab);
        });
    }

    @Test void aClickOnOkWithARepeatedNameTellsItOnce() throws Exception {
        write(REPEATED);

        assertDoesNotThrow(() -> leaveTheNameFor(dialog.getOKButton()), "a message when the field lost the focus");
        InvocationTargetException ok = assertThrows(InvocationTargetException.class, () -> press(dialog.getOKButton()));

        assertAll(() -> assertInstanceOf(ConstraintViolatedException.class, rootOf(ok)),
                  () -> assertTrue(dialog.isShowing(), "the dialog was closed"),
                  () -> assertEquals("X", node.getName()));
    }

    @Test void enterWithARepeatedNameTellsItOnce() throws Exception {
        write(REPEATED);

        InvocationTargetException ok = assertThrows(InvocationTargetException.class, () -> press(dialog.getOKButton()));
        assertDoesNotThrow(() -> leaveTheNameFor(null), "a message when the field lost the focus to the first one");

        assertAll(() -> assertInstanceOf(ConstraintViolatedException.class, rootOf(ok)),
                  () -> assertEquals("X", node.getName()));
    }

    @Test void okWithANewNameGivesIt() throws Exception {
        write("Y");

        press(dialog.getOKButton());
        leaveTheNameFor(null);

        assertAll(() -> assertFalse(dialog.isShowing(), "the dialog is still open"),
                  () -> assertEquals("Y", node.getName()));
    }

    @Test void escapeAndTheWindowsXKeepTheOldName() throws Exception {
        write("Y");
        SwingUtilities.invokeAndWait(() -> dialog.getRootPane()
                .getActionForKeyStroke(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0))
                .actionPerformed(new ActionEvent(dialog.getRootPane(), ActionEvent.ACTION_PERFORMED, "Escape")));
        leaveTheNameFor(null);

        assertAll(() -> assertFalse(dialog.isShowing(), "Escape did not close the dialog"),
                  () -> assertEquals("X", node.getName(), "after Escape"));

        reopen();
        write("Y");
        SwingUtilities.invokeAndWait(() -> dialog.dispatchEvent(new WindowEvent(dialog, WindowEvent.WINDOW_CLOSING)));
        leaveTheNameFor(null);

        assertAll(() -> assertFalse(dialog.isShowing(), "the X did not close the dialog"),
                  () -> assertEquals("X", node.getName(), "after the X"));
    }

    @Test void cancellingWithARepeatedNameTellsNothing() throws Exception {
        write(REPEATED);
        AbstractButton cancel = cancel();

        assertDoesNotThrow(() -> leaveTheNameFor(cancel), "a message when the field lost the focus to Cancel");
        assertDoesNotThrow(() -> press(cancel));

        reopen();
        write(REPEATED);
        SwingUtilities.invokeAndWait(() -> dialog.dispatchEvent(new WindowEvent(dialog, WindowEvent.WINDOW_CLOSING)));

        assertAll(() -> assertDoesNotThrow(() -> leaveTheNameFor(null), "a message after the X closed the dialog"),
                  () -> assertEquals("X", node.getName()));
    }

    /** Choosing another tab hides the field, and the window gives the focus to the next button, "OK". */
    @Test void choosingAnotherTabStillTellsTheNameOrGivesIt() throws Exception {
        write(REPEATED);
        SwingUtilities.invokeAndWait(() -> tabs().setSelectedIndex(1));

        InvocationTargetException toAnotherTab = assertThrows(InvocationTargetException.class,
                                                              () -> leaveTheNameFor(dialog.getOKButton()));

        assertInstanceOf(ConstraintViolatedException.class, rootOf(toAnotherTab));

        SwingUtilities.invokeAndWait(() -> tabs().setSelectedIndex(0));
        write("Y");
        SwingUtilities.invokeAndWait(() -> tabs().setSelectedIndex(1));
        leaveTheNameFor(dialog.getOKButton());

        assertEquals("Y", node.getName());
    }

    @Test void goingToAnotherPlaceOfTheTabsStillGivesTheName() throws Exception {
        write("Y");

        leaveTheNameFor(tabs());

        assertEquals("Y", node.getName());
    }

    private void reopen() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            dialog.dispose();
            try {
                dialog = new NodePropertiesDialog(MainGUI.INSTANCE, tab, tab.getVisualNetwork().getVisualNodeOf(node), false, false);
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        });
        SwingUtilities.invokeLater(() -> dialog.setVisible(true));
        long end = System.currentTimeMillis() + 10_000;
        while (!dialog.isShowing() && System.currentTimeMillis() < end) {
            Thread.sleep(100);
        }
    }

    private void write(String name) throws Exception {
        SwingUtilities.invokeAndWait(() -> name().setText(name));
    }

    private static void press(AbstractButton button) throws Exception {
        SwingUtilities.invokeAndWait(button::doClick);
    }

    /** What the window tells the name field when the focus goes to {@code destination}; null for another window. */
    private void leaveTheNameFor(Component destination) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            FocusEvent leaving = new FocusEvent(name(), FocusEvent.FOCUS_LOST, destination == null, destination);
            for (FocusListener listener : name().getFocusListeners()) {
                listener.focusLost(leaving);
            }
        });
    }

    private JTabbedPane tabs() {
        return all(dialog, JTabbedPane.class).getFirst();
    }

    private JTextField name() {
        return all(dialog, JTextField.class).stream().filter(field -> "jTextFieldNodeName".equals(field.getName()))
                                            .findFirst().orElseThrow();
    }

    private AbstractButton cancel() {
        return all(dialog, AbstractButton.class).stream().filter(button -> "jButtonCancel".equals(button.getName()))
                                                .findFirst().orElseThrow();
    }

    private static Throwable rootOf(Throwable throwable) {
        while (throwable.getCause() != null) {
            throwable = throwable.getCause();
        }
        return throwable;
    }

    private static <T> List<T> all(Container container, Class<T> type) {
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
}

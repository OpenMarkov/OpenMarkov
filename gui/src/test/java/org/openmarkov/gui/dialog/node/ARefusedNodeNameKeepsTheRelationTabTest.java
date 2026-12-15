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
import org.openmarkov.core.model.network.potential.BinomialPotential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.configuration.UserPreference;
import org.openmarkov.gui.dialog.common.BinomialPotentialPanel;
import org.openmarkov.gui.window.MainGUI;
import org.openmarkov.gui.window.edition.networkEditorPanel.NetworkEditorPanel;

import javax.swing.JTabbedPane;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.awt.event.FocusEvent;
import java.awt.event.FocusListener;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In the properties of a node with a binomial of probability 0.3, the probability is set to 0.4 and the name to that
 * of another node. "OK" refuses the name and leaves the relation tab showing the binomial with 0.4, not yet saved; with
 * a free name, which the dialog takes when the name field loses the focus, "OK" saves both.
 *
 * @author Manuel Arias
 */
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The dialog needs a screen")
@Tag(TestSpeed.MEDIUM)
class ARefusedNodeNameKeepsTheRelationTabTest {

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

    @BeforeEach void theDialogWithANewProbabilityAndTheNameOfAnotherNode() throws Exception {
        ProbNet net = new ProbNet(BayesianNetworkType.getUniqueInstance());
        net.setName("binomial");
        Variable x = new Variable("X", true, 0.0, Double.POSITIVE_INFINITY, false, 1.0);
        node = net.addNode(x, NodeType.CHANCE);
        node.setPotential(new BinomialPotential(List.of(x), PotentialRole.CONDITIONAL_PROBABILITY, 10, 0.3));
        net.addNode(new Variable("Table", "absent", "present"), NodeType.CHANCE);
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
        SwingUtilities.invokeAndWait(() -> tabs().setSelectedIndex(relationTab()));
        SwingUtilities.invokeAndWait(() -> {
            theta().setText("0.4");
            name().setText("Table");
        });
    }

    @AfterEach void closeEverything() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            if (dialog != null) {
                dialog.dispose();
            }
            MainGUI.INSTANCE.mainPanel.forceClose(tab);
        });
    }

    @Test void okRefusesTheNameAndTheRelationTabStillShowsTheBinomial() throws Exception {
        InvocationTargetException ok = assertThrows(InvocationTargetException.class,
                () -> SwingUtilities.invokeAndWait(() -> dialog.getOKButton().doClick()));

        assertAll(() -> assertInstanceOf(ConstraintViolatedException.class, rootOf(ok)),
                  () -> assertTrue(dialog.isShowing(), "the dialog was closed"),
                  () -> assertEquals(relationTab(), tabs().getSelectedIndex()),
                  () -> assertEquals(1, all(dialog, BinomialPotentialPanel.class).size(), "binomial panels in the dialog"),
                  () -> assertEquals("0.4", theta().getText()),
                  () -> assertEquals(0.3, binomial().gettheta()));

        SwingUtilities.invokeAndWait(() -> {
            name().setText("Y");
            FocusEvent leaving = new FocusEvent(name(), FocusEvent.FOCUS_LOST, false, dialog.getOKButton());
            for (FocusListener listener : name().getFocusListeners()) {
                listener.focusLost(leaving);
            }
        });
        SwingUtilities.invokeAndWait(() -> dialog.getOKButton().doClick());

        assertAll(() -> assertFalse(dialog.isShowing(), "the dialog is still open"),
                  () -> assertEquals("Y", node.getName()),
                  () -> assertEquals(0.4, binomial().gettheta()));
    }

    private BinomialPotential binomial() {
        return (BinomialPotential) node.getPotentials().getFirst();
    }

    private JTabbedPane tabs() {
        return all(dialog, JTabbedPane.class).getFirst();
    }

    private int relationTab() {
        JTabbedPane tabs = tabs();
        for (int i = 0; i < tabs.getTabCount(); i++) {
            if (tabs.getTitleAt(i).startsWith("Probab")) {
                return i;
            }
        }
        throw new IllegalStateException("no relation tab");
    }

    private JTextField theta() {
        BinomialPotentialPanel panel = all(dialog, BinomialPotentialPanel.class).getFirst();
        return all(panel, JTextField.class).stream().filter(field -> field.getClass() == JTextField.class)
                                           .findFirst().orElseThrow();
    }

    private JTextField name() {
        return all(dialog, JTextField.class).stream().filter(field -> "jTextFieldNodeName".equals(field.getName()))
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

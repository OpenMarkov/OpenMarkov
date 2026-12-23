/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.dialog.common;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIf;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.LinearCombinationPotential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.configuration.UserPreference;

import javax.swing.AbstractButton;
import javax.swing.JList;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.awt.Window;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * In the panel of a regression, the window that adds a covariate offers the parents of the node and not the node
 * itself, and does not take an expression with it.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The window needs a screen")
class AddingACovariateDoesNotOfferTheVariableOfTheNodeTest {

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

    private static ArithmeticExpressionDialog expressionDialog() throws InterruptedException {
        for (int attempt = 0; attempt < 100; attempt++) {
            for (Window window : Window.getWindows()) {
                if (window.isVisible() && window instanceof ArithmeticExpressionDialog dialog) {
                    return dialog;
                }
            }
            Thread.sleep(100);
        }
        return null;
    }

    @Test void onlyTheParentsAreOffered() throws Exception {
        boolean ignoreStorage = UserPreference.IGNORE_STORAGE;
        UserPreference.IGNORE_STORAGE = true;
        try {
            Variable a = new Variable("A", "no", "yes");
            Variable y = new Variable("Y", true, 0, 100, true, 0.01);
            ProbNet net = new ProbNet(BayesianNetworkType.getUniqueInstance());
            Node nodeA = net.addNode(a, NodeType.CHANCE);
            Node nodeY = net.addNode(y, NodeType.CHANCE);
            net.addLink(nodeA, nodeY, true);
            nodeA.setPotential(new TablePotential(List.of(a), PotentialRole.CONDITIONAL_PROBABILITY));
            nodeY.setPotential(new LinearCombinationPotential(List.of(y, a), PotentialRole.CONDITIONAL_PROBABILITY));
            GLMPotentialPanel[] panel = new GLMPotentialPanel[1];
            SwingUtilities.invokeAndWait(() -> panel[0] = new GLMPotentialPanel(nodeY));
            AbstractButton add = all(panel[0], AbstractButton.class).stream()
                    .filter(button -> "KeyTablePanel.addValueButton".equals(button.getName())).findFirst().orElseThrow();

            // The window is modal: the click comes back when it is closed
            SwingUtilities.invokeLater(add::doClick);
            ArithmeticExpressionDialog dialog = expressionDialog();
            assertNotNull(dialog, "The window to write the covariate did not open");
            List<Object> offered = new ArrayList<>();
            boolean[] taken = new boolean[1];
            SwingUtilities.invokeAndWait(() -> {
                JList<?> variables = all(dialog, JList.class).getFirst();
                for (int index = 0; index < variables.getModel().getSize(); index++) {
                    offered.add(String.valueOf(variables.getModel().getElementAt(index)));
                }
                all(dialog, JTextField.class).getFirst().setText("{Y}");
                taken[0] = dialog.getOKButton().isEnabled();
                dialog.getCancelButton().doClick();
            });

            assertEquals(List.of("A"), offered);
            assertFalse(taken[0], "An expression with the variable of the node was taken");
        } finally {
            UserPreference.IGNORE_STORAGE = ignoreStorage;
        }
    }
}

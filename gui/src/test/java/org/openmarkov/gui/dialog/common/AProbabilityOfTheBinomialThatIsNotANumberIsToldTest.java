/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.dialog.common;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.BinomialPotential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.gui.exception.BinomialPotentialWrongValueException.ThetaValueIsWrong;

import javax.swing.JTextField;
import java.awt.Component;
import java.awt.Container;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * A probability of success that is not a number is told like one outside [0, 1], with the text the user wrote, and
 * the relation keeps its value.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class AProbabilityOfTheBinomialThatIsNotANumberIsToldTest {

    @ParameterizedTest @ValueSource(strings = {"abc", "", "NaN"})
    void itIsToldWithWhatWasWritten(String written) throws Exception {
        ProbNet net = new ProbNet(BayesianNetworkType.getUniqueInstance());
        Variable x = new Variable("X", true, 0.0, Double.POSITIVE_INFINITY, false, 1.0);
        Node node = net.addNode(x, NodeType.CHANCE);
        node.setPotential(new BinomialPotential(List.of(x), PotentialRole.CONDITIONAL_PROBABILITY, 10, 0.3));
        BinomialPotentialPanel panel = new BinomialPotentialPanel(node);
        theta(panel).setText(written);

        ThetaValueIsWrong told = assertThrows(ThetaValueIsWrong.class, panel::saveChanges);

        assertAll(() -> assertEquals("Theta value must be a number in range 0..1, but it was «" + written + "».",
                                     told.toString()),
                  () -> assertEquals(0.3, ((BinomialPotential) node.getPotentials().getFirst()).gettheta()));
    }

    private static JTextField theta(Container container) {
        for (Component component : container.getComponents()) {
            if (component.getClass() == JTextField.class) {
                return (JTextField) component;
            }
            if (component instanceof Container inner) {
                JTextField found = theta(inner);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }
}

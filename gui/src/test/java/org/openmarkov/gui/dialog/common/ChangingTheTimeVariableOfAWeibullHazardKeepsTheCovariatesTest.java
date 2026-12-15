/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.dialog.common;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.expression.VariableExpression;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.DeltaPotential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.WeibullHazardPotential;
import org.openmarkov.core.model.network.type.MIDType;
import org.openmarkov.core.testTags.TestSpeed;

import javax.swing.JComboBox;
import java.awt.Component;
import java.awt.Container;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * A Weibull hazard of a node whose parent is the age. Choosing the age as time variable takes it out of the
 * covariates and keeps the others with their coefficients; choosing no time variable gives it back as a covariate with
 * coefficient 0.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class ChangingTheTimeVariableOfAWeibullHazardKeepsTheCovariatesTest {

    private Node node;
    private Variable risk;
    private Variable age;

    @BeforeEach void aHazardOnTheAge() {
        ProbNet probNet = new ProbNet(MIDType.getUniqueInstance());
        age = new Variable("Age [1]", true, 0.0, Double.POSITIVE_INFINITY, false, 1.0);
        age.setTimeSlice(1);
        risk = new Variable("Risk [1]", "no", "yes");
        risk.setTimeSlice(1);
        Node ageNode = probNet.addNode(age, NodeType.CHANCE);
        ageNode.setPotential(new DeltaPotential(List.of(age), PotentialRole.CONDITIONAL_PROBABILITY, 65));
        node = probNet.addNode(risk, NodeType.CHANCE);
        probNet.addLink(ageNode, node, true);
    }

    @Test void theAgeChosenAsTimeVariableLeavesTheOtherCovariates() throws Exception {
        node.setPotential(new WeibullHazardPotential(List.of(risk, age), PotentialRole.CONDITIONAL_PROBABILITY,
                new VariableExpression[] {VariableExpression.Common.GAMMA, VariableExpression.Common.CONSTANT,
                        age.asVariableExpression()}, new double[] {1.5, -2.0, 0.3}));
        WeibullPotentialPanel panel = new WeibullPotentialPanel(node);

        timeVariableBox(panel).setSelectedItem(age.getName());
        panel.saveChanges();

        assertAll(() -> assertEquals(age, hazard().getTimeVariable()),
                  () -> assertEquals(List.of("Gamma", "Constant"), covariates()),
                  () -> assertArrayEquals(new double[] {1.5, -2.0}, hazard().getCoefficients()));
    }

    @Test void noTimeVariableGivesTheAgeBackAsACovariate() throws Exception {
        WeibullHazardPotential hazard = new WeibullHazardPotential(List.of(risk, age),
                PotentialRole.CONDITIONAL_PROBABILITY, new VariableExpression[] {VariableExpression.Common.GAMMA,
                VariableExpression.Common.CONSTANT}, new double[] {1.5, -2.0});
        hazard.setTimeVariable(age);
        node.setPotential(hazard);
        WeibullPotentialPanel panel = new WeibullPotentialPanel(node);

        timeVariableBox(panel).setSelectedIndex(0);
        panel.saveChanges();

        assertAll(() -> assertNull(hazard().getTimeVariable()),
                  () -> assertEquals(List.of("Gamma", "Constant", "{Age [1]}"), covariates()),
                  () -> assertArrayEquals(new double[] {1.5, -2.0, 0.0}, hazard().getCoefficients()));
    }

    private WeibullHazardPotential hazard() {
        return (WeibullHazardPotential) node.getPotentials().getFirst();
    }

    private List<String> covariates() {
        return Arrays.stream(hazard().getCovariates()).map(VariableExpression::toString).toList();
    }

    private static JComboBox<?> timeVariableBox(Container container) {
        for (Component component : container.getComponents()) {
            if (component instanceof JComboBox<?> box && box.getItemCount() > 0
                    && box.getItemAt(0).toString().contains("No time variable")) {
                return box;
            }
            if (component instanceof Container inner) {
                JComboBox<?> found = timeVariableBox(inner);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }
}

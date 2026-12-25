/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.learning.algorithm.hillclimbing.gui;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIf;
import org.openmarkov.core.exception.UnrecoverableException;
import org.openmarkov.core.inference.InferenceProgress;
import org.openmarkov.core.model.database.CaseDatabase;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.constraint.MaxNumParents;
import org.openmarkov.core.testTags.TestSpeed;
import org.openmarkov.learning.algorithm.hillclimbing.HillClimbingAlgorithm;
import org.openmarkov.learning.algorithm.hillclimbing.HillClimbingParameters;
import org.openmarkov.learning.core.LearningManager;
import org.openmarkov.learning.gui.LearningController;
import org.openmarkov.learning.metric.annotation.MetricManager;

import javax.swing.JButton;
import javax.swing.JComboBox;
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
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * The dialog of an algorithm starts with its default parameters, gives the algorithm with the parameters the user
 * accepts, keeps the previous ones when the user writes an invalid value, and the learning uses them.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
@DisabledIf(value = "java.awt.GraphicsEnvironment#isHeadless", disabledReason = "The dialog needs a screen")
class TheLearningUsesTheParametersAcceptedInTheDialogTest {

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

    @Test void theAcceptedParametersReachTheAlgorithm() throws Exception {
        String otherMetric = new MetricManager().getAllMetricNames().stream().filter(name -> !name.equals("K2"))
                                                .findFirst().orElseThrow();
        AtomicReference<HillClimbingParametersDialog> created = new AtomicReference<>();
        AtomicReference<HillClimbingParameters> initial = new AtomicReference<>();
        AtomicReference<HillClimbingParameters> accepted = new AtomicReference<>();
        AtomicReference<HillClimbingParameters> afterAnInvalidValue = new AtomicReference<>();
        AtomicReference<Throwable> invalid = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            JFrame owner = new JFrame();
            HillClimbingParametersDialog dialog = new HillClimbingParametersDialog(owner, false);
            created.set(dialog);
            initial.set(dialog.configured().parameters());
            List<JTextField> fields = all(dialog.getContentPane(), JTextField.class);   // max parents, alpha
            JButton accept = all(dialog.getContentPane(), JButton.class).stream()
                                .filter(button -> !(button.getParent() instanceof JComboBox)).findFirst().orElseThrow();
            all(dialog.getContentPane(), JComboBox.class).getFirst().setSelectedItem(otherMetric);
            fields.get(0).setText("2");
            fields.get(1).setText("0.3");
            accept.doClick();
            accepted.set(dialog.configured().parameters());
            fields.get(1).setText("2");
            try {
                accept.doClick();
            } catch (Throwable e) {
                invalid.set(e);
            }
            afterAnInvalidValue.set(dialog.configured().parameters());
            dialog.dispose();
            owner.dispose();
        });

        assertEquals(HillClimbingParameters.DEFAULT, initial.get());
        assertEquals(new HillClimbingParameters(0.3, otherMetric, 2), accepted.get());
        assertInstanceOf(UnrecoverableException.class, invalid.get());
        assertEquals(accepted.get(), afterAnInvalidValue.get());

        Variable a = new Variable("A", "no", "yes");
        Variable b = new Variable("B", "no", "yes");
        CaseDatabase database = new CaseDatabase(List.of(a, b), new int[][]{{0, 0}, {1, 1}, {1, 0}});
        LearningManager manager = LearningController.initLearning(database, created.get().configured(), null, null,
                                                                  null, new InferenceProgress());
        assertInstanceOf(HillClimbingAlgorithm.class, manager.getLearningAlgorithm());
        assertEquals(List.of(2), manager.getLearnedNet().getConstraints().stream()
                                        .filter(MaxNumParents.class::isInstance)
                                        .map(constraint -> ((MaxNumParents) constraint).getMaxNumParents()).toList());
    }
}
